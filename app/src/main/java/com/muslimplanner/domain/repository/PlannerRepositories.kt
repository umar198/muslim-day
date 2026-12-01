package com.muslimplanner.domain.repository

import com.muslimplanner.domain.model.AppPreferences
import com.muslimplanner.domain.model.Budget
import com.muslimplanner.domain.model.FinanceCategory
import com.muslimplanner.domain.model.FinanceTransaction
import com.muslimplanner.domain.model.Goal
import com.muslimplanner.domain.model.Habit
import com.muslimplanner.domain.model.HabitLog
import com.muslimplanner.domain.model.LearningProject
import com.muslimplanner.domain.model.LearningProjectStatus
import com.muslimplanner.domain.model.LearningSession
import com.muslimplanner.domain.model.PlannedPurchase
import com.muslimplanner.domain.model.PrayerLog
import com.muslimplanner.domain.model.PrayerLogStatus
import com.muslimplanner.domain.model.PrayerSettings
import com.muslimplanner.domain.model.PrayerType
import com.muslimplanner.domain.model.Task
import com.muslimplanner.domain.model.TaskCategory
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.domain.model.ThemePreference
import com.muslimplanner.domain.model.Workout
import com.muslimplanner.domain.model.WorkoutStatus
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

/**
 * DataStore is deliberately limited to non-record preferences.  Prayer settings
 * and every record a user creates belong in Room repositories below.
 */
interface AppPreferencesRepository {
    val preferences: Flow<AppPreferences>

    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setThemePreference(preference: ThemePreference)
    suspend fun recordSuccessfulBackup(at: Instant)
}

interface PrayerRepository {
    fun observeSettings(): Flow<PrayerSettings?>
    suspend fun getSettings(): PrayerSettings?
    suspend fun saveSettings(settings: PrayerSettings)

    fun observeLogsForDate(date: LocalDate): Flow<List<PrayerLog>>
    fun observeLogsForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<PrayerLog>>
    suspend fun upsertLog(log: PrayerLog)

    /**
     * Creates the row if it does not exist; this is useful when the user marks a
     * calculated prayer before a schedule persistence pass has created its row.
     */
    suspend fun setLogStatus(
        date: LocalDate,
        prayerType: PrayerType,
        status: PrayerLogStatus,
        scheduledAt: Instant? = null,
        completedAt: Instant? = null,
        note: String? = null,
    )

    suspend fun deleteLog(log: PrayerLog)
}

interface TaskRepository {
    fun observeTasksForDate(date: LocalDate): Flow<List<Task>>
    fun observeTasksForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<Task>>
    fun observeTask(id: String): Flow<Task?>
    suspend fun getTask(id: String): Task?
    suspend fun upsertTask(task: Task)
    suspend fun setTaskStatus(id: String, status: TaskStatus, completedAt: Instant? = null): Boolean
    suspend fun moveTaskToDate(id: String, date: LocalDate): Boolean
    suspend fun deleteTask(task: Task)

    fun observeTaskCategories(includeArchived: Boolean = false): Flow<List<TaskCategory>>
    suspend fun upsertTaskCategory(category: TaskCategory)
    suspend fun setTaskCategoryArchived(id: String, archived: Boolean): Boolean
    suspend fun deleteTaskCategory(category: TaskCategory)
}

interface HabitRepository {
    fun observeHabits(includeArchived: Boolean = false): Flow<List<Habit>>
    suspend fun getHabit(id: String): Habit?
    suspend fun upsertHabit(habit: Habit)
    suspend fun setHabitArchived(id: String, archived: Boolean): Boolean
    suspend fun deleteHabit(habit: Habit)

    fun observeHabitLogsForDate(date: LocalDate): Flow<List<HabitLog>>
    fun observeHabitLogs(
        habitId: String,
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<HabitLog>>

    /**
     * There can be exactly one log per habit and local date.  Calling this method
     * replaces the same day's value instead of adding a duplicate.
     */
    suspend fun upsertHabitLog(log: HabitLog)
    suspend fun getHabitLog(habitId: String, date: LocalDate): HabitLog?
    suspend fun deleteHabitLog(log: HabitLog)
}

interface WorkoutRepository {
    fun observeWorkouts(
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<Workout>>

    fun observeUpcomingWorkouts(fromInclusive: Instant): Flow<List<Workout>>
    suspend fun getWorkout(id: String): Workout?
    suspend fun upsertWorkout(workout: Workout)
    suspend fun setWorkoutStatus(
        id: String,
        status: WorkoutStatus,
        completedAt: Instant? = null,
    ): Boolean

    suspend fun deleteWorkout(workout: Workout)
}

interface LearningRepository {
    fun observeProjects(includeArchived: Boolean = false): Flow<List<LearningProject>>
    suspend fun getProject(id: String): LearningProject?
    suspend fun upsertProject(project: LearningProject)
    suspend fun setProjectStatus(id: String, status: LearningProjectStatus): Boolean
    suspend fun deleteProject(project: LearningProject)

    fun observeSessionsForProject(projectId: String): Flow<List<LearningSession>>
    fun observeSessions(
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<LearningSession>>

    suspend fun upsertSession(session: LearningSession)
    suspend fun deleteSession(session: LearningSession)
}

interface FinanceRepository {
    fun observeCategories(includeArchived: Boolean = false): Flow<List<FinanceCategory>>
    suspend fun getCategory(id: String): FinanceCategory?
    suspend fun upsertCategory(category: FinanceCategory)
    suspend fun setCategoryArchived(id: String, archived: Boolean): Boolean
    suspend fun deleteCategory(category: FinanceCategory)

    fun observeTransactions(
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<FinanceTransaction>>

    fun observeTransactionsForCategory(
        categoryId: String,
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<FinanceTransaction>>

    suspend fun getTransaction(id: String): FinanceTransaction?
    suspend fun upsertTransaction(transaction: FinanceTransaction)
    suspend fun deleteTransaction(transaction: FinanceTransaction)

    fun observeBudgets(period: YearMonth): Flow<List<Budget>>
    suspend fun getBudget(period: YearMonth, categoryId: String?): Budget?
    suspend fun upsertBudget(budget: Budget)
    suspend fun deleteBudget(budget: Budget)
}

interface GoalsRepository {
    fun observeGoals(includeArchived: Boolean = false): Flow<List<Goal>>
    suspend fun getGoal(id: String): Goal?
    suspend fun upsertGoal(goal: Goal)
    suspend fun deleteGoal(goal: Goal)

    fun observePlannedPurchases(includeCompleted: Boolean = false): Flow<List<PlannedPurchase>>
    suspend fun getPlannedPurchase(id: String): PlannedPurchase?
    suspend fun upsertPlannedPurchase(purchase: PlannedPurchase)
    suspend fun deletePlannedPurchase(purchase: PlannedPurchase)

    /**
     * This is intentionally an explicit command; merely marking a purchase as
     * bought never creates a finance transaction.
     */
    suspend fun convertPurchaseToExpense(
        purchaseId: String,
        expense: FinanceTransaction,
        purchasedAt: Instant = Instant.now(),
    ): Boolean
}
