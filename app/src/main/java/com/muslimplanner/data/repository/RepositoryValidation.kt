package com.muslimplanner.data.repository

import com.muslimplanner.domain.model.Budget
import com.muslimplanner.domain.model.FinanceTransaction
import com.muslimplanner.domain.model.Goal
import com.muslimplanner.domain.model.GoalStatus
import com.muslimplanner.domain.model.Habit
import com.muslimplanner.domain.model.HabitLog
import com.muslimplanner.domain.model.HabitType
import com.muslimplanner.domain.model.LearningProject
import com.muslimplanner.domain.model.LearningSession
import com.muslimplanner.domain.model.PlannedPurchase
import com.muslimplanner.domain.model.PlannedPurchaseStatus
import com.muslimplanner.domain.model.PrayerLog
import com.muslimplanner.domain.model.PrayerSettings
import com.muslimplanner.domain.model.Task
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.domain.model.Workout
import com.muslimplanner.domain.model.WorkoutStatus
import java.time.ZoneId
import java.util.Currency
import java.util.Locale

/**
 * Validation stays at the repository boundary so malformed imported or future UI
 * data cannot be written merely because a caller bypasses a screen form.
 */
internal object RepositoryValidation {
    fun prayerSettings(value: PrayerSettings) {
        requireId(value.id)
        require(value.cityName.isNotBlank()) { "Prayer city must not be blank." }
        require(value.calculationMethod.isNotBlank()) { "Prayer calculation method must not be blank." }
        require(value.asrRule.isNotBlank()) { "Asr rule must not be blank." }
        require((value.latitude == null) == (value.longitude == null)) {
            "Latitude and longitude must either both be set or both be absent."
        }
        value.latitude?.let { require(it in -90.0..90.0) { "Latitude is outside its valid range." } }
        value.longitude?.let { require(it in -180.0..180.0) { "Longitude is outside its valid range." } }
        runCatching { ZoneId.of(value.timeZoneId) }
            .getOrElse { throw IllegalArgumentException("Unknown time zone ID.", it) }
    }

    fun prayerLog(value: PrayerLog) {
        requireId(value.id)
        if (value.status.name == "COMPLETED") {
            requireNotNull(value.completedAt) { "A completed prayer log needs a completion time." }
        }
    }

    fun task(value: Task) {
        requireId(value.id)
        require(value.title.isNotBlank()) { "Task title must not be blank." }
        if (value.startTime != null && value.endTime != null) {
            require(value.endTime > value.startTime) {
                "A task end time must be after its start time."
            }
        }
        if (value.status == TaskStatus.COMPLETED) {
            requireNotNull(value.completedAt) { "A completed task needs a completion time." }
        }
    }

    fun habit(value: Habit) {
        requireId(value.id)
        require(value.title.isNotBlank()) { "Habit title must not be blank." }
        require(value.scheduleDaysMask in 0..Habit.ALL_DAYS_MASK) {
            "Habit schedule contains unsupported weekday bits."
        }
        value.targetValue?.let { require(it >= 0.0) { "Habit target cannot be negative." } }
        if (value.type != HabitType.BINARY) {
            require((value.targetValue ?: 0.0) > 0.0) {
                "A non-binary habit needs a positive target."
            }
        }
    }

    fun habitLog(value: HabitLog) {
        requireId(value.id)
        require(value.habitId.isNotBlank()) { "Habit log must reference a habit." }
        value.value?.let { require(it >= 0.0) { "Habit value cannot be negative." } }
        if (value.isCompleted) {
            requireNotNull(value.completedAt) { "A completed habit log needs a completion time." }
        }
    }

    fun workout(value: Workout) {
        requireId(value.id)
        require(value.title.isNotBlank()) { "Workout title must not be blank." }
        value.durationMinutes?.let { require(it > 0) { "Workout duration must be positive." } }
        if (value.status == WorkoutStatus.COMPLETED) {
            requireNotNull(value.completedAt) { "A completed workout needs a completion time." }
        }
    }

    fun learningProject(value: LearningProject) {
        requireId(value.id)
        require(value.title.isNotBlank()) { "Learning project title must not be blank." }
        value.targetMinutes?.let { require(it >= 0) { "Learning target cannot be negative." } }
        value.plannedMinutesPerWeek?.let { require(it >= 0) { "Weekly plan cannot be negative." } }
        value.targetDate?.let { require(it >= value.startDate) { "Target date is before start date." } }
    }

    fun learningSession(value: LearningSession) {
        requireId(value.id)
        require(value.projectId.isNotBlank()) { "Learning session must reference a project." }
        require(value.durationMinutes > 0) { "Learning session duration must be positive." }
    }

    fun financeTransaction(value: FinanceTransaction) {
        requireId(value.id)
        require(value.amountMinorUnits > 0) { "Transaction amount must be positive." }
        normalizedCurrency(value.currencyCode)
    }

    fun budget(value: Budget) {
        requireId(value.id)
        require(value.limitMinorUnits >= 0) { "Budget limit cannot be negative." }
        require(value.warningThresholdPercent in 1..100) {
            "Budget warning threshold must be between 1 and 100."
        }
        normalizedCurrency(value.currencyCode)
    }

    fun goal(value: Goal) {
        requireId(value.id)
        require(value.title.isNotBlank()) { "Goal title must not be blank." }
        value.targetValue?.let { require(it >= 0.0) { "Goal target cannot be negative." } }
        value.currentValue?.let { require(it >= 0.0) { "Goal progress cannot be negative." } }
        value.targetDate?.let { require(it >= value.startDate) { "Goal target date is before start date." } }
        if (value.status == GoalStatus.COMPLETED) {
            requireNotNull(value.completedAt) { "A completed goal needs a completion time." }
        }
    }

    fun plannedPurchase(value: PlannedPurchase) {
        requireId(value.id)
        require(value.title.isNotBlank()) { "Planned purchase title must not be blank." }
        require(value.estimatedCostMinorUnits > 0) {
            "Planned purchase cost must be positive."
        }
        normalizedCurrency(value.currencyCode)
        if (value.status == PlannedPurchaseStatus.PURCHASED) {
            requireNotNull(value.purchasedAt) { "A purchased item needs a purchase time." }
        }
    }

    fun categoryName(value: String) {
        require(value.isNotBlank()) { "Category name must not be blank." }
    }

    fun normalizedCurrency(value: String): String {
        val normalized = value.trim().uppercase(Locale.ROOT)
        require(normalized.matches(Regex("[A-Z]{3}"))) { "Currency must be a three-letter ISO code." }
        runCatching { Currency.getInstance(normalized) }
            .getOrElse { throw IllegalArgumentException("Unsupported ISO currency code.", it) }
        return normalized
    }

    private fun requireId(value: String) {
        require(value.isNotBlank()) { "Local ID must not be blank." }
    }
}
