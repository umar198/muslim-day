package com.muslimplanner.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.muslimplanner.domain.model.FinanceCategoryType
import com.muslimplanner.domain.model.FinanceTransactionType
import com.muslimplanner.domain.model.GoalStatus
import com.muslimplanner.domain.model.HabitType
import com.muslimplanner.domain.model.LearningProjectStatus
import com.muslimplanner.domain.model.PlannedPurchaseStatus
import com.muslimplanner.domain.model.PrayerLogStatus
import com.muslimplanner.domain.model.PrayerType
import com.muslimplanner.domain.model.PurchasePriority
import com.muslimplanner.domain.model.TaskPriority
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.domain.model.WorkoutStatus
import com.muslimplanner.domain.model.WorkoutType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Entity(tableName = "prayer_settings")
data class PrayerSettingsEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "city_name")
    val cityName: String,
    val latitude: Double?,
    val longitude: Double?,
    @ColumnInfo(name = "time_zone_id")
    val timeZoneId: String,
    @ColumnInfo(name = "calculation_method")
    val calculationMethod: String,
    @ColumnInfo(name = "asr_rule")
    val asrRule: String,
    @ColumnInfo(name = "high_latitude_rule")
    val highLatitudeRule: String?,
    @ColumnInfo(name = "notifications_enabled")
    val notificationsEnabled: Boolean,
    @ColumnInfo(name = "notification_settings_json")
    val notificationSettingsJson: String?,
    @ColumnInfo(name = "manual_adjustments_json")
    val manualAdjustmentsJson: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "prayer_logs",
    indices = [
        Index(value = ["date"]),
        Index(value = ["date", "prayer_type"], unique = true),
    ],
)
data class PrayerLogEntity(
    @PrimaryKey
    val id: String,
    val date: LocalDate,
    @ColumnInfo(name = "prayer_type")
    val prayerType: PrayerType,
    @ColumnInfo(name = "scheduled_at")
    val scheduledAt: Instant?,
    @ColumnInfo(name = "completed_at")
    val completedAt: Instant?,
    val status: PrayerLogStatus,
    val note: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "task_categories",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["is_archived"]),
    ],
)
data class TaskCategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "color_hex")
    val colorHex: String?,
    @ColumnInfo(name = "icon_name")
    val iconName: String?,
    @ColumnInfo(name = "is_default")
    val isDefault: Boolean,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["planned_date"]),
        Index(value = ["category_id"]),
        Index(value = ["status"]),
    ],
)
data class TaskEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String?,
    @ColumnInfo(name = "category_id")
    val categoryId: String?,
    @ColumnInfo(name = "planned_date")
    val plannedDate: LocalDate,
    @ColumnInfo(name = "start_time")
    val startTime: LocalTime?,
    @ColumnInfo(name = "end_time")
    val endTime: LocalTime?,
    val priority: TaskPriority,
    val status: TaskStatus,
    @ColumnInfo(name = "recurrence_rule_json")
    val recurrenceRuleJson: String?,
    @ColumnInfo(name = "reminder_settings_json")
    val reminderSettingsJson: String?,
    @ColumnInfo(name = "completed_at")
    val completedAt: Instant?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "habits",
    indices = [
        Index(value = ["is_archived"]),
        Index(value = ["created_at"]),
    ],
)
data class HabitEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String?,
    val category: String?,
    val type: HabitType,
    @ColumnInfo(name = "target_value")
    val targetValue: Double?,
    val unit: String?,
    @ColumnInfo(name = "schedule_days_mask")
    val scheduleDaysMask: Int,
    @ColumnInfo(name = "reminder_time")
    val reminderTime: LocalTime?,
    @ColumnInfo(name = "color_hex")
    val colorHex: String?,
    @ColumnInfo(name = "icon_name")
    val iconName: String?,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["habit_id"]),
        Index(value = ["date"]),
        Index(value = ["habit_id", "date"], unique = true),
    ],
)
data class HabitLogEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    val date: LocalDate,
    val value: Double?,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean,
    @ColumnInfo(name = "completed_at")
    val completedAt: Instant?,
    val note: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "workouts",
    indices = [
        Index(value = ["scheduled_at"]),
        Index(value = ["status"]),
    ],
)
data class WorkoutEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    @ColumnInfo(name = "scheduled_at")
    val scheduledAt: Instant,
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int?,
    @ColumnInfo(name = "workout_type")
    val workoutType: WorkoutType,
    val notes: String?,
    val status: WorkoutStatus,
    @ColumnInfo(name = "completed_at")
    val completedAt: Instant?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "learning_projects",
    indices = [
        Index(value = ["status"]),
        Index(value = ["start_date"]),
    ],
)
data class LearningProjectEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String?,
    @ColumnInfo(name = "target_minutes")
    val targetMinutes: Int?,
    @ColumnInfo(name = "planned_minutes_per_week")
    val plannedMinutesPerWeek: Int?,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,
    @ColumnInfo(name = "target_date")
    val targetDate: LocalDate?,
    val status: LearningProjectStatus,
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "learning_sessions",
    foreignKeys = [
        ForeignKey(
            entity = LearningProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["project_id"]),
        Index(value = ["occurred_at"]),
        Index(value = ["project_id", "occurred_at"]),
    ],
)
data class LearningSessionEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "project_id")
    val projectId: String,
    @ColumnInfo(name = "occurred_at")
    val occurredAt: Instant,
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int,
    val topic: String?,
    val result: String?,
    val notes: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "finance_categories",
    indices = [
        Index(value = ["type", "name"], unique = true),
        Index(value = ["is_archived"]),
    ],
)
data class FinanceCategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val type: FinanceCategoryType,
    @ColumnInfo(name = "color_hex")
    val colorHex: String?,
    @ColumnInfo(name = "is_default")
    val isDefault: Boolean,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "finance_transactions",
    foreignKeys = [
        ForeignKey(
            entity = FinanceCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["occurred_at"]),
        Index(value = ["category_id"]),
        Index(value = ["type", "occurred_at"]),
        Index(value = ["currency_code", "occurred_at"]),
    ],
)
data class FinanceTransactionEntity(
    @PrimaryKey
    val id: String,
    val type: FinanceTransactionType,
    @ColumnInfo(name = "amount_minor_units")
    val amountMinorUnits: Long,
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String?,
    @ColumnInfo(name = "occurred_at")
    val occurredAt: Instant,
    @ColumnInfo(name = "payment_method")
    val paymentMethod: String?,
    val note: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = FinanceCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            /*
             * A category budget must retain its category identity.  Categories are
             * archiveable, so deletion is rejected until its budgets are removed.
             */
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        /*
         * SQLite treats NULL values as distinct in a composite unique index.  The
         * non-null scope key therefore protects the single total budget as well as
         * category-specific budgets for a period.
         */
        Index(value = ["period", "scope_key"], unique = true),
        Index(value = ["category_id"]),
    ],
)
data class BudgetEntity(
    @PrimaryKey
    val id: String,
    val period: YearMonth,
    @ColumnInfo(name = "category_id")
    val categoryId: String?,
    @ColumnInfo(name = "scope_key")
    val scopeKey: String,
    @ColumnInfo(name = "limit_minor_units")
    val limitMinorUnits: Long,
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    @ColumnInfo(name = "warning_threshold_percent")
    val warningThresholdPercent: Int,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "goals",
    indices = [
        Index(value = ["status"]),
        Index(value = ["target_date"]),
    ],
)
data class GoalEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String?,
    val category: String?,
    @ColumnInfo(name = "target_value")
    val targetValue: Double?,
    @ColumnInfo(name = "current_value")
    val currentValue: Double?,
    val unit: String?,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,
    @ColumnInfo(name = "target_date")
    val targetDate: LocalDate?,
    val status: GoalStatus,
    @ColumnInfo(name = "completed_at")
    val completedAt: Instant?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)

@Entity(
    tableName = "planned_purchases",
    foreignKeys = [
        ForeignKey(
            entity = FinanceTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["converted_transaction_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["status"]),
        Index(value = ["planned_date"]),
        Index(value = ["converted_transaction_id"]),
    ],
)
data class PlannedPurchaseEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    @ColumnInfo(name = "estimated_cost_minor_units")
    val estimatedCostMinorUnits: Long,
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    val priority: PurchasePriority,
    @ColumnInfo(name = "planned_date")
    val plannedDate: LocalDate?,
    val status: PlannedPurchaseStatus,
    val note: String?,
    @ColumnInfo(name = "converted_transaction_id")
    val convertedTransactionId: String?,
    @ColumnInfo(name = "purchased_at")
    val purchasedAt: Instant?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
)
