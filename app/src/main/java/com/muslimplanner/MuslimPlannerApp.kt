package com.muslimplanner

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muslimplanner.core.ui.PlannerTheme
import com.muslimplanner.domain.model.ThemePreference
import com.muslimplanner.feature.app.AppRootViewModel
import com.muslimplanner.feature.habits.HabitsScreen
import com.muslimplanner.feature.more.MoreScreen
import com.muslimplanner.feature.planner.PlannerScreen
import com.muslimplanner.feature.quran.FullPlayer
import com.muslimplanner.feature.quran.MiniPlayer
import com.muslimplanner.feature.quran.QuranScreen
import com.muslimplanner.feature.quran.RecitationCatalog
import com.muslimplanner.feature.quran.RecitationPlayerViewModel
import com.muslimplanner.feature.today.TodayScreen
import kotlinx.coroutines.delay

private data class Tab(val title: String, val icon: ImageVector)

private val Tabs = listOf(
    Tab("Сегодня", Icons.Rounded.WbSunny),
    Tab("Коран", Icons.Rounded.AutoStories),
    Tab("Планы", Icons.Rounded.CheckCircleOutline),
    Tab("Привычки", Icons.Rounded.Loop),
    Tab("Настройки", Icons.Rounded.Tune),
)

private val TabBarHeight = 56.dp
private val MiniPlayerSpace = 76.dp

@Composable
fun MuslimPlannerApp(
    appRootViewModel: AppRootViewModel = hiltViewModel(),
) {
    val rootState by appRootViewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDark = when (rootState.themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    PlannerTheme(darkTheme = useDark) {
        val playerViewModel: RecitationPlayerViewModel = hiltViewModel()
        val player by playerViewModel.state.collectAsStateWithLifecycle()
        var tab by rememberSaveable { mutableIntStateOf(0) }
        var expanded by rememberSaveable { mutableStateOf(false) }
        var askedNotifications by rememberSaveable { mutableStateOf(false) }
        val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

        fun ensureNotifPermissionOnce() {
            if (!askedNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askedNotifications = true
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val bottomInset = TabBarHeight + if (player.current != null) MiniPlayerSpace else 0.dp
        val contentPadding = PaddingValues(bottom = bottomInset + 48.dp)

        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Crossfade(tab, animationSpec = tween(220), label = "tabs") { selected ->
                when (selected) {
                    0 -> TodayScreen(
                        contentPadding = contentPadding,
                        onOpenQuran = { tab = 1 },
                        onOpenPlanner = { tab = 2 },
                        onQuickPlayRecitation = { rec ->
                            ensureNotifPermissionOnce()
                            playerViewModel.play(rec, RecitationCatalog.shortSurahs, false)
                        },
                    )
                    1 -> QuranScreen(
                        contentPadding = contentPadding,
                        player = player,
                        onDownloadShort = { playerViewModel.downloadForOffline(RecitationCatalog.shortSurahs) },
                    ) { recitation, queue, shuffle ->
                        ensureNotifPermissionOnce()
                        playerViewModel.play(recitation, queue, shuffle)
                    }
                    2 -> PlannerScreen(contentPadding)
                    3 -> HabitsScreen(contentPadding)
                    else -> MoreScreen(
                        contentPadding = contentPadding,
                        themePreference = rootState.themePreference,
                        onSelectTheme = appRootViewModel::setThemePreference,
                    )
                }
            }

            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                player.error?.let { message ->
                    LaunchedEffect(message) {
                        delay(4_000)
                        playerViewModel.dismissError()
                    }
                    Text(
                        message,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xE6202022))
                            .padding(14.dp),
                    )
                }
                AnimatedVisibility(
                    visible = player.current != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    MiniPlayer(
                        state = player,
                        onToggle = playerViewModel::togglePlay,
                        onNext = playerViewModel::next,
                        onExpand = { expanded = true },
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                TabBar(tab) { tab = it }
            }

            AnimatedVisibility(
                visible = expanded && player.current != null,
                enter = slideInVertically(tween(360)) { it },
                exit = slideOutVertically(tween(300)) { it },
            ) {
                FullPlayer(player, playerViewModel, onClose = { expanded = false })
            }
        }
    }
}

/** iOS-style translucent tab bar with hairline top border. */
@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(TabBarHeight)) {
            Tabs.forEachIndexed { index, item ->
                val color = if (index == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(remember { MutableInteractionSource() }, null) { onSelect(index) }
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(item.icon, item.title, tint = color, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(item.title, color = color, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
