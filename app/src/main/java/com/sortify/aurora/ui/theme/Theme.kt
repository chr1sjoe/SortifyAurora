package com.sortify.aurora.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.sortify.aurora.ui.components.AmbientBackdrop
import com.sortify.aurora.ui.components.LocalBlurredBackdrop
import com.sortify.aurora.ui.components.blurredBackdropSource
import com.sortify.aurora.ui.components.rememberBlurredBackdrop

enum class ThemeMode { DARK, LIGHT, SYSTEM }

val LocalSortifyDark = compositionLocalOf { true }

val SortifyEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0B1220),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF04202E),
    secondaryContainer = Color(0xFF0C3A52),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = Color(0xFF67E8F9),
    onTertiary = Color(0xFF042F3A),
    tertiaryContainer = Color(0xFF0E3B47),
    onTertiaryContainer = Color(0xFFA5F3FC),
    background = SortifyBrand.Obsidian,
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111A2B),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1B2740),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF0C1220),
    surfaceContainerLow = Color(0xFF101828),
    surfaceContainer = Color(0xFF111A2B),
    surfaceContainerHigh = Color(0xFF18243A),
    surfaceContainerHighest = Color(0xFF1D2A44),
    outline = Color(0xFF33415C),
    outlineVariant = Color(0xFF1E2A40),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3B1518),
    onErrorContainer = Color(0xFFFECACA)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0369A1),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF075985),
    tertiary = Color(0xFF0E7490),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF155E75),
    background = Color(0xFFF3F6FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF8),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F9FD),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEEF3FA),
    surfaceContainerHighest = Color(0xFFE6EDF8),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

object SortifyAccents {
    fun text(dark: Boolean): Color = if (dark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
    fun success(dark: Boolean): Color = if (dark) Color(0xFF34D399) else Color(0xFF047857)
}

@Composable
fun SortifyTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val blurredBackdrop = rememberBlurredBackdrop()
    CompositionLocalProvider(
        LocalSortifyDark provides dark,
        LocalBlurredBackdrop provides blurredBackdrop
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = SortifyTypography,
            shapes = SortifyShapes
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground
            ) {
                AmbientBackdrop(Modifier.blurredBackdropSource(blurredBackdrop))
                content()
            }
        }
    }
}
