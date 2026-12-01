package com.muslimplanner.data.repository

import com.muslimplanner.core.database.BudgetEntity
import com.muslimplanner.core.database.FinanceCategoryEntity
import com.muslimplanner.core.database.FinanceTransactionEntity
import com.muslimplanner.core.database.GoalEntity
import com.muslimplanner.core.database.HabitEntity
import com.muslimplanner.core.database.HabitLogEntity
import com.muslimplanner.core.database.LearningProjectEntity
import com.muslimplanner.core.database.LearningSessionEntity
import com.muslimplanner.core.database.PlannedPurchaseEntity
import com.muslimplanner.core.database.PrayerLogEntity
import com.muslimplanner.core.database.PrayerSettingsEntity
import com.muslimplanner.core.database.TaskCategoryEntity
import com.muslimplanner.core.database.TaskEntity
import com.muslimplanner.core.database.WorkoutEntity
import com.muslimplanner.domain.model.Budget
import com.muslimplanner.domain.model.FinanceCategory
import com.muslimplanner.domain.model.FinanceTransaction
import com.muslimplanner.domain.model.Goal
import com.muslimplanner.domain.model.Habit
import com.muslimplanner.domain.model.HabitLog
import com.muslimplanner.domain.model.LearningProject
import com.muslimplanner.domain.model.LearningSession
import com.muslimplanner.domain.model.PlannedPurchase
import com.muslimplanner.domain.model.PrayerLog
import com.muslimplanner.domain.model.PrayerSettings
import com.muslimplanner.domain.model.Task
import com.muslimplanner.domain.model.TaskCategory
import com.muslimplanner.domain.model.Workout

internal fun PrayerSettingsEntity.toDomain(): PrayerSettings = PrayerSettings(
    id = id,
    cityName = cityName,
    latitude = latitude,
    longitude = longitude,
    timeZoneId = timeZoneId,
    calculationMethod = calculationMethod,
    asrRule = asrRule,
    highLatitudeRule = highLatitudeRule,
    notificationsEnabled = notificationsEnabled,
    notificationSettingsJson = notificationSettingsJson,
    manualAdjustmentsJson = manualAdjustmentsJson,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun PrayerSettings.toEntity(): PrayerSettingsEntity = PrayerSettingsEntity(
    id = id,
    cityName = cityName,
    latitude = latitude,
    longitude = longitude,
    timeZoneId = timeZoneId,
    calculationMethod = calculationMethod,
    asrRule = asrRule,
    highLatitudeRule = highLatitudeRule,
    notificationsEnabled = notificationsEnabled,
    notificationSettingsJson = notificationSettingsJson,
    manualAdjustmentsJson = manualAdjustmentsJson,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun PrayerLogEntity.toDomain(): PrayerLog = PrayerLog(
    id = id,
    date = date,
    prayerType = prayerType,
    scheduledAt = scheduledAt,
    completedAt = completedAt,
    status = status,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun PrayerLog.toEntity(): PrayerLogEntity = PrayerLogEntity(
    id = id,
    date = date,
    prayerType = prayerType,
    scheduledAt = scheduledAt,
    completedAt = completedAt,
    status = status,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun TaskCategoryEntity.toDomain(): TaskCategory = TaskCategory(
    id = id,
    name = name,
    colorHex = colorHex,
    iconName = iconName,
    isDefault = isDefault,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun TaskCategory.toEntity(): TaskCategoryEntity = TaskCategoryEntity(
    id = id,
    name = name,
    colorHex = colorHex,
    iconName = iconName,
    isDefault = isDefault,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun TaskEntity.toDomain(): Task = Task(
    id = id,
    title = title,
    description = description,
    categoryId = categoryId,
    plannedDate = plannedDate,
    startTime = startTime,
    endTime = endTime,
    priority = priority,
    status = status,
    recurrenceRuleJson = recurrenceRuleJson,
    reminderSettingsJson = reminderSettingsJson,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    description = description,
    categoryId = categoryId,
    plannedDate = plannedDate,
    startTime = startTime,
    endTime = endTime,
    priority = priority,
    status = status,
    recurrenceRuleJson = recurrenceRuleJson,
    reminderSettingsJson = reminderSettingsJson,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    title = title,
    description = description,
    category = category,
    type = type,
    targetValue = targetValue,
    unit = unit,
    scheduleDaysMask = scheduleDaysMask,
    reminderTime = reminderTime,
    colorHex = colorHex,
    iconName = iconName,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    title = title,
    description = description,
    category = category,
    type = type,
    targetValue = targetValue,
    unit = unit,
    scheduleDaysMask = scheduleDaysMask,
    reminderTime = reminderTime,
    colorHex = colorHex,
    iconName = iconName,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun HabitLogEntity.toDomain(): HabitLog = HabitLog(
    id = id,
    habitId = habitId,
    date = date,
    value = value,
    isCompleted = isCompleted,
    completedAt = completedAt,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun HabitLog.toEntity(): HabitLogEntity = HabitLogEntity(
    id = id,
    habitId = habitId,
    date = date,
    value = value,
    isCompleted = isCompleted,
    completedAt = completedAt,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun WorkoutEntity.toDomain(): Workout = Workout(
    id = id,
    title = title,
    scheduledAt = scheduledAt,
    durationMinutes = durationMinutes,
    workoutType = workoutType,
    notes = notes,
    status = status,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Workout.toEntity(): WorkoutEntity = WorkoutEntity(
    id = id,
    title = title,
    scheduledAt = scheduledAt,
    durationMinutes = durationMinutes,
    workoutType = workoutType,
    notes = notes,
    status = status,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun LearningProjectEntity.toDomain(): LearningProject = LearningProject(
    id = id,
    title = title,
    description = description,
    targetMinutes = targetMinutes,
    plannedMinutesPerWeek = plannedMinutesPerWeek,
    startDate = startDate,
    targetDate = targetDate,
    status = status,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun LearningProject.toEntity(): LearningProjectEntity = LearningProjectEntity(
    id = id,
    title = title,
    description = description,
    targetMinutes = targetMinutes,
    plannedMinutesPerWeek = plannedMinutesPerWeek,
    startDate = startDate,
    targetDate = targetDate,
    status = status,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun LearningSessionEntity.toDomain(): LearningSession = LearningSession(
    id = id,
    projectId = projectId,
    occurredAt = occurredAt,
    durationMinutes = durationMinutes,
    topic = topic,
    result = result,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun LearningSession.toEntity(): LearningSessionEntity = LearningSessionEntity(
    id = id,
    projectId = projectId,
    occurredAt = occurredAt,
    durationMinutes = durationMinutes,
    topic = topic,
    result = result,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun FinanceCategoryEntity.toDomain(): FinanceCategory = FinanceCategory(
    id = id,
    name = name,
    type = type,
    colorHex = colorHex,
    isDefault = isDefault,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun FinanceCategory.toEntity(): FinanceCategoryEntity = FinanceCategoryEntity(
    id = id,
    name = name,
    type = type,
    colorHex = colorHex,
    isDefault = isDefault,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun FinanceTransactionEntity.toDomain(): FinanceTransaction = FinanceTransaction(
    id = id,
    type = type,
    amountMinorUnits = amountMinorUnits,
    currencyCode = currencyCode,
    categoryId = categoryId,
    occurredAt = occurredAt,
    paymentMethod = paymentMethod,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun FinanceTransaction.toEntity(): FinanceTransactionEntity = FinanceTransactionEntity(
    id = id,
    type = type,
    amountMinorUnits = amountMinorUnits,
    currencyCode = currencyCode,
    categoryId = categoryId,
    occurredAt = occurredAt,
    paymentMethod = paymentMethod,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun BudgetEntity.toDomain(): Budget = Budget(
    id = id,
    period = period,
    categoryId = categoryId,
    limitMinorUnits = limitMinorUnits,
    currencyCode = currencyCode,
    warningThresholdPercent = warningThresholdPercent,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Budget.toEntity(): BudgetEntity = BudgetEntity(
    id = id,
    period = period,
    categoryId = categoryId,
    scopeKey = BudgetScope.keyFor(categoryId),
    limitMinorUnits = limitMinorUnits,
    currencyCode = currencyCode,
    warningThresholdPercent = warningThresholdPercent,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun GoalEntity.toDomain(): Goal = Goal(
    id = id,
    title = title,
    description = description,
    category = category,
    targetValue = targetValue,
    currentValue = currentValue,
    unit = unit,
    startDate = startDate,
    targetDate = targetDate,
    status = status,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Goal.toEntity(): GoalEntity = GoalEntity(
    id = id,
    title = title,
    description = description,
    category = category,
    targetValue = targetValue,
    currentValue = currentValue,
    unit = unit,
    startDate = startDate,
    targetDate = targetDate,
    status = status,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun PlannedPurchaseEntity.toDomain(): PlannedPurchase = PlannedPurchase(
    id = id,
    title = title,
    estimatedCostMinorUnits = estimatedCostMinorUnits,
    currencyCode = currencyCode,
    priority = priority,
    plannedDate = plannedDate,
    status = status,
    note = note,
    convertedTransactionId = convertedTransactionId,
    purchasedAt = purchasedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun PlannedPurchase.toEntity(): PlannedPurchaseEntity = PlannedPurchaseEntity(
    id = id,
    title = title,
    estimatedCostMinorUnits = estimatedCostMinorUnits,
    currencyCode = currencyCode,
    priority = priority,
    plannedDate = plannedDate,
    status = status,
    note = note,
    convertedTransactionId = convertedTransactionId,
    purchasedAt = purchasedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

/**
 * A non-null key fixes SQLite's NULL-uniqueness edge case for a monthly total
 * budget.  A UUID cannot collide with this reserved value.
 */
internal object BudgetScope {
    const val TOTAL: String = "__total_expense_budget__"

    fun keyFor(categoryId: String?): String = categoryId ?: TOTAL
}
