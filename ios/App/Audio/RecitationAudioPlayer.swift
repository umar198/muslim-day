import AVFoundation
import Foundation
import MediaPlayer
import UIKit
import MuslimPlannerCore

@MainActor
final class RecitationAudioPlayer: ObservableObject {
    @Published private(set) var current: Recitation?
    @Published private(set) var isPlaying: Bool = false
    @Published private(set) var currentSeconds: Double = 0
    @Published private(set) var durationSeconds: Double = 0
    @Published private(set) var shuffleEnabled: Bool = false
    @Published private(set) var repeatOne: Bool = false
    @Published private(set) var speed: Float = 1.0

    private let player = AVPlayer()
    private var queue: [Recitation] = []
    private var currentIndex: Int = 0
    private var timeObserver: Any?
    private var endObserver: NSObjectProtocol?

    init() {
        configureAudioSession()
        configureRemoteCommands()
        let interval = CMTime(seconds: 0.4, preferredTimescale: 600)
        timeObserver = player.addPeriodicTimeObserver(forInterval: interval, queue: .main) { [weak self] time in
            Task { @MainActor [weak self] in
                guard let self else { return }
                let sec = time.seconds
                if sec.isFinite && sec >= 0 {
                    self.currentSeconds = sec
                    self.updateNowPlayingElapsed()
                }
            }
        }
    }

    var hasNext: Bool {
        !queue.isEmpty && (shuffleEnabled || currentIndex < queue.count - 1)
    }

    func play(_ recitation: Recitation, in list: [Recitation], shuffle: Bool = false) {
        configureAudioSession()
        queue = list.isEmpty ? RecitationCatalog.all : list
        shuffleEnabled = shuffle
        currentIndex = queue.firstIndex(of: recitation) ?? 0
        loadCurrentAndPlay()
    }

    func togglePlayPause() {
        if isPlaying {
            player.pause()
            isPlaying = false
        } else {
            configureAudioSession()
            if current == nil {
                play(RecitationCatalog.shortSurahs[0], in: RecitationCatalog.shortSurahs)
                return
            }
            player.playImmediately(atRate: speed)
            isPlaying = true
        }
        updateNowPlayingElapsed()
    }

    func next() {
        guard !queue.isEmpty else { return }
        if shuffleEnabled && queue.count > 1 {
            currentIndex = Int.random(in: 0..<queue.count)
        } else if currentIndex < queue.count - 1 {
            currentIndex += 1
        } else {
            return
        }
        loadCurrentAndPlay()
    }

    func previous() {
        if currentSeconds > 4 {
            seek(to: 0)
            return
        }
        guard !queue.isEmpty else { return }
        currentIndex = max(0, currentIndex - 1)
        loadCurrentAndPlay()
    }

    func skip(by delta: Double) {
        seek(to: max(0, min(durationSeconds, currentSeconds + delta)))
    }

    func seek(to seconds: Double) {
        let target = CMTime(seconds: max(0, seconds), preferredTimescale: 600)
        player.seek(to: target, toleranceBefore: .zero, toleranceAfter: .zero)
        currentSeconds = max(0, seconds)
        updateNowPlayingElapsed()
    }

    func toggleShuffle() {
        shuffleEnabled.toggle()
    }

    func toggleRepeatOne() {
        repeatOne.toggle()
    }

    func cycleSpeed() {
        let presets: [Float] = [1.0, 1.15, 1.3, 0.85]
        if let idx = presets.firstIndex(where: { abs($0 - speed) < 0.02 }) {
            speed = presets[(idx + 1) % presets.count]
        } else {
            speed = 1.0
        }
        if isPlaying {
            player.rate = speed
        }
    }

    private func loadCurrentAndPlay() {
        let rec = queue[currentIndex]
        current = rec
        currentSeconds = 0
        durationSeconds = Double(rec.durationSeconds)

        let url = Bundle.main.url(
            forResource: rec.bundleFileName,
            withExtension: rec.bundleFileExtension,
            subdirectory: "Recitations"
        ) ?? Bundle.main.url(
            forResource: rec.bundleFileName,
            withExtension: rec.bundleFileExtension
        ) ?? URL(string: rec.remoteUrl)

        guard let mediaURL = url else { return }

        if let endObserver {
            NotificationCenter.default.removeObserver(endObserver)
        }
        let item = AVPlayerItem(url: mediaURL)
        endObserver = NotificationCenter.default.addObserver(
            forName: .AVPlayerItemDidPlayToEndTime,
            object: item,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor [weak self] in
                guard let self else { return }
                if self.repeatOne {
                    self.seek(to: 0)
                    self.player.playImmediately(atRate: self.speed)
                } else if self.hasNext {
                    self.next()
                } else {
                    self.isPlaying = false
                }
            }
        }

        player.replaceCurrentItem(with: item)
        player.volume = 1.0
        player.playImmediately(atRate: speed)
        isPlaying = true
        publishNowPlayingMetadata(rec)
    }

    private func configureAudioSession() {
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .default, options: [])
        try? session.setActive(true)
    }

    private func configureRemoteCommands() {
        let center = MPRemoteCommandCenter.shared()
        center.playCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.togglePlayPause() }
            return .success
        }
        center.pauseCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.togglePlayPause() }
            return .success
        }
        center.nextTrackCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.next() }
            return .success
        }
        center.previousTrackCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.previous() }
            return .success
        }
    }

    private func publishNowPlayingMetadata(_ rec: Recitation) {
        var info: [String: Any] = [
            MPMediaItemPropertyTitle: "\(rec.surahNumber). \(rec.nameRu)",
            MPMediaItemPropertyArtist: RecitationCatalog.reciterName,
            MPMediaItemPropertyAlbumTitle: "Священный Коран · \(rec.nameAr)",
            MPMediaItemPropertyPlaybackDuration: Double(rec.durationSeconds),
            MPNowPlayingInfoPropertyElapsedPlaybackTime: currentSeconds,
            MPNowPlayingInfoPropertyPlaybackRate: isPlaying ? Double(speed) : 0.0,
        ]
        if let img = UIImage(named: "reciter_mahdi.jpg") ?? UIImage(named: "reciter_mahdi") {
            info[MPMediaItemPropertyArtwork] = MPMediaItemArtwork(boundsSize: img.size) { _ in img }
        }
        MPNowPlayingInfoCenter.default().nowPlayingInfo = info
    }

    private func updateNowPlayingElapsed() {
        guard var info = MPNowPlayingInfoCenter.default().nowPlayingInfo else { return }
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = currentSeconds
        info[MPNowPlayingInfoPropertyPlaybackRate] = isPlaying ? Double(speed) : 0.0
        MPNowPlayingInfoCenter.default().nowPlayingInfo = info
    }
}
