package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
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

private val SubhaFrameLightColorScheme = lightColorScheme(
    primary = DeepNavyTeal,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftTint,
    onPrimaryContainer = DeepNavyTeal,
    secondary = StudioEmerald,
    onSecondary = Color.White,
    secondaryContainer = LiveGreenSoft,
    onSecondaryContainer = DeepNavyTeal,
    tertiary = ChampagneGold,
    onTertiary = Color.White,
    tertiaryContainer = GoldSoftTint,
    onTertiaryContainer = ObsidianInk,
    background = WarmAlabaster,
    onBackground = ObsidianInk,
    surface = StudioPaper,
    onSurface = ObsidianInk,
    surfaceVariant = SoftLinen,
    onSurfaceVariant = SlateInk,
    outline = HairlineStone,
    outlineVariant = Color(0xFFD5D1C8),
    error = RoseHeart,
    onError = Color.White,
    errorContainer = RoseSoftTint,
    onErrorContainer = RoseHeart
)

private val SubhaFrameDarkColorScheme = darkColorScheme(
    primary = BrightEmerald,
    onPrimary = MidnightCanvas,
    primaryContainer = Color(0xFF0E3A40),
    onPrimaryContainer = BrightEmerald,
    secondary = BrightNavyTeal,
    onSecondary = MidnightCanvas,
    secondaryContainer = Color(0xFF102A3A),
    onSecondaryContainer = BrightNavyTeal,
    tertiary = BrightGold,
    onTertiary = MidnightCanvas,
    tertiaryContainer = Color(0xFF2F2414),
    onTertiaryContainer = BrightGold,
    background = MidnightCanvas,
    onBackground = IvoryInk,
    surface = CharcoalGlass,
    onSurface = IvoryInk,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = MistInk,
    outline = DarkHairline,
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = MidnightCanvas,
    errorContainer = Color(0xFF3F1D21),
    onErrorContainer = Color(0xFFFCA5A5)
)

@Immutable
data class StudioExtendedColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val ambientGlow: Color,
    val goldAccent: Color,
    val liveGreen: Color,
    val liveGreenContainer: Color,
    val heartRed: Color,
    val darkChrome: Color,
    val isDark: Boolean
)

val LocalStudioColors = staticCompositionLocalOf {
    StudioExtendedColors(
        glassSurface = StudioPaper.copy(alpha = 0.88f),
        glassBorder = HairlineStone,
        ambientGlow = DeepNavyTeal.copy(alpha = 0.14f),
        goldAccent = ChampagneGold,
        liveGreen = LiveGreen,
        liveGreenContainer = LiveGreenSoft,
        heartRed = RoseHeart,
        darkChrome = ObsidianInk,
        isDark = false
    )
}

@Composable
fun SubhaFrameStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SubhaFrameDarkColorScheme else SubhaFrameLightColorScheme
    val extendedColors = if (darkTheme) {
        StudioExtendedColors(
            glassSurface = CharcoalGlass.copy(alpha = 0.86f),
            glassBorder = DarkHairline,
            ambientGlow = BrightEmerald.copy(alpha = 0.18f),
            goldAccent = BrightGold,
            liveGreen = LiveGreen,
            liveGreenContainer = Color(0xFF0A3327),
            heartRed = Color(0xFFF87171),
            darkChrome = Color(0xFF1E293B),
            isDark = true
        )
    } else {
        StudioExtendedColors(
            glassSurface = StudioPaper.copy(alpha = 0.88f),
            glassBorder = HairlineStone,
            ambientGlow = DeepNavyTeal.copy(alpha = 0.14f),
            goldAccent = ChampagneGold,
            liveGreen = LiveGreen,
            liveGreenContainer = LiveGreenSoft,
            heartRed = RoseHeart,
            darkChrome = ObsidianInk,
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
