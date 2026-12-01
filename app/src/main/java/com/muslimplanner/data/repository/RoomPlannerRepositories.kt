package com.muslimplanner.data.repository

import androidx.room.withTransaction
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
import com.muslimplanner.domain.model.Budget
import com.muslimplanner.domain.model.FinanceCategory
import com.muslimplanner.domain.model.FinanceCategoryType
import com.muslimplanner.domain.model.FinanceTransaction
import com.muslimplanner.domain.model.FinanceTransactionType
import com.muslimplanner.domain.model.Goal
import com.muslimplanner.domain.model.Habit
import com.muslimplanner.domain.model.HabitLog
import com.muslimplanner.domain.model.LearningProject
import com.muslimplanner.domain.model.LearningProjectStatus
import com.muslimplanner.domain.model.LearningSession
import com.muslimplanner.domain.model.LocalIds
import com.muslimplanner.domain.model.LocalPrayerSettings
import com.muslimplanner.domain.model.PlannedPurchase
import com.muslimplanner.domain.model.PlannedPurchaseStatus
import com.muslimplanner.domain.model.PrayerLog
import com.muslimplanner.domain.model.PrayerLogStatus
import com.muslimplanner.domain.model.PrayerSettings
import com.muslimplanner.domain.model.PrayerType
import com.muslimplanner.domain.model.Task
import com.muslimplanner.domain.model.TaskCategory
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.domain.model.Workout
import com.muslimplanner.domain.model.WorkoutStatus
import com.muslimplanner.domain.repository.FinanceRepository
import com.muslimplanner.domain.repository.GoalsRepository
import com.muslimplanner.domain.repository.HabitRepository
import com.muslimplanner.domain.repository.LearningRepository
import com.muslimplanner.domain.repository.PrayerRepository
import com.muslimplanner.domain.repository.TaskRepository
import com.muslimplanner.domain.repository.WorkoutRepository
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomPrayerRepository @Inject constructor(
    private val settingsDao: PrayerSettingsDao,
    private val logDao: PrayerLogDao,
) : PrayerRepository {
    override fun observeSettings(): Flow<PrayerSettings?> =
        settingsDao.observeById(LocalPrayerSettings.ID).map { it?.toDomain() }

    override suspend fun getSettings(): PrayerSettings? =
        settingsDao.getById(LocalPrayerSettings.ID)?.toDomain()

    override suspend fun saveSettings(settings: PrayerSettings) {
        val existing = settingsDao.getById(LocalPrayerSettings.ID)
        val now = Instant.now()
        val normalized = settings.copy(
            id = LocalPrayerSettings.ID,
            createdAt = existing?.createdAt ?: settings.createdAt,
            updatedAt = now,
        )
        RepositoryValidation.prayerSettings(normalized)
        settingsDao.upsert(normalized.toEntity())
    }

    override fun observeLogsForDate(date: LocalDate): Flow<List<PrayerLog>> =
        logDao.observeForDate(date).map { logs -> logs.map { it.toDomain() } }

    override fun observeLogsForDateRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<PrayerLog>> {
        requireDateRange(startDate, endDate)
        return logDao.observeForDateRange(startDate, endDate)
            .map { logs -> logs.map { it.toDomain() } }
    }

    override suspend fun upsertLog(log: PrayerLog) {
        val existing = logDao.getByDateAndType(log.date, log.prayerType)
        val now = Instant.now()
        val normalized = log.copy(
            id = existing?.id ?: log.id,
            completedAt = if (log.status == PrayerLogStatus.COMPLETED) {
                log.completedAt ?: existing?.completedAt ?: now
            } else {
                log.completedAt
            },
            createdAt = existing?.createdAt ?: log.createdAt,
            updatedAt = now,
        )
        RepositoryValidation.prayerLog(normalized)
        logDao.upsert(normalized.toEntity())
    }

    override suspend fun setLogStatus(
        date: LocalDate,
        prayerType: PrayerType,
        status: PrayerLogStatus,
        scheduledAt: Instant?,
        completedAt: Instant?,
        note: String?,
    ) {
        val existing = logDao.getByDateAndType(date, prayerType)
        val now = Instant.now()
        val normalized = PrayerLog(
            id = existing?.id ?: LocalIds.new(),
            date = date,
            prayerType = prayerType,
            scheduledAt = scheduledAt ?: existing?.scheduledAt,
            completedAt = if (status == PrayerLogStatus.COMPLETED) {
                completedAt ?: now
            } else {
                completedAt
            },
            status = status,
            note = note ?: existing?.note,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        RepositoryValidation.prayerLog(normalized)
        logDao.upsert(normalized.toEntity())
    }

    override suspend fun deleteLog(log: PrayerLog) {
        logDao.delete(log.toEntity())
    }
}

@Singleton
class RoomTaskRepository @Inject constructor(
    private val taskDao: TaskDao,
    private val categoryDao: TaskCategoryDao,
) : TaskRepository {
    override fun observeTasksForDate(date: LocalDate): Flow<List<Task>> =
        taskDao.observeForDate(date).map { tasks -> tasks.map { it.toDomain() } }

    override fun observeTasksForDateRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<Task>> {
        requireDateRange(startDate, endDate)
        return taskDao.observeForDateRange(startDate, endDate)
            .map { tasks -> tasks.map { it.toDomain() } }
    }

    override fun observeTask(id: String): Flow<Task?> =
        taskDao.observeById(id).map { it?.toDomain() }

    override suspend fun getTask(id: String): Task? = taskDao.getById(id)?.toDomain()

    override suspend fun upsertTask(task: Task) {
        task.categoryId?.let { categoryId ->
            require(categoryDao.getById(categoryId) != null) {
                "Task category does not exist."
            }
        }
        val existing = taskDao.getById(task.id)
        val now = Instant.now()
        val normalized = task.copy(
            completedAt = if (task.status == TaskStatus.COMPLETED) {
                task.completedAt ?: existing?.completedAt ?: now
            } else {
                task.completedAt
            },
            createdAt = existing?.createdAt ?: task.createdAt,
            updatedAt = now,
        )
        RepositoryValidation.task(normalized)
        taskDao.upsert(normalized.toEntity())
    }

    override suspend fun setTaskStatus(
        id: String,
        status: TaskStatus,
        completedAt: Instant?,
    ): Boolean {
        val finishedAt = if (status == TaskStatus.COMPLETED) completedAt ?: Instant.now() else completedAt
        return taskDao.updateStatus(id, status, finishedAt, Instant.now()) > 0
    }

    override suspend fun moveTaskToDate(id: String, date: LocalDate): Boolean =
        taskDao.moveToDate(id, date, Instant.now()) > 0

    override suspend fun deleteTask(task: Task) {
        taskDao.delete(task.toEntity())
    }

    override fun observeTaskCategories(includeArchived: Boolean): Flow<List<TaskCategory>> =
        (if (includeArchived) categoryDao.observeAll() else categoryDao.observeActive())
            .map { categories -> categories.map { it.toDomain() } }

    override suspend fun upsertTaskCategory(category: TaskCategory) {
        RepositoryValidation.categoryName(category.name)
        val existing = categoryDao.getById(category.id)
        categoryDao.upsert(
            category.copy(
                createdAt = existing?.createdAt ?: category.createdAt,
                updatedAt = Instant.now(),
            ).toEntity(),
        )
    }

    override suspend fun setTaskCategoryArchived(id: String, archived: Boolean): Boolean =
        categoryDao.setArchived(id, archived, Instant.now()) > 0

    override suspend fun deleteTaskCategory(category: TaskCategory) {
        categoryDao.delete(category.toEntity())
    }
}

@Singleton
class RoomHabitRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val habitLogDao: HabitLogDao,
) : HabitRepository {
    override fun observeHabits(includeArchived: Boolean): Flow<List<Habit>> =
        (if (includeArchived) habitDao.observeAll() else habitDao.observeActive())
            .map { habits -> habits.map { it.toDomain() } }

    override suspend fun getHabit(id: String): Habit? = habitDao.getById(id)?.toDomain()

    override suspend fun upsertHabit(habit: Habit) {
        RepositoryValidation.habit(habit)
        val existing = habitDao.getById(habit.id)
        habitDao.upsert(
            habit.copy(
                createdAt = existing?.createdAt ?: habit.createdAt,
                updatedAt = Instant.now(),
            ).toEntity(),
        )
    }

    override suspend fun setHabitArchived(id: String, archived: Boolean): Boolean =
        habitDao.setArchived(id, archived, Instant.now()) > 0

    override suspend fun deleteHabit(habit: Habit) {
        habitDao.delete(habit.toEntity())
    }

    override fun observeHabitLogsForDate(date: LocalDate): Flow<List<HabitLog>> =
        habitLogDao.observeForDate(date).map { logs -> logs.map { it.toDomain() } }

    override fun observeHabitLogs(
        habitId: String,
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<HabitLog>> {
        requireDateRange(startDate, endDate)
        return habitLogDao.observeForHabitDateRange(habitId, startDate, endDate)
            .map { logs -> logs.map { it.toDomain() } }
    }

    override suspend fun upsertHabitLog(log: HabitLog) {
        val habit = habitDao.getById(log.habitId)
        require(habit != null) { "Habit log references a habit that does not exist." }
        require(!habit.isArchived) { "New entries cannot be added to an archived habit." }
        val existing = habitLogDao.getByHabitAndDate(log.habitId, log.date)
        val now = Instant.now()
        val normalized = log.copy(
            id = existing?.id ?: log.id,
            completedAt = if (log.isCompleted) {
                log.completedAt ?: existing?.completedAt ?: now
            } else {
                log.completedAt
            },
            createdAt = existing?.createdAt ?: log.createdAt,
            updatedAt = now,
        )
        RepositoryValidation.habitLog(normalized)
        habitLogDao.upsert(normalized.toEntity())
    }

    override suspend fun getHabitLog(habitId: String, date: LocalDate): HabitLog? =
        habitLogDao.getByHabitAndDate(habitId, date)?.toDomain()

    override suspend fun deleteHabitLog(log: HabitLog) {
        habitLogDao.delete(log.toEntity())
    }
}

@Singleton
class RoomWorkoutRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
) : WorkoutRepository {
    override fun observeWorkouts(
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<Workout>> {
        requireInstantRange(startInclusive, endInclusive)
        return workoutDao.observeForRange(startInclusive, endInclusive)
            .map { workouts -> workouts.map { it.toDomain() } }
    }

    override fun observeUpcomingWorkouts(fromInclusive: Instant): Flow<List<Workout>> =
        workoutDao.observeFromWithStatus(fromInclusive, WorkoutStatus.PLANNED)
            .map { workouts -> workouts.map { it.toDomain() } }

    override suspend fun getWorkout(id: String): Workout? = workoutDao.getById(id)?.toDomain()

    override suspend fun upsertWorkout(workout: Workout) {
        val existing = workoutDao.getById(workout.id)
        val now = Instant.now()
        val normalized = workout.copy(
            completedAt = if (workout.status == WorkoutStatus.COMPLETED) {
                workout.completedAt ?: existing?.completedAt ?: now
            } else {
                workout.completedAt
            },
            createdAt = existing?.createdAt ?: workout.createdAt,
            updatedAt = now,
        )
        RepositoryValidation.workout(normalized)
        workoutDao.upsert(normalized.toEntity())
    }

    override suspend fun setWorkoutStatus(
        id: String,
        status: WorkoutStatus,
        completedAt: Instant?,
    ): Boolean {
        val finishedAt = if (status == WorkoutStatus.COMPLETED) completedAt ?: Instant.now() else completedAt
        return workoutDao.updateStatus(id, status, finishedAt, Instant.now()) > 0
    }

    override suspend fun deleteWorkout(workout: Workout) {
        workoutDao.delete(workout.toEntity())
    }
}

@Singleton
class RoomLearningRepository @Inject constructor(
    private val projectDao: LearningProjectDao,
    private val sessionDao: LearningSessionDao,
) : LearningRepository {
    override fun observeProjects(includeArchived: Boolean): Flow<List<LearningProject>> =
        (if (includeArchived) projectDao.observeAll() else projectDao.observeVisible())
            .map { projects -> projects.map { it.toDomain() } }

    override suspend fun getProject(id: String): LearningProject? = projectDao.getById(id)?.toDomain()

    override suspend fun upsertProject(project: LearningProject) {
        RepositoryValidation.learningProject(project)
        val existing = projectDao.getById(project.id)
        projectDao.upsert(
            project.copy(
                createdAt = existing?.createdAt ?: project.createdAt,
                updatedAt = Instant.now(),
            ).toEntity(),
        )
    }

    override suspend fun setProjectStatus(
        id: String,
        status: LearningProjectStatus,
    ): Boolean = projectDao.updateStatus(id, status, Instant.now()) > 0

    override suspend fun deleteProject(project: LearningProject) {
        projectDao.delete(project.toEntity())
    }

    override fun observeSessionsForProject(projectId: String): Flow<List<LearningSession>> =
        sessionDao.observeForProject(projectId).map { sessions -> sessions.map { it.toDomain() } }

    override fun observeSessions(
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<LearningSession>> {
        requireInstantRange(startInclusive, endInclusive)
        return sessionDao.observeForRange(startInclusive, endInclusive)
            .map { sessions -> sessions.map { it.toDomain() } }
    }

    override suspend fun upsertSession(session: LearningSession) {
        RepositoryValidation.learningSession(session)
        val project = projectDao.getById(session.projectId)
        require(project != null) { "Learning session references a project that does not exist." }
        require(project.status != LearningProjectStatus.ARCHIVED) {
            "New sessions cannot be added to an archived learning project."
        }
        sessionDao.upsert(session.copy(updatedAt = Instant.now()).toEntity())
    }

    override suspend fun deleteSession(session: LearningSession) {
        sessionDao.delete(session.toEntity())
    }
}

@Singleton
class RoomFinanceRepository @Inject constructor(
    private val categoryDao: FinanceCategoryDao,
    private val transactionDao: FinanceTransactionDao,
    private val budgetDao: BudgetDao,
) : FinanceRepository {
    override fun observeCategories(includeArchived: Boolean): Flow<List<FinanceCategory>> =
        (if (includeArchived) categoryDao.observeAll() else categoryDao.observeActive())
            .map { categories -> categories.map { it.toDomain() } }

    override suspend fun getCategory(id: String): FinanceCategory? = categoryDao.getById(id)?.toDomain()

    override suspend fun upsertCategory(category: FinanceCategory) {
        RepositoryValidation.categoryName(category.name)
        val existing = categoryDao.getById(category.id)
        categoryDao.upsert(
            category.copy(
                createdAt = existing?.createdAt ?: category.createdAt,
                updatedAt = Instant.now(),
            ).toEntity(),
        )
    }

    override suspend fun setCategoryArchived(id: String, archived: Boolean): Boolean =
        categoryDao.setArchived(id, archived, Instant.now()) > 0

    override suspend fun deleteCategory(category: FinanceCategory) {
        categoryDao.delete(category.toEntity())
    }

    override fun observeTransactions(
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<FinanceTransaction>> {
        requireInstantRange(startInclusive, endInclusive)
        return transactionDao.observeForRange(startInclusive, endInclusive)
            .map { transactions -> transactions.map { it.toDomain() } }
    }

    override fun observeTransactionsForCategory(
        categoryId: String,
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<FinanceTransaction>> {
        require(categoryId.isNotBlank()) { "Category ID must not be blank." }
        requireInstantRange(startInclusive, endInclusive)
        return transactionDao.observeForCategoryAndRange(categoryId, startInclusive, endInclusive)
            .map { transactions -> transactions.map { it.toDomain() } }
    }

    override suspend fun getTransaction(id: String): FinanceTransaction? =
        transactionDao.getById(id)?.toDomain()

    override suspend fun upsertTransaction(transaction: FinanceTransaction) {
        val normalized = transaction.normalizedCurrency()
        RepositoryValidation.financeTransaction(normalized)
        val existing = transactionDao.getById(normalized.id)
        requireFinanceCategoryCompatible(
            categoryDao = categoryDao,
            transaction = normalized,
            allowArchivedReference = existing?.categoryId == normalized.categoryId,
        )
        transactionDao.upsert(
            normalized.copy(
                createdAt = existing?.createdAt ?: normalized.createdAt,
                updatedAt = Instant.now(),
            ).toEntity(),
        )
    }

    override suspend fun deleteTransaction(transaction: FinanceTransaction) {
        transactionDao.delete(transaction.toEntity())
    }

    override fun observeBudgets(period: YearMonth): Flow<List<Budget>> =
        budgetDao.observeForPeriod(period).map { budgets -> budgets.map { it.toDomain() } }

    override suspend fun getBudget(period: YearMonth, categoryId: String?): Budget? =
        budgetDao.getByPeriodAndScope(period, BudgetScope.keyFor(categoryId))?.toDomain()

    override suspend fun upsertBudget(budget: Budget) {
        val normalized = budget.normalizedCurrency()
        RepositoryValidation.budget(normalized)
        val existing = budgetDao.getByPeriodAndScope(
            normalized.period,
            BudgetScope.keyFor(normalized.categoryId),
        )
        budget.categoryId?.let { categoryId ->
            val category = categoryDao.getById(categoryId)
            require(category != null) { "Budget category does not exist." }
            require(!category.isArchived || existing?.categoryId == categoryId) {
                "An archived category cannot receive a new budget."
            }
            require(category.type != FinanceCategoryType.INCOME) {
                "A budget must reference an expense-capable category."
            }
        }
        budgetDao.upsert(
            normalized.copy(
                id = existing?.id ?: normalized.id,
                createdAt = existing?.createdAt ?: normalized.createdAt,
                updatedAt = Instant.now(),
            ).toEntity(),
        )
    }

    override suspend fun deleteBudget(budget: Budget) {
        budgetDao.delete(budget.toEntity())
    }
}

@Singleton
class RoomGoalsRepository @Inject constructor(
    private val database: PlannerDatabase,
    private val goalDao: GoalDao,
    private val purchaseDao: PlannedPurchaseDao,
    private val transactionDao: FinanceTransactionDao,
    private val categoryDao: FinanceCategoryDao,
) : GoalsRepository {
    override fun observeGoals(includeArchived: Boolean): Flow<List<Goal>> =
        (if (includeArchived) goalDao.observeAll() else goalDao.observeVisible())
            .map { goals -> goals.map { it.toDomain() } }

    override suspend fun getGoal(id: String): Goal? = goalDao.getById(id)?.toDomain()

    override suspend fun upsertGoal(goal: Goal) {
        val existing = goalDao.getById(goal.id)
        val now = Instant.now()
        val normalized = goal.copy(
            completedAt = if (goal.status == com.muslimplanner.domain.model.GoalStatus.COMPLETED) {
                goal.completedAt ?: existing?.completedAt ?: now
            } else {
                goal.completedAt
            },
            createdAt = existing?.createdAt ?: goal.createdAt,
            updatedAt = now,
        )
        RepositoryValidation.goal(normalized)
        goalDao.upsert(normalized.toEntity())
    }

    override suspend fun deleteGoal(goal: Goal) {
        goalDao.delete(goal.toEntity())
    }

    override fun observePlannedPurchases(includeCompleted: Boolean): Flow<List<PlannedPurchase>> =
        (if (includeCompleted) purchaseDao.observeAll() else purchaseDao.observePending())
            .map { purchases -> purchases.map { it.toDomain() } }

    override suspend fun getPlannedPurchase(id: String): PlannedPurchase? =
        purchaseDao.getById(id)?.toDomain()

    override suspend fun upsertPlannedPurchase(purchase: PlannedPurchase) {
        val normalized = purchase.normalizedCurrency()
        normalized.convertedTransactionId?.let { transactionId ->
            require(transactionDao.getById(transactionId) != null) {
                "Planned purchase references a transaction that does not exist."
            }
        }
        val existing = purchaseDao.getById(normalized.id)
        val now = Instant.now()
        val persisted = normalized.copy(
            purchasedAt = if (normalized.status == PlannedPurchaseStatus.PURCHASED) {
                normalized.purchasedAt ?: existing?.purchasedAt ?: now
            } else {
                normalized.purchasedAt
            },
            createdAt = existing?.createdAt ?: normalized.createdAt,
            updatedAt = now,
        )
        RepositoryValidation.plannedPurchase(persisted)
        purchaseDao.upsert(persisted.toEntity())
    }

    override suspend fun deletePlannedPurchase(purchase: PlannedPurchase) {
        purchaseDao.delete(purchase.toEntity())
    }

    override suspend fun convertPurchaseToExpense(
        purchaseId: String,
        expense: FinanceTransaction,
        purchasedAt: Instant,
    ): Boolean = database.withTransaction {
        require(purchaseId.isNotBlank()) { "Purchase ID must not be blank." }
        require(expense.type == FinanceTransactionType.EXPENSE) {
            "Only an expense can be created from a planned purchase."
        }

        val purchase = purchaseDao.getById(purchaseId) ?: return@withTransaction false
        if (purchase.convertedTransactionId != null) return@withTransaction false

        val normalizedExpense = expense.normalizedCurrency()
        RepositoryValidation.financeTransaction(normalizedExpense)
        require(transactionDao.getById(normalizedExpense.id) == null) {
            "The generated expense ID already exists."
        }
        requireFinanceCategoryCompatible(categoryDao, normalizedExpense)

        val now = Instant.now()
        transactionDao.upsert(
            normalizedExpense.copy(
                createdAt = now,
                updatedAt = now,
            ).toEntity(),
        )
        purchaseDao.upsert(
            purchase.copy(
                status = PlannedPurchaseStatus.PURCHASED,
                convertedTransactionId = normalizedExpense.id,
                purchasedAt = purchasedAt,
                updatedAt = now,
            ),
        )
        true
    }
}

private suspend fun requireFinanceCategoryCompatible(
    categoryDao: FinanceCategoryDao,
    transaction: FinanceTransaction,
    allowArchivedReference: Boolean = false,
) {
    val categoryId = transaction.categoryId ?: return
    val category = categoryDao.getById(categoryId)
    require(category != null) { "Transaction category does not exist." }
    require(!category.isArchived || allowArchivedReference) {
        "An archived category cannot receive a new transaction."
    }
    val categoryAcceptsType = category.type == FinanceCategoryType.BOTH ||
        (category.type == FinanceCategoryType.EXPENSE &&
            transaction.type == FinanceTransactionType.EXPENSE) ||
        (category.type == FinanceCategoryType.INCOME &&
            transaction.type == FinanceTransactionType.INCOME)
    require(categoryAcceptsType) { "Transaction type does not match the selected category." }
}

private fun FinanceTransaction.normalizedCurrency(): FinanceTransaction =
    copy(currencyCode = RepositoryValidation.normalizedCurrency(currencyCode))

private fun Budget.normalizedCurrency(): Budget =
    copy(currencyCode = RepositoryValidation.normalizedCurrency(currencyCode))

private fun PlannedPurchase.normalizedCurrency(): PlannedPurchase =
    copy(currencyCode = RepositoryValidation.normalizedCurrency(currencyCode))

private fun requireDateRange(startDate: LocalDate, endDate: LocalDate) {
    require(startDate <= endDate) { "Start date must be on or before end date." }
}

private fun requireInstantRange(startInclusive: Instant, endInclusive: Instant) {
    require(startInclusive <= endInclusive) { "Start instant must be on or before end instant." }
}
