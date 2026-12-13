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

// Devipaksha Sharodiya — "Sharodiya Alo" Light Color Scheme
private val SubhaFrameLightColorScheme = lightColorScheme(
    primary = SindoorCrimson,
    onPrimary = Color(0xFFFFFBF4),
    primaryContainer = SindoorSoftTint,
    onPrimaryContainer = RoyalMaroonMid,
    secondary = TempleGold,
    onSecondary = Color(0xFF261013),
    secondaryContainer = MarigoldSoftTint,
    onSecondaryContainer = Color(0xFF5A3B09),
    tertiary = RoyalMaroonMid,
    onTertiary = Color(0xFFFFF8EC),
    tertiaryContainer = MarigoldSoftTint,
    onTertiaryContainer = MahoganyInk,
    background = KoraSilkIvory,
    onBackground = MahoganyInk,
    surface = SandalwoodPaper,
    onSurface = MahoganyInk,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = TerracottaSlate,
    outline = KoraGoldHairline,
    outlineVariant = Color(0xFFEBD9BC),
    error = RoseHeart,
    onError = Color.White,
    errorContainer = RoseSoftTint,
    onErrorContainer = RoseHeart
)

// Devipaksha Sharodiya — "Sandhya Aarati" Royal Velvet Dark Color Scheme
private val SubhaFrameDarkColorScheme = darkColorScheme(
    primary = DiyaGold,
    onPrimary = SandhyaVelvetCanvas,
    primaryContainer = Color(0xFF3E181E),
    onPrimaryContainer = DiyaGold,
    secondary = BrightAltaRose,
    onSecondary = SandhyaVelvetCanvas,
    secondaryContainer = Color(0xFF45131D),
    onSecondaryContainer = Color(0xFFFFCBD1),
    tertiary = TempleGold,
    onTertiary = SandhyaVelvetCanvas,
    tertiaryContainer = Color(0xFF35220F),
    onTertiaryContainer = DiyaGold,
    background = SandhyaVelvetCanvas,
    onBackground = ShankhaIvoryInk,
    surface = TempleBurgundyGlass,
    onSurface = ShankhaIvoryInk,
    surfaceVariant = VelvetCardElevated,
    onSurfaceVariant = SandalwoodMistInk,
    outline = VelvetHairline,
    outlineVariant = Color(0xFF3A1A20),
    error = Color(0xFFF87171),
    onError = SandhyaVelvetCanvas,
    errorContainer = Color(0xFF4A1720),
    onErrorContainer = Color(0xFFFECACA)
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
        glassSurface = SandalwoodPaper.copy(alpha = 0.94f),
        glassBorder = KoraGoldHairline,
        ambientGlow = TempleGold.copy(alpha = 0.22f),
        goldAccent = TempleGold,
        sindoorAccent = SindoorCrimson,
        heroStart = RoyalMaroonDeep,
        heroMid = RoyalMaroonMid,
        heroEnd = RoyalMaroonHighlight,
        liveGreen = LiveGreen,
        liveGreenContainer = LiveGreenSoft,
        heartRed = RoseHeart,
        darkChrome = RoyalMaroonDeep,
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
            glassSurface = TempleBurgundyGlass.copy(alpha = 0.92f),
            glassBorder = DiyaGold.copy(alpha = 0.30f),
            ambientGlow = DiyaGold.copy(alpha = 0.18f),
            goldAccent = DiyaGold,
            sindoorAccent = BrightAltaRose,
            heroStart = Color(0xFF2A070D),
            heroMid = Color(0xFF4C0D18),
            heroEnd = Color(0xFF210509),
            liveGreen = BrightEmerald,
            liveGreenContainer = Color(0xFF0A2E20),
            heartRed = Color(0xFFFB7185),
            darkChrome = Color(0xFF280B10),
            isDark = true
        )
    } else {
        StudioExtendedColors(
            glassSurface = SandalwoodPaper.copy(alpha = 0.95f),
            glassBorder = KoraGoldHairline,
            ambientGlow = TempleGold.copy(alpha = 0.22f),
            goldAccent = TempleGold,
            sindoorAccent = SindoorCrimson,
            heroStart = RoyalMaroonDeep,
            heroMid = RoyalMaroonMid,
            heroEnd = RoyalMaroonHighlight,
            liveGreen = LiveGreen,
            liveGreenContainer = LiveGreenSoft,
            heartRed = RoseHeart,
            darkChrome = RoyalMaroonDeep,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    // Status bar sits over Royal Maroon curved hero banners in both light & dark Sharodiya themes
                    isAppearanceLightStatusBars = false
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
