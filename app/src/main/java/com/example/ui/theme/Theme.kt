package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NovaDarkColorScheme = darkColorScheme(
    primary = PulsarCyan,
    onPrimary = SpaceVoid,
    primaryContainer = NebulaGlass,
    onPrimaryContainer = StarWhite,
    secondary = NovaViolet,
    onSecondary = StarWhite,
    secondaryContainer = DeepViolet,
    onSecondaryContainer = StarWhite,
    tertiary = SupernovaRose,
    onTertiary = StarWhite,
    background = SpaceVoid,
    onBackground = StarWhite,
    surface = NebulaSurface,
    onSurface = StarWhite,
    surfaceVariant = NebulaSurfaceElevated,
    onSurfaceVariant = StardustMuted,
    surfaceContainerLowest = SpaceVoid,
    surfaceContainerLow = NebulaSurface,
    surfaceContainer = NebulaSurfaceElevated,
    surfaceContainerHigh = NebulaGlass,
    outline = CosmicBorder,
    outlineVariant = CosmicBorder.copy(alpha = 0.55f),
    error = SupernovaRose,
    onError = StarWhite
)

val NovaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NovaPlayerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content
    )
}
