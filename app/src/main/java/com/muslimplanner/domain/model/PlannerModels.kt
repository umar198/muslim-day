package com.muslimplanner.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.UUID

/**
 * IDs in the offline MVP belong to this installation only.  They are deliberately
 * not account, device, or server identifiers.
 */
object LocalIds {
    fun new(): String = UUID.randomUUID().toString()
}

/**
 * Prayer calculation is configured once per offline installation.  Its stable
 * local ID avoids accidentally retaining multiple competing current locations.
 */
object LocalPrayerSettings {
    const val ID: String = "local-prayer-settings"
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val lastBackupAt: Instant? = null,
)

enum class PrayerType {
    FAJR,
    DHUHR,
    ASR,
    MAGHRIB,
    ISHA,
}

enum class PrayerLogStatus {
    PENDING,
    COMPLETED,
    MISSED,
    SKIPPED,
}

data class PrayerSettings(
    val id: String = LocalIds.new(),
    val cityName: String,
    val latitude: Double?,
    val longitude: Double?,
    val timeZoneId: String,
    val calculationMethod: String,
    val asrRule: String,
    val highLatitudeRule: String? = null,
    val notificationsEnabled: Boolean = false,
    /**
     * Versioned settings owned by the notifications feature.  Keeping it as an
     * opaque payload here prevents the data layer from deciding notification policy.
     */
    val notificationSettingsJson: String? = null,
    /**
     * Versioned manual offsets used by the prayer calculation feature.
     */
    val manualAdjustmentsJson: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

data class PrayerLog(
    val id: String = LocalIds.new(),
    val date: LocalDate,
    val prayerType: PrayerType,
    /**
     * The calculated instant, if a valid schedule was available.  It is nullable
     * rather than filled with an invented time when a calculation fails.
     */
    val scheduledAt: Instant? = null,
    val completedAt: Instant? = null,
    val status: PrayerLogStatus = PrayerLogStatus.PENDING,
    val note: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

data class TaskCategory(
    val id: String = LocalIds.new(),
    val name: String,
    val colorHex: String? = null,
    val iconName: String? = null,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

enum class TaskPriority {
    LOW,
    MEDIUM,
    HIGH,
    URGENT,
}

enum class TaskStatus {
    TODO,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
}

data class Task(
    val id: String = LocalIds.new(),
    val title: String,
    val description: String? = null,
    /**
     * A nullable FK keeps historical tasks after a custom category is removed.
     */
    val categoryId: String? = null,
    val plannedDate: LocalDate,
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.TODO,
    /**
     * A versioned recurrence expression controlled by the planner feature.
     */
    val recurrenceRuleJson: String? = null,
    /**
     * A versioned reminder expression controlled by the notifications feature.
     */
    val reminderSettingsJson: String? = null,
    val completedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

enum class HabitType {
    BINARY,
    QUANTITY,
    DURATION,
    COUNTER,
}

data class Habit(
    val id: String = LocalIds.new(),
    val title: String,
    val description: String? = null,
    val category: String? = null,
    val type: HabitType,
    val targetValue: Double? = null,
    val unit: String? = null,
    /**
     * A seven-bit Monday-to-Sunday schedule.  Bit 0 is Monday, bit 6 is Sunday.
     */
    val scheduleDaysMask: Int = ALL_DAYS_MASK,
    val reminderTime: LocalTime? = null,
    val colorHex: String? = null,
    val iconName: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    companion object {
        const val ALL_DAYS_MASK: Int = 0b1111111
    }
}

data class HabitLog(
    val id: String = LocalIds.new(),
    val habitId: String,
    val date: LocalDate,
    val value: Double? = null,
    val isCompleted: Boolean = false,
    val completedAt: Instant? = null,
    val note: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

enum class WorkoutType {
    STRENGTH,
    CARDIO,
    MOBILITY,
    SPORTS,
    OTHER,
}

enum class WorkoutStatus {
    PLANNED,
    COMPLETED,
    CANCELLED,
}

data class Workout(
    val id: String = LocalIds.new(),
    val title: String,
    val scheduledAt: Instant,
    val durationMinutes: Int? = null,
    val workoutType: WorkoutType = WorkoutType.OTHER,
    val notes: String? = null,
    val status: WorkoutStatus = WorkoutStatus.PLANNED,
    val completedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

enum class LearningProjectStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ARCHIVED,
}

data class LearningProject(
    val id: String = LocalIds.new(),
    val title: String,
    val description: String? = null,
    /**
     * Stored in minutes to make summing session data exact.
     */
    val targetMinutes: Int? = null,
    val plannedMinutesPerWeek: Int? = null,
    val startDate: LocalDate,
    val targetDate: LocalDate? = null,
    val status: LearningProjectStatus = LearningProjectStatus.ACTIVE,
    val notes: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

data class LearningSession(
    val id: String = LocalIds.new(),
    val projectId: String,
    val occurredAt: Instant,
    val durationMinutes: Int,
    val topic: String? = null,
    val result: String? = null,
    val notes: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

enum class FinanceCategoryType {
    EXPENSE,
    INCOME,
    BOTH,
}

data class FinanceCategory(
    val id: String = LocalIds.new(),
    val name: String,
    val type: FinanceCategoryType,
    val colorHex: String? = null,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

enum class FinanceTransactionType {
    EXPENSE,
    INCOME,
}

data class FinanceTransaction(
    val id: String = LocalIds.new(),
    val type: FinanceTransactionType,
    /**
     * A positive amount in the smallest unit for [currencyCode], never a binary
     * floating-point currency value.
     */
    val amountMinorUnits: Long,
    val currencyCode: String,
    val categoryId: String? = null,
    val occurredAt: Instant,
    val paymentMethod: String? = null,
    val note: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

data class Budget(
    val id: String = LocalIds.new(),
    val period: YearMonth,
    /**
     * Null means the total expense budget for the month.  A non-null value makes
     * this a category budget.
     */
    val categoryId: String? = null,
    val limitMinorUnits: Long,
    val currencyCode: String,
    /**
     * A configurable warning threshold, e.g. 80 means warn at 80 percent.
     */
    val warningThresholdPercent: Int = 80,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

enum class GoalStatus {
    ACTIVE,
    COMPLETED,
    PAUSED,
    ARCHIVED,
}

data class Goal(
    val id: String = LocalIds.new(),
    val title: String,
    val description: String? = null,
    val category: String? = null,
    val targetValue: Double? = null,
    val currentValue: Double? = null,
    val unit: String? = null,
    val startDate: LocalDate,
    val targetDate: LocalDate? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val completedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

enum class PurchasePriority {
    LOW,
    MEDIUM,
    HIGH,
}

enum class PlannedPurchaseStatus {
    PLANNED,
    DEFERRED,
    PURCHASED,
    CANCELLED,
}

data class PlannedPurchase(
    val id: String = LocalIds.new(),
    val title: String,
    val estimatedCostMinorUnits: Long,
    val currencyCode: String,
    val priority: PurchasePriority = PurchasePriority.MEDIUM,
    val plannedDate: LocalDate? = null,
    val status: PlannedPurchaseStatus = PlannedPurchaseStatus.PLANNED,
    val note: String? = null,
    /**
     * This can reference a transaction after an explicit user confirmation.  The
     * FK uses SET NULL so deleting the transaction never deletes the plan.
     */
    val convertedTransactionId: String? = null,
    val purchasedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)
