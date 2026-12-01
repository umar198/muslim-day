package com.muslimplanner.domain.entitlement

/** A static availability rule for one product capability. */
enum class PremiumAvailability {
    INCLUDED_FREE,
    REQUIRES_ACTIVE_PREMIUM,
}

/**
 * Product catalog entry. This is deliberately not coupled to a billing SKU:
 * Play products may change without changing how screens ask for feature access.
 */
data class PremiumFeature(
    val featureId: String,
    val displayName: String,
    val description: String,
    val isPremium: Boolean,
    val availability: PremiumAvailability,
) {
    init {
        require(featureId.isNotBlank())
        require(displayName.isNotBlank())
        require(description.isNotBlank())
        require(
            (isPremium && availability == PremiumAvailability.REQUIRES_ACTIVE_PREMIUM) ||
                (!isPremium && availability == PremiumAvailability.INCLUDED_FREE),
        ) {
            "Premium flag and availability must agree."
        }
    }
}

/**
 * The complete free/Premium boundary for the first release.
 *
 * Prayer, planning, records, personal finance basics, themes and backup all
 * remain free. Keep identifiers stable because saved UI preferences and future
 * entitlement telemetry may refer to them.
 */
object PremiumFeatureCatalog {
    val prayerSchedule = free(
        featureId = "prayer_schedule",
        displayName = "Расписание пяти молитв",
        description = "Ежедневные времена всех пяти обязательных молитв.",
    )
    val basicPrayerNotifications = free(
        featureId = "basic_prayer_notifications",
        displayName = "Базовые уведомления о молитвах",
        description = "Локальные напоминания о времени молитвы.",
    )
    val dayAndWeekPlanner = free(
        featureId = "day_week_planner",
        displayName = "Планировщик дня и недели",
        description = "Планирование дел, учёбы и тренировок.",
    )
    val unlimitedTasksAndHabits = free(
        featureId = "unlimited_tasks_habits",
        displayName = "Неограниченные задачи и привычки",
        description = "Без искусственных лимитов на личные записи.",
    )
    val trainingAndLearning = free(
        featureId = "training_and_learning",
        displayName = "Тренировки и обучение",
        description = "Учёт тренировок и учебного прогресса.",
    )
    val basicFinance = free(
        featureId = "basic_finance",
        displayName = "Основной финансовый трекер",
        description = "Локальная запись доходов и расходов.",
    )
    val monthlyBudgetAndCharts = free(
        featureId = "monthly_budget_and_charts",
        displayName = "Месячный бюджет и базовые графики",
        description = "Планирование бюджета и понятные обзоры за месяц.",
    )
    val basicStatistics = free(
        featureId = "basic_statistics",
        displayName = "Базовая статистика",
        description = "Основные итоги по личным данным.",
    )
    val lightAndDarkThemes = free(
        featureId = "light_dark_themes",
        displayName = "Светлая и тёмная темы",
        description = "Выбор удобной темы интерфейса.",
    )
    val localOfflineStorage = free(
        featureId = "local_offline_storage",
        displayName = "Локальное хранение и офлайн-режим",
        description = "Основная работа без аккаунта и подключения к серверу.",
    )
    val backupAndRestore = free(
        featureId = "backup_and_restore",
        displayName = "Экспорт и импорт резервных копий",
        description = "Переносимые локальные резервные копии с проверкой целостности.",
    )

    val longRangeAnalytics = premium(
        featureId = "long_range_analytics",
        displayName = "Расширенная аналитика",
        description = "Подробные обзоры за длительные периоды.",
    )
    val scheduleTemplatesAndAutomation = premium(
        featureId = "schedule_templates_automation",
        displayName = "Шаблоны и автоматизация",
        description = "Дополнительные шаблоны и правила составления расписания.",
    )
    val expenseForecasting = premium(
        featureId = "expense_forecasting",
        displayName = "Прогноз расходов",
        description = "Расширенное бюджетирование и прогнозы на основе локальных данных.",
    )
    val advancedChartsAndReports = premium(
        featureId = "advanced_charts_reports",
        displayName = "Дополнительные графики и отчёты",
        description = "Расширенные варианты визуализации личной статистики.",
    )
    val extendedWidgets = premium(
        featureId = "extended_widgets",
        displayName = "Расширенные виджеты",
        description = "Дополнительные варианты виджетов на главный экран.",
    )
    val interfacePersonalization = premium(
        featureId = "interface_personalization",
        displayName = "Персонализация интерфейса",
        description = "Дополнительные настройки внешнего вида и представления данных.",
    )
    val additionalReportFormats = premium(
        featureId = "additional_report_formats",
        displayName = "Дополнительные форматы отчётов",
        description = "Дополнительные экспортные представления отчётов.",
    )
    val optionalAiTools = premium(
        featureId = "optional_ai_tools",
        displayName = "Необязательные ИИ-инструменты",
        description = "Отдельно подключаемые функции с ясным объяснением стоимости и передачи данных.",
    )

    val all: List<PremiumFeature> = listOf(
        prayerSchedule,
        basicPrayerNotifications,
        dayAndWeekPlanner,
        unlimitedTasksAndHabits,
        trainingAndLearning,
        basicFinance,
        monthlyBudgetAndCharts,
        basicStatistics,
        lightAndDarkThemes,
        localOfflineStorage,
        backupAndRestore,
        longRangeAnalytics,
        scheduleTemplatesAndAutomation,
        expenseForecasting,
        advancedChartsAndReports,
        extendedWidgets,
        interfacePersonalization,
        additionalReportFormats,
        optionalAiTools,
    )

    val freeFeatures: List<PremiumFeature> = all.filterNot(PremiumFeature::isPremium)
    val premiumFeatures: List<PremiumFeature> = all.filter(PremiumFeature::isPremium)

    fun find(featureId: String): PremiumFeature? = all.firstOrNull { it.featureId == featureId }

    private fun free(
        featureId: String,
        displayName: String,
        description: String,
    ) = PremiumFeature(
        featureId = featureId,
        displayName = displayName,
        description = description,
        isPremium = false,
        availability = PremiumAvailability.INCLUDED_FREE,
    )

    private fun premium(
        featureId: String,
        displayName: String,
        description: String,
    ) = PremiumFeature(
        featureId = featureId,
        displayName = displayName,
        description = description,
        isPremium = true,
        availability = PremiumAvailability.REQUIRES_ACTIVE_PREMIUM,
    )
}
