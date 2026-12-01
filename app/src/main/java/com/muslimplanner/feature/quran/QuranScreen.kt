package com.muslimplanner.feature.quran

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimplanner.R
import com.muslimplanner.core.ui.Brand
import com.muslimplanner.core.ui.GroupedCard
import com.muslimplanner.core.ui.Hairline
import com.muslimplanner.core.ui.LargeTitle
import com.muslimplanner.core.ui.SectionHeader
import com.muslimplanner.core.ui.SegmentedControl
import com.muslimplanner.core.ui.appleDarkBorder
import com.muslimplanner.core.ui.pressable
import com.muslimplanner.core.ui.surahArtwork

private val Filters = listOf("Все · 43", "30 коротких", "До 20 мин")

@Composable
fun QuranScreen(
    contentPadding: PaddingValues,
    player: PlayerUiState,
    onDownloadShort: () -> Unit,
    onPlay: (Recitation, List<Recitation>, Boolean) -> Unit,
) {
    var filter by rememberSaveable { mutableIntStateOf(1) }
    var query by rememberSaveable { mutableStateOf("") }

    val baseList = when (filter) {
        1 -> RecitationCatalog.shortSurahs
        2 -> RecitationCatalog.extendedUnderTwentyMin
        else -> RecitationCatalog.all
    }
    val list = if (query.isBlank()) {
        baseList
    } else {
        val q = query.trim().lowercase()
        RecitationCatalog.all.filter {
            it.nameRu.lowercase().contains(q) ||
                it.meaningRu.lowercase().contains(q) ||
                it.nameAr.contains(q) ||
                it.surahNumber.toString() == q
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentPadding = contentPadding,
    ) {
        item { LargeTitle("Коран", eyebrow = "Аудиоколлекция") }
        item {
            ReciterShowcaseHero(
                player = player,
                onPlayAll = { if (list.isNotEmpty()) onPlay(list.first(), list, false) },
                onShuffle = { if (list.isNotEmpty()) onPlay(list.random(), list, true) },
                onDownloadShort = onDownloadShort,
            )
        }
        if (query.isBlank()) {
            item {
                SectionHeader("Избранные суры", trailing = "Выбор редакции")
                FeaturedCarousel(player) { rec -> onPlay(rec, RecitationCatalog.all, false) }
            }
        }
        item {
            Spacer(Modifier.height(20.dp))
            SpotlightSearchBar(query = query, onQueryChange = { query = it })
            Spacer(Modifier.height(12.dp))
            if (query.isBlank()) {
                SegmentedControl(Filters, filter, { filter = it })
                Spacer(Modifier.height(8.dp))
                val caption = when (filter) {
                    1 -> "30 коротких полных сур для ежедневного чтения и заучивания"
                    2 -> "13 сур средней длительности до 20 минут (Я-Син, Ар-Рахман, Аль-Ваки‘а, Аль-Мульк и др.)"
                    else -> "Полное собрание из 43 сур до 20 минут в исполнении Махди аш-Шишани"
                }
                Text(
                    caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }
        }
        item {
            GroupedCard {
                if (list.isEmpty()) {
                    Text(
                        "По запросу «$query» суры не найдены.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                } else {
                    list.forEachIndexed { index, recitation ->
                        RecitationRow(
                            recitation = recitation,
                            isCurrent = player.current?.surahNumber == recitation.surahNumber,
                            isPlaying = player.isPlaying,
                            isCached = recitation.mediaId in player.cachedIds,
                            onClick = { onPlay(recitation, list, false) },
                        )
                        if (index < list.lastIndex) Hairline(startIndent = 76.dp)
                    }
                }
            }
        }
        item {
            Text(
                "${RecitationCatalog.SOURCE_NAME} (${RecitationCatalog.RECITER_HANDLE}). Прослушанные и скачанные суры хранятся локально и воспроизводятся без интернета.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
            )
        }
    }
}

@Composable
private fun ReciterShowcaseHero(
    player: PlayerUiState,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onDownloadShort: () -> Unit,
) {
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brand.Night)
            .appleDarkBorder(RoundedCornerShape(30.dp), alpha = 0.14f),
    ) {
        Image(
            painter = painterResource(R.drawable.reciter_mahdi),
            contentDescription = RecitationCatalog.RECITER_NAME,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
            alpha = 0.42f,
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x66061A14),
                            Color(0xCC071E17),
                            Color(0xF8061410),
                        ),
                    ),
                ),
        )
        Column(Modifier.padding(24.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Icon(Icons.Rounded.Verified, null, tint = Brand.Gold, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "ОФИЦИАЛЬНОЕ РАЗРЕШЕНИЕ · ${RecitationCatalog.RECITER_HANDLE}",
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                RecitationCatalog.RECITER_NAME_AR,
                color = Brand.Gold,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Normal,
                ),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                RecitationCatalog.RECITER_NAME,
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "30 коротких сур и суры до 20 минут · ${RecitationCatalog.all.size} записи · ${formatLongDuration(RecitationCatalog.totalSeconds)}",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroButton("Слушать", Icons.Rounded.PlayArrow, Color.White, Brand.Night, Modifier.weight(1f), onPlayAll)
                HeroButton("Перемешать", Icons.Rounded.Shuffle, Color.White.copy(alpha = 0.18f), Color.White, Modifier.weight(1f), onShuffle)
            }
            Spacer(Modifier.height(10.dp))
            val dl = player.downloadProgress
            val allBundled = player.cachedIds.size >= RecitationCatalog.all.size
            val shortCachedCount = RecitationCatalog.shortSurahs.count { it.mediaId in player.cachedIds }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .pressable(enabled = !allBundled, onClick = onDownloadShort)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (allBundled || shortCachedCount == RecitationCatalog.shortSurahs.size) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                        null,
                        tint = if (allBundled || shortCachedCount == RecitationCatalog.shortSurahs.size) Brand.EmeraldBright else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            allBundled -> "Все ${RecitationCatalog.all.size} суры встроены офлайн · Без интернета"
                            dl != null -> "Загрузка в память устройства: ${dl.first} из ${dl.second}"
                            shortCachedCount == RecitationCatalog.shortSurahs.size -> "Все 30 коротких сур доступны офлайн"
                            else -> "Доступно офлайн: ${player.cachedIds.size} из ${RecitationCatalog.all.size} сур"
                        },
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                if (dl != null && dl.second > 0) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { dl.first.toFloat() / dl.second },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                        color = Brand.EmeraldBright,
                        trackColor = Color.White.copy(alpha = 0.2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedCarousel(player: PlayerUiState, onSelect: (Recitation) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(RecitationCatalog.featured, key = { it.surahNumber }) { rec ->
            val active = player.current?.surahNumber == rec.surahNumber
            Box(
                Modifier
                    .width(156.dp)
                    .height(172.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(surahArtwork(rec.surahNumber))
                    .pressable { onSelect(rec) }
                    .padding(16.dp),
            ) {
                Text(
                    "СУРА ${rec.surahNumber}",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.TopStart),
                )
                if (active) {
                    Box(Modifier.align(Alignment.TopEnd)) { Equalizer(animating = player.isPlaying) }
                }
                Text(
                    rec.nameAr,
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 34.sp,
                    fontFamily = FontFamily.Serif,
                    modifier = Modifier.align(Alignment.Center),
                )
                Column(Modifier.align(Alignment.BottomStart)) {
                    Text(rec.nameRu, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text(
                        "${rec.meaningRu} · ${formatDuration(rec.durationSeconds.toLong())}",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightSearchBar(query: String, onQueryChange: (String) -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .appleDarkBorder(RoundedCornerShape(12.dp), alpha = 0.08f)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    "Поиск суры по названию или номеру",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close,
                "Очистить",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp).clickable { onQueryChange("") },
            )
        }
    }
}

@Composable
private fun HeroButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    background: Color,
    content: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .pressable(onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = content, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun RecitationRow(
    recitation: Recitation,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isCached: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(surahArtwork(recitation.surahNumber)),
            contentAlignment = Alignment.Center,
        ) {
            if (isCurrent) {
                Equalizer(animating = isPlaying)
            } else {
                Text(recitation.surahNumber.toString(), color = Color.White, style = MaterialTheme.typography.titleSmall)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    recitation.nameRu,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isCached) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.CheckCircle,
                        "Сохранено офлайн",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                "${recitation.meaningRu} · ${recitation.ayahCount} аятов · ${formatDuration(recitation.durationSeconds.toLong())}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            recitation.nameAr,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                fontSize = 22.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
        )
    }
}

/** Apple Music style "now playing" bars. */
@Composable
fun Equalizer(animating: Boolean, color: Color = Color.White) {
    val transition = rememberInfiniteTransition(label = "eq")
    Row(Modifier.height(18.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        listOf(420, 300, 520).forEachIndexed { i, period ->
            val h by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(period + i * 40), RepeatMode.Reverse),
                label = "bar$i",
            )
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight(if (animating) h else 0.35f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}
