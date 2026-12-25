package com.jainaadi098.solorush.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SoloRushColors {
    val Obsidian = Color(0xFF0B0F19)
    val SurfaceDark = Color(0xB30B0F19) // #0B0F19 at 70% opacity
    val SurfaceStrong = Color(0xD90B0F19)
    val ElectricCyan = Color(0xFF00F0FF)
    val TacticalRedOrange = Color(0xFFFF4D00)
    val NeonGreen = Color(0xFF00E676)
    val WarningYellow = Color(0xFFFFD600)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextMuted = Color(0xB3FFFFFF)
    val CyanBorder = Color(0x8000F0FF)
    val SubtleBorder = Color(0x33FFFFFF)
}

private val SoloRushColorScheme = darkColorScheme(
    primary = SoloRushColors.ElectricCyan,
    secondary = SoloRushColors.NeonGreen,
    error = SoloRushColors.TacticalRedOrange,
    background = SoloRushColors.Obsidian,
    surface = SoloRushColors.Obsidian,
    onPrimary = SoloRushColors.Obsidian,
    onSecondary = SoloRushColors.Obsidian,
    onBackground = SoloRushColors.TextPrimary,
    onSurface = SoloRushColors.TextPrimary
)

@Composable
fun SoloRushTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SoloRushColorScheme,
        content = content
    )
}
