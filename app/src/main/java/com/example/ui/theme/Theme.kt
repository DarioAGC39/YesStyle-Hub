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
    primary = DarkBerryRose,
    onPrimary = DarkOnBerryRose,
    primaryContainer = DarkBlushContainer,
    onPrimaryContainer = DarkOnBlushContainer,
    secondary = DarkChampagne,
    onSecondary = DarkOnChampagne,
    secondaryContainer = DarkChampagneContainer,
    onSecondaryContainer = DarkOnChampagneContainer,
    tertiary = DarkSage,
    onTertiary = DarkOnSage,
    tertiaryContainer = DarkSageContainer,
    onTertiaryContainer = DarkOnSageContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ClosingSoonRed,
    errorContainer = ClosingSoonContainer
)

private val LightColorScheme = lightColorScheme(
    primary = BerryRosePrimary,
    onPrimary = BerryRoseOnPrimary,
    primaryContainer = BlushContainer,
    onPrimaryContainer = OnBlushContainer,
    secondary = ChampagneSecondary,
    onSecondary = ChampagneOnSecondary,
    secondaryContainer = ChampagneContainer,
    onSecondaryContainer = OnChampagneContainer,
    tertiary = SageTertiary,
    onTertiary = SageOnTertiary,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    background = PorcelainBackground,
    onBackground = EspressoOnBackground,
    surface = PearlSurface,
    onSurface = EspressoOnBackground,
    surfaceVariant = SoftRoseSurfaceVariant,
    onSurfaceVariant = PlumMutedOnSurfaceVariant,
    outline = SoftOutline,
    outlineVariant = HairlineOutlineVariant,
    error = ClosingSoonRed,
    errorContainer = ClosingSoonContainer
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YesStyleHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
