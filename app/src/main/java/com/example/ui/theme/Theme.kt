package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = JadePrimaryDark,
    onPrimary = JadeOnPrimaryDark,
    primaryContainer = JadePrimaryContainerDark,
    onPrimaryContainer = JadeOnPrimaryContainerDark,
    secondary = AmberSecondaryDark,
    onSecondary = AmberOnSecondaryDark,
    secondaryContainer = AmberSecondaryContainerDark,
    onSecondaryContainer = AmberOnSecondaryContainerDark,
    tertiary = RiverTertiaryDark,
    onTertiary = RiverOnTertiaryDark,
    tertiaryContainer = RiverTertiaryContainerDark,
    onTertiaryContainer = RiverOnTertiaryContainerDark,
    background = DawnDarkBackground,
    onBackground = DawnDarkOnBackground,
    surface = DawnDarkBackground,
    onSurface = DawnDarkOnBackground,
    surfaceVariant = DawnDarkSurfaceHighest,
    onSurfaceVariant = DawnDarkOnSurfaceVariant,
    surfaceContainerLowest = DawnDarkSurfaceLowest,
    surfaceContainerLow = DawnDarkSurfaceLow,
    surfaceContainer = DawnDarkSurface,
    surfaceContainerHigh = DawnDarkSurfaceHigh,
    surfaceContainerHighest = DawnDarkSurfaceHighest,
    outline = DawnDarkOutline,
    outlineVariant = DawnDarkOutlineVariant,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = JadePrimary,
    onPrimary = JadeOnPrimary,
    primaryContainer = JadePrimaryContainer,
    onPrimaryContainer = JadeOnPrimaryContainer,
    secondary = AmberSecondary,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberSecondaryContainer,
    onSecondaryContainer = AmberOnSecondaryContainer,
    tertiary = RiverTertiary,
    onTertiary = RiverOnTertiary,
    tertiaryContainer = RiverTertiaryContainer,
    onTertiaryContainer = RiverOnTertiaryContainer,
    background = MorningCreamBackground,
    onBackground = MorningOnBackground,
    surface = MorningCreamBackground,
    onSurface = MorningOnBackground,
    surfaceVariant = MorningSurfaceContainerHighest,
    onSurfaceVariant = MorningOnSurfaceVariant,
    surfaceContainerLowest = MorningSurfaceContainerLowest,
    surfaceContainerLow = MorningSurfaceContainerLow,
    surfaceContainer = MorningSurfaceContainer,
    surfaceContainerHigh = MorningSurfaceContainerHigh,
    surfaceContainerHighest = MorningSurfaceContainerHighest,
    outline = MorningOutline,
    outlineVariant = MorningOutlineVariant,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LichNhaMinhTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
