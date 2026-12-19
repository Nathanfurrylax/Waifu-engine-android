package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColors = darkColorScheme(
    primary = VioletDark,
    onPrimary = Color(0xFF1A1033),
    primaryContainer = VioletDeep,
    onPrimaryContainer = Color(0xFFE9DFFF),
    secondary = CategoryDirectColor,
    onSecondary = Color(0xFFFFFFFF),
    tertiary = CategoryNeighborColor,
    onTertiary = Color(0xFF062511),
    background = ObsidianBg,
    onBackground = ObsidianText,
    surface = ObsidianBg,
    onSurface = ObsidianText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = ObsidianMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = Color(0xFF191922),
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = Color(0xFF2B2B38),
    outline = ObsidianLine,
    outlineVariant = Color(0xFF262634),
    error = FavoriteRose,
    onError = Color.White
)

private val LightColors = lightColorScheme(
    primary = VioletPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = CategoryDirectColor,
    onSecondary = Color.White,
    tertiary = CategoryNeighborColor,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightText,
    surface = LightBg,
    onSurface = LightText,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightMuted,
    surfaceContainerLowest = LightBg,
    surfaceContainerLow = Color(0xFFFAFAFC),
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardHigh,
    surfaceContainerHighest = Color(0xFFE4E4EE),
    outline = LightLine,
    outlineVariant = Color(0xFFE8E8F0),
    error = FavoriteRose,
    onError = Color.White
)

val WaifuShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WaifuEngineTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = WaifuTypography,
        shapes = WaifuShapes,
        content = content
    )
}
