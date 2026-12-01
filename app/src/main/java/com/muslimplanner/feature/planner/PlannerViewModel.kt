package com.muslimplanner.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muslimplanner.domain.model.Task
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlannerUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val tasks: List<Task> = emptyList(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlannerViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
) : ViewModel() {
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val mutableMessage = MutableStateFlow<String?>(null)

    val message: StateFlow<String?> = mutableMessage
    val uiState: StateFlow<PlannerUiState> = selectedDate
        .flatMapLatest { date ->
            taskRepository.observeTasksForDate(date).map { tasks ->
                PlannerUiState(selectedDate = date, tasks = tasks)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlannerUiState(),
        )

    fun selectPreviousDate() {
        selectedDate.value = selectedDate.value.minusDays(1)
    }

    fun selectNextDate() {
        selectedDate.value = selectedDate.value.plusDays(1)
    }

    fun saveTask(
        existing: Task? = null,
        title: String,
        description: String,
    ) {
        val normalizedTitle = title.trim()
        if (normalizedTitle.isBlank()) {
            mutableMessage.value = "Укажите название задачи."
            return
        }
        viewModelScope.launch {
            try {
                val task = existing?.copy(
                    title = normalizedTitle,
                    description = description.trim().ifBlank { null },
                    plannedDate = selectedDate.value,
                ) ?: Task(
                    title = normalizedTitle,
                    description = description.trim().ifBlank { null },
                    plannedDate = selectedDate.value,
                )
                taskRepository.upsertTask(task)
            } catch (_: IllegalArgumentException) {
                mutableMessage.value = "Не удалось сохранить задачу. Проверьте заполненные поля."
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось сохранить задачу. Попробуйте ещё раз."
            }
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            try {
                val completed = task.status != TaskStatus.COMPLETED
                taskRepository.setTaskStatus(
                    id = task.id,
                    status = if (completed) TaskStatus.COMPLETED else TaskStatus.TODO,
                    completedAt = if (completed) Instant.now() else null,
                )
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось обновить задачу."
            }
        }
    }

    fun moveTaskToSelectedDate(task: Task) {
        viewModelScope.launch {
            try {
                taskRepository.moveTaskToDate(task.id, selectedDate.value)
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось перенести задачу."
            }
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            try {
                taskRepository.deleteTask(task)
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось удалить задачу."
            }
        }
    }

    fun dismissMessage() {
        mutableMessage.value = null
    }
}
