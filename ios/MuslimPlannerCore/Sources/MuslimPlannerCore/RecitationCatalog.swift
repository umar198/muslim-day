import Foundation

public struct Recitation: Equatable, Hashable, Sendable, Identifiable {
    public var id: Int { surahNumber }
    public let surahNumber: Int
    public let nameRu: String
    public let meaningRu: String
    public let nameAr: String
    public let ayahCount: Int
    public let durationSeconds: Int
    public let remoteUrl: String
    public let isShort: Bool

    /// Bundled AAC (.m4a) file inside `ios/Resources/Recitations/` for native iOS AVPlayer playback.
    public var bundleFileName: String { "surah_\(surahNumber)" }
    public var bundleFileExtension: String { "m4a" }
}

public enum RecitationCatalog {
    public static let reciterName = "Махди аш-Шишани"
    public static let reciterNameAr = "مهدي الشيشاني"
    public static let reciterHandle = "@mahldi_"
    public static let sourceName = "Официальная коллекция чтеца (разрешение автора)"
    public static let maxDurationSeconds = 20 * 60

    private static let qf = "https://media.quranify.pro/audio/reciter_audios/1001/1001/"
    private static let qc = "https://podcasts.qurancentral.com/mahdi-ash-shishani/"

    /// 43 полные суры Махди аш-Шишани (все до 20 минут): 30 коротких + 13 сур средней длительности.
    public static let all: [Recitation] = [
        rQF(1, "Аль-Фатиха", "Открывающая", "الفاتحة", 7, 51, 11161, short: true),
        rQF(32, "Ас-Саджда", "Земной поклон", "السجدة", 30, 581, 14353, short: false),
        rQF(36, "Я-Син", "Сердце Корана", "يس", 83, 1020, 11713, short: false),
        rQF(52, "Ат-Тур", "Гора", "الطور", 49, 528, 11164, short: false),
        rQF(55, "Ар-Рахман", "Милостивый", "الرحمن", 78, 731, 11165, short: false),
        rQF(56, "Аль-Ваки‘а", "Неотвратимое событие", "الواقعة", 96, 763, 11166, short: false),
        rQF(57, "Аль-Хадид", "Железо", "الحديد", 29, 233, 11717, short: false),
        rQC(58, "Аль-Муджадаля", "Препирающаяся", "المجادلة", 22, 644, "sourate-al-mujadalah", short: false),
        rQF(59, "Аль-Хашр", "Сбор", "الحشر", 24, 627, 11168, short: false),
        rQF(60, "Аль-Мумтахана", "Испытуемая", "الممتحنة", 13, 527, 16461, short: false),
        rQF(61, "Ас-Сафф", "Ряды", "الصف", 14, 321, 11170, short: true),
        rQF(62, "Аль-Джуму‘а", "Пятница", "الجمعة", 11, 233, 11171, short: true),
        rQF(63, "Аль-Мунафикун", "Лицемеры", "المنافقون", 11, 298, 11172, short: true),
        rQF(64, "Ат-Тагабун", "Взаимное обделение", "التغابن", 18, 337, 11173, short: true),
        rQF(67, "Аль-Мульк", "Власть", "الملك", 30, 459, 11174, short: false),
        rQF(68, "Аль-Калям", "Письменная трость", "القلم", 52, 469, 11175, short: false),
        rQF(69, "Аль-Хакка", "Неизбежное", "الحاقة", 52, 474, 11176, short: false),
        rQF(70, "Аль-Ма‘аридж", "Ступени", "المعارج", 44, 328, 11177, short: false),
        rQF(76, "Аль-Инсан", "Человек", "الإنسان", 31, 379, 11179, short: true),
        rQF(78, "Ан-Наба", "Великая весть", "النبأ", 40, 322, 11180, short: true),
        rQF(79, "Ан-Нази‘ат", "Вырывающие", "النازعات", 46, 295, 11181, short: true),
        rQF(80, "‘Абаса", "Нахмурился", "عبس", 42, 212, 11182, short: true),
        rQF(81, "Ат-Таквир", "Скручивание", "التكوير", 29, 154, 11183, short: true),
        rQF(82, "Аль-Инфитар", "Раскалывание", "الانفطار", 19, 156, 11184, short: true),
        rQF(83, "Аль-Мутаффифин", "Обвешивающие", "المطففين", 36, 285, 11185, short: true),
        rQF(85, "Аль-Бурудж", "Созвездия", "البروج", 22, 157, 11186, short: true),
        rQF(86, "Ат-Тарик", "Ночной путник", "الطارق", 17, 85, 12097, short: true),
        rQF(87, "Аль-А‘ля", "Высочайший", "الأعلى", 19, 98, 11187, short: true),
        rQF(91, "Аш-Шамс", "Солнце", "الشمس", 15, 109, 11188, short: true),
        rQF(93, "Ад-Духа", "Утро", "الضحى", 11, 53, 11189, short: true),
        rQF(94, "Аш-Шарх", "Раскрытие", "الشرح", 8, 36, 11190, short: true),
        rQF(95, "Ат-Тин", "Смоковница", "التين", 8, 58, 11191, short: true),
        rQF(97, "Аль-Кадр", "Предопределение", "القدر", 5, 33, 11192, short: true),
        rQF(98, "Аль-Баййина", "Ясное знамение", "البينة", 8, 126, 11193, short: true),
        rQF(99, "Аз-Зальзаля", "Землетрясение", "الزلزلة", 8, 55, 11194, short: true),
        rQF(100, "Аль-‘Адийат", "Скачущие", "العاديات", 11, 70, 11195, short: true),
        rQF(102, "Ат-Такасур", "Приумножение", "التكاثر", 8, 43, 11196, short: true),
        rQF(107, "Аль-Ма‘ун", "Мелочь", "الماعون", 7, 40, 11197, short: true),
        rQF(109, "Аль-Кафирун", "Неверующие", "الكافرون", 6, 38, 11198, short: true),
        rQF(110, "Ан-Наср", "Помощь", "النصر", 3, 26, 11199, short: true),
        rQF(112, "Аль-Ихляс", "Искренность", "الإخلاص", 4, 14, 11200, short: true),
        rQF(113, "Аль-Фаляк", "Рассвет", "الفلق", 5, 26, 12129, short: true),
        rQF(114, "Ан-Нас", "Люди", "الناس", 6, 45, 11201, short: true),
    ]

    public static var shortSurahs: [Recitation] { all.filter(\.isShort) }
    public static var extendedUnderTwentyMin: [Recitation] { all.filter { !$0.isShort } }
    public static var featured: [Recitation] {
        [1, 36, 55, 56, 67, 93, 112].compactMap { n in all.first { $0.surahNumber == n } }
    }
    public static var totalSeconds: Int { all.reduce(0) { $0 + $1.durationSeconds } }

    private static func rQF(_ n: Int, _ ru: String, _ meaning: String, _ ar: String, _ ayahs: Int, _ sec: Int, _ id: Int, short: Bool) -> Recitation {
        Recitation(surahNumber: n, nameRu: ru, meaningRu: meaning, nameAr: ar, ayahCount: ayahs, durationSeconds: sec, remoteUrl: "\(qf)\(id).mp3", isShort: short)
    }

    private static func rQC(_ n: Int, _ ru: String, _ meaning: String, _ ar: String, _ ayahs: Int, _ sec: Int, _ slug: String, short: Bool) -> Recitation {
        Recitation(surahNumber: n, nameRu: ru, meaningRu: meaning, nameAr: ar, ayahCount: ayahs, durationSeconds: sec, remoteUrl: "\(qc)\(slug).mp3", isShort: short)
    }
}

public func formatDuration(_ totalSeconds: Int) -> String {
    let s = max(0, totalSeconds)
    let h = s / 3600
    let m = (s % 3600) / 60
    let sec = s % 60
    if h > 0 {
        return String(format: "%d:%02d:%02d", h, m, sec)
    }
    return String(format: "%d:%02d", m, sec)
}

public func formatLongDuration(_ totalSeconds: Int) -> String {
    let h = totalSeconds / 3600
    let m = (totalSeconds % 3600) / 60
    return h > 0 ? "\(h) ч \(m) мин" : "\(m) мин"
}
