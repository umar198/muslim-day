import Foundation

public enum ThemePreference: String, Codable, CaseIterable, Sendable {
    case system = "SYSTEM"
    case light = "LIGHT"
    case dark = "DARK"

    public var titleRu: String {
        switch self {
        case .system: return "Системная"
        case .light: return "Светлая"
        case .dark: return "Тёмная"
        }
    }
}

public enum PrayerType: String, Codable, CaseIterable, Sendable, Identifiable {
    case fajr = "FAJR"
    case dhuhr = "DHUHR"
    case asr = "ASR"
    case maghrib = "MAGHRIB"
    case isha = "ISHA"

    public var id: String { rawValue }

    public var titleRu: String {
        switch self {
        case .fajr: return "Фаджр"
        case .dhuhr: return "Зухр"
        case .asr: return "Аср"
        case .maghrib: return "Магриб"
        case .isha: return "Иша"
        }
    }

    public var subtitleRu: String {
        switch self {
        case .fajr: return "Рассветный намаз"
        case .dhuhr: return "Полуденный намаз"
        case .asr: return "Послеполуденный намаз"
        case .maghrib: return "Вечерний намаз"
        case .isha: return "Ночной намаз"
        }
    }
}

public enum PrayerAsrRule: String, Codable, CaseIterable, Sendable {
    case hanafi = "HANAFI"
    case shafi = "SHAFI"

    public var shadowFactor: Double {
        switch self {
        case .hanafi: return 2.0
        case .shafi: return 1.0
        }
    }

    public var labelRu: String {
        switch self {
        case .hanafi: return "Ханафи"
        case .shafi: return "Шафии"
        }
    }
}

public struct CityPreset: Codable, Equatable, Hashable, Sendable, Identifiable {
    public var id: String { name }
    public let name: String
    public let latitude: Double
    public let longitude: Double
    public let timeZoneId: String

    public init(name: String, latitude: Double, longitude: Double, timeZoneId: String) {
        self.name = name
        self.latitude = latitude
        self.longitude = longitude
        self.timeZoneId = timeZoneId
    }

    public static let all: [CityPreset] = [
        CityPreset(name: "Бишкек", latitude: 42.8746, longitude: 74.5698, timeZoneId: "Asia/Bishkek"),
        CityPreset(name: "Ош", latitude: 40.5140, longitude: 72.8161, timeZoneId: "Asia/Bishkek"),
        CityPreset(name: "Грозный", latitude: 43.3178, longitude: 45.6949, timeZoneId: "Europe/Moscow"),
        CityPreset(name: "Махачкала", latitude: 42.9849, longitude: 47.5047, timeZoneId: "Europe/Moscow"),
        CityPreset(name: "Алматы", latitude: 43.2389, longitude: 76.8897, timeZoneId: "Asia/Almaty"),
        CityPreset(name: "Астана", latitude: 51.1605, longitude: 71.4704, timeZoneId: "Asia/Almaty"),
        CityPreset(name: "Ташкент", latitude: 41.2995, longitude: 69.2401, timeZoneId: "Asia/Tashkent"),
        CityPreset(name: "Душанбе", latitude: 38.5598, longitude: 68.7870, timeZoneId: "Asia/Dushanbe"),
        CityPreset(name: "Москва", latitude: 55.7558, longitude: 37.6173, timeZoneId: "Europe/Moscow"),
        CityPreset(name: "Казань", latitude: 55.7963, longitude: 49.1088, timeZoneId: "Europe/Moscow"),
        CityPreset(name: "Стамбул", latitude: 41.0082, longitude: 28.9784, timeZoneId: "Europe/Istanbul"),
        CityPreset(name: "Мекка", latitude: 21.3891, longitude: 39.8579, timeZoneId: "Asia/Riyadh"),
        CityPreset(name: "Медина", latitude: 24.5247, longitude: 39.5692, timeZoneId: "Asia/Riyadh"),
        CityPreset(name: "Дубай", latitude: 25.2048, longitude: 55.2708, timeZoneId: "Asia/Dubai"),
    ]
}

public struct PlannerTaskItem: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public var title: String
    public var notes: String?
    public var plannedDateIso: String
    public var isCompleted: Bool

    public init(
        id: String = UUID().uuidString.lowercased(),
        title: String,
        notes: String? = nil,
        plannedDateIso: String,
        isCompleted: Bool = false
    ) {
        self.id = id
        self.title = title
        self.notes = notes
        self.plannedDateIso = plannedDateIso
        self.isCompleted = isCompleted
    }
}

public struct HabitItem: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public var title: String
    public var subtitle: String?
    public var completedDatesIso: Set<String>

    public init(
        id: String = UUID().uuidString.lowercased(),
        title: String,
        subtitle: String? = nil,
        completedDatesIso: Set<String> = []
    ) {
        self.id = id
        self.title = title
        self.subtitle = subtitle
        self.completedDatesIso = completedDatesIso
    }
}
