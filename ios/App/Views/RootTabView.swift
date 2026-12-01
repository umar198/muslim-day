import SwiftUI
import MuslimPlannerCore

struct RootTabView: View {
    @EnvironmentObject private var store: PlannerStore
    @EnvironmentObject private var player: RecitationAudioPlayer
    @Environment(\.colorScheme) private var colorScheme

    @State private var selectedTab: Int = 0
    @State private var showFullPlayer: Bool = false

    var body: some View {
        ZStack(alignment: .bottom) {
            TabView(selection: $selectedTab) {
                TodayView(
                    onOpenQuran: { selectedTab = 1 },
                    onOpenPlanner: { selectedTab = 2 }
                )
                .tabItem {
                    Label("Сегодня", systemImage: "sun.max.fill")
                }
                .tag(0)

                QuranView()
                    .tabItem {
                        Label("Коран", systemImage: "book.fill")
                    }
                    .tag(1)

                PlannerView()
                    .tabItem {
                        Label("Планы", systemImage: "checkmark.circle")
                    }
                    .tag(2)

                HabitsView()
                    .tabItem {
                        Label("Привычки", systemImage: "arrow.triangle.2.circlepath")
                    }
                    .tag(3)

                SettingsView()
                    .tabItem {
                        Label("Настройки", systemImage: "slider.horizontal.3")
                    }
                    .tag(4)
            }
            .tint(BrandColor.accent(for: colorScheme))

            if let current = player.current {
                MiniPlayerBar(
                    recitation: current,
                    isPlaying: player.isPlaying,
                    progress: player.durationSeconds > 0 ? player.currentSeconds / player.durationSeconds : 0,
                    hasNext: player.hasNext,
                    onToggle: { player.togglePlayPause() },
                    onNext: { player.next() },
                    onExpand: { showFullPlayer = true }
                )
                .padding(.horizontal, 12)
                .padding(.bottom, 56)
                .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .sheet(isPresented: $showFullPlayer) {
            FullPlayerView()
                .environmentObject(player)
                .presentationDragIndicator(.visible)
        }
    }
}

private struct MiniPlayerBar: View {
    @Environment(\.colorScheme) private var colorScheme
    let recitation: Recitation
    let isPlaying: Bool
    let progress: Double
    let hasNext: Bool
    let onToggle: () -> Void
    let onNext: () -> Void
    let onExpand: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 12) {
                ZStack {
                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                        .fill(BrandColor.surahGradient(recitation.surahNumber))
                        .frame(width: 44, height: 44)
                    Text(recitation.nameAr)
                        .font(.system(size: 13, design: .serif))
                        .foregroundStyle(.white)
                        .lineLimit(1)
                }

                VStack(alignment: .leading, spacing: 2) {
                    Text("\(recitation.surahNumber). \(recitation.nameRu)")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.primary)
                        .lineLimit(1)
                    Text("\(RecitationCatalog.reciterName) · \(recitation.meaningRu)")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }

                Spacer()

                Button(action: onToggle) {
                    Image(systemName: isPlaying ? "pause.fill" : "play.fill")
                        .font(.system(size: 20, weight: .semibold))
                        .foregroundStyle(.primary)
                        .frame(width: 38, height: 38)
                }

                Button(action: onNext) {
                    Image(systemName: "forward.fill")
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundStyle(hasNext ? Color.primary : Color.secondary.opacity(0.4))
                        .frame(width: 36, height: 36)
                }
                .disabled(!hasNext)
            }
            .padding(.horizontal, 10)
            .padding(.vertical, 8)

            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Rectangle().fill(Color.secondary.opacity(0.2))
                    Rectangle()
                        .fill(BrandColor.accent(for: colorScheme))
                        .frame(width: geo.size.width * min(max(progress, 0), 1))
                }
            }
            .frame(height: 2.5)
        }
        .background(.regularMaterial)
        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.14 : 0.0), lineWidth: 0.8)
        )
        .shadow(color: .black.opacity(colorScheme == .dark ? 0.45 : 0.15), radius: 14, y: 4)
        .contentShape(Rectangle())
        .onTapGesture(perform: onExpand)
    }
}
