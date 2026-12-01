package com.muslimplanner.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * The on-device source of truth for the free MVP.
 *
 * There is intentionally no destructive-migration fallback.  A published schema
 * must gain an explicit migration before its version is incremented so a local
 * user's records are never silently discarded.
 */
@Database(
    entities = [
        PrayerSettingsEntity::class,
        PrayerLogEntity::class,
        TaskCategoryEntity::class,
        TaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        WorkoutEntity::class,
        LearningProjectEntity::class,
        LearningSessionEntity::class,
        FinanceCategoryEntity::class,
        FinanceTransactionEntity::class,
        BudgetEntity::class,
        GoalEntity::class,
        PlannedPurchaseEntity::class,
    ],
    version = PlannerDatabase.VERSION,
    exportSchema = false,
)
@TypeConverters(PlannerTypeConverters::class)
abstract class PlannerDatabase : RoomDatabase() {
    abstract fun prayerSettingsDao(): PrayerSettingsDao
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun taskCategoryDao(): TaskCategoryDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun learningProjectDao(): LearningProjectDao
    abstract fun learningSessionDao(): LearningSessionDao
    abstract fun financeCategoryDao(): FinanceCategoryDao
    abstract fun financeTransactionDao(): FinanceTransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun goalDao(): GoalDao
    abstract fun plannedPurchaseDao(): PlannedPurchaseDao

    companion object {
        const val NAME: String = "muslim_daily_planner.db"
        const val VERSION: Int = 1
    }
}
