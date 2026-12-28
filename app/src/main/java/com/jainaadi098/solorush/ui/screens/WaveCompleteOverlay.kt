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
import com.jainaadi098.solorush.game.WaveSummary
import com.jainaadi098.solorush.ui.theme.SoloRushColors

@Composable
fun WaveCompleteOverlay(
    summary: WaveSummary,
    totalScore: Int,
    onNextWave: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoloRushColors.Obsidian.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(430.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(SoloRushColors.SurfaceStrong)
                .border(2.dp, SoloRushColors.NeonGreen, RoundedCornerShape(18.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "WAVE ${summary.waveCleared} CLEARED",
                    color = SoloRushColors.NeonGreen,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.5.sp
                )
                Text(
                    text = "TOTAL SCORE: $totalScore",
                    color = SoloRushColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            // Wave stats breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WaveStatCard("KILLS", "${summary.waveKills}", Color.White, Modifier.weight(1f))
                WaveStatCard("ACCURACY", "${summary.waveAccuracyPercent}%", SoloRushColors.ElectricCyan, Modifier.weight(1f))
                WaveStatCard("BEST STREAK", "${summary.waveBestCombo}", SoloRushColors.WarningYellow, Modifier.weight(1f))
                WaveStatCard("BONUS", "+${summary.comboBonusPoints}", SoloRushColors.NeonGreen, Modifier.weight(1f))
            }

            // Next wave preview card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SoloRushColors.ElectricCyan.copy(alpha = 0.10f))
                    .border(1.dp, SoloRushColors.CyanBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NEXT: WAVE ${summary.nextWave}",
                    color = SoloRushColors.ElectricCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${summary.nextScoutCount} SCOUT",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.nextHeavyCount > 0) {
                        Text(
                            text = "${summary.nextHeavyCount} HEAVY",
                            color = SoloRushColors.TacticalRedOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OverlayActionButton(
                label = "DEPLOY WAVE ${summary.nextWave}",
                bgColor = SoloRushColors.ElectricCyan,
                textColor = SoloRushColors.Obsidian,
                onClick = onNextWave
            )
        }
    }
}

@Composable
private fun WaveStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, SoloRushColors.SubtleBorder, RoundedCornerShape(9.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = SoloRushColors.TextMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = color,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
        )
    }
}
