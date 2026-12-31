package com.ember.streaks.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalEmberColors = staticCompositionLocalOf<EmberPalette> { DarkEmberPalette }

private fun EmberPalette.toColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accentPrimary,
            onPrimary = Color(0xFF0A0605),
            primaryContainer = Color(0xFF3B1B10),
            onPrimaryContainer = accentGlow,
            secondary = accentGlow,
            onSecondary = Color(0xFF1A0D07),
            tertiary = success,
            onTertiary = Color(0xFF052017),
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            outline = glassBorder,
            outlineVariant = cardOverlay
        )
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFE4D6),
            onPrimaryContainer = Color(0xFF471502),
            secondary = accentGlow,
            onSecondary = Color(0xFF301003),
            tertiary = success,
            onTertiary = Color.White,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            outline = glassBorder,
            outlineVariant = cardOverlay
        )
    }
}

@Composable
fun EmberTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkEmberPalette else LightEmberPalette
    CompositionLocalProvider(LocalEmberColors provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = EmberTypography,
            content = content
        )
    }
}

object EmberTheme {
    val colors: EmberPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalEmberColors.current
}
