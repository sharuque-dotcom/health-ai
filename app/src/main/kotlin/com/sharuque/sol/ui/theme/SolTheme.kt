package com.sharuque.sol.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.sharuque.sol.domain.models.*

// ─── Color Palette ────────────────────────────────────────────────────────────

object SolColors {
    // High Energy / High Readiness
    val AmberPrimary = Color(0xFFF59E0B)
    val TealSecondary = Color(0xFF0D9488)
    val AmberContainer = Color(0xFF1A1000)

    // Recovery / Low Readiness
    val LavenderPrimary = Color(0xFF8B5CF6)
    val BlueSoft = Color(0xFF3B82F6)
    val LavenderContainer = Color(0xFF0F0820)

    // Night Mode
    val WarmRed = Color(0xFFDC2626)
    val NightOrange = Color(0xFFEA580C)
    val NightBackground = Color(0xFF0A0A08)

    // Focus Mode
    val FocusWhite = Color(0xFFFFFFFF)
    val FocusBlack = Color(0xFF000000)

    // Default
    val IndigoPrimary = Color(0xFF6366F1)
    val EmeraldSecondary = Color(0xFF10B981)
    val DarkBackground = Color(0xFF0D1117)
    val SurfaceElevated = Color(0xFF161B22)
    val OnSurface = Color(0xFFE6EDF3)
    val OnSurfaceVariant = Color(0xFF8B949E)

    // Status colors
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)
    val Info = Color(0xFF3B82F6)
}

// ─── Dynamic Color Scheme ─────────────────────────────────────────────────────

@Composable
fun solColorScheme(uiState: SolUiState): ColorScheme {
    return when {
        uiState.dayPhase == DayPhase.NIGHT ->
            nightColorScheme()

        uiState.energyLevel == EnergyLevel.HIGH && uiState.readinessScore != null && uiState.readinessScore >= 75 ->
            highEnergyColorScheme()

        uiState.energyLevel == EnergyLevel.LOW ->
            recoveryColorScheme()

        uiState.cognitiveLoad == CognitiveLoad.HIGH ->
            focusColorScheme()

        else ->
            defaultColorScheme()
    }
}

private fun highEnergyColorScheme() = darkColorScheme(
    primary = SolColors.AmberPrimary,
    secondary = SolColors.TealSecondary,
    background = SolColors.DarkBackground,
    surface = SolColors.SurfaceElevated,
    onBackground = SolColors.OnSurface,
    onSurface = SolColors.OnSurface,
    onSurfaceVariant = SolColors.OnSurfaceVariant,
    primaryContainer = Color(0xFF2D1F00),
    onPrimary = Color(0xFF1A0F00)
)

private fun recoveryColorScheme() = darkColorScheme(
    primary = SolColors.LavenderPrimary,
    secondary = SolColors.BlueSoft,
    background = Color(0xFF0A0F1A),
    surface = Color(0xFF111827),
    onBackground = Color(0xFFD1D5DB),
    onSurface = Color(0xFFD1D5DB),
    onSurfaceVariant = Color(0xFF6B7280),
    primaryContainer = Color(0xFF1A0A3D)
)

private fun nightColorScheme() = darkColorScheme(
    primary = SolColors.WarmRed,
    secondary = SolColors.NightOrange,
    background = SolColors.NightBackground,
    surface = Color(0xFF0F0F0D),
    onBackground = Color(0xFFE5C9A8),
    onSurface = Color(0xFFE5C9A8),
    onSurfaceVariant = Color(0xFF8B7355),
    primaryContainer = Color(0xFF1A0800)
)

private fun focusColorScheme() = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    secondary = Color(0xFFCCCCCC),
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF999999)
)

private fun defaultColorScheme() = darkColorScheme(
    primary = SolColors.IndigoPrimary,
    secondary = SolColors.EmeraldSecondary,
    background = SolColors.DarkBackground,
    surface = SolColors.SurfaceElevated,
    onBackground = SolColors.OnSurface,
    onSurface = SolColors.OnSurface,
    onSurfaceVariant = SolColors.OnSurfaceVariant,
    primaryContainer = Color(0xFF1E1B4B),
    onPrimary = Color(0xFFFFFFFF)
)

// ─── SOL Theme Composable ─────────────────────────────────────────────────────

@Composable
fun SolTheme(
    solUiState: SolUiState = SolUiState(),
    content: @Composable () -> Unit
) {
    val colorScheme = solColorScheme(solUiState)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SolTypography,
        content = content
    )
}
