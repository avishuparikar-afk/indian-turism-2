package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightHeritageColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracotta,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = DeepTealSecondary,
    onSecondary = OnDeepTeal,
    secondaryContainer = DeepTealContainer,
    onSecondaryContainer = OnDeepTealContainer,
    tertiary = MarigoldTertiary,
    onTertiary = OnMarigold,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = OnMarigoldContainer,
    background = SandstoneBackground,
    onBackground = EspressoInk,
    surface = SandstoneSurface,
    onSurface = EspressoInk,
    surfaceVariant = SandstoneSurfaceVariant,
    onSurfaceVariant = MutedUmber,
    surfaceContainerLowest = SandstoneBackground,
    surfaceContainerLow = SandstoneCard,
    surfaceContainer = SandstoneCard,
    surfaceContainerHigh = SandstoneCardHigh,
    surfaceContainerHighest = SandstoneSurfaceVariant,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant
)

private val DarkHeritageColorScheme = darkColorScheme(
    primary = TerracottaDarkPrimary,
    onPrimary = OnTerracottaDark,
    primaryContainer = TerracottaDarkContainer,
    onPrimaryContainer = OnTerracottaDarkContainer,
    secondary = LagoonTealDark,
    onSecondary = OnLagoonTealDark,
    secondaryContainer = LagoonTealDarkContainer,
    onSecondaryContainer = OnLagoonTealDarkContainer,
    tertiary = BurnishedGoldDark,
    onTertiary = OnBurnishedGoldDark,
    tertiaryContainer = BurnishedGoldDarkContainer,
    onTertiaryContainer = OnBurnishedGoldDarkContainer,
    background = WarmObsidian,
    onBackground = WarmCreamInk,
    surface = WarmObsidian,
    onSurface = WarmCreamInk,
    surfaceVariant = SmokedSandstoneVariant,
    onSurfaceVariant = WarmAshText,
    surfaceContainerLowest = WarmObsidian,
    surfaceContainerLow = SmokedSandstone,
    surfaceContainer = SmokedSandstone,
    surfaceContainerHigh = SmokedSandstoneVariant,
    surfaceContainerHighest = SmokedSandstoneVariant,
    outline = DarkWarmOutline,
    outlineVariant = SmokedSandstoneVariant
)

val IndiaExplorerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IndiaExplorerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkHeritageColorScheme else LightHeritageColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = IndiaExplorerTypography,
        shapes = IndiaExplorerShapes,
        content = content
    )
}
