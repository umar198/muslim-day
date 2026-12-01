package com.muslimplanner.feature.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muslimplanner.domain.model.LearningProject
import com.muslimplanner.domain.model.LearningProjectStatus
import com.muslimplanner.domain.model.LearningSession
import com.muslimplanner.domain.model.Workout
import com.muslimplanner.domain.model.WorkoutStatus
import com.muslimplanner.domain.model.WorkoutType
import com.muslimplanner.domain.repository.LearningRepository
import com.muslimplanner.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActivityUiState(
    val workouts: List<Workout> = emptyList(),
    val projects: List<LearningProject> = emptyList(),
    val learningMinutesThisWeek: Int = 0,
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val learningRepository: LearningRepository,
) : ViewModel() {
    private val mutableMessage = MutableStateFlow<String?>(null)
    private val zoneId = ZoneId.systemDefault()
    private val startOfWeek: Instant = LocalDate.now()
        .minusDays((LocalDate.now().dayOfWeek.value - 1).toLong())
        .atStartOfDay(zoneId)
        .toInstant()
    private val rangeStart: Instant = Instant.now().minusSeconds(30L * 24 * 60 * 60)
    private val rangeEnd: Instant = Instant.now().plusSeconds(180L * 24 * 60 * 60)

    val message: StateFlow<String?> = mutableMessage
    val uiState: StateFlow<ActivityUiState> = combine(
        workoutRepository.observeWorkouts(rangeStart, rangeEnd),
        learningRepository.observeProjects(),
        learningRepository.observeSessions(startOfWeek, rangeEnd),
    ) { workouts, projects, sessions ->
        ActivityUiState(
            workouts = workouts,
            projects = projects,
            learningMinutesThisWeek = sessions
                .filter { it.occurredAt <= Instant.now() }
                .sumOf(LearningSession::durationMinutes),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActivityUiState(),
    )

    fun saveWorkout(
        existing: Workout? = null,
        title: String,
        durationMinutes: String,
        workoutType: WorkoutType,
    ) {
        val normalizedTitle = title.trim()
        val duration = durationMinutes.trim().takeIf(String::isNotBlank)?.toIntOrNull()
        if (normalizedTitle.isBlank() || (durationMinutes.isNotBlank() && (duration == null || duration <= 0))) {
            mutableMessage.value = "Укажите название и корректную длительность тренировки."
            return
        }
        viewModelScope.launch {
            try {
                val workout = existing?.copy(
                    title = normalizedTitle,
                    durationMinutes = duration,
                    workoutType = workoutType,
                ) ?: Workout(
                    title = normalizedTitle,
                    scheduledAt = Instant.now(),
                    durationMinutes = duration,
                    workoutType = workoutType,
                )
                workoutRepository.upsertWorkout(workout)
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось сохранить тренировку."
            }
        }
    }

    fun toggleWorkout(workout: Workout) {
        viewModelScope.launch {
            try {
                val complete = workout.status != WorkoutStatus.COMPLETED
                workoutRepository.setWorkoutStatus(
                    workout.id,
                    if (complete) WorkoutStatus.COMPLETED else WorkoutStatus.PLANNED,
                    if (complete) Instant.now() else null,
                )
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось обновить тренировку."
            }
        }
    }

    fun saveProject(existing: LearningProject? = null, title: String, description: String) {
        val normalizedTitle = title.trim()
        if (normalizedTitle.isBlank()) {
            mutableMessage.value = "Укажите название учебного проекта."
            return
        }
        viewModelScope.launch {
            try {
                val project = existing?.copy(
                    title = normalizedTitle,
                    description = description.trim().ifBlank { null },
                ) ?: LearningProject(
                    title = normalizedTitle,
                    description = description.trim().ifBlank { null },
                    startDate = LocalDate.now(),
                )
                learningRepository.upsertProject(project)
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось сохранить учебный проект."
            }
        }
    }

    fun addLearningSession(project: LearningProject, durationMinutes: Int = 30) {
        viewModelScope.launch {
            try {
                learningRepository.upsertSession(
                    LearningSession(
                        projectId = project.id,
                        occurredAt = Instant.now(),
                        durationMinutes = durationMinutes,
                    ),
                )
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось записать учебную сессию."
            }
        }
    }

    fun finishProject(project: LearningProject) {
        viewModelScope.launch {
            try {
                learningRepository.setProjectStatus(project.id, LearningProjectStatus.COMPLETED)
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось обновить статус проекта."
            }
        }
    }

    fun deleteWorkout(workout: Workout) {
        viewModelScope.launch {
            try {
                workoutRepository.deleteWorkout(workout)
            } catch (_: Exception) {
                mutableMessage.value = "Не удалось удалить тренировку."
            }
        }
    }

    fun dismissMessage() {
        mutableMessage.value = null
    }
}
