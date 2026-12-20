package com.local.abs30.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Blue = Color(0xFF2B6BFF)
val BlueDark = Color(0xFF1745C9)
val Orange = Color(0xFFFF8A1F)
val Red = Color(0xFFF2453D)
val Purple = Color(0xFF7B4DFF)
val Green = Color(0xFF22C55E)
val Teal = Color(0xFF0E8C8C)

/** Neutral colours that change between the light and the dark theme. */
data class Palette(
    val bg: Color,
    val surface2: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
)

private val LightPalette = Palette(
    bg = Color.White,
    surface2 = Color(0xFFF4F6FB),
    ink = Color(0xFF1B1D29),
    muted = Color(0xFF8A8FA3),
    line = Color(0xFFE2E5EE),
)

private val DarkPalette = Palette(
    bg = Color(0xFF121318),
    surface2 = Color(0xFF1F2129),
    ink = Color(0xFFECEEF5),
    muted = Color(0xFF9DA3B6),
    line = Color(0xFF30333F),
)

private val LocalPalette = staticCompositionLocalOf { LightPalette }

/** Screen background. */
val Bg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.bg
/** Cards, tiles and image placeholders. */
val Surface2: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface2
/** Main text. */
val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ink
/** Secondary text. */
val Muted: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.muted
/** Borders, grid lines, empty progress tracks. */
val Line: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.line

/** Header gradient per level: débutant, intermédiaire, avancé, personnalisé, posture. */
fun levelBrush(level: Int): Brush = when (level) {
    0 -> Brush.linearGradient(listOf(Color(0xFF4F8BFF), BlueDark))
    1 -> Brush.linearGradient(listOf(Color(0xFFFFB04A), Color(0xFFFF6A1F)))
    2 -> Brush.linearGradient(listOf(Color(0xFFFF6B5E), Color(0xFFD7263D)))
    4 -> Brush.linearGradient(listOf(Color(0xFF2DD4BF), Teal))
    else -> Brush.linearGradient(listOf(Color(0xFF9B7BFF), Color(0xFF5B2EE8)))
}

fun levelColor(level: Int): Color = when (level) {
    0 -> Blue
    1 -> Orange
    2 -> Red
    4 -> Teal
    else -> Purple
}

private val lightScheme = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    secondary = Orange,
    background = LightPalette.bg,
    surface = LightPalette.bg,
    surfaceVariant = LightPalette.surface2,
    onBackground = LightPalette.ink,
    onSurface = LightPalette.ink,
    onSurfaceVariant = LightPalette.muted,
)

private val darkScheme = darkColorScheme(
    primary = Color(0xFF6E9BFF),
    onPrimary = Color.White,
    secondary = Orange,
    background = DarkPalette.bg,
    surface = DarkPalette.bg,
    surfaceVariant = DarkPalette.surface2,
    surfaceContainerHigh = Color(0xFF262833),
    surfaceContainerHighest = Color(0xFF2C2F3B),
    onBackground = DarkPalette.ink,
    onSurface = DarkPalette.ink,
    onSurfaceVariant = DarkPalette.muted,
    outline = Color(0xFF4A4E5E),
)

private val typography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun AbsTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPalette provides if (dark) DarkPalette else LightPalette) {
        MaterialTheme(colorScheme = if (dark) darkScheme else lightScheme, typography = typography, content = content)
    }
}
