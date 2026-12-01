package com.muslimplanner.feature.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muslimplanner.domain.model.Habit
import com.muslimplanner.domain.model.HabitLog
import com.muslimplanner.domain.model.HabitType
import com.muslimplanner.domain.repository.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitProgress(
    val habit: Habit,
    val log: HabitLog?,
) {
    val completed: Boolean get() = log?.isCompleted == true
}

data class HabitsUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val habits: List<HabitProgress> = emptyList(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
) : ViewModel() {
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val mutableMessage = MutableStateFlow<String?>(null)

    private val logsForSelectedDate = selectedDate.flatMapLatest { date ->
        habitRepository.observeHabitLogsForDate(date)
    }

    val message: StateFlow<String?> = mutableMessage
    val uiState: StateFlow<HabitsUiState> = combine(
        selectedDate,
        habitRepository.observeHabits(),
        logsForSelectedDate,
    ) { date, habits, logs ->
        val logsByHabit = logs.associateBy(HabitLog::habitId)
        HabitsUiState(
            selectedDate = date,
            habits = habits.map { habit -> HabitProgress(habit, logsByHabit[habit.id]) },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitsUiState(),
    )

    fun selectPreviousDate() {
        selectedDate.value = selectedDate.value.minusDays(1)
    }

    fun selectNextDate() {
        selectedDate.value = selectedDate.value.plusDays(1)
    }

    fun saveHabit(existing: Habit? = null, title: String, description: String) {
        val normalizedTitle = title.trim()
        if (normalizedTitle.isBlank()) {
            mutableMessage.value = "Укажите название привычки."
            return
        }
        viewModelScope.launch {
            try {
                val habit = existing?.copy(
                    title = normalizedTitle,
                    description = description.trim().ifBlank { null },
                ) ?: Habit(
                    title = normalizedTitle,
                    description = description.trim().ifBlank { null },
                    type = HabitType.BINARY,
                )
                habitRepository.upsertHabit(habit)
            } catch (_: IllegalArgumentException) {
                mutableMessage.value = "Не удалось сохранить привычку. Проверьте заполненные поля."
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось сохранить привычку. Попробуйте ещё раз."
            }
        }
    }

    fun toggleHabit(progress: HabitProgress) {
        viewModelScope.launch {
            try {
                val existing = habitRepository.getHabitLog(progress.habit.id, selectedDate.value)
                val completed = existing?.isCompleted != true
                habitRepository.upsertHabitLog(
                    HabitLog(
                        id = existing?.id ?: com.muslimplanner.domain.model.LocalIds.new(),
                        habitId = progress.habit.id,
                        date = selectedDate.value,
                        value = existing?.value,
                        isCompleted = completed,
                        completedAt = if (completed) Instant.now() else null,
                        note = existing?.note,
                        createdAt = existing?.createdAt ?: Instant.now(),
                        updatedAt = Instant.now(),
                    ),
                )
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось обновить отметку привычки."
            }
        }
    }

    fun archiveHabit(habit: Habit) {
        viewModelScope.launch {
            try {
                habitRepository.setHabitArchived(habit.id, true)
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось убрать привычку из списка."
            }
        }
    }

    fun dismissMessage() {
        mutableMessage.value = null
    }
}
