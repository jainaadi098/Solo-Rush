package com.jainaadi098.solorush.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jainaadi098.solorush.game.EmoteType
import com.jainaadi098.solorush.game.GameFrameSnapshot
import com.jainaadi098.solorush.game.WeaponConfig
import com.jainaadi098.solorush.game.WeaponType
import com.jainaadi098.solorush.ui.components.LobbyBackdrop
import com.jainaadi098.solorush.ui.components.WeaponPreviewGraphic
import com.jainaadi098.solorush.ui.theme.SoloRushColors

@Composable
fun LobbyScreen(
    state: GameFrameSnapshot,
    cameraPermissionDenied: Boolean,
    onSelectWeapon: (WeaponType) -> Unit,
    onSelectEmote: (EmoteType) -> Unit,
    onToggleAudio: () -> Unit,
    onToggleHaptics: () -> Unit,
    onStartClick: () -> Unit,
    onRetryPermission: () -> Unit
) {
    val selectedWeapon = state.player.equippedWeapon
    val selectedEmote = state.player.equippedEmote

    Box(modifier = Modifier.fillMaxSize()) {
        LobbyBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Header: Title, Persisted Records, Audio/Haptics Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SOLO",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "RUSH",
                        color = SoloRushColors.ElectricCyan,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SoloRushColors.ElectricCyan.copy(alpha = 0.14f))
                            .border(1.dp, SoloRushColors.CyanBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "OFFLINE AR",
                            color = SoloRushColors.ElectricCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatBadge(label = "BEST", value = "${state.player.bestScore}", accent = SoloRushColors.ElectricCyan)
                    StatBadge(label = "WAVE", value = "${state.player.bestWave}", accent = SoloRushColors.NeonGreen)
                    TogglePill(
                        label = if (state.audioEnabled) "SFX ON" else "SFX OFF",
                        active = state.audioEnabled,
                        onClick = onToggleAudio
                    )
                    TogglePill(
                        label = if (state.hapticsEnabled) "VIBE ON" else "VIBE OFF",
                        active = state.hapticsEnabled,
                        onClick = onToggleHaptics
                    )
                }
            }

            // Main Content: Left Equipped Card + Emotes | Right Weapon Row + Start Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left column: Equipped Gun Preview + Emote Selector
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SoloRushColors.SurfaceDark)
                            .border(1.2.dp, SoloRushColors.CyanBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "EQUIPPED LOADOUT",
                                        color = SoloRushColors.TextMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.2.sp
                                    )
                                    Text(
                                        text = selectedWeapon.displayName,
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.5.sp
                                    )
                                }
                                Text(
                                    text = selectedWeapon.tag,
                                    color = SoloRushColors.ElectricCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            WeaponPreviewGraphic(
                                weapon = selectedWeapon,
                                isSelected = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MiniStat("DMG", "${selectedWeapon.damage}")
                                MiniStat("MAG", "${selectedWeapon.magSize}")
                                MiniStat("RELOAD", String.format("%.1fs", selectedWeapon.reloadDurationMs / 1000f))
                                MiniStat("MODE", if (selectedWeapon.isFullAuto) "AUTO" else "SEMI")
                            }
                        }
                    }

                    // Emote selector row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoloRushColors.SurfaceDark)
                            .border(1.dp, SoloRushColors.SubtleBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EMOTE",
                            color = SoloRushColors.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.width(2.dp))
                        WeaponConfig.allEmotes.forEach { emote ->
                            val isSelected = emote == selectedEmote
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        if (isSelected) Color(emote.accentHex).copy(alpha = 0.22f)
                                        else Color.White.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) Color(emote.accentHex) else SoloRushColors.SubtleBorder,
                                        shape = RoundedCornerShape(7.dp)
                                    )
                                    .clickable { onSelectEmote(emote) }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${emote.symbol} ${emote.label}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Right column: Horizontal Gun Selector + Multiplayer Placeholder + Start Button
                Column(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "SELECT WEAPON",
                            color = SoloRushColors.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WeaponConfig.allWeapons.forEach { weapon ->
                                WeaponCard(
                                    weapon = weapon,
                                    isSelected = weapon == selectedWeapon,
                                    onClick = { onSelectWeapon(weapon) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Permission warning (only shown if user denied camera permission)
                    if (cameraPermissionDenied) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SoloRushColors.TacticalRedOrange.copy(alpha = 0.18f))
                                .border(1.dp, SoloRushColors.TacticalRedOrange, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Camera permission needed for AR view.",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "RETRY",
                                color = SoloRushColors.ElectricCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onRetryPermission() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Bottom Action Row: Coming Soon Chip + Big START Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.46f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SoloRushColors.SurfaceDark)
                                .border(1.dp, SoloRushColors.SubtleBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "LOCAL MULTIPLAYER",
                                    color = Color(0x77FFFFFF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "COMING SOON",
                                    color = SoloRushColors.ElectricCyan.copy(alpha = 0.55f),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp
                                )
                            }
                        }

                        Button(
                            onClick = onStartClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SoloRushColors.ElectricCyan,
                                contentColor = SoloRushColors.Obsidian
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .weight(0.54f)
                                .height(54.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                SoloRushColors.ElectricCyan,
                                                Color(0xFF3BF5FF)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "START",
                                    color = SoloRushColors.Obsidian,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 3.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponCard(
    weapon: WeaponType,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) SoloRushColors.ElectricCyan else SoloRushColors.SubtleBorder
    val bgColor = if (isSelected) {
        SoloRushColors.ElectricCyan.copy(alpha = 0.14f)
    } else {
        SoloRushColors.SurfaceDark
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (isSelected) 1.8.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = weapon.displayName,
            color = if (isSelected) SoloRushColors.ElectricCyan else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
        WeaponPreviewGraphic(
            weapon = weapon,
            isSelected = isSelected,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${weapon.damage} DMG",
                color = SoloRushColors.TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${weapon.magSize} RD",
                color = if (isSelected) Color.White else SoloRushColors.TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SoloRushColors.SurfaceDark)
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(text = label, color = SoloRushColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(text = value, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun TogglePill(label: String, active: Boolean, onClick: () -> Unit) {
    val color = if (active) SoloRushColors.NeonGreen else SoloRushColors.TextMuted
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SoloRushColors.SurfaceDark)
            .border(1.dp, if (active) SoloRushColors.NeonGreen.copy(alpha = 0.65f) else SoloRushColors.SubtleBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Text(text = label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = SoloRushColors.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Text(text = value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}
