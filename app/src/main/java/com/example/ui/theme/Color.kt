package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class EvoThemePalette(
    val modeKey: String,
    val label: String,
    val subtitle: String,
    val bgMain: Color,
    val bgElevated: Color,
    val bgSubtle: Color,
    val surfaceControl: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val shadowLight: Color,
    val shadowDark: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentFlame: Color,
    val accentAmber: Color,
    val cardBorder: Color,
    val controlBorder: Color,
    val isDark: Boolean = false,
    val cardCornerRadius: Dp = 20.dp,
    val smallCornerRadius: Dp = 12.dp,
    val borderWidth: Dp = 1.dp,
    val isMinimalist: Boolean = true
)

/**
 * Refined Architectural Light Minimalism:
 * Cool stone canvas (#F1F3F6), pure white elevated cards (#FFFFFF),
 * crisp mist control fills (#F3F5F9), and unmistakable hairline borders.
 */
val MinimalismLightPalette = EvoThemePalette(
    modeKey = "minimalism",
    label = "Minimalism",
    subtitle = "Crisp Architectural Paper",
    bgMain = Color(0xFFF1F3F6),
    bgElevated = Color(0xFFFFFFFF),
    bgSubtle = Color(0xFFE8ECF2),
    surfaceControl = Color(0xFFF3F5F9),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF7B8596),
    shadowLight = Color(0xFFFFFFFF),
    shadowDark = Color(0x160F172A),
    accentPrimary = Color(0xFF18181B),
    accentSecondary = Color(0xFF059669),
    accentFlame = Color(0xFFE11D48),
    accentAmber = Color(0xFFD97706),
    cardBorder = Color(0xFFD7DCE5),
    controlBorder = Color(0xFFC3CBD8),
    isDark = false,
    cardCornerRadius = 20.dp,
    smallCornerRadius = 12.dp,
    borderWidth = 1.dp,
    isMinimalist = true
)

val ALL_EVO_PALETTES: Map<String, EvoThemePalette> = mapOf(
    "minimalism" to MinimalismLightPalette
)

fun normalizeMinimalThemeKey(modeKey: String = "minimalism"): String = "minimalism"

fun getEvoPalette(modeKey: String = "minimalism"): EvoThemePalette = MinimalismLightPalette

fun parseHexColor(hex: String, fallback: Color = Color(0xFF4F46E5)): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
