package com.muslimplanner.feature.today

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muslimplanner.core.notifications.PrayerAlarmScheduler
import com.muslimplanner.core.prayer.AdhanPrayerScheduleCalculator
import com.muslimplanner.core.prayer.PrayerAsrRule
import com.muslimplanner.core.prayer.PrayerCalculationOutcome
import com.muslimplanner.core.prayer.PrayerSchedule
import com.muslimplanner.domain.model.LocalPrayerSettings
import com.muslimplanner.domain.model.PrayerLog
import com.muslimplanner.domain.model.PrayerLogStatus
import com.muslimplanner.domain.model.PrayerSettings
import com.muslimplanner.domain.model.PrayerType
import com.muslimplanner.domain.model.Task
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.domain.repository.PrayerRepository
import com.muslimplanner.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class City(val name: String, val latitude: Double, val longitude: Double, val zoneId: String)

val PresetCities = listOf(
    City("Бишкек", 42.8746, 74.5698, "Asia/Bishkek"),
    City("Ош", 40.5140, 72.8161, "Asia/Bishkek"),
    City("Грозный", 43.3178, 45.6949, "Europe/Moscow"),
    City("Махачкала", 42.9849, 47.5047, "Europe/Moscow"),
    City("Алматы", 43.2389, 76.8897, "Asia/Almaty"),
    City("Астана", 51.1605, 71.4704, "Asia/Almaty"),
    City("Ташкент", 41.2995, 69.2401, "Asia/Tashkent"),
    City("Душанбе", 38.5598, 68.7870, "Asia/Dushanbe"),
    City("Москва", 55.7558, 37.6173, "Europe/Moscow"),
    City("Казань", 55.7963, 49.1088, "Europe/Moscow"),
    City("Стамбул", 41.0082, 28.9784, "Europe/Istanbul"),
    City("Мекка", 21.3891, 39.8579, "Asia/Riyadh"),
    City("Медина", 24.5247, 39.5692, "Asia/Riyadh"),
    City("Дубай", 25.2048, 55.2708, "Asia/Dubai"),
)

data class TodayUiState(
    val cityName: String = PresetCities.first().name,
    val asrRule: PrayerAsrRule = PrayerAsrRule.HANAFI,
    val notificationsEnabled: Boolean = false,
    val zone: ZoneId = ZoneId.of(PresetCities.first().zoneId),
    val todayDate: LocalDate = LocalDate.now(),
    val todaySchedule: PrayerSchedule? = null,
    val nextPrayer: Pair<PrayerType, Instant>? = null,
    val completedPrayers: Set<PrayerType> = emptySet(),
    val todayTasks: List<Task> = emptyList(),
    val now: Instant = Instant.now(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val prayerRepository: PrayerRepository,
    private val taskRepository: TaskRepository,
) : ViewModel() {
    private val calculator = AdhanPrayerScheduleCalculator()
    private val clock = flow {
        while (true) {
            emit(Instant.now())
            delay(1_000)
        }
    }

    private val currentLocalDate = combine(prayerRepository.observeSettings(), clock) { stored, now ->
        val zone = runCatching { ZoneId.of((stored ?: defaultSettings(PresetCities.first())).timeZoneId) }
            .getOrDefault(ZoneId.systemDefault())
        now.atZone(zone).toLocalDate()
    }

    private val todayLogs = currentLocalDate.flatMapLatest { date ->
        prayerRepository.observeLogsForDate(date)
    }

    private val todayTasks = currentLocalDate.flatMapLatest { date ->
        taskRepository.observeTasksForDate(date)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        prayerRepository.observeSettings(),
        clock,
        todayLogs,
        todayTasks,
    ) { stored, now, logs, tasks ->
        val settings = stored ?: defaultSettings(PresetCities.first())
        val zone = runCatching { ZoneId.of(settings.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val today = now.atZone(zone).toLocalDate()
        val todaySched = calculate(today, settings)
        val nextFromToday = todaySched?.prayerTimes?.firstOrNull { it.scheduledAt.isAfter(now) }
            ?.let { it.prayerType to it.scheduledAt }
        val next = nextFromToday ?: calculate(today.plusDays(1), settings)?.prayerTimes?.firstOrNull()
            ?.let { it.prayerType to it.scheduledAt }
        val completed = logs.filter { it.status == PrayerLogStatus.COMPLETED }.mapTo(mutableSetOf(), PrayerLog::prayerType)
        TodayUiState(
            cityName = settings.cityName,
            asrRule = PrayerAsrRule.fromStorageId(settings.asrRule) ?: PrayerAsrRule.HANAFI,
            notificationsEnabled = settings.notificationsEnabled,
            zone = zone,
            todayDate = today,
            todaySchedule = todaySched,
            nextPrayer = next,
            completedPrayers = completed,
            todayTasks = tasks,
            now = now,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    fun selectCity(city: City) {
        viewModelScope.launch {
            val existing = prayerRepository.getSettings()
            val updated = (existing ?: defaultSettings(city)).copy(
                id = existing?.id ?: LocalPrayerSettings.ID,
                cityName = city.name,
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = city.zoneId,
                updatedAt = Instant.now(),
            )
            prayerRepository.saveSettings(updated)
            syncAlarms(updated)
        }
    }

    fun setAsrRule(rule: PrayerAsrRule) {
        viewModelScope.launch {
            val existing = prayerRepository.getSettings() ?: defaultSettings(PresetCities.first())
            val updated = existing.copy(asrRule = rule.storageId, updatedAt = Instant.now())
            prayerRepository.saveSettings(updated)
            syncAlarms(updated)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val existing = prayerRepository.getSettings() ?: defaultSettings(PresetCities.first())
            val updated = existing.copy(notificationsEnabled = enabled, updatedAt = Instant.now())
            prayerRepository.saveSettings(updated)
            syncAlarms(updated)
        }
    }

    fun togglePrayerCompleted(type: PrayerType, scheduledAt: Instant?) {
        viewModelScope.launch {
            val state = uiState.value
            val nowCompleted = type !in state.completedPrayers
            prayerRepository.setLogStatus(
                date = state.todayDate,
                prayerType = type,
                status = if (nowCompleted) PrayerLogStatus.COMPLETED else PrayerLogStatus.PENDING,
                scheduledAt = scheduledAt,
                completedAt = if (nowCompleted) Instant.now() else null,
            )
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            val done = task.status != TaskStatus.COMPLETED
            taskRepository.setTaskStatus(
                id = task.id,
                status = if (done) TaskStatus.COMPLETED else TaskStatus.TODO,
                completedAt = if (done) Instant.now() else null,
            )
        }
    }

    private fun syncAlarms(settings: PrayerSettings) {
        if (!settings.notificationsEnabled) {
            PrayerAlarmScheduler.cancelAll(appContext)
            return
        }
        val zone = runCatching { ZoneId.of(settings.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val today = Instant.now().atZone(zone).toLocalDate()
        val upcoming = listOfNotNull(calculate(today, settings), calculate(today.plusDays(1), settings))
            .flatMap { it.prayerTimes }
        PrayerAlarmScheduler.scheduleUpcoming(appContext, settings.cityName, upcoming)
    }

    private fun calculate(date: LocalDate, settings: PrayerSettings): PrayerSchedule? =
        (calculator.calculate(date, settings) as? PrayerCalculationOutcome.Success)?.schedule

    private fun defaultSettings(city: City) = PrayerSettings(
        id = LocalPrayerSettings.ID,
        cityName = city.name,
        latitude = city.latitude,
        longitude = city.longitude,
        timeZoneId = city.zoneId,
        calculationMethod = "MUSLIM_WORLD_LEAGUE",
        asrRule = "HANAFI",
    )
}
