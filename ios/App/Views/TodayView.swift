import SwiftUI
import MuslimPlannerCore

struct TodayView: View {
    @EnvironmentObject private var store: PlannerStore
    @EnvironmentObject private var player: RecitationAudioPlayer
    @Environment(\.colorScheme) private var colorScheme

    let onOpenQuran: () -> Void
    let onOpenPlanner: () -> Void

    @State private var showCitySheet = false

    var body: some View {
        NavigationStack {
            TimelineView(.periodic(from: .now, by: 1)) { timeline in
                let now = timeline.date
                let prayers = store.schedule(for: now)
                let next = store.nextPrayer(now: now)
                let completed = store.completedPrayers(on: now)
                let todayTasks = store.tasks(for: now)

                ScrollView {
                    VStack(alignment: .leading, spacing: 18) {
                        headerSection(now: now)

                        if let next {
                            nextPrayerHero(next: next, now: now, completed: completed)
                        }

                        quranSpotlightCard

                        sectionTitle("Расписание намазов", trailing: "Выполнено \(completed.count) из 5")
                        AppleGroupedCard {
                            ForEach(Array(prayers.enumerated()), id: \.element.id) { index, item in
                                HStack(spacing: 14) {
                                    AppleCheckCircle(checked: completed.contains(item.type))
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(item.type.titleRu)
                                            .font(.body.weight(.semibold))
                                            .foregroundStyle(.primary)
                                        Text(item.type.subtitleRu)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    Spacer()
                                    if next?.type == item.type && !completed.contains(item.type) {
                                        Text("Далее")
                                            .font(.caption.weight(.semibold))
                                            .foregroundStyle(BrandColor.accent(for: colorScheme))
                                            .padding(.horizontal, 10)
                                            .padding(.vertical, 4)
                                            .background(BrandColor.accent(for: colorScheme).opacity(0.15))
                                            .clipShape(Capsule())
                                    }
                                    Text(formatPrayerTime(item.scheduledAt))
                                        .font(.body.weight(next?.type == item.type ? .bold : .medium))
                                        .foregroundStyle(next?.type == item.type ? BrandColor.accent(for: colorScheme) : .primary)
                                }
                                .padding(.horizontal, 16)
                                .padding(.vertical, 12)
                                .contentShape(Rectangle())
                                .onTapGesture {
                                    store.togglePrayer(item.type, on: now)
                                }
                                if index < prayers.count - 1 {
                                    Divider().padding(.leading, 54)
                                }
                            }
                        }

                        Button(action: onOpenPlanner) {
                            sectionTitle(
                                "Фокус дня",
                                trailing: todayTasks.isEmpty ? "Добавить" : "\(todayTasks.filter(\.isCompleted).count)/\(todayTasks.count)"
                            )
                        }
                        .buttonStyle(.plain)

                        AppleGroupedCard {
                            if todayTasks.isEmpty {
                                Button(action: onOpenPlanner) {
                                    HStack {
                                        VStack(alignment: .leading, spacing: 4) {
                                            Text("Запланируйте день вокруг намазов")
                                                .font(.body.weight(.semibold))
                                                .foregroundStyle(.primary)
                                            Text("Добавьте важные дела и намерения на сегодня")
                                                .font(.caption)
                                                .foregroundStyle(.secondary)
                                        }
                                        Spacer()
                                        Image(systemName: "chevron.right")
                                            .foregroundStyle(.secondary)
                                    }
                                    .padding(18)
                                }
                            } else {
                                ForEach(Array(todayTasks.prefix(4).enumerated()), id: \.element.id) { index, task in
                                    HStack(spacing: 12) {
                                        AppleCheckCircle(checked: task.isCompleted)
                                        Text(task.title)
                                            .font(.body)
                                            .foregroundStyle(task.isCompleted ? .secondary : .primary)
                                            .strikethrough(task.isCompleted)
                                            .lineLimit(1)
                                        Spacer()
                                    }
                                    .padding(.horizontal, 16)
                                    .padding(.vertical, 13)
                                    .contentShape(Rectangle())
                                    .onTapGesture { store.toggleTask(task) }
                                    if index < min(todayTasks.count, 4) - 1 {
                                        Divider().padding(.leading, 52)
                                    }
                                }
                            }
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, player.current == nil ? 32 : 108)
                }
                .background(Color(uiColor: .systemGroupedBackground))
            }
            .toolbar(.hidden, for: .navigationBar)
            .sheet(isPresented: $showCitySheet) {
                cityPickerSheet
            }
        }
    }

    private func headerSection(now: Date) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(dateEyebrow(now).uppercased())
                .font(.caption.weight(.medium))
                .foregroundStyle(.secondary)
            Text("Сегодня")
                .font(.system(size: 34, weight: .bold))
                .foregroundStyle(.primary)
            Button {
                showCitySheet = true
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "location.fill")
                        .font(.caption)
                        .foregroundStyle(BrandColor.accent(for: colorScheme))
                    Text("\(store.selectedCity.name) · \(store.asrRule.labelRu)")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.primary)
                    Image(systemName: "chevron.down")
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .background(Color(uiColor: .secondarySystemGroupedBackground))
                .clipShape(Capsule())
                .overlay(
                    Capsule().strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.12 : 0.0), lineWidth: 0.75)
                )
            }
        }
        .padding(.top, 8)
    }

    private func nextPrayerHero(next: CalculatedPrayer, now: Date, completed: Set<PrayerType>) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("СЛЕДУЮЩИЙ НАМАЗ")
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(.white.opacity(0.75))
                    Text(next.type.titleRu)
                        .font(.system(size: 32, weight: .bold))
                        .foregroundStyle(.white)
                }
                Spacer()
                HStack(spacing: 5) {
                    ForEach(PrayerType.allCases) { p in
                        Circle()
                            .fill(completed.contains(p) ? BrandColor.emeraldBright : Color.white.opacity(0.35))
                            .frame(width: 7, height: 7)
                    }
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(Color.white.opacity(0.16))
                .clipShape(Capsule())
            }

            Spacer(minLength: 28)

            Text(formatPrayerTime(next.scheduledAt))
                .font(.system(size: 60, weight: .light))
                .foregroundStyle(.white)
            Text(countdownString(until: next.scheduledAt, now: now))
                .font(.headline)
                .foregroundStyle(.white.opacity(0.88))
        }
        .padding(24)
        .frame(maxWidth: .infinity, minHeight: 214, alignment: .leading)
        .background(BrandColor.prayerSky(next.type))
        .clipShape(RoundedRectangle(cornerRadius: 30, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 30, style: .continuous)
                .strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.14 : 0.0), lineWidth: 0.8)
        )
    }

    private var quranSpotlightCard: some View {
        HStack(spacing: 14) {
            VStack(alignment: .leading, spacing: 4) {
                Text("ЧТЕНИЕ КОРАНА · \(RecitationCatalog.reciterNameAr)")
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(BrandColor.gold)
                Text(RecitationCatalog.reciterName)
                    .font(.title3.weight(.semibold))
                    .foregroundStyle(.white)
                Text("30 коротких сур и суры до 20 мин")
                    .font(.footnote)
                    .foregroundStyle(.white.opacity(0.78))
            }
            Spacer()
            Button {
                player.play(RecitationCatalog.shortSurahs[0], in: RecitationCatalog.shortSurahs)
            } label: {
                Image(systemName: "play.fill")
                    .font(.system(size: 18, weight: .bold))
                    .foregroundStyle(BrandColor.night)
                    .frame(width: 46, height: 46)
                    .background(Color.white)
                    .clipShape(Circle())
            }
        }
        .padding(20)
        .background(
            LinearGradient(
                colors: [BrandColor.night, Color(red: 0.055, green: 0.25, blue: 0.18)],
                startPoint: .leading,
                endPoint: .trailing
            )
        )
        .clipShape(RoundedRectangle(cornerRadius: 26, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 26, style: .continuous)
                .strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.14 : 0.0), lineWidth: 0.8)
        )
        .contentShape(Rectangle())
        .onTapGesture(perform: onOpenQuran)
    }

    private var cityPickerSheet: some View {
        NavigationStack {
            List {
                Section("Мазхаб для Асра") {
                    Picker("Аср", selection: Binding(
                        get: { store.asrRule },
                        set: { store.selectAsrRule($0) }
                    )) {
                        ForEach(PrayerAsrRule.allCases, id: \.self) { rule in
                            Text(rule.labelRu).tag(rule)
                        }
                    }
                    .pickerStyle(.segmented)
                }
                Section("Город") {
                    ForEach(CityPreset.all) { city in
                        Button {
                            store.selectCity(city)
                            showCitySheet = false
                        } label: {
                            HStack {
                                Text(city.name).foregroundStyle(.primary)
                                Spacer()
                                if city.name == store.selectedCity.name {
                                    Image(systemName: "checkmark")
                                        .foregroundStyle(BrandColor.accent(for: colorScheme))
                                }
                            }
                        }
                    }
                }
            }
            .navigationTitle("Город и мазхаб")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Готово") { showCitySheet = false }
                }
            }
        }
    }

    private func sectionTitle(_ title: String, trailing: String? = nil) -> some View {
        HStack(alignment: .firstTextBaseline) {
            Text(title)
                .font(.title3.weight(.semibold))
                .foregroundStyle(.primary)
            Spacer()
            if let trailing {
                Text(trailing)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.horizontal, 4)
        .padding(.top, 6)
    }

    private func formatPrayerTime(_ date: Date) -> String {
        let fmt = DateFormatter()
        fmt.locale = Locale(identifier: "ru_RU")
        fmt.timeZone = store.cityTimeZone
        fmt.dateFormat = "HH:mm"
        return fmt.string(from: date)
    }

    private func dateEyebrow(_ date: Date) -> String {
        let greg = DateFormatter()
        greg.locale = Locale(identifier: "ru_RU")
        greg.timeZone = store.cityTimeZone
        greg.dateFormat = "EEEE, d MMMM"

        let hijri = DateFormatter()
        hijri.calendar = Calendar(identifier: .islamicUmmAlQura)
        hijri.locale = Locale(identifier: "ru_RU")
        hijri.timeZone = store.cityTimeZone
        hijri.dateFormat = "d MMMM yyyy"
        return "\(greg.string(from: date)) · \(hijri.string(from: date)) г.х."
    }

    private func countdownString(until: Date, now: Date) -> String {
        let sec = max(0, Int(until.timeIntervalSince(now)))
        let h = sec / 3600
        let m = (sec % 3600) / 60
        let s = sec % 60
        if h > 0 { return "через \(h) ч \(m) мин" }
        if m > 0 { return "через \(m) мин \(s) с" }
        return "через \(s) с"
    }
}
