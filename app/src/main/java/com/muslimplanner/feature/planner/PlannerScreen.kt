package com.muslimplanner.feature.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muslimplanner.core.ui.GroupedCard
import com.muslimplanner.core.ui.Hairline
import com.muslimplanner.core.ui.LargeTitle
import com.muslimplanner.core.ui.SectionHeader
import com.muslimplanner.core.ui.appleDarkBorder
import com.muslimplanner.core.ui.pressable
import com.muslimplanner.domain.model.Task
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.feature.today.AppleCheckCircle
import com.muslimplanner.ui.formatFullDate
import java.time.LocalDate

private val QuickTemplates = listOf(
    "Утренний и вечерний азкар",
    "Прослушать 3 короткие суры",
    "Чтение суры Аль-Мульк перед сном",
    "Позвонить родителям",
    "Садака дня",
)

@Composable
fun PlannerScreen(
    contentPadding: PaddingValues,
    viewModel: PlannerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftNotes by rememberSaveable { mutableStateOf("") }

    fun openNew() {
        editingTask = null
        draftTitle = ""
        draftNotes = ""
        showEditor = true
    }

    fun openEdit(task: Task) {
        editingTask = task
        draftTitle = task.title
        draftNotes = task.description.orEmpty()
        showEditor = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = contentPadding,
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LargeTitle("Планы", eyebrow = "Ежедневник", modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .pressable { openNew() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, "Новая задача", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        item {
            GroupedCard {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).clickable(onClick = viewModel::selectPreviousDate),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.ChevronLeft, "Назад", tint = MaterialTheme.colorScheme.onSurface) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(formatFullDate(state.selectedDate), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        if (state.selectedDate == LocalDate.now()) {
                            Text("Сегодня", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).clickable(onClick = viewModel::selectNextDate),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.ChevronRight, "Вперёд", tint = MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
        item {
            SectionHeader("Быстрое добавление")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(QuickTemplates) { template ->
                    Text(
                        "+ $template",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface)
                            .appleDarkBorder(RoundedCornerShape(50), alpha = 0.10f)
                            .pressable { viewModel.saveTask(title = template, description = "") }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }
        item {
            val doneCount = state.tasks.count { it.status == TaskStatus.COMPLETED }
            SectionHeader(
                "Задачи",
                trailing = if (state.tasks.isEmpty()) null else "$doneCount из ${state.tasks.size}",
            )
            GroupedCard {
                if (state.tasks.isEmpty()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { openNew() }
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Список на этот день чист", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Нажмите +, чтобы добавить задачу между намазами",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    state.tasks.forEachIndexed { index, task ->
                        val completed = task.status == TaskStatus.COMPLETED
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.clickable { viewModel.toggleTask(task) }) {
                                AppleCheckCircle(checked = completed)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clickable { openEdit(task) },
                            ) {
                                Text(
                                    task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                task.description?.let { desc ->
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { openEdit(task) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Edit, "Редактировать", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x24FF453A))
                                    .clickable { viewModel.deleteTask(task) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, "Удалить", tint = Color(0xFFFF453A), modifier = Modifier.size(18.dp))
                            }
                        }
                        if (index < state.tasks.lastIndex) Hairline(startIndent = 54.dp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showEditor) {
        val currentEditing = editingTask
        AlertDialog(
            onDismissRequest = { showEditor = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    if (currentEditing == null) "Новый план" else "Редактировать план",
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Название") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = draftNotes,
                        onValueChange = { draftNotes = it },
                        label = { Text("Заметка (необязательно)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (draftTitle.isNotBlank()) {
                            viewModel.saveTask(existing = currentEditing, title = draftTitle, description = draftNotes)
                            showEditor = false
                        }
                    },
                ) { Text("Сохранить") }
            },
            dismissButton = {
                Row {
                    if (currentEditing != null) {
                        TextButton(
                            onClick = {
                                viewModel.deleteTask(currentEditing)
                                showEditor = false
                            },
                        ) { Text("Удалить", color = Color(0xFFFF453A)) }
                    }
                    TextButton({ showEditor = false }) { Text("Отмена") }
                }
            },
        )
    }
}
