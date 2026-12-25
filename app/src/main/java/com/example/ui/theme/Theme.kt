package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AquaMeezanDarkColorScheme = darkColorScheme(
    primary = AquaCyan,
    onPrimary = AbyssNavy,
    primaryContainer = DeepSapphire,
    onPrimaryContainer = PureFrost,
    secondary = GlacialMint,
    onSecondary = AbyssNavy,
    secondaryContainer = GlassSurfaceElevated,
    onSecondaryContainer = GlacialMint,
    tertiary = CrystalSky,
    onTertiary = AbyssNavy,
    background = AbyssNavy,
    onBackground = PureFrost,
    surface = DeepOcean,
    onSurface = PureFrost,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = MistText,
    surfaceContainerLowest = AbyssNavy,
    surfaceContainerLow = DeepOcean,
    surfaceContainer = MidnightTeal,
    surfaceContainerHigh = GlassSurface,
    surfaceContainerHighest = GlassSurfaceElevated,
    outline = GlassBorder,
    outlineVariant = GlassSurfaceElevated,
    error = StatusCoral,
    onError = AbyssNavy
)

val AquaMeezanShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AquaMeezanTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AquaMeezanDarkColorScheme,
        typography = AppTypography,
        shapes = AquaMeezanShapes,
        content = content
    )
}
