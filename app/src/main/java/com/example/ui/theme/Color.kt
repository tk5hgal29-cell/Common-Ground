package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Light Palette: Vivid Flame-Rose, Sunset Coral, Emerald Mint, Crisp White Canvas
val FlameRose = Color(0xFFFF4458)
val FlameRoseDeep = Color(0xFFD92644)
val RoseBlush = Color(0xFFFFE5E8)
val RoseInk = Color(0xFF4F0B18)

val SunsetCoral = Color(0xFFFF7854)
val SunsetTint = Color(0xFFFFECE5)
val SunsetInk = Color(0xFF4F1F0D)

val EmeraldMint = Color(0xFF0E9F6E)
val EmeraldTint = Color(0xFFDDF7EC)
val EmeraldInk = Color(0xFF063B29)

val BerryPlum = Color(0xFF962FBF)
val StoryGold = Color(0xFFFEDA75)
val StoryOrange = Color(0xFFFA7E1E)
val StoryPink = Color(0xFFD62976)
val StoryPurple = Color(0xFF962FBF)
val StoryIndigo = Color(0xFF4F5BD5)

val CrispCanvas = Color(0xFFFCF8F8)
val SoftRoseCanvas = Color(0xFFF6ECEF)
val PureCardWhite = Color(0xFFFFFFFF)
val RoseSand = Color(0xFFECE0E3)

val DeepInk = Color(0xFF171928)
val SlateInk = Color(0xFF565B73)
val OutlineRose = Color(0xFFE2D4D8)
val ErrorCrimson = Color(0xFFD92644)
val ErrorContainerRose = Color(0xFFFFE1E5)

// Dark Palette: Velvet Night Ink with Vivid Coral-Rose & Emerald Highlights
val VelvetNightBg = Color(0xFF0E1019)
val VelvetCardSurface = Color(0xFF181B2A)
val VelvetElevated = Color(0xFF23273B)
val NightPearlText = Color(0xFFF9F5F6)
val NightMutedText = Color(0xFFB7BCD1)
val NightFlameRose = Color(0xFFFF6B7C)
val NightRoseContainer = Color(0xFF5C1826)
val NightEmerald = Color(0xFF4ADEA8)
val NightEmeraldContainer = Color(0xFF113F30)
val NightSunset = Color(0xFFFF9675)
val NightSunsetContainer = Color(0xFF572617)
val NightOutline = Color(0xFF363C57)

object VividGradients {
    val storyRingBrush: Brush = Brush.linearGradient(
        colors = listOf(StoryGold, StoryOrange, StoryPink, StoryPurple, StoryIndigo)
    )

    val flameButtonBrush: Brush = Brush.horizontalGradient(
        colors = listOf(FlameRose, SunsetCoral)
    )

    val matchGlowBrush: Brush = Brush.linearGradient(
        colors = listOf(FlameRose, StoryPink, StoryPurple)
    )

    val emeraldActionBrush: Brush = Brush.horizontalGradient(
        colors = listOf(EmeraldMint, Color(0xFF14B8A6))
    )

    val cardPhotoScrim: Brush = Brush.verticalGradient(
        colors = listOf(
            Color(0x28000000),
            Color(0x14000000),
            Color(0x990D0E18),
            Color(0xEC0D0E18)
        )
    )
}
