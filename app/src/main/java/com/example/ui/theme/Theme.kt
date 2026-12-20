package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class EduExtendedColors(
    val isDark: Boolean,
    val glassFill: Color,
    val glassBorder: Color,
    val accentCyan: Color,
    val success: Color,
    val warning: Color,
    val streakGold: Color,
    val gradientStart: Color,
    val gradientEnd: Color
)

val LocalEduColors = staticCompositionLocalOf {
    EduExtendedColors(
        isDark = true,
        glassFill = GlassFillDark,
        glassBorder = GlassBorderDark,
        accentCyan = CyanGlow,
        success = EmeraldSoft,
        warning = AmberWarning,
        streakGold = GoldStreak,
        gradientStart = ElectricBlue,
        gradientEnd = VibrantViolet
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D3B8B),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = VibrantViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3B1E78),
    onSecondaryContainer = SoftLavender,
    tertiary = CyanGlow,
    onTertiary = MidnightNavy,
    tertiaryContainer = Color(0xFF0B3B4D),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = MidnightNavy,
    onBackground = DarkInk,
    surface = CosmicSlate,
    onSurface = DarkInk,
    surfaceVariant = ElevatedCosmic,
    onSurfaceVariant = DarkInkMuted,
    error = RoseError,
    onError = Color.White,
    outline = Color(0xFF33416B),
    outlineVariant = Color(0xFF1E2A4D)
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = VibrantViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = CloudCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    error = RoseError,
    onError = Color.White,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

val EduLiftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EduLiftTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        EduExtendedColors(
            isDark = true,
            glassFill = GlassFillDark,
            glassBorder = GlassBorderDark,
            accentCyan = CyanGlow,
            success = EmeraldSoft,
            warning = AmberWarning,
            streakGold = GoldStreak,
            gradientStart = ElectricBlue,
            gradientEnd = VibrantViolet
        )
    } else {
        EduExtendedColors(
            isDark = false,
            glassFill = GlassFillLight,
            glassBorder = GlassBorderLight,
            accentCyan = Color(0xFF0284C7),
            success = EmeraldSuccess,
            warning = AmberWarning,
            streakGold = Color(0xFFD97706),
            gradientStart = RoyalBlue,
            gradientEnd = VibrantViolet
        )
    }

    CompositionLocalProvider(LocalEduColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EduLiftTypography,
            shapes = EduLiftShapes,
            content = content
        )
    }
}
