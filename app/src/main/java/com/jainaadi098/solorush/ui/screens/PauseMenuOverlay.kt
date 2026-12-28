package com.jainaadi098.solorush.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jainaadi098.solorush.ui.theme.SoloRushColors

@Composable
fun PauseMenuOverlay(
    audioEnabled: Boolean,
    musicEnabled: Boolean,
    sfxVolume: Float,
    musicVolume: Float,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onRecenter: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleMusic: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onExitToLobby: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoloRushColors.Obsidian.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(380.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(SoloRushColors.SurfaceStrong)
                .border(1.8.dp, SoloRushColors.ElectricCyan, RoundedCornerShape(18.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "PAUSED",
                color = SoloRushColors.ElectricCyan,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )

            // Independent SFX & Music mute + volume sliders
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, SoloRushColors.SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AudioSliderRow(
                    label = "SFX",
                    enabled = audioEnabled,
                    volume = sfxVolume,
                    accent = SoloRushColors.NeonGreen,
                    onToggle = onToggleAudio,
                    onVolumeChange = onSfxVolumeChange
                )
                AudioSliderRow(
                    label = "MUSIC",
                    enabled = musicEnabled,
                    volume = musicVolume,
                    accent = SoloRushColors.ElectricCyan,
                    onToggle = onToggleMusic,
                    onVolumeChange = onMusicVolumeChange
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverlayActionButton(
                    label = "RESUME",
                    bgColor = SoloRushColors.ElectricCyan,
                    textColor = SoloRushColors.Obsidian,
                    onClick = onResume,
                    modifier = Modifier.weight(1f)
                )
                OverlayActionButton(
                    label = "RESTART",
                    bgColor = Color(0xFF1A253D),
                    textColor = Color.White,
                    onClick = onRestart,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverlayActionButton(
                    label = "RE-CENTER",
                    bgColor = Color(0xFF142033),
                    textColor = SoloRushColors.ElectricCyan,
                    onClick = onRecenter,
                    modifier = Modifier.weight(1f)
                )
                OverlayActionButton(
                    label = "EXIT LOBBY",
                    bgColor = SoloRushColors.TacticalRedOrange,
                    textColor = Color.White,
                    onClick = onExitToLobby,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AudioSliderRow(
    label: String,
    enabled: Boolean,
    volume: Float,
    accent: Color,
    onToggle: () -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(66.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (enabled) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
                .border(1.dp, if (enabled) accent else SoloRushColors.SubtleBorder, RoundedCornerShape(6.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (enabled) "$label ON" else "$label OFF",
                color = if (enabled) accent else SoloRushColors.TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            )
        }
        Slider(
            value = if (enabled) volume else 0f,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
        )
        Text(
            text = "${if (enabled) (volume * 100).toInt() else 0}%",
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(30.dp)
        )
    }
}
