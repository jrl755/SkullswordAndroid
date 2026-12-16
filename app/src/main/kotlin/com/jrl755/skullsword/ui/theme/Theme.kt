package com.jrl755.skullsword.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFE0A458),
    onPrimary = Color(0xFF2B1900),
    primaryContainer = Color(0xFF563A12),
    onPrimaryContainer = Color(0xFFFFDDB5),
    secondary = Color(0xFFB4C2DB),
    onSecondary = Color(0xFF1F2B40),
    secondaryContainer = Color(0xFF2A2E4B),
    onSecondaryContainer = Color(0xFFDCE4F5),
    tertiary = Color(0xFFE58F7E),
    onTertiary = Color(0xFF3E140E),
    background = Color(0xFF131424),
    onBackground = Color(0xFFF3EFE6),
    surface = Color(0xFF1A1B2E),
    onSurface = Color(0xFFF3EFE6),
    surfaceVariant = Color(0xFF262844),
    onSurfaceVariant = Color(0xFFC6C5D6),
    outline = Color(0xFF4F5170),
    outlineVariant = Color(0xFF343654),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF8C5A18),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9DFB8),
    onPrimaryContainer = Color(0xFF2E1A00),
    secondary = Color(0xFF34395C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E5F6),
    onSecondaryContainer = Color(0xFF1A1B2E),
    tertiary = Color(0xFF8C3B30),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAF6EE),
    onBackground = Color(0xFF1C1B18),
    surface = Color(0xFFF6F1E6),
    onSurface = Color(0xFF1C1B18),
    surfaceVariant = Color(0xFFEAE2D2),
    onSurfaceVariant = Color(0xFF4C463B),
    outline = Color(0xFF7D7567),
    outlineVariant = Color(0xFFD2C8B6),
)

private val SkullswordTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
)

@Composable
fun SkullswordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = SkullswordTypography,
        content = content,
    )
}
