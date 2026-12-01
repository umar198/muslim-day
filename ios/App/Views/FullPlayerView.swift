import MediaPlayer
import SwiftUI
import UIKit
import MuslimPlannerCore

struct FullPlayerView: View {
    @EnvironmentObject private var player: RecitationAudioPlayer
    @Environment(\.dismiss) private var dismiss

    @State private var scrubbingValue: Double?

    var body: some View {
        let current = player.current ?? RecitationCatalog.shortSurahs[0]
        let hue = Double((150 + current.surahNumber * 23) % 360) / 360.0

        ZStack {
            LinearGradient(
                colors: [
                    Color(hue: hue, saturation: 0.52, brightness: 0.36),
                    Color(red: 0.024, green: 0.067, blue: 0.051),
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            VStack(spacing: 20) {
                Spacer(minLength: 8)

                ZStack {
                    RoundedRectangle(cornerRadius: 28, style: .continuous)
                        .fill(BrandColor.surahGradient(current.surahNumber))
                    LinearGradient(
                        colors: [Color.white.opacity(0.08), Color.black.opacity(0.55)],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                    .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))

                    VStack(spacing: 8) {
                        Text(current.nameAr)
                            .font(.system(size: 50, design: .serif))
                            .foregroundStyle(.white)
                            .lineLimit(1)
                        Text("СУРА \(current.surahNumber) · \(current.ayahCount) АЯТОВ")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(BrandColor.gold)
                        Text(current.meaningRu)
                            .font(.subheadline)
                            .foregroundStyle(.white.opacity(0.8))
                    }
                    .padding(24)
                }
                .aspectRatio(1, contentMode: .fit)
                .scaleEffect(player.isPlaying ? 1.0 : 0.88)
                .animation(.spring(response: 0.4, dampingFraction: 0.65), value: player.isPlaying)
                .shadow(color: .black.opacity(0.45), radius: 24, y: 12)

                VStack(alignment: .leading, spacing: 4) {
                    Text(current.nameRu)
                        .font(.title2.weight(.bold))
                        .foregroundStyle(.white)
                    Text(RecitationCatalog.reciterName)
                        .font(.headline.weight(.regular))
                        .foregroundStyle(.white.opacity(0.68))
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                scrubberSection

                HStack {
                    Button { player.skip(by: -10) } label: {
                        Image(systemName: "gobackward.10")
                            .font(.system(size: 24))
                            .foregroundStyle(.white)
                    }
                    Spacer()
                    Button { player.previous() } label: {
                        Image(systemName: "backward.fill")
                            .font(.system(size: 32))
                            .foregroundStyle(.white)
                    }
                    Spacer()
                    Button { player.togglePlayPause() } label: {
                        Image(systemName: player.isPlaying ? "pause.fill" : "play.fill")
                            .font(.system(size: 48))
                            .foregroundStyle(.white)
                            .frame(width: 76, height: 76)
                    }
                    Spacer()
                    Button { player.next() } label: {
                        Image(systemName: "forward.fill")
                            .font(.system(size: 32))
                            .foregroundStyle(.white.opacity(player.hasNext ? 1.0 : 0.35))
                    }
                    .disabled(!player.hasNext)
                    Spacer()
                    Button { player.skip(by: 10) } label: {
                        Image(systemName: "goforward.10")
                            .font(.system(size: 24))
                            .foregroundStyle(.white)
                    }
                }
                .padding(.horizontal, 8)

                HStack(spacing: 12) {
                    Image(systemName: "speaker.fill")
                        .font(.caption)
                        .foregroundStyle(.white.opacity(0.6))
                    SystemVolumeSlider()
                        .frame(height: 24)
                    Image(systemName: "speaker.wave.3.fill")
                        .font(.caption)
                        .foregroundStyle(.white.opacity(0.6))
                }

                HStack {
                    toggleChip(icon: "shuffle", label: "Перемешать", active: player.shuffleEnabled) {
                        player.toggleShuffle()
                    }
                    Spacer()
                    toggleChip(icon: "speedometer", label: String(format: "%.2g×", player.speed), active: abs(player.speed - 1.0) > 0.02) {
                        player.cycleSpeed()
                    }
                    Spacer()
                    toggleChip(icon: player.repeatOne ? "repeat.1" : "repeat", label: "Повтор", active: player.repeatOne) {
                        player.toggleRepeatOne()
                    }
                }

                Spacer(minLength: 8)
            }
            .padding(.horizontal, 28)
            .padding(.vertical, 16)
        }
    }

    private var scrubberSection: some View {
        let total = max(1.0, player.durationSeconds)
        let currentPos = scrubbingValue ?? player.currentSeconds
        return VStack(spacing: 4) {
            Slider(
                value: Binding(
                    get: { min(max(currentPos, 0), total) },
                    set: { scrubbingValue = $0 }
                ),
                in: 0...total,
                onEditingChanged: { editing in
                    if !editing, let target = scrubbingValue {
                        player.seek(to: target)
                        scrubbingValue = nil
                    }
                }
            )
            .tint(.white)

            HStack {
                Text(formatDuration(Int(currentPos)))
                Spacer()
                Text("−\(formatDuration(max(0, Int(total - currentPos))))")
            }
            .font(.caption.monospacedDigit())
            .foregroundStyle(.white.opacity(0.65))
        }
    }

    private func toggleChip(icon: String, label: String, active: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 5) {
                Image(systemName: icon)
                Text(label)
            }
            .font(.caption.weight(.medium))
            .foregroundStyle(.white.opacity(active ? 1.0 : 0.65))
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .background(Color.white.opacity(active ? 0.22 : 0.07))
            .clipShape(Capsule())
        }
    }
}

private struct SystemVolumeSlider: UIViewRepresentable {
    func makeUIView(context: Context) -> MPVolumeView {
        let view = MPVolumeView(frame: .zero)
        view.showsRouteButton = false
        view.tintColor = .white
        return view
    }

    func updateUIView(_ uiView: MPVolumeView, context: Context) {}
}
