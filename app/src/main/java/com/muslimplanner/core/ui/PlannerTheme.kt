package com.muslimplanner.core.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = compositionLocalOf { false }

/** Apple Human Interface inspired palette: grouped backgrounds, hairline separators, one confident accent. */
object Brand {
    val Emerald = Color(0xFF0B8457)
    val EmeraldBright = Color(0xFF32D74B)
    val Gold = Color(0xFFD4A84B)
    val Night = Color(0xFF0B1F1A)
}

private val LightPalette = lightColorScheme(
    primary = Brand.Emerald,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F4EC),
    onPrimaryContainer = Color(0xFF063D29),
    secondary = Brand.Gold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF7EED7),
    onSecondaryContainer = Color(0xFF3E2E04),
    tertiary = Color(0xFF0A84FF),
    onTertiary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF111114),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111114),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF6C6C70),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7FA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE5E5EA),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFD1D1D6),
)

private val DarkPalette = darkColorScheme(
    primary = Brand.EmeraldBright,
    onPrimary = Color(0xFF00210B),
    primaryContainer = Color(0xFF113825),
    onPrimaryContainer = Color(0xFFB9F6CA),
    secondary = Brand.Gold,
    onSecondary = Color(0xFF261900),
    secondaryContainer = Color(0xFF3A2E14),
    onSecondaryContainer = Color(0xFFF5DFA0),
    tertiary = Color(0xFF0A84FF),
    onTertiary = Color.White,
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF141416),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF262629),
    surfaceContainerHighest = Color(0xFF343438),
    outline = Color(0xFF636366),
    outlineVariant = Color(0xFF38383A),
)

private fun style(size: Int, weight: FontWeight, tracking: Double, line: Int) = TextStyle(
    fontSize = size.sp,
    fontWeight = weight,
    letterSpacing = tracking.em,
    lineHeight = line.sp,
)

/** SF-like scale: Large Title 34, Title 28/22/20, Headline 17, Body 17, Subhead 15, Footnote 13, Caption 12. */
private val AppleTypography = Typography(
    displayLarge = style(56, FontWeight.Bold, -0.03, 60),
    displayMedium = style(44, FontWeight.Bold, -0.025, 48),
    headlineLarge = style(34, FontWeight.Bold, -0.02, 41),
    headlineMedium = style(28, FontWeight.Bold, -0.015, 34),
    headlineSmall = style(22, FontWeight.SemiBold, -0.01, 28),
    titleLarge = style(20, FontWeight.SemiBold, -0.01, 25),
    titleMedium = style(17, FontWeight.SemiBold, -0.01, 22),
    titleSmall = style(15, FontWeight.SemiBold, -0.005, 20),
    bodyLarge = style(17, FontWeight.Normal, -0.01, 22),
    bodyMedium = style(15, FontWeight.Normal, -0.005, 20),
    bodySmall = style(13, FontWeight.Normal, 0.0, 18),
    labelLarge = style(17, FontWeight.SemiBold, -0.01, 22),
    labelMedium = style(13, FontWeight.Medium, 0.0, 18),
    labelSmall = style(11, FontWeight.Medium, 0.01, 13),
)

@Composable
fun PlannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) DarkPalette else LightPalette
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = AppleTypography,
    ) {
        CompositionLocalProvider(
            LocalIsDarkTheme provides darkTheme,
            LocalContentColor provides scheme.onSurface,
        ) {
            Surface(
                color = scheme.background,
                contentColor = scheme.onBackground,
                content = content,
            )
        }
    }
}
