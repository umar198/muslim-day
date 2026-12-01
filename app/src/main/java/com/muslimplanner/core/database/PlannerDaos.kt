package com.muslimplanner.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.muslimplanner.domain.model.PrayerLogStatus
import com.muslimplanner.domain.model.PrayerType
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.domain.model.WorkoutStatus
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerSettingsDao {
    @Query("SELECT * FROM prayer_settings WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<PrayerSettingsEntity?>

    @Query("SELECT * FROM prayer_settings WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PrayerSettingsEntity?

    @Upsert
    suspend fun upsert(entity: PrayerSettingsEntity)

    @Query("SELECT * FROM prayer_settings")
    suspend fun allForBackup(): List<PrayerSettingsEntity>
}

@Dao
interface PrayerLogDao {
    @Query(
        """
        SELECT * FROM prayer_logs
        WHERE date = :date
        ORDER BY CASE prayer_type
            WHEN 'FAJR' THEN 1
            WHEN 'DHUHR' THEN 2
            WHEN 'ASR' THEN 3
            WHEN 'MAGHRIB' THEN 4
            WHEN 'ISHA' THEN 5
            ELSE 6
        END
        """,
    )
    fun observeForDate(date: LocalDate): Flow<List<PrayerLogEntity>>

    @Query(
        """
        SELECT * FROM prayer_logs
        WHERE date BETWEEN :startDate AND :endDate
        ORDER BY date ASC, scheduled_at ASC
        """,
    )
    fun observeForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE date = :date AND prayer_type = :prayerType LIMIT 1")
    suspend fun getByDateAndType(date: LocalDate, prayerType: PrayerType): PrayerLogEntity?

    @Upsert
    suspend fun upsert(entity: PrayerLogEntity)

    @Query(
        """
        UPDATE prayer_logs
        SET status = :status, completed_at = :completedAt, updated_at = :updatedAt
        WHERE date = :date AND prayer_type = :prayerType
        """,
    )
    suspend fun updateStatus(
        date: LocalDate,
        prayerType: PrayerType,
        status: PrayerLogStatus,
        completedAt: Instant?,
        updatedAt: Instant,
    ): Int

    @Delete
    suspend fun delete(entity: PrayerLogEntity)

    @Query("SELECT * FROM prayer_logs")
    suspend fun allForBackup(): List<PrayerLogEntity>
}

@Dao
interface TaskCategoryDao {
    @Query("SELECT * FROM task_categories ORDER BY is_archived ASC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TaskCategoryEntity>>

    @Query(
        """
        SELECT * FROM task_categories
        WHERE is_archived = 0
        ORDER BY name COLLATE NOCASE ASC
        """,
    )
    fun observeActive(): Flow<List<TaskCategoryEntity>>

    @Query("SELECT * FROM task_categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskCategoryEntity?

    @Upsert
    suspend fun upsert(entity: TaskCategoryEntity)

    @Query("UPDATE task_categories SET is_archived = :isArchived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, isArchived: Boolean, updatedAt: Instant): Int

    @Delete
    suspend fun delete(entity: TaskCategoryEntity)

    @Query("SELECT * FROM task_categories")
    suspend fun allForBackup(): List<TaskCategoryEntity>
}

@Dao
interface TaskDao {
    @Query(
        """
        SELECT * FROM tasks
        WHERE planned_date = :date
        ORDER BY start_time ASC, created_at ASC
        """,
    )
    fun observeForDate(date: LocalDate): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE planned_date BETWEEN :startDate AND :endDate
        ORDER BY planned_date ASC, start_time ASC, created_at ASC
        """,
    )
    fun observeForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Upsert
    suspend fun upsert(entity: TaskEntity)

    @Query(
        """
        UPDATE tasks
        SET status = :status, completed_at = :completedAt, updated_at = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updateStatus(
        id: String,
        status: TaskStatus,
        completedAt: Instant?,
        updatedAt: Instant,
    ): Int

    @Query("UPDATE tasks SET planned_date = :date, updated_at = :updatedAt WHERE id = :id")
    suspend fun moveToDate(id: String, date: LocalDate, updatedAt: Instant): Int

    @Delete
    suspend fun delete(entity: TaskEntity)

    @Query("SELECT * FROM tasks")
    suspend fun allForBackup(): List<TaskEntity>
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY is_archived ASC, created_at ASC")
    fun observeAll(): Flow<List<HabitEntity>>

    @Query(
        """
        SELECT * FROM habits
        WHERE is_archived = 0
        ORDER BY created_at ASC
        """,
    )
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): HabitEntity?

    @Upsert
    suspend fun upsert(entity: HabitEntity)

    @Query("UPDATE habits SET is_archived = :isArchived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, isArchived: Boolean, updatedAt: Instant): Int

    @Delete
    suspend fun delete(entity: HabitEntity)

    @Query("SELECT * FROM habits")
    suspend fun allForBackup(): List<HabitEntity>
}

@Dao
interface HabitLogDao {
    @Query(
        """
        SELECT * FROM habit_logs
        WHERE date = :date
        ORDER BY completed_at ASC, created_at ASC
        """,
    )
    fun observeForDate(date: LocalDate): Flow<List<HabitLogEntity>>

    @Query(
        """
        SELECT * FROM habit_logs
        WHERE habit_id = :habitId AND date BETWEEN :startDate AND :endDate
        ORDER BY date ASC
        """,
    )
    fun observeForHabitDateRange(
        habitId: String,
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND date = :date LIMIT 1")
    suspend fun getByHabitAndDate(habitId: String, date: LocalDate): HabitLogEntity?

    @Upsert
    suspend fun upsert(entity: HabitLogEntity)

    @Delete
    suspend fun delete(entity: HabitLogEntity)

    @Query("SELECT * FROM habit_logs")
    suspend fun allForBackup(): List<HabitLogEntity>
}

@Dao
interface WorkoutDao {
    @Query(
        """
        SELECT * FROM workouts
        WHERE scheduled_at BETWEEN :startInclusive AND :endInclusive
        ORDER BY scheduled_at ASC
        """,
    )
    fun observeForRange(startInclusive: Instant, endInclusive: Instant): Flow<List<WorkoutEntity>>

    @Query(
        """
        SELECT * FROM workouts
        WHERE scheduled_at >= :fromInclusive AND status = :status
        ORDER BY scheduled_at ASC
        """,
    )
    fun observeFromWithStatus(
        fromInclusive: Instant,
        status: WorkoutStatus,
    ): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WorkoutEntity?

    @Upsert
    suspend fun upsert(entity: WorkoutEntity)

    @Query(
        """
        UPDATE workouts
        SET status = :status, completed_at = :completedAt, updated_at = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updateStatus(
        id: String,
        status: WorkoutStatus,
        completedAt: Instant?,
        updatedAt: Instant,
    ): Int

    @Delete
    suspend fun delete(entity: WorkoutEntity)

    @Query("SELECT * FROM workouts")
    suspend fun allForBackup(): List<WorkoutEntity>
}

@Dao
interface LearningProjectDao {
    @Query("SELECT * FROM learning_projects ORDER BY status ASC, start_date ASC, title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<LearningProjectEntity>>

    @Query(
        """
        SELECT * FROM learning_projects
        WHERE status != 'ARCHIVED'
        ORDER BY status ASC, start_date ASC, title COLLATE NOCASE ASC
        """,
    )
    fun observeVisible(): Flow<List<LearningProjectEntity>>

    @Query("SELECT * FROM learning_projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LearningProjectEntity?

    @Upsert
    suspend fun upsert(entity: LearningProjectEntity)

    @Query("UPDATE learning_projects SET status = :status, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateStatus(
        id: String,
        status: com.muslimplanner.domain.model.LearningProjectStatus,
        updatedAt: Instant,
    ): Int

    @Delete
    suspend fun delete(entity: LearningProjectEntity)

    @Query("SELECT * FROM learning_projects")
    suspend fun allForBackup(): List<LearningProjectEntity>
}

@Dao
interface LearningSessionDao {
    @Query(
        """
        SELECT * FROM learning_sessions
        WHERE project_id = :projectId
        ORDER BY occurred_at DESC
        """,
    )
    fun observeForProject(projectId: String): Flow<List<LearningSessionEntity>>

    @Query(
        """
        SELECT * FROM learning_sessions
        WHERE occurred_at BETWEEN :startInclusive AND :endInclusive
        ORDER BY occurred_at ASC
        """,
    )
    fun observeForRange(startInclusive: Instant, endInclusive: Instant): Flow<List<LearningSessionEntity>>

    @Upsert
    suspend fun upsert(entity: LearningSessionEntity)

    @Delete
    suspend fun delete(entity: LearningSessionEntity)

    @Query("SELECT * FROM learning_sessions")
    suspend fun allForBackup(): List<LearningSessionEntity>
}

@Dao
interface FinanceCategoryDao {
    @Query("SELECT * FROM finance_categories ORDER BY is_archived ASC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<FinanceCategoryEntity>>

    @Query(
        """
        SELECT * FROM finance_categories
        WHERE is_archived = 0
        ORDER BY name COLLATE NOCASE ASC
        """,
    )
    fun observeActive(): Flow<List<FinanceCategoryEntity>>

    @Query("SELECT * FROM finance_categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FinanceCategoryEntity?

    @Upsert
    suspend fun upsert(entity: FinanceCategoryEntity)

    @Query("UPDATE finance_categories SET is_archived = :isArchived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, isArchived: Boolean, updatedAt: Instant): Int

    @Delete
    suspend fun delete(entity: FinanceCategoryEntity)

    @Query("SELECT * FROM finance_categories")
    suspend fun allForBackup(): List<FinanceCategoryEntity>
}

@Dao
interface FinanceTransactionDao {
    @Query(
        """
        SELECT * FROM finance_transactions
        WHERE occurred_at BETWEEN :startInclusive AND :endInclusive
        ORDER BY occurred_at DESC, created_at DESC
        """,
    )
    fun observeForRange(
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<FinanceTransactionEntity>>

    @Query(
        """
        SELECT * FROM finance_transactions
        WHERE category_id = :categoryId
          AND occurred_at BETWEEN :startInclusive AND :endInclusive
        ORDER BY occurred_at DESC, created_at DESC
        """,
    )
    fun observeForCategoryAndRange(
        categoryId: String,
        startInclusive: Instant,
        endInclusive: Instant,
    ): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FinanceTransactionEntity?

    @Upsert
    suspend fun upsert(entity: FinanceTransactionEntity)

    @Delete
    suspend fun delete(entity: FinanceTransactionEntity)

    @Query("SELECT * FROM finance_transactions")
    suspend fun allForBackup(): List<FinanceTransactionEntity>
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE period = :period ORDER BY category_id ASC")
    fun observeForPeriod(period: YearMonth): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE period = :period AND scope_key = :scopeKey LIMIT 1")
    suspend fun getByPeriodAndScope(period: YearMonth, scopeKey: String): BudgetEntity?

    @Upsert
    suspend fun upsert(entity: BudgetEntity)

    @Delete
    suspend fun delete(entity: BudgetEntity)

    @Query("SELECT * FROM budgets")
    suspend fun allForBackup(): List<BudgetEntity>
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY status ASC, target_date ASC, created_at DESC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query(
        """
        SELECT * FROM goals
        WHERE status != 'ARCHIVED'
        ORDER BY target_date ASC, created_at DESC
        """,
    )
    fun observeVisible(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GoalEntity?

    @Upsert
    suspend fun upsert(entity: GoalEntity)

    @Delete
    suspend fun delete(entity: GoalEntity)

    @Query("SELECT * FROM goals")
    suspend fun allForBackup(): List<GoalEntity>
}

@Dao
interface PlannedPurchaseDao {
    @Query("SELECT * FROM planned_purchases ORDER BY status ASC, planned_date ASC, created_at DESC")
    fun observeAll(): Flow<List<PlannedPurchaseEntity>>

    @Query(
        """
        SELECT * FROM planned_purchases
        WHERE status IN ('PLANNED', 'DEFERRED')
        ORDER BY planned_date ASC, created_at DESC
        """,
    )
    fun observePending(): Flow<List<PlannedPurchaseEntity>>

    @Query("SELECT * FROM planned_purchases WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PlannedPurchaseEntity?

    @Upsert
    suspend fun upsert(entity: PlannedPurchaseEntity)

    @Delete
    suspend fun delete(entity: PlannedPurchaseEntity)

    @Query("SELECT * FROM planned_purchases")
    suspend fun allForBackup(): List<PlannedPurchaseEntity>
}
