package com.muslimplanner.feature.more

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.muslimplanner.BuildConfig
import com.muslimplanner.core.backup.BackupCodec
import com.muslimplanner.core.backup.BackupResult
import com.muslimplanner.core.database.PlannerDatabase
import com.muslimplanner.core.ui.GroupedCard
import com.muslimplanner.core.ui.Hairline
import com.muslimplanner.core.ui.LargeTitle
import com.muslimplanner.core.ui.SectionHeader
import com.muslimplanner.core.ui.SegmentedControl
import com.muslimplanner.domain.model.Task
import com.muslimplanner.domain.model.TaskPriority
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.domain.model.ThemePreference
import com.muslimplanner.domain.repository.AppPreferencesRepository
import com.muslimplanner.domain.repository.TaskRepository
import com.muslimplanner.feature.quran.RecitationCache
import com.muslimplanner.feature.quran.RecitationCatalog
import com.muslimplanner.feature.today.TodayViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
private data class PortableTaskBackup(
    val id: String,
    val title: String,
    val description: String? = null,
    val plannedDateIso: String,
    val completed: Boolean,
)

@Serializable
private data class PortableSnapshot(
    val tasks: List<PortableTaskBackup> = emptyList(),
)

@HiltViewModel
class SettingsBackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: PlannerDatabase,
    private val taskRepository: TaskRepository,
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {
    private val codec = BackupCodec()
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val message: String = withContext(Dispatchers.IO) {
                runCatching {
                    val allTasks = database.openHelper.readableDatabase.query(
                        "SELECT id, title, description, planned_date, status FROM tasks",
                    ).use { c ->
                        buildList {
                            while (c.moveToNext()) {
                                add(
                                    PortableTaskBackup(
                                        id = c.getString(0),
                                        title = c.getString(1),
                                        description = if (c.isNull(2)) null else c.getString(2),
                                        plannedDateIso = c.getString(3),
                                        completed = c.getString(4) == TaskStatus.COMPLETED.name,
                                    ),
                                )
                            }
                        }
                    }
                    when (val encoded = codec.export(PortableSnapshot(allTasks), PortableSnapshot.serializer())) {
                        is BackupResult.Success -> {
                            context.contentResolver.openOutputStream(uri)?.use { it.write(encoded.value) }
                                ?: error("Не удалось открыть файл")
                            preferencesRepository.recordSuccessfulBackup(Instant.now())
                            "Резервная копия сохранена (SHA-256 проверен, задач: ${allTasks.size})"
                        }
                        is BackupResult.Failure -> encoded.error.userMessage
                    }
                }.getOrElse { "Не удалось сохранить резервную копию." }
            }
            _status.value = message
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val message: String = withContext(Dispatchers.IO) {
                runCatching {
                    val maxBytes = 5 * 1024 * 1024
                    val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                        val buf = stream.readNBytes(maxBytes + 1)
                        if (buf.size > maxBytes) return@runCatching "Файл слишком большой (максимум 5 МБ)."
                        buf
                    } ?: return@runCatching "Не удалось прочитать выбранный файл."
                    when (val decoded = codec.decode(bytes, PortableSnapshot.serializer())) {
                        is BackupResult.Success -> {
                            val items = decoded.value.snapshot.tasks
                            if (items.size > 2000) return@runCatching "Слишком много записей в копии (максимум 2000)."
                            val validItems = items.filter {
                                it.id.isNotBlank() && it.id.length <= 128 &&
                                    it.title.isNotBlank() && it.title.length <= 500 &&
                                    (it.description?.length ?: 0) <= 2000
                            }
                            database.withTransaction {
                                for (t in validItems) {
                                    taskRepository.upsertTask(
                                        Task(
                                            id = t.id,
                                            title = t.title,
                                            description = t.description,
                                            plannedDate = LocalDate.parse(t.plannedDateIso),
                                            priority = TaskPriority.MEDIUM,
                                            status = if (t.completed) TaskStatus.COMPLETED else TaskStatus.TODO,
                                            completedAt = if (t.completed) Instant.now() else null,
                                        ),
                                    )
                                }
                            }
                            "Копия проверена и восстановлена (задач: ${validItems.size})"
                        }
                        is BackupResult.Failure -> decoded.error.userMessage
                    }
                }.getOrElse { "Ошибка импорта файла." }
            }
            _status.value = message
        }
    }
}

@Composable
fun MoreScreen(
    contentPadding: PaddingValues,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    todayViewModel: TodayViewModel = hiltViewModel(),
    backupViewModel: SettingsBackupViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val todayState by todayViewModel.uiState.collectAsStateWithLifecycle()
    val backupStatus by backupViewModel.status.collectAsStateWithLifecycle()
    var cached by remember { mutableLongStateOf(0L) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) todayViewModel.setNotificationsEnabled(true)
    }
    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) backupViewModel.exportBackup(uri) }
    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) backupViewModel.importBackup(uri) }

    LifecycleResumeEffect(Unit) {
        cached = runCatching { RecitationCache.cachedBytes(context) }.getOrDefault(0L)
        onPauseOrDispose { }
    }

    val themeIndex = when (themePreference) {
        ThemePreference.SYSTEM -> 0
        ThemePreference.LIGHT -> 1
        ThemePreference.DARK -> 2
    }

    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = contentPadding,
    ) {
        item { LargeTitle("Настройки", eyebrow = "Параметры") }
        item {
            SectionHeader("Оформление")
            GroupedCard {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBadge(Icons.Rounded.Palette, Color(0xFF0A84FF))
                    Spacer(Modifier.width(14.dp))
                    Text("Тема интерфейса", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                SegmentedControl(
                    options = listOf("Системная", "Светлая", "Тёмная"),
                    selectedIndex = themeIndex,
                    onSelect = { idx ->
                        onSelectTheme(
                            when (idx) {
                                1 -> ThemePreference.LIGHT
                                2 -> ThemePreference.DARK
                                else -> ThemePreference.SYSTEM
                            },
                        )
                    },
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
        }
        item {
            SectionHeader("Намаз и уведомления")
            GroupedCard {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBadge(Icons.Rounded.NotificationsActive, Color(0xFFFF9F0A))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Напоминания о намазах", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Локальные уведомления (${todayState.cityName})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = todayState.notificationsEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF34C759),
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                todayViewModel.setNotificationsEnabled(enabled)
                            }
                        },
                    )
                }
            }
        }
        item {
            SectionHeader("Аудиотека Корана")
            GroupedCard {
                InfoRow(Icons.Rounded.Mic, Color(0xFF0B8457), "Чтец", RecitationCatalog.RECITER_NAME)
                Hairline(60.dp)
                InfoRow(Icons.Rounded.CloudDone, Color(0xFF30D158), "Встроено офлайн", "${RecitationCatalog.all.size} суры · без сети")
            }
        }
        item {
            SectionHeader("Резервное копирование")
            GroupedCard {
                InfoRow(
                    icon = Icons.Rounded.Backup,
                    tint = Color(0xFF5E5CE6),
                    title = "Экспорт копии (SHA-256)",
                    value = "Сохранить",
                    onClick = { createBackupLauncher.launch("muslim-planner-backup.json") },
                )
                Hairline(60.dp)
                InfoRow(
                    icon = Icons.Rounded.Restore,
                    tint = Color(0xFF64D2FF),
                    title = "Импорт из файла",
                    value = "Выбрать",
                    onClick = { openBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                )
            }
            backupStatus?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }
        item {
            var copiedSupport by remember { mutableStateOf(false) }
            SectionHeader("Поддержать автора")
            GroupedCard {
                InfoRow(
                    icon = Icons.Rounded.Favorite,
                    tint = Color(0xFFD4A84B),
                    title = "Банк Компаньон",
                    value = "+9969903300537",
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Банк Компаньон", "+9969903300537"))
                        copiedSupport = true
                    },
                )
                Hairline(60.dp)
                InfoRow(
                    icon = Icons.Rounded.ContentCopy,
                    tint = Color(0xFF0B8457),
                    title = "Реквизит для перевода",
                    value = if (copiedSupport) "Скопировано ✓" else "Скопировать",
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Банк Компаньон", "+9969903300537"))
                        copiedSupport = true
                    },
                )
            }
        }
        item {
            SectionHeader("О приложении")
            GroupedCard {
                InfoRow(Icons.Rounded.Lock, Color(0xFF34C759), "Приватность", "Без аккаунтов и облака")
                Hairline(60.dp)
                InfoRow(Icons.Rounded.Info, Color(0xFF8E8E93), "Версия", BuildConfig.VERSION_NAME)
            }
        }
        item {
            Text(
                "Все ваши планы, привычки и отметки намазов хранятся исключительно в памяти устройства. Сеть используется только для загрузки чтений Махди аш-Шишани.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun IconBadge(icon: ImageVector, tint: Color) {
    Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(tint), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun InfoRow(icon: ImageVector, tint: Color, title: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, tint)
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
