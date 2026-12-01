package com.muslimplanner.feature.habits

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
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muslimplanner.core.ui.Brand
import com.muslimplanner.core.ui.GroupedCard
import com.muslimplanner.core.ui.Hairline
import com.muslimplanner.core.ui.LargeTitle
import com.muslimplanner.core.ui.SectionHeader
import com.muslimplanner.core.ui.appleDarkBorder
import com.muslimplanner.core.ui.pressable
import com.muslimplanner.feature.today.AppleCheckCircle

private val HabitPresets = listOf(
    "Чтение Корана · 15 минут" to "Ежедневная связь с Книгой Аллаха",
    "Утренний и вечерний зикр" to "После Фаджра и Асра",
    "Духа-намаз" to "2–4 ракаата утром",
    "Истигфар 100 раз" to "Очищение сердца в течение дня",
)

@Composable
fun HabitsScreen(
    contentPadding: PaddingValues,
    viewModel: HabitsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftDesc by rememberSaveable { mutableStateOf("") }

    val completedCount = state.habits.count { it.completed }
    val totalCount = state.habits.size
    val ratio = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = contentPadding,
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                LargeTitle("Привычки", eyebrow = "Постоянство", modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .pressable { draftTitle = ""; draftDesc = ""; showAdd = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, "Новая привычка", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        item {
            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Brand.Night, Color(0xFF0E5A42))))
                    .appleDarkBorder(RoundedCornerShape(26.dp), alpha = 0.14f)
                    .padding(22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp)) {
                    CircularProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxSize(),
                        color = Brand.EmeraldBright,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        strokeWidth = 7.dp,
                    )
                    Text("${(ratio * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.width(18.dp))
                Column {
                    Text("Ритм сегодняшнего дня", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (totalCount == 0) "Добавьте благие привычки одним нажатием"
                        else "Выполнено $completedCount из $totalCount привычек",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        item {
            SectionHeader("Рекомендуемые")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(HabitPresets) { (title, desc) ->
                    Text(
                        "+ $title",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface)
                            .appleDarkBorder(RoundedCornerShape(50), alpha = 0.10f)
                            .pressable { viewModel.saveHabit(title = title, description = desc) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }
        item {
            SectionHeader("Ежедневный трекер")
            GroupedCard {
                if (state.habits.isEmpty()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { draftTitle = ""; draftDesc = ""; showAdd = true }
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Малые дела, совершаемые постоянно", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Выберите готовую привычку выше или создайте свою",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    state.habits.forEachIndexed { index, item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleHabit(item) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppleCheckCircle(checked = item.completed)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.habit.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                item.habit.description?.let { desc ->
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Icon(
                                Icons.Rounded.Archive,
                                "Скрыть",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(19.dp).clickable { viewModel.archiveHabit(item.habit) },
                            )
                        }
                        if (index < state.habits.lastIndex) Hairline(startIndent = 54.dp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Новая привычка", color = MaterialTheme.colorScheme.onSurface) },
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
                        value = draftDesc,
                        onValueChange = { draftDesc = it },
                        label = { Text("Описание (необязательно)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (draftTitle.isNotBlank()) {
                            viewModel.saveHabit(title = draftTitle, description = draftDesc)
                            showAdd = false
                        }
                    },
                ) { Text("Сохранить") }
            },
            dismissButton = { TextButton({ showAdd = false }) { Text("Отмена") } },
        )
    }
}
