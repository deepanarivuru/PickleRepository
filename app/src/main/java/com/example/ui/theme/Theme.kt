package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = ChiliCrimson,
    onPrimary = OnChiliCrimson,
    primaryContainer = SpicedBlushContainer,
    onPrimaryContainer = OnSpicedBlush,
    secondary = TurmericGold,
    onSecondary = OnTurmericGold,
    secondaryContainer = TurmericWashContainer,
    onSecondaryContainer = OnTurmericWash,
    tertiary = CurryLeafGreen,
    onTertiary = OnChiliCrimson,
    tertiaryContainer = CurryLeafContainer,
    onTertiaryContainer = OnCurryLeafContainer,
    background = CreamBackground,
    onBackground = EspressoInk,
    surface = IvorySurface,
    onSurface = EspressoInk,
    surfaceVariant = WarmSandSurfaceVariant,
    onSurfaceVariant = MutedSpiceBrown,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = WarmSandSurfaceContainer,
    surfaceContainer = WarmSandSurfaceContainer,
    surfaceContainerHigh = WarmSandSurfaceVariant,
    outline = OutlineWarm,
    outlineVariant = OutlineVariantWarm,
    error = ErrorRed,
    errorContainer = ErrorContainerLight
)

private val DarkColors = darkColorScheme(
    primary = DarkChiliPrimary,
    onPrimary = OnDarkChiliPrimary,
    primaryContainer = DarkChiliContainer,
    onPrimaryContainer = OnDarkChiliContainer,
    secondary = DarkTurmericSecondary,
    onSecondary = OnDarkTurmericSecondary,
    secondaryContainer = DarkTurmericContainer,
    onSecondaryContainer = OnDarkTurmericContainer,
    tertiary = DarkVegGreen,
    onTertiary = OnDarkChiliPrimary,
    tertiaryContainer = DarkVegContainer,
    onTertiaryContainer = DarkVegGreen,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant
)

val DeepaPicklesShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DeepaPicklesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = DeepaPicklesTypography,
        shapes = DeepaPicklesShapes,
        content = content
    )
}
