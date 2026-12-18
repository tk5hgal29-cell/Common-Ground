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

private val LightColorScheme = lightColorScheme(
    primary = FlameRose,
    onPrimary = Color.White,
    primaryContainer = RoseBlush,
    onPrimaryContainer = RoseInk,
    secondary = EmeraldMint,
    onSecondary = Color.White,
    secondaryContainer = EmeraldTint,
    onSecondaryContainer = EmeraldInk,
    tertiary = SunsetCoral,
    onTertiary = Color.White,
    tertiaryContainer = SunsetTint,
    onTertiaryContainer = SunsetInk,
    background = CrispCanvas,
    onBackground = DeepInk,
    surface = PureCardWhite,
    onSurface = DeepInk,
    surfaceVariant = SoftRoseCanvas,
    onSurfaceVariant = SlateInk,
    surfaceContainerLowest = PureCardWhite,
    surfaceContainerLow = CrispCanvas,
    surfaceContainer = SoftRoseCanvas,
    surfaceContainerHigh = RoseSand,
    outline = OutlineRose,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerRose,
    onErrorContainer = RoseInk
)

private val DarkColorScheme = darkColorScheme(
    primary = NightFlameRose,
    onPrimary = RoseInk,
    primaryContainer = NightRoseContainer,
    onPrimaryContainer = RoseBlush,
    secondary = NightEmerald,
    onSecondary = EmeraldInk,
    secondaryContainer = NightEmeraldContainer,
    onSecondaryContainer = EmeraldTint,
    tertiary = NightSunset,
    onTertiary = SunsetInk,
    tertiaryContainer = NightSunsetContainer,
    onTertiaryContainer = SunsetTint,
    background = VelvetNightBg,
    onBackground = NightPearlText,
    surface = VelvetCardSurface,
    onSurface = NightPearlText,
    surfaceVariant = VelvetElevated,
    onSurfaceVariant = NightMutedText,
    surfaceContainerLowest = VelvetNightBg,
    surfaceContainerLow = VelvetCardSurface,
    surfaceContainer = VelvetElevated,
    outline = NightOutline
)

val CommonGroundShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun CommonGroundTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CommonGroundTypography,
        shapes = CommonGroundShapes,
        content = content
    )
}
