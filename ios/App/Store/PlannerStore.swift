import Foundation
import SwiftUI
import MuslimPlannerCore

private struct PersistedAppData: Codable {
    var cityName: String = CityPreset.all[0].name
    var asrRule: PrayerAsrRule = .hanafi
    var theme: ThemePreference = .system
    var notificationsEnabled: Bool = false
    var completedPrayersByDate: [String: Set<PrayerType>] = [:]
    var tasks: [PlannerTaskItem] = []
    var habits: [HabitItem] = []
}

@MainActor
final class PlannerStore: ObservableObject {
    @Published var selectedCity: CityPreset
    @Published var asrRule: PrayerAsrRule
    @Published var theme: ThemePreference
    @Published var notificationsEnabled: Bool
    @Published private(set) var completedPrayersByDate: [String: Set<PrayerType>]
    @Published private(set) var tasks: [PlannerTaskItem]
    @Published private(set) var habits: [HabitItem]
    @Published var selectedPlannerDate: Date = Date()
    @Published var backupMessage: String?

    private let storageURL: URL

    init() {
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        self.storageURL = dir.appendingPathComponent("planner_local_state.json")

        let loaded: PersistedAppData
        if let data = try? Data(contentsOf: storageURL),
           let decoded = try? JSONDecoder().decode(PersistedAppData.self, from: data) {
            loaded = decoded
        } else {
            loaded = PersistedAppData()
        }

        self.selectedCity = CityPreset.all.first { $0.name == loaded.cityName } ?? CityPreset.all[0]
        self.asrRule = loaded.asrRule
        self.theme = loaded.theme
        self.notificationsEnabled = loaded.notificationsEnabled
        self.completedPrayersByDate = loaded.completedPrayersByDate
        self.tasks = loaded.tasks
        self.habits = loaded.habits
    }

    var preferredColorScheme: ColorScheme? {
        switch theme {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }

    var cityTimeZone: TimeZone {
        TimeZone(identifier: selectedCity.timeZoneId) ?? .current
    }

    func isoDate(_ date: Date, in timeZone: TimeZone? = nil) -> String {
        let fmt = DateFormatter()
        fmt.calendar = Calendar(identifier: .gregorian)
        fmt.locale = Locale(identifier: "en_US_POSIX")
        fmt.timeZone = timeZone ?? cityTimeZone
        fmt.dateFormat = "yyyy-MM-dd"
        return fmt.string(from: date)
    }

    func schedule(for date: Date) -> [CalculatedPrayer] {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = cityTimeZone
        let comps = cal.dateComponents([.year, .month, .day], from: date)
        return PrayerCalculator.calculate(
            year: comps.year ?? 2026,
            month: comps.month ?? 1,
            day: comps.day ?? 1,
            city: selectedCity,
            asrRule: asrRule
        ) ?? []
    }

    func nextPrayer(now: Date) -> CalculatedPrayer? {
        let today = schedule(for: now)
        if let upcoming = today.first(where: { $0.scheduledAt > now }) {
            return upcoming
        }
        let tomorrow = now.addingTimeInterval(86_400)
        return schedule(for: tomorrow).first
    }

    func completedPrayers(on date: Date) -> Set<PrayerType> {
        completedPrayersByDate[isoDate(date)] ?? []
    }

    func togglePrayer(_ type: PrayerType, on date: Date) {
        let key = isoDate(date)
        var set = completedPrayersByDate[key] ?? []
        if set.contains(type) { set.remove(type) } else { set.insert(type) }
        completedPrayersByDate[key] = set
        persist()
    }

    func selectCity(_ city: CityPreset) {
        selectedCity = city
        persist()
        rescheduleNotificationsIfNeeded()
    }

    func selectAsrRule(_ rule: PrayerAsrRule) {
        asrRule = rule
        persist()
        rescheduleNotificationsIfNeeded()
    }

    func selectTheme(_ newTheme: ThemePreference) {
        theme = newTheme
        persist()
    }

    func setNotifications(_ enabled: Bool) {
        if enabled {
            Task {
                let granted = await PrayerNotificationManager.requestPermission()
                notificationsEnabled = granted
                persist()
                rescheduleNotificationsIfNeeded()
            }
        } else {
            notificationsEnabled = false
            PrayerNotificationManager.cancelAll()
            persist()
        }
    }

    // MARK: - Tasks

    func tasks(for date: Date) -> [PlannerTaskItem] {
        let key = isoDate(date)
        return tasks.filter { $0.plannedDateIso == key }
    }

    func addTask(title: String, notes: String = "", date: Date) {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        let cleanNotes = notes.trimmingCharacters(in: .whitespacesAndNewlines)
        tasks.append(
            PlannerTaskItem(
                title: trimmed,
                notes: cleanNotes.isEmpty ? nil : cleanNotes,
                plannedDateIso: isoDate(date)
            )
        )
        persist()
    }

    func updateTask(_ item: PlannerTaskItem, title: String, notes: String = "") {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty,
              let idx = tasks.firstIndex(where: { $0.id == item.id }) else { return }
        let cleanNotes = notes.trimmingCharacters(in: .whitespacesAndNewlines)
        tasks[idx].title = trimmed
        tasks[idx].notes = cleanNotes.isEmpty ? nil : cleanNotes
        persist()
    }

    func toggleTask(_ item: PlannerTaskItem) {
        guard let idx = tasks.firstIndex(where: { $0.id == item.id }) else { return }
        tasks[idx].isCompleted.toggle()
        persist()
    }

    func deleteTask(_ item: PlannerTaskItem) {
        tasks.removeAll { $0.id == item.id }
        persist()
    }

    // MARK: - Habits

    func isHabitCompletedToday(_ habit: HabitItem, now: Date = Date()) -> Bool {
        habit.completedDatesIso.contains(isoDate(now))
    }

    func addHabit(title: String, subtitle: String = "") {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        let cleanSub = subtitle.trimmingCharacters(in: .whitespacesAndNewlines)
        habits.append(HabitItem(title: trimmed, subtitle: cleanSub.isEmpty ? nil : cleanSub))
        persist()
    }

    func toggleHabit(_ habit: HabitItem, now: Date = Date()) {
        guard let idx = habits.firstIndex(where: { $0.id == habit.id }) else { return }
        let key = isoDate(now)
        if habits[idx].completedDatesIso.contains(key) {
            habits[idx].completedDatesIso.remove(key)
        } else {
            habits[idx].completedDatesIso.insert(key)
        }
        persist()
    }

    func deleteHabit(_ habit: HabitItem) {
        habits.removeAll { $0.id == habit.id }
        persist()
    }

    // MARK: - SHA-256 Backup

    func exportBackupData() -> Data? {
        let snapshot = PortableSnapshot(
            tasks: tasks.map {
                PortableTaskBackup(
                    id: $0.id,
                    title: $0.title,
                    description: $0.notes,
                    plannedDateIso: $0.plannedDateIso,
                    completed: $0.isCompleted
                )
            }
        )
        do {
            let data = try PortableBackupCodec.export(snapshot: snapshot)
            backupMessage = "Резервная копия создана (SHA-256 проверен, задач: \(tasks.count))"
            return data
        } catch {
            backupMessage = "Не удалось подготовить резервную копию."
            return nil
        }
    }

    func importBackupData(_ data: Data) {
        do {
            let snapshot = try PortableBackupCodec.decode(data)
            let validTasks = snapshot.tasks.prefix(2000).filter { t in
                !t.id.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
                t.id.count <= 128 &&
                !t.title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
                t.title.count <= 500 &&
                (t.description?.count ?? 0) <= 2000 &&
                t.plannedDateIso.range(of: #"^\d{4}-\d{2}-\d{2}$"#, options: .regularExpression) != nil
            }
            for t in validTasks {
                if let idx = tasks.firstIndex(where: { $0.id == t.id }) {
                    tasks[idx] = PlannerTaskItem(id: t.id, title: t.title, notes: t.description, plannedDateIso: t.plannedDateIso, isCompleted: t.completed)
                } else {
                    tasks.append(PlannerTaskItem(id: t.id, title: t.title, notes: t.description, plannedDateIso: t.plannedDateIso, isCompleted: t.completed))
                }
            }
            persist()
            backupMessage = "Копия проверена и восстановлена (задач: \(validTasks.count))"
        } catch let err as BackupCodecError {
            backupMessage = err.userMessage
        } catch {
            backupMessage = "Ошибка чтения файла резервной копии."
        }
    }

    private func rescheduleNotificationsIfNeeded() {
        guard notificationsEnabled else { return }
        let now = Date()
        let upcoming = (schedule(for: now) + schedule(for: now.addingTimeInterval(86_400)))
            .filter { $0.scheduledAt > now }
        PrayerNotificationManager.schedule(cityName: selectedCity.name, prayers: upcoming)
    }

    private func persist() {
        let payload = PersistedAppData(
            cityName: selectedCity.name,
            asrRule: asrRule,
            theme: theme,
            notificationsEnabled: notificationsEnabled,
            completedPrayersByDate: completedPrayersByDate,
            tasks: tasks,
            habits: habits
        )
        if let bytes = try? JSONEncoder().encode(payload) {
            try? bytes.write(to: storageURL, options: [.atomic, .completeFileProtection])
            var url = storageURL
            var rv = URLResourceValues()
            rv.isExcludedFromBackup = true
            try? url.setResourceValues(rv)
        }
    }
}
