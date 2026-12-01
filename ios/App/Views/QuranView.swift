import SwiftUI
import MuslimPlannerCore

struct QuranView: View {
    @EnvironmentObject private var player: RecitationAudioPlayer
    @Environment(\.colorScheme) private var colorScheme

    @State private var filterIndex: Int = 1 // Default: "30 коротких"
    @State private var query: String = ""

    private var filteredList: [Recitation] {
        let base: [Recitation]
        switch filterIndex {
        case 1: base = RecitationCatalog.shortSurahs
        case 2: base = RecitationCatalog.extendedUnderTwentyMin
        default: base = RecitationCatalog.all
        }
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard !q.isEmpty else { return base }
        return RecitationCatalog.all.filter {
            $0.nameRu.lowercased().contains(q) ||
            $0.meaningRu.lowercased().contains(q) ||
            $0.nameAr.contains(q) ||
            String($0.surahNumber) == q
        }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("АУДИОКОЛЛЕКЦИЯ")
                            .font(.caption.weight(.medium))
                            .foregroundStyle(.secondary)
                        Text("Коран")
                            .font(.system(size: 34, weight: .bold))
                            .foregroundStyle(.primary)
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)

                    reciterShowcaseHero
                        .padding(.horizontal, 16)

                    if query.isEmpty {
                        HStack {
                            Text("Избранные суры")
                                .font(.title3.weight(.semibold))
                            Spacer()
                            Text("Выбор редакции")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                        .padding(.horizontal, 20)

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 12) {
                                ForEach(RecitationCatalog.featured) { rec in
                                    featuredCard(rec)
                                }
                            }
                            .padding(.horizontal, 16)
                        }
                    }

                    searchField
                        .padding(.horizontal, 16)

                    if query.isEmpty {
                        Picker("Категория", selection: $filterIndex) {
                            Text("Все · 43").tag(0)
                            Text("30 коротких").tag(1)
                            Text("До 20 мин").tag(2)
                        }
                        .pickerStyle(.segmented)
                        .padding(.horizontal, 16)
                    }

                    AppleGroupedCard {
                        if filteredList.isEmpty {
                            Text("По запросу «\(query)» суры не найдены.")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                                .padding(20)
                                .frame(maxWidth: .infinity, alignment: .leading)
                        } else {
                            ForEach(Array(filteredList.enumerated()), id: \.element.id) { index, rec in
                                surahRow(rec, queue: filteredList)
                                if index < filteredList.count - 1 {
                                    Divider().padding(.leading, 76)
                                }
                            }
                        }
                    }
                    .padding(.horizontal, 16)

                    Text("\(RecitationCatalog.sourceName) (\(RecitationCatalog.reciterHandle)). Все 43 суры встроены в приложение и воспроизводятся полностью без интернета.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .padding(.horizontal, 24)
                }
                .padding(.bottom, player.current == nil ? 32 : 108)
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .toolbar(.hidden, for: .navigationBar)
        }
    }

    private var reciterShowcaseHero: some View {
        ZStack(alignment: .leading) {
            BrandColor.night
            if let uiImage = UIImage(named: "reciter_mahdi.jpg") ?? UIImage(named: "reciter_mahdi") {
                Image(uiImage: uiImage)
                    .resizable()
                    .scaledToFill()
                    .opacity(0.38)
            }
            LinearGradient(
                colors: [
                    Color.black.opacity(0.35),
                    Color(red: 0.02, green: 0.09, blue: 0.07).opacity(0.92),
                ],
                startPoint: .top,
                endPoint: .bottom
            )

            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 6) {
                    Image(systemName: "checkmark.seal.fill")
                        .font(.caption)
                        .foregroundStyle(BrandColor.gold)
                    Text("ОФИЦИАЛЬНОЕ РАЗРЕШЕНИЕ · \(RecitationCatalog.reciterHandle)")
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(.white.opacity(0.92))
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 5)
                .background(Color.white.opacity(0.14))
                .clipShape(Capsule())

                VStack(alignment: .leading, spacing: 2) {
                    Text(RecitationCatalog.reciterNameAr)
                        .font(.system(size: 28, design: .serif))
                        .foregroundStyle(BrandColor.gold)
                    Text(RecitationCatalog.reciterName)
                        .font(.system(size: 32, weight: .bold))
                        .foregroundStyle(.white)
                    Text("30 коротких сур и суры до 20 минут · \(RecitationCatalog.all.count) записи · \(formatLongDuration(RecitationCatalog.totalSeconds))")
                        .font(.subheadline)
                        .foregroundStyle(.white.opacity(0.82))
                }
                .padding(.top, 6)

                HStack(spacing: 10) {
                    Button {
                        if let first = filteredList.first {
                            player.play(first, in: filteredList, shuffle: false)
                        }
                    } label: {
                        Label("Слушать", systemImage: "play.fill")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(BrandColor.night)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 13)
                            .background(Color.white)
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }

                    Button {
                        if let random = filteredList.randomElement() {
                            player.play(random, in: filteredList, shuffle: true)
                        }
                    } label: {
                        Label("Перемешать", systemImage: "shuffle")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 13)
                            .background(Color.white.opacity(0.18))
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }
                }

                HStack(spacing: 8) {
                    Image(systemName: "checkmark.circle.fill")
                        .foregroundStyle(BrandColor.emeraldBright)
                    Text("Все \(RecitationCatalog.all.count) суры встроены офлайн · Без интернета")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(.white.opacity(0.92))
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 9)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.white.opacity(0.10))
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
            }
            .padding(24)
        }
        .clipShape(RoundedRectangle(cornerRadius: 30, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 30, style: .continuous)
                .strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.14 : 0.0), lineWidth: 0.8)
        )
    }

    private func featuredCard(_ rec: Recitation) -> some View {
        VStack(alignment: .leading) {
            HStack {
                Text("СУРА \(rec.surahNumber)")
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(.white.opacity(0.75))
                Spacer()
                if player.current?.surahNumber == rec.surahNumber && player.isPlaying {
                    Image(systemName: "waveform")
                        .font(.caption)
                        .foregroundStyle(.white)
                }
            }
            Spacer()
            Text(rec.nameAr)
                .font(.system(size: 32, design: .serif))
                .foregroundStyle(.white)
                .frame(maxWidth: .infinity)
            Spacer()
            Text(rec.nameRu)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(.white)
                .lineLimit(1)
            Text("\(rec.meaningRu) · \(formatDuration(rec.durationSeconds))")
                .font(.caption2)
                .foregroundStyle(.white.opacity(0.8))
                .lineLimit(1)
        }
        .padding(16)
        .frame(width: 156, height: 172)
        .background(BrandColor.surahGradient(rec.surahNumber))
        .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
        .onTapGesture {
            player.play(rec, in: RecitationCatalog.all, shuffle: false)
        }
    }

    private var searchField: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(.secondary)
            TextField("Поиск суры по названию или номеру", text: $query)
                .textFieldStyle(.plain)
            if !query.isEmpty {
                Button { query = "" } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(.secondary)
                }
            }
        }
        .padding(.horizontal, 12)
        .frame(height: 40)
        .background(Color(uiColor: .secondarySystemGroupedBackground))
        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.08 : 0.0), lineWidth: 0.75)
        )
    }

    private func surahRow(_ rec: Recitation, queue: [Recitation]) -> some View {
        let isCurrent = player.current?.surahNumber == rec.surahNumber
        return HStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(BrandColor.surahGradient(rec.surahNumber))
                    .frame(width: 48, height: 48)
                if isCurrent {
                    Image(systemName: player.isPlaying ? "waveform" : "pause.fill")
                        .foregroundStyle(.white)
                } else {
                    Text("\(rec.surahNumber)")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.white)
                }
            }

            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 5) {
                    Text(rec.nameRu)
                        .font(.body.weight(.semibold))
                        .foregroundStyle(isCurrent ? BrandColor.accent(for: colorScheme) : .primary)
                        .lineLimit(1)
                    Image(systemName: "checkmark.circle.fill")
                        .font(.system(size: 12))
                        .foregroundStyle(BrandColor.accent(for: colorScheme).opacity(0.85))
                }
                Text("\(rec.meaningRu) · \(rec.ayahCount) аятов · \(formatDuration(rec.durationSeconds))")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }

            Spacer()

            Text(rec.nameAr)
                .font(.system(size: 22, design: .serif))
                .foregroundStyle(.primary.opacity(0.88))
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .contentShape(Rectangle())
        .onTapGesture {
            player.play(rec, in: queue, shuffle: false)
        }
    }
}
