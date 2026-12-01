package com.muslimplanner.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.room.RoomDatabase
import com.muslimplanner.core.database.BudgetDao
import com.muslimplanner.core.database.FinanceCategoryDao
import com.muslimplanner.core.database.FinanceTransactionDao
import com.muslimplanner.core.database.GoalDao
import com.muslimplanner.core.database.HabitDao
import com.muslimplanner.core.database.HabitLogDao
import com.muslimplanner.core.database.LearningProjectDao
import com.muslimplanner.core.database.LearningSessionDao
import com.muslimplanner.core.database.PlannedPurchaseDao
import com.muslimplanner.core.database.PlannerDatabase
import com.muslimplanner.core.database.PrayerLogDao
import com.muslimplanner.core.database.PrayerSettingsDao
import com.muslimplanner.core.database.TaskCategoryDao
import com.muslimplanner.core.database.TaskDao
import com.muslimplanner.core.database.WorkoutDao
import com.muslimplanner.data.local.DataStoreAppPreferencesRepository
import com.muslimplanner.data.local.plannerPreferencesDataStore
import com.muslimplanner.data.repository.RoomFinanceRepository
import com.muslimplanner.data.repository.RoomGoalsRepository
import com.muslimplanner.data.repository.RoomHabitRepository
import com.muslimplanner.data.repository.RoomLearningRepository
import com.muslimplanner.data.repository.RoomPrayerRepository
import com.muslimplanner.data.repository.RoomTaskRepository
import com.muslimplanner.data.repository.RoomWorkoutRepository
import com.muslimplanner.domain.repository.AppPreferencesRepository
import com.muslimplanner.domain.repository.FinanceRepository
import com.muslimplanner.domain.repository.GoalsRepository
import com.muslimplanner.domain.repository.HabitRepository
import com.muslimplanner.domain.repository.LearningRepository
import com.muslimplanner.domain.repository.PrayerRepository
import com.muslimplanner.domain.repository.TaskRepository
import com.muslimplanner.domain.repository.WorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun providePlannerDatabase(
        @ApplicationContext context: Context,
    ): PlannerDatabase = Room.databaseBuilder(
        context,
        PlannerDatabase::class.java,
        PlannerDatabase.NAME,
    )
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        /*
         * Never add fallbackToDestructiveMigration here: this app is explicitly
         * local-first, and a schema mismatch must not erase personal records.
         */
        .build()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.plannerPreferencesDataStore

    @Provides
    fun providePrayerSettingsDao(database: PlannerDatabase): PrayerSettingsDao =
        database.prayerSettingsDao()

    @Provides
    fun providePrayerLogDao(database: PlannerDatabase): PrayerLogDao = database.prayerLogDao()

    @Provides
    fun provideTaskCategoryDao(database: PlannerDatabase): TaskCategoryDao =
        database.taskCategoryDao()

    @Provides
    fun provideTaskDao(database: PlannerDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideHabitDao(database: PlannerDatabase): HabitDao = database.habitDao()

    @Provides
    fun provideHabitLogDao(database: PlannerDatabase): HabitLogDao = database.habitLogDao()

    @Provides
    fun provideWorkoutDao(database: PlannerDatabase): WorkoutDao = database.workoutDao()

    @Provides
    fun provideLearningProjectDao(database: PlannerDatabase): LearningProjectDao =
        database.learningProjectDao()

    @Provides
    fun provideLearningSessionDao(database: PlannerDatabase): LearningSessionDao =
        database.learningSessionDao()

    @Provides
    fun provideFinanceCategoryDao(database: PlannerDatabase): FinanceCategoryDao =
        database.financeCategoryDao()

    @Provides
    fun provideFinanceTransactionDao(database: PlannerDatabase): FinanceTransactionDao =
        database.financeTransactionDao()

    @Provides
    fun provideBudgetDao(database: PlannerDatabase): BudgetDao = database.budgetDao()

    @Provides
    fun provideGoalDao(database: PlannerDatabase): GoalDao = database.goalDao()

    @Provides
    fun providePlannedPurchaseDao(database: PlannerDatabase): PlannedPurchaseDao =
        database.plannedPurchaseDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {
    @Binds
    abstract fun bindAppPreferencesRepository(
        implementation: DataStoreAppPreferencesRepository,
    ): AppPreferencesRepository

    @Binds
    abstract fun bindPrayerRepository(implementation: RoomPrayerRepository): PrayerRepository

    @Binds
    abstract fun bindTaskRepository(implementation: RoomTaskRepository): TaskRepository

    @Binds
    abstract fun bindHabitRepository(implementation: RoomHabitRepository): HabitRepository

    @Binds
    abstract fun bindWorkoutRepository(implementation: RoomWorkoutRepository): WorkoutRepository

    @Binds
    abstract fun bindLearningRepository(implementation: RoomLearningRepository): LearningRepository

    @Binds
    abstract fun bindFinanceRepository(implementation: RoomFinanceRepository): FinanceRepository

    @Binds
    abstract fun bindGoalsRepository(implementation: RoomGoalsRepository): GoalsRepository
}
