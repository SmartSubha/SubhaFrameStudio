package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// NAUX.PARTY — Crisp Swiss Light Color Scheme (Optional Light Mode)
private val SubhaFrameLightColorScheme = lightColorScheme(
    primary = NauxLightInk,
    onPrimary = Color.White,
    primaryContainer = NauxLightVoltTint,
    onPrimaryContainer = NauxLightInk,
    secondary = NauxViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE9FF),
    onSecondaryContainer = Color(0xFF2B2166),
    tertiary = NauxLightVoltInk,
    onTertiary = Color.White,
    tertiaryContainer = NauxLightVoltTint,
    onTertiaryContainer = NauxLightInk,
    background = NauxLightCanvas,
    onBackground = NauxLightInk,
    surface = NauxLightSurface,
    onSurface = NauxLightInk,
    surfaceVariant = NauxLightVariant,
    onSurfaceVariant = NauxLightSlate,
    outline = NauxLightHairline,
    outlineVariant = NauxLightHairline,
    error = NauxCoral,
    onError = Color.White,
    errorContainer = NauxCoralLightBg,
    onErrorContainer = NauxCoral
)

// NAUX.PARTY — Signature Obsidian Dark Studio Console Color Scheme (Default)
private val SubhaFrameDarkColorScheme = darkColorScheme(
    primary = NauxVolt,
    onPrimary = NauxObsidianCanvas,
    primaryContainer = NauxVoltContainer,
    onPrimaryContainer = NauxVolt,
    secondary = NauxViolet,
    onSecondary = Color.White,
    secondaryContainer = NauxVioletContainer,
    onSecondaryContainer = Color(0xFFD5CEFF),
    tertiary = NauxVolt,
    onTertiary = NauxObsidianCanvas,
    tertiaryContainer = NauxVoltContainer,
    onTertiaryContainer = NauxVolt,
    background = NauxObsidianCanvas,
    onBackground = NauxChalkInk,
    surface = NauxCarbonSurface,
    onSurface = NauxChalkInk,
    surfaceVariant = NauxCarbonElevated,
    onSurfaceVariant = NauxZincInk,
    outline = NauxHairlineStrong,
    outlineVariant = NauxHairline,
    error = NauxCoral,
    onError = Color.White,
    errorContainer = NauxCoralDarkBg,
    onErrorContainer = Color(0xFFFFB3BC)
)

@Immutable
data class StudioExtendedColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val ambientGlow: Color,
    val goldAccent: Color,
    val sindoorAccent: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val liveGreen: Color,
    val liveGreenContainer: Color,
    val heartRed: Color,
    val darkChrome: Color,
    val isDark: Boolean
)

val LocalStudioColors = staticCompositionLocalOf {
    StudioExtendedColors(
        glassSurface = NauxCarbonSurface.copy(alpha = 0.94f),
        glassBorder = NauxHairline,
        ambientGlow = NauxVolt.copy(alpha = 0.14f),
        goldAccent = NauxVolt,
        sindoorAccent = NauxViolet,
        heroStart = NauxCarbonSurface,
        heroMid = NauxCarbonElevated,
        heroEnd = NauxObsidianCanvas,
        liveGreen = NauxLiveGreen,
        liveGreenContainer = NauxLiveGreenDarkBg,
        heartRed = NauxCoral,
        darkChrome = NauxCarbonSurface,
        isDark = true
    )
}

@Composable
fun SubhaFrameStudioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SubhaFrameDarkColorScheme else SubhaFrameLightColorScheme
    val extendedColors = if (darkTheme) {
        StudioExtendedColors(
            glassSurface = NauxCarbonSurface.copy(alpha = 0.94f),
            glassBorder = NauxHairline,
            ambientGlow = NauxVolt.copy(alpha = 0.14f),
            goldAccent = NauxVolt,
            sindoorAccent = NauxViolet,
            heroStart = Color(0xFF141419),
            heroMid = Color(0xFF1A1A23),
            heroEnd = NauxObsidianCanvas,
            liveGreen = NauxLiveGreen,
            liveGreenContainer = NauxLiveGreenDarkBg,
            heartRed = NauxCoral,
            darkChrome = Color(0xFF131318),
            isDark = true
        )
    } else {
        StudioExtendedColors(
            glassSurface = NauxLightSurface.copy(alpha = 0.96f),
            glassBorder = NauxLightHairline,
            ambientGlow = NauxViolet.copy(alpha = 0.10f),
            goldAccent = NauxLightInk,
            sindoorAccent = NauxViolet,
            heroStart = Color(0xFF111115),
            heroMid = Color(0xFF1B1B22),
            heroEnd = Color(0xFF0D0D11),
            liveGreen = Color(0xFF15803D),
            liveGreenContainer = NauxLiveGreenLightBg,
            heartRed = NauxCoral,
            darkChrome = Color(0xFF111115),
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalStudioColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
