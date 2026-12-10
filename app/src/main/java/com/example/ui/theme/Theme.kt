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

private val DarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = Color(0xFF1A1200),
    primaryContainer = AmberGoldContainer,
    onPrimaryContainer = Color(0xFFFFDF94),
    secondary = ElectricTeal,
    onSecondary = Color(0xFF00201C),
    secondaryContainer = ElectricTealContainer,
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = CinemaCoral,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = CinemaCoralContainer,
    onTertiaryContainer = Color(0xFFFFDAD9),
    background = ObsidianBg,
    onBackground = DarkOnSurface,
    surface = ObsidianSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = ObsidianOutline,
    error = CinemaCoral
)

private val LightColorScheme = lightColorScheme(
    primary = LightAmber,
    onPrimary = Color.White,
    primaryContainer = LightAmberContainer,
    onPrimaryContainer = Color(0xFF3A2000),
    secondary = LightTeal,
    onSecondary = Color.White,
    secondaryContainer = LightTealContainer,
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = LightCoral,
    onTertiary = Color.White,
    tertiaryContainer = LightCoralContainer,
    onTertiaryContainer = Color(0xFF410006),
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    error = LightCoral
)

val StreamLogShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun StreamLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = StreamLogTypography,
        shapes = StreamLogShapes,
        content = content
    )
}
