package com.jainaadi098.solorush.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jainaadi098.solorush.game.PlayerState
import com.jainaadi098.solorush.game.RoundEndReason
import com.jainaadi098.solorush.ui.theme.SoloRushColors

@Composable
fun GameOverOverlay(
    player: PlayerState,
    newBestAchieved: Boolean,
    onPlayAgain: () -> Unit,
    onLobby: () -> Unit
) {
    val isVictory = player.endReason == RoundEndReason.TIME_UP && player.hp > 0
    val titleText = if (isVictory) "ROUND COMPLETE" else "ELIMINATED"
    val accent = if (isVictory) SoloRushColors.NeonGreen else SoloRushColors.TacticalRedOrange

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoloRushColors.Obsidian.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(440.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(SoloRushColors.SurfaceStrong)
                .border(2.dp, accent, RoundedCornerShape(18.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = titleText,
                    color = accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.5.sp
                )
                if (newBestAchieved) {
                    Text(
                        text = "NEW BEST",
                        color = SoloRushColors.Obsidian,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SoloRushColors.ElectricCyan)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Primary run summary grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatCard("SCORE", "${player.score}", SoloRushColors.ElectricCyan, Modifier.weight(1f))
                SummaryStatCard("WAVE", "${player.wave}", Color.White, Modifier.weight(1f))
                SummaryStatCard("KILLS", "${player.kills}", Color.White, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatCard("ACCURACY", "${player.accuracyPercent}%", SoloRushColors.NeonGreen, Modifier.weight(1f))
                SummaryStatCard("BEST COMBO", "${player.bestCombo}x", SoloRushColors.TacticalRedOrange, Modifier.weight(1f))
                SummaryStatCard("BEST SCORE", "${player.bestScore}", SoloRushColors.WarningYellow, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OverlayActionButton(
                    label = "LOBBY",
                    bgColor = Color(0xFF1A253D),
                    textColor = Color.White,
                    onClick = onLobby,
                    modifier = Modifier.weight(1f)
                )
                OverlayActionButton(
                    label = "PLAY AGAIN",
                    bgColor = SoloRushColors.ElectricCyan,
                    textColor = SoloRushColors.Obsidian,
                    onClick = onPlayAgain,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, SoloRushColors.SubtleBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = SoloRushColors.TextMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            color = color,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black
        )
    }
}
