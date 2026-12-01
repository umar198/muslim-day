package com.muslimplanner.feature.quran

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimplanner.R
import com.muslimplanner.core.ui.Brand
import com.muslimplanner.core.ui.LocalIsDarkTheme
import com.muslimplanner.core.ui.appleDarkBorder
import com.muslimplanner.core.ui.pressable
import com.muslimplanner.core.ui.surahArtwork
import java.util.Locale
import kotlin.math.roundToInt

private const val SKIP_MS = 10_000L

@Composable
fun MiniPlayer(
    state: PlayerUiState,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = state.current ?: return
    val progress = if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f
    val isDark = LocalIsDarkTheme.current
    Column(
        modifier
            .padding(horizontal = 10.dp)
            .fillMaxWidth()
            .shadow(if (isDark) 22.dp else 16.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f))
            .appleDarkBorder(RoundedCornerShape(18.dp), alpha = 0.14f)
            .clickable(onClick = onExpand),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(surahArtwork(current.surahNumber)),
                contentAlignment = Alignment.Center,
            ) {
                Text(current.nameAr, color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Serif, maxLines = 1)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${current.surahNumber}. ${current.nameRu}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${RecitationCatalog.RECITER_NAME} · ${current.meaningRu}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PlayPauseIcon(state, size = 42.dp, iconSize = 28.dp, tint = MaterialTheme.colorScheme.onSurface, onClick = onToggle)
            ControlIcon(Icons.Rounded.SkipNext, 40.dp, 26.dp, MaterialTheme.colorScheme.onSurface, state.hasNext, onNext)
        }
        Box(Modifier.fillMaxWidth().height(2.5.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(2.5.dp).background(MaterialTheme.colorScheme.primary))
        }
    }
}

@Composable
fun FullPlayer(state: PlayerUiState, viewModel: RecitationPlayerViewModel, onClose: () -> Unit) {
    val current = state.current ?: return
    BackHandler(onBack = onClose)
    var dragY by remember { mutableFloatStateOf(0f) }
    val closeThresholdPx = with(LocalDensity.current) { 140.dp.toPx() }
    val animatedDrag by animateFloatAsState(dragY, spring(), label = "drag")

    Box(
        Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedDrag.roundToInt().coerceAtLeast(0)) }
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.hsv((150f + current.surahNumber * 23f) % 360f, 0.52f, 0.36f),
                        Color(0xFF06110D),
                    ),
                ),
            )
            .draggable(
                rememberDraggableState { dragY = (dragY + it).coerceAtLeast(0f) },
                Orientation.Vertical,
                onDragStopped = { if (dragY > closeThresholdPx) onClose() else dragY = 0f },
            )
            .clickable(remember { MutableInteractionSource() }, null) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.width(40.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f))
                    .clickable(onClick = onClose),
            )
            Spacer(Modifier.weight(0.45f))
            val artScale by animateFloatAsState(if (state.isPlaying) 1f else 0.87f, spring(dampingRatio = 0.62f), label = "art")
            AnimatedContent(current, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "art") { rec ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .scale(artScale)
                        .shadow(32.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(surahArtwork(rec.surahNumber)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color(0xAA051510))),
                        ),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text(rec.nameAr, color = Color.White, fontSize = 50.sp, fontFamily = FontFamily.Serif, maxLines = 1)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "СУРА ${rec.surahNumber} · ${rec.ayahCount} АЯТОВ",
                            color = Brand.Gold,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            rec.meaningRu,
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            Spacer(Modifier.weight(0.45f))
            Column(Modifier.fillMaxWidth()) {
                Text(
                    current.nameRu,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    RecitationCatalog.RECITER_NAME,
                    color = Color.White.copy(alpha = 0.68f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                )
            }
            Spacer(Modifier.height(18.dp))
            Scrubber(state, onSeek = viewModel::seekTo)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ControlIcon(Icons.Rounded.Replay10, 50.dp, 28.dp, Color.White, true) { viewModel.skipBy(-SKIP_MS) }
                ControlIcon(Icons.Rounded.SkipPrevious, 58.dp, 42.dp, Color.White, true, viewModel::previous)
                PlayPauseIcon(state, size = 82.dp, iconSize = 58.dp, tint = Color.White, onClick = viewModel::togglePlay)
                ControlIcon(Icons.Rounded.SkipNext, 58.dp, 42.dp, Color.White, state.hasNext, viewModel::next)
                ControlIcon(Icons.Rounded.Forward10, 50.dp, 28.dp, Color.White, true) { viewModel.skipBy(SKIP_MS) }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeDown, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                Slider(
                    value = state.deviceVolume,
                    onValueChange = viewModel::setDeviceVolume,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White.copy(alpha = 0.9f),
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier.weight(1f).height(24.dp),
                )
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ToggleChip(Icons.Rounded.Shuffle, "Перемешать", state.shuffle, viewModel::toggleShuffle)
                ToggleChip(
                    Icons.Rounded.Speed,
                    String.format(Locale.US, "%.2g×", state.speed),
                    state.speed != 1.0f,
                    viewModel::cycleSpeed,
                )
                ToggleChip(
                    if (state.repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    "Повтор",
                    state.repeatOne,
                    viewModel::toggleRepeat,
                )
            }
            Spacer(Modifier.weight(0.3f))
        }
    }
}

@Composable
private fun Scrubber(state: PlayerUiState, onSeek: (Long) -> Unit) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs.coerceAtLeast(1)
    val fraction = dragging ?: (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    Column {
        Slider(
            value = fraction,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onSeek((it * duration).toLong()) }
                dragging = null
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
            ),
            modifier = Modifier.height(28.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            val pos = (fraction * duration).toLong() / 1000
            Text(formatDuration(pos), color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            Text("−" + formatDuration((duration / 1000 - pos).coerceAtLeast(0)), color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PlayPauseIcon(state: PlayerUiState, size: androidx.compose.ui.unit.Dp, iconSize: androidx.compose.ui.unit.Dp, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).pressable(onClick = onClick), contentAlignment = Alignment.Center) {
        if (state.isBuffering && !state.isPlaying) {
            CircularProgressIndicator(Modifier.size(iconSize * 0.55f), color = tint, strokeWidth = 2.5.dp)
        } else {
            Icon(
                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                "Воспроизведение",
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun ControlIcon(icon: ImageVector, size: androidx.compose.ui.unit.Dp, iconSize: androidx.compose.ui.unit.Dp, tint: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).pressable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun ToggleChip(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f))
            .pressable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = if (active) 1f else 0.65f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = Color.White.copy(alpha = if (active) 1f else 0.65f), style = MaterialTheme.typography.labelMedium)
    }
}
