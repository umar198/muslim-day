package com.muslimplanner.feature.quran

/** Complete surah recording by Mahdi ash-Shishani (Махди аш-Шишани). */
data class Recitation(
    val surahNumber: Int,
    val nameRu: String,
    val meaningRu: String,
    val nameAr: String,
    val ayahCount: Int,
    val durationSeconds: Int,
    val audioUrl: String,
    val isShort: Boolean,
) {
    val mediaId: String get() = surahNumber.toString()
    val assetUri: String get() = "asset:///recitations/surah_$surahNumber.ogg"
}

object RecitationCatalog {
    const val RECITER_NAME = "Махди аш-Шишани"
    const val RECITER_NAME_AR = "مهدي الشيشاني"
    const val RECITER_HANDLE = "@mahldi_"
    const val SOURCE_NAME = "Официальная коллекция чтеца (разрешение автора)"
    const val MAX_DURATION_SECONDS = 20 * 60

    private const val QF = "https://media.quranify.pro/audio/reciter_audios/1001/1001/"
    private const val QC = "https://podcasts.qurancentral.com/mahdi-ash-shishani/"

    /**
     * 43 полные суры в чтении Махди аш-Шишани (все встроены офлайн и идут до 20 минут):
     * - 30 коротких сур ([isShort] = true)
     * - 13 сур средней длительности до 20 минут ([isShort] = false)
     */
    val all: List<Recitation> = listOf(
        qf(1, "Аль-Фатиха", "Открывающая", "الفاتحة", 7, 51, 11161, short = true),
        qf(32, "Ас-Саджда", "Земной поклон", "السجدة", 30, 581, 14353, short = false),
        qf(36, "Я-Син", "Сердце Корана", "يس", 83, 1020, 11713, short = false),
        qf(52, "Ат-Тур", "Гора", "الطور", 49, 528, 11164, short = false),
        qf(55, "Ар-Рахман", "Милостивый", "الرحمن", 78, 731, 11165, short = false),
        qf(56, "Аль-Ваки‘а", "Неотвратимое событие", "الواقعة", 96, 763, 11166, short = false),
        qf(57, "Аль-Хадид", "Железо", "الحديد", 29, 233, 11717, short = false),
        qc(58, "Аль-Муджадаля", "Препирающаяся", "المجادلة", 22, 644, "sourate-al-mujadalah", short = false),
        qf(59, "Аль-Хашр", "Сбор", "الحشر", 24, 627, 11168, short = false),
        qf(60, "Аль-Мумтахана", "Испытуемая", "الممتحنة", 13, 527, 16461, short = false),
        qf(61, "Ас-Сафф", "Ряды", "الصف", 14, 321, 11170, short = true),
        qf(62, "Аль-Джуму‘а", "Пятница", "الجمعة", 11, 233, 11171, short = true),
        qf(63, "Аль-Мунафикун", "Лицемеры", "المنافقون", 11, 298, 11172, short = true),
        qf(64, "Ат-Тагабун", "Взаимное обделение", "التغابن", 18, 337, 11173, short = true),
        qf(67, "Аль-Мульк", "Власть", "الملك", 30, 459, 11174, short = false),
        qf(68, "Аль-Калям", "Письменная трость", "القلم", 52, 469, 11175, short = false),
        qf(69, "Аль-Хакка", "Неизбежное", "الحاقة", 52, 474, 11176, short = false),
        qf(70, "Аль-Ма‘аридж", "Ступени", "المعارج", 44, 328, 11177, short = false),
        qf(76, "Аль-Инсан", "Человек", "الإنسان", 31, 379, 11179, short = true),
        qf(78, "Ан-Наба", "Великая весть", "النبأ", 40, 322, 11180, short = true),
        qf(79, "Ан-Нази‘ат", "Вырывающие", "النازعات", 46, 295, 11181, short = true),
        qf(80, "‘Абаса", "Нахмурился", "عبس", 42, 212, 11182, short = true),
        qf(81, "Ат-Таквир", "Скручивание", "التكوير", 29, 154, 11183, short = true),
        qf(82, "Аль-Инфитар", "Раскалывание", "الانفطار", 19, 156, 11184, short = true),
        qf(83, "Аль-Мутаффифин", "Обвешивающие", "المطففين", 36, 285, 11185, short = true),
        qf(85, "Аль-Бурудж", "Созвездия", "البروج", 22, 157, 11186, short = true),
        qf(86, "Ат-Тарик", "Ночной путник", "الطارق", 17, 85, 12097, short = true),
        qf(87, "Аль-А‘ля", "Высочайший", "الأعلى", 19, 98, 11187, short = true),
        qf(91, "Аш-Шамс", "Солнце", "الشمس", 15, 109, 11188, short = true),
        qf(93, "Ад-Духа", "Утро", "الضحى", 11, 53, 11189, short = true),
        qf(94, "Аш-Шарх", "Раскрытие", "الشرح", 8, 36, 11190, short = true),
        qf(95, "Ат-Тин", "Смоковница", "التين", 8, 58, 11191, short = true),
        qf(97, "Аль-Кадр", "Предопределение", "القدر", 5, 33, 11192, short = true),
        qf(98, "Аль-Баййина", "Ясное знамение", "البينة", 8, 126, 11193, short = true),
        qf(99, "Аз-Зальзаля", "Землетрясение", "الزلزلة", 8, 55, 11194, short = true),
        qf(100, "Аль-‘Адийат", "Скачущие", "العاديات", 11, 70, 11195, short = true),
        qf(102, "Ат-Такасур", "Приумножение", "التكاثر", 8, 43, 11196, short = true),
        qf(107, "Аль-Ма‘ун", "Мелочь", "الماعون", 7, 40, 11197, short = true),
        qf(109, "Аль-Кафирун", "Неверующие", "الكافرون", 6, 38, 11198, short = true),
        qf(110, "Ан-Наср", "Помощь", "النصر", 3, 26, 11199, short = true),
        qf(112, "Аль-Ихляс", "Искренность", "الإخلاص", 4, 14, 11200, short = true),
        qf(113, "Аль-Фаляк", "Рассвет", "الفلق", 5, 26, 12129, short = true),
        qf(114, "Ан-Нас", "Люди", "الناس", 6, 45, 11201, short = true),
    )

    /** Ровно 30 коротких сур. */
    val shortSurahs: List<Recitation> = all.filter { it.isShort }

    /** Суры средней длительности до 20 минут. */
    val extendedUnderTwentyMin: List<Recitation> = all.filterNot { it.isShort }

    /** Витрина избранных сур в духе Apple Music Essentials. */
    val featured: List<Recitation> = listOf(1, 36, 55, 56, 67, 93, 112).mapNotNull { n ->
        all.firstOrNull { it.surahNumber == n }
    }

    val totalSeconds: Int = all.sumOf { it.durationSeconds }

    fun byMediaId(id: String?): Recitation? = all.firstOrNull { it.mediaId == id }

    private fun qf(n: Int, ru: String, meaning: String, ar: String, ayahs: Int, sec: Int, id: Int, short: Boolean) =
        Recitation(n, ru, meaning, ar, ayahs, sec, "$QF$id.mp3", short)

    private fun qc(n: Int, ru: String, meaning: String, ar: String, ayahs: Int, sec: Int, slug: String, short: Boolean) =
        Recitation(n, ru, meaning, ar, ayahs, sec, "$QC$slug.mp3", short)
}

fun formatDuration(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

fun formatLongDuration(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    return if (h > 0) "$h ч $m мин" else "$m мин"
}
