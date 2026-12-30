package com.example.dailyexercisetracker.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF0A6B4B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EFE1),
    onPrimaryContainer = Color(0xFF00382A),
    secondary = Color(0xFF4B635A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9E8E0),
    onSecondaryContainer = Color(0xFF12201A),
    tertiary = Color(0xFFA84A12),
    onTertiary = Color.White,
    background = Color(0xFFF4F7F5),
    onBackground = Color(0xFF141B18),
    surface = Color(0xFFF4F7F5),
    onSurface = Color(0xFF141B18),
    surfaceVariant = Color(0xFFE1E8E4),
    onSurfaceVariant = Color(0xFF4A5751),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEBF0ED),
    surfaceContainerHighest = Color(0xFFE1E8E4),
    outline = Color(0xFF75827B),
    outlineVariant = Color(0xFFCDD6D1),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FDBAC),
    onPrimary = Color(0xFF003826),
    primaryContainer = Color(0xFF12442F),
    onPrimaryContainer = Color(0xFFB4F1D3),
    secondary = Color(0xFFB2CCC0),
    onSecondary = Color(0xFF1D352B),
    secondaryContainer = Color(0xFF2A3B33),
    onSecondaryContainer = Color(0xFFD5E7DD),
    tertiary = Color(0xFFFFB68F),
    onTertiary = Color(0xFF542100),
    background = Color(0xFF0D1311),
    onBackground = Color(0xFFE0E7E3),
    surface = Color(0xFF0D1311),
    onSurface = Color(0xFFE0E7E3),
    surfaceVariant = Color(0xFF2C3632),
    onSurfaceVariant = Color(0xFFABB8B1),
    surfaceContainerLowest = Color(0xFF090E0C),
    surfaceContainerLow = Color(0xFF161E1A),
    surfaceContainer = Color(0xFF161E1A),
    surfaceContainerHigh = Color(0xFF1F2824),
    surfaceContainerHighest = Color(0xFF2C3632),
    outline = Color(0xFF7F8C85),
    outlineVariant = Color(0xFF36413C),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

private const val TABULAR_NUMBERS = "tnum"

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 38.sp,
        lineHeight = 44.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = TABULAR_NUMBERS,
    ),
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TABULAR_NUMBERS,
    ),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = TABULAR_NUMBERS,
    ),
)

@Composable
fun ExerciseTrackerTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
