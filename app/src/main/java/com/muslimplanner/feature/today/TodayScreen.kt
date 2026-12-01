package com.muslimplanner.feature.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muslimplanner.R
import com.muslimplanner.core.prayer.PrayerAsrRule
import com.muslimplanner.core.ui.Brand
import com.muslimplanner.core.ui.GroupedCard
import com.muslimplanner.core.ui.Hairline
import com.muslimplanner.core.ui.LargeTitle
import com.muslimplanner.core.ui.SectionHeader
import com.muslimplanner.core.ui.appleDarkBorder
import com.muslimplanner.core.ui.pressable
import com.muslimplanner.domain.model.PrayerType
import com.muslimplanner.domain.model.TaskStatus
import com.muslimplanner.feature.quran.Recitation
import com.muslimplanner.feature.quran.RecitationCatalog
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

private val Ru = Locale.forLanguageTag("ru-RU")
private val TimeFmt = DateTimeFormatter.ofPattern("HH:mm", Ru)
private val DayFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM", Ru)
private val HijriMonths = listOf(
    "Мухаррама", "Сафара", "Раби аль-авваля", "Раби ас-сани", "Джумада аль-уля", "Джумада ас-сани",
    "Раджаба", "Шаабана", "Рамадана", "Шавваля", "Зуль-ка‘да", "Зуль-хиджа",
)

val PrayerType.titleRu: String
    get() = when (this) {
        PrayerType.FAJR -> "Фаджр"
        PrayerType.DHUHR -> "Зухр"
        PrayerType.ASR -> "Аср"
        PrayerType.MAGHRIB -> "Магриб"
        PrayerType.ISHA -> "Иша"
    }

private val PrayerType.subtitleRu: String
    get() = when (this) {
        PrayerType.FAJR -> "Рассветный намаз"
        PrayerType.DHUHR -> "Полуденный намаз"
        PrayerType.ASR -> "Послеполуденный намаз"
        PrayerType.MAGHRIB -> "Вечерний намаз"
        PrayerType.ISHA -> "Ночной намаз"
    }

private fun PrayerType.sky(): Brush = Brush.linearGradient(
    when (this) {
        PrayerType.FAJR -> listOf(Color(0xFF1E225D), Color(0xFFD57B6E))
        PrayerType.DHUHR -> listOf(Color(0xFF0A66C2), Color(0xFF56B4F5))
        PrayerType.ASR -> listOf(Color(0xFFC9711E), Color(0xFFF0B449))
        PrayerType.MAGHRIB -> listOf(Color(0xFF4C1D57), Color(0xFFE2744D))
        PrayerType.ISHA -> listOf(Color(0xFF060B1E), Color(0xFF1A3561))
    },
)

private fun hijriLabel(date: LocalDate): String = runCatching {
    val h = HijrahDate.from(date)
    "${h.get(ChronoField.DAY_OF_MONTH)} ${HijriMonths[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)} г.х."
}.getOrDefault("")

private fun countdown(until: Instant, now: Instant): String {
    val d = Duration.between(now, until).coerceAtLeast(Duration.ZERO)
    val h = d.toHours()
    val m = d.toMinutesPart()
    val s = d.toSecondsPart()
    return when {
        h > 0 -> "через $h ч $m мин"
        m > 0 -> "через $m мин $s с"
        else -> "через $s с"
    }
}

@Composable
fun TodayScreen(
    contentPadding: PaddingValues,
    onOpenQuran: () -> Unit,
    onOpenPlanner: () -> Unit,
    onQuickPlayRecitation: (Recitation) -> Unit,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pickCity by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = contentPadding,
    ) {
        item {
            LargeTitle(
                title = "Сегодня",
                eyebrow = state.todayDate.format(DayFmt) + " · " + hijriLabel(state.todayDate),
            )
        }
        item {
            Row(
                Modifier
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface)
                    .appleDarkBorder(RoundedCornerShape(50), alpha = 0.12f)
                    .clickable { pickCity = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(state.cityName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    " · " + if (state.asrRule == PrayerAsrRule.HANAFI) "Ханафи" else "Шафии",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.height(14.dp))
        }
        item { NextPrayerHero(state) }
        item {
            Spacer(Modifier.height(14.dp))
            QuranFlagshipSpotlight(
                onOpenQuran = onOpenQuran,
                onQuickPlay = { onQuickPlayRecitation(RecitationCatalog.shortSurahs.first()) },
            )
        }
        item {
            SectionHeader(
                text = "Расписание намазов",
                trailing = "Выполнено ${state.completedPrayers.size} из 5",
            )
        }
        item {
            val schedule = state.todaySchedule
            GroupedCard {
                if (schedule == null) {
                    Text(
                        "Выберите город для расчёта времени молитв.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    schedule.prayerTimes.forEachIndexed { index, prayer ->
                        PrayerRow(
                            type = prayer.prayerType,
                            time = prayer.scheduledAt.atZone(state.zone).format(TimeFmt),
                            isNext = state.nextPrayer?.first == prayer.prayerType,
                            isCompleted = prayer.prayerType in state.completedPrayers,
                            onToggle = { viewModel.togglePrayerCompleted(prayer.prayerType, prayer.scheduledAt) },
                        )
                        if (index < schedule.prayerTimes.lastIndex) Hairline(startIndent = 64.dp)
                    }
                }
            }
        }
        item {
            SectionHeader(
                text = "Фокус дня",
                trailing = if (state.todayTasks.isEmpty()) "Добавить" else "${state.todayTasks.count { it.status == TaskStatus.COMPLETED }}/${state.todayTasks.size}",
                modifier = Modifier.clickable { onOpenPlanner() },
            )
        }
        item {
            GroupedCard {
                if (state.todayTasks.isEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().clickable(onClick = onOpenPlanner).padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Запланируйте день вокруг намазов",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "Добавьте важные дела и намерения на сегодня",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    state.todayTasks.take(4).forEachIndexed { index, task ->
                        val done = task.status == TaskStatus.COMPLETED
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleTask(task) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppleCheckCircle(checked = done)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (index < minOf(state.todayTasks.size, 4) - 1) Hairline(startIndent = 52.dp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (pickCity) {
        AlertDialog(
            onDismissRequest = { pickCity = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            confirmButton = { TextButton({ pickCity = false }) { Text("Готово") } },
            title = { Text("Город и мазхаб", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                LazyColumn(Modifier.height(400.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(PrayerAsrRule.HANAFI to "Аср: Ханафи", PrayerAsrRule.SHAFI to "Аср: Шафии").forEach { (rule, label) ->
                                val selected = state.asrRule == rule
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { viewModel.setAsrRule(rule) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    items(PresetCities) { city ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.selectCity(city); pickCity = false }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                        ) {
                            Text(
                                city.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (city.name == state.cityName) {
                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun NextPrayerHero(state: TodayUiState) {
    val next = state.nextPrayer
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(next?.first?.sky() ?: PrayerType.ISHA.sky())
            .appleDarkBorder(RoundedCornerShape(30.dp), alpha = 0.14f)
            .padding(24.dp),
    ) {
        if (next == null) {
            Text("Расписание недоступно", color = Color.White, style = MaterialTheme.typography.titleLarge)
            return@Box
        }
        Column(Modifier.align(Alignment.TopStart)) {
            Text(
                "СЛЕДУЮЩИЙ НАМАЗ",
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(Modifier.height(4.dp))
            AnimatedContent(next.first, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "prayer") { type ->
                Text(type.titleRu, color = Color.White, style = MaterialTheme.typography.headlineLarge)
            }
        }
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PrayerType.entries.forEach { p ->
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (p in state.completedPrayers) Brand.EmeraldBright else Color.White.copy(alpha = 0.35f)),
                )
            }
        }
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(
                next.second.atZone(state.zone).format(TimeFmt),
                color = Color.White,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 62.sp, fontWeight = FontWeight.Light),
            )
            Text(
                countdown(next.second, state.now),
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun QuranFlagshipSpotlight(onOpenQuran: () -> Unit, onQuickPlay: () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brand.Night)
            .appleDarkBorder(RoundedCornerShape(26.dp), alpha = 0.14f)
            .pressable(onClick = onOpenQuran),
    ) {
        Image(
            painter = painterResource(R.drawable.reciter_mahdi),
            contentDescription = RecitationCatalog.RECITER_NAME,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
            alpha = 0.38f,
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.horizontalGradient(listOf(Color(0xEE061913), Color(0xAA0A2A20))),
            ),
        )
        Row(
            Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "ЧТЕНИЕ КОРАНА · ${RecitationCatalog.RECITER_NAME_AR}",
                    color = Brand.Gold,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Serif),
                )
                Spacer(Modifier.height(4.dp))
                Text(RecitationCatalog.RECITER_NAME, color = Color.White, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    "30 коротких сур и суры до 20 мин",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .pressable(onClick = onQuickPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, "Слушать", tint = Brand.Night, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun PrayerRow(
    type: PrayerType,
    time: String,
    isNext: Boolean,
    isCompleted: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppleCheckCircle(checked = isCompleted)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                type.titleRu,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                type.subtitleRu,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isNext && !isCompleted) {
            Text(
                "Далее",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            time,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium),
            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun AppleCheckCircle(checked: Boolean) {
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .then(
                if (checked) {
                    Modifier.background(MaterialTheme.colorScheme.primary)
                } else {
                    Modifier.border(1.8.dp, MaterialTheme.colorScheme.outline, CircleShape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(15.dp))
        }
    }
}
