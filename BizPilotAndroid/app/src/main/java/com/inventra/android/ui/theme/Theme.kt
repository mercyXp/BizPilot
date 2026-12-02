package com.inventra.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class InventraExtraColors(
    val isDark: Boolean,
    val gridLine: Color,
    val cardBorder: Color,
    val heroCard: Color,
    val softAccentBg: Color,
    val mutedText: Color,
    val successText: Color,
    val successBg: Color,
    val dangerText: Color,
    val dangerBg: Color,
    val warningText: Color,
    val warningBg: Color,
    val aiText: Color,
    val aiBg: Color
)

val LocalInventraColors = staticCompositionLocalOf {
    InventraExtraColors(
        isDark = false,
        gridLine = LightGridLine,
        cardBorder = LightBorder,
        heroCard = HeroSlate,
        softAccentBg = InventraBlueSoft,
        mutedText = InkMuted,
        successText = SuccessGreen,
        successBg = SuccessBgLight,
        dangerText = DangerRed,
        dangerBg = DangerBgLight,
        warningText = WarningAmber,
        warningBg = WarningBgLight,
        aiText = AiPurple,
        aiBg = AiBgLight
    )
}

private val LightColors = lightColorScheme(
    primary = InventraBlue,
    onPrimary = Color.White,
    primaryContainer = InventraBlueSoft,
    onPrimaryContainer = InventraBlue,
    secondary = InventraTeal,
    onSecondary = Color.White,
    secondaryContainer = InventraTealSoft,
    onSecondaryContainer = InventraTealDark,
    tertiary = AiPurple,
    background = LightCanvas,
    onBackground = InkPrimary,
    surface = LightSurface,
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = InkSecondary,
    outline = LightBorder,
    error = DangerRed,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = InventraBlueLight,
    onPrimary = Color(0xFF0A192F),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = InventraTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = InventraTealSoft,
    tertiary = Color(0xFFA78BFA),
    background = DarkCanvas,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = DarkBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

@Composable
fun InventraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val extras = if (darkTheme) {
        InventraExtraColors(
            isDark = true,
            gridLine = DarkGridLine,
            cardBorder = DarkBorder,
            heroCard = Color(0xFF0F172A),
            softAccentBg = Color(0xFF1E293B),
            mutedText = Color(0xFF94A3B8),
            successText = Color(0xFF4ADE80),
            successBg = SuccessBgDark,
            dangerText = Color(0xFFF87171),
            dangerBg = DangerBgDark,
            warningText = Color(0xFFFBBF24),
            warningBg = WarningBgDark,
            aiText = Color(0xFFC4B5FD),
            aiBg = AiBgDark
        )
    } else {
        InventraExtraColors(
            isDark = false,
            gridLine = LightGridLine,
            cardBorder = LightBorder,
            heroCard = HeroSlate,
            softAccentBg = InventraBlueSoft,
            mutedText = InkMuted,
            successText = SuccessGreen,
            successBg = SuccessBgLight,
            dangerText = DangerRed,
            dangerBg = DangerBgLight,
            warningText = WarningAmber,
            warningBg = WarningBgLight,
            aiText = AiPurple,
            aiBg = AiBgLight
        )
    }

    CompositionLocalProvider(LocalInventraColors provides extras) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography(),
            content = content
        )
    }
}
