package com.muslimplanner.core.database

import androidx.room.TypeConverter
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

/**
 * The persisted representations are stable ISO values (or epoch milliseconds for
 * instants), so date-only values do not acquire a device-zone offset on reload.
 */
class PlannerTypeConverters {
    @TypeConverter
    fun instantToEpochMillis(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun epochMillisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun localDateToString(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun localTimeToString(value: LocalTime?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalTime(value: String?): LocalTime? = value?.let(LocalTime::parse)

    @TypeConverter
    fun yearMonthToString(value: YearMonth?): String? = value?.toString()

    @TypeConverter
    fun stringToYearMonth(value: String?): YearMonth? = value?.let(YearMonth::parse)

    @TypeConverter
    fun prayerTypeToString(value: PrayerType?): String? = value?.name

    @TypeConverter
    fun stringToPrayerType(value: String?): PrayerType? = value?.let(PrayerType::valueOf)

    @TypeConverter
    fun prayerLogStatusToString(value: PrayerLogStatus?): String? = value?.name

    @TypeConverter
    fun stringToPrayerLogStatus(value: String?): PrayerLogStatus? = value?.let(PrayerLogStatus::valueOf)

    @TypeConverter
    fun taskPriorityToString(value: TaskPriority?): String? = value?.name

    @TypeConverter
    fun stringToTaskPriority(value: String?): TaskPriority? = value?.let(TaskPriority::valueOf)

    @TypeConverter
    fun taskStatusToString(value: TaskStatus?): String? = value?.name

    @TypeConverter
    fun stringToTaskStatus(value: String?): TaskStatus? = value?.let(TaskStatus::valueOf)

    @TypeConverter
    fun habitTypeToString(value: HabitType?): String? = value?.name

    @TypeConverter
    fun stringToHabitType(value: String?): HabitType? = value?.let(HabitType::valueOf)

    @TypeConverter
    fun workoutTypeToString(value: WorkoutType?): String? = value?.name

    @TypeConverter
    fun stringToWorkoutType(value: String?): WorkoutType? = value?.let(WorkoutType::valueOf)

    @TypeConverter
    fun workoutStatusToString(value: WorkoutStatus?): String? = value?.name

    @TypeConverter
    fun stringToWorkoutStatus(value: String?): WorkoutStatus? = value?.let(WorkoutStatus::valueOf)

    @TypeConverter
    fun learningProjectStatusToString(value: LearningProjectStatus?): String? = value?.name

    @TypeConverter
    fun stringToLearningProjectStatus(value: String?): LearningProjectStatus? =
        value?.let(LearningProjectStatus::valueOf)

    @TypeConverter
    fun financeCategoryTypeToString(value: FinanceCategoryType?): String? = value?.name

    @TypeConverter
    fun stringToFinanceCategoryType(value: String?): FinanceCategoryType? =
        value?.let(FinanceCategoryType::valueOf)

    @TypeConverter
    fun financeTransactionTypeToString(value: FinanceTransactionType?): String? = value?.name

    @TypeConverter
    fun stringToFinanceTransactionType(value: String?): FinanceTransactionType? =
        value?.let(FinanceTransactionType::valueOf)

    @TypeConverter
    fun goalStatusToString(value: GoalStatus?): String? = value?.name

    @TypeConverter
    fun stringToGoalStatus(value: String?): GoalStatus? = value?.let(GoalStatus::valueOf)

    @TypeConverter
    fun purchasePriorityToString(value: PurchasePriority?): String? = value?.name

    @TypeConverter
    fun stringToPurchasePriority(value: String?): PurchasePriority? =
        value?.let(PurchasePriority::valueOf)

    @TypeConverter
    fun plannedPurchaseStatusToString(value: PlannedPurchaseStatus?): String? = value?.name

    @TypeConverter
    fun stringToPlannedPurchaseStatus(value: String?): PlannedPurchaseStatus? =
        value?.let(PlannedPurchaseStatus::valueOf)
}
