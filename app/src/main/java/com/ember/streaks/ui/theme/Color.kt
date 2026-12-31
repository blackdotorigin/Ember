package com.ember.streaks.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class EmberPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceGlass: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentPrimary: Color,
    val accentGlow: Color,
    val success: Color,
    val warningMuted: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val cardOverlay: Color
)

val DarkEmberPalette = EmberPalette(
    isDark = true,
    background = Color(0xFF07080D),
    surface = Color(0xFF10131C),
    surfaceElevated = Color(0xFF171B26),
    surfaceGlass = Color(0xB8141824),
    glassBorder = Color(0x1FFFFFFF),
    textPrimary = Color(0xFFF5F7FC),
    textSecondary = Color(0xFFA0A8BC),
    textTertiary = Color(0xFF626B80),
    accentPrimary = Color(0xFFFF6B35),
    accentGlow = Color(0xFFFF9A5C),
    success = Color(0xFF34D399),
    warningMuted = Color(0xFFD99B52),
    shimmerBase = Color(0xFF141824),
    shimmerHighlight = Color(0xFF252B3D),
    cardOverlay = Color(0x14FFFFFF)
)

val LightEmberPalette = EmberPalette(
    isDark = false,
    background = Color(0xFFF4F5F8),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFCFDFE),
    surfaceGlass = Color(0xCCFFFFFF),
    glassBorder = Color(0x140E1320),
    textPrimary = Color(0xFF111520),
    textSecondary = Color(0xFF565E73),
    textTertiary = Color(0xFF8B93A7),
    accentPrimary = Color(0xFFEA5822),
    accentGlow = Color(0xFFFF8652),
    success = Color(0xFF0D9F6E),
    warningMuted = Color(0xFFC27A27),
    shimmerBase = Color(0xFFE7EAF2),
    shimmerHighlight = Color(0xFFF6F8FC),
    cardOverlay = Color(0x0A0E1320)
)
