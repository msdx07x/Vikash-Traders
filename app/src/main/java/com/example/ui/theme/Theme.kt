package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0A2A66),
    secondary = SaffronOrange,
    onSecondary = Color.White,
    secondaryContainer = SaffronSoft,
    onSecondaryContainer = Color(0xFF6B2000),
    tertiary = MarigoldYellow,
    onTertiary = MarigoldDark,
    tertiaryContainer = Color(0xFFFFF3C4),
    onTertiaryContainer = Color(0xFF3E2D00),
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFEBEEF3),
    error = StockRed,
    onError = Color.White,
    errorContainer = StockRedSoft,
    onErrorContainer = Color(0xFF8A1812)
)

private val DarkColors = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFF061E4A),
    primaryContainer = Color(0xFF1A3A73),
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = Color(0xFFFF864A),
    onSecondary = Color(0xFF421200),
    secondaryContainer = Color(0xFF5A2107),
    onSecondaryContainer = Color(0xFFFFDCCB),
    tertiary = MarigoldYellow,
    onTertiary = MarigoldDark,
    tertiaryContainer = Color(0xFF4F3D00),
    onTertiaryContainer = Color(0xFFFFE68F),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceAlt,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF232B38),
    error = Color(0xFFFF6B63),
    onError = Color(0xFF4D0A06),
    errorContainer = Color(0xFF5C1915),
    onErrorContainer = Color(0xFFFFD6D3)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ApniDukanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
