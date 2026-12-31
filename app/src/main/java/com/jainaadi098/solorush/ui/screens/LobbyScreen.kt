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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jainaadi098.solorush.game.DifficultyMode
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
    onSelectDifficulty: (DifficultyMode) -> Unit,
    onToggleAudio: () -> Unit,
    onToggleMusic: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onToggleHaptics: () -> Unit,
    onResetProfileStats: () -> Unit,
    onStartClick: () -> Unit,
    onRetryPermission: () -> Unit
) {
    val selectedWeapon = state.player.equippedWeapon
    val selectedEmote = state.player.equippedEmote
    var showProfile by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LobbyBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Header: Title, Profile Trigger, Persisted Records & Quick Audio/Haptics Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SOLO",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "RUSH",
                        color = SoloRushColors.ElectricCyan,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SoloRushColors.ElectricCyan.copy(alpha = 0.14f))
                            .border(1.dp, SoloRushColors.CyanBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "V1 OFFLINE AR",
                            color = SoloRushColors.ElectricCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatBadge(label = "BEST", value = "${state.profile.bestScore}", accent = SoloRushColors.ElectricCyan)
                    StatBadge(label = "WAVE", value = "${state.profile.highestWave}", accent = SoloRushColors.NeonGreen)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SoloRushColors.ElectricCyan.copy(alpha = 0.18f))
                            .border(1.dp, SoloRushColors.ElectricCyan, RoundedCornerShape(8.dp))
                            .clickable { showProfile = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "PROFILE",
                            color = SoloRushColors.ElectricCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                    }
                    TogglePill(
                        label = if (state.audioEnabled) "SFX" else "SFX OFF",
                        active = state.audioEnabled,
                        activeColor = SoloRushColors.NeonGreen,
                        onClick = onToggleAudio
                    )
                    TogglePill(
                        label = if (state.musicEnabled) "BGM" else "BGM OFF",
                        active = state.musicEnabled,
                        activeColor = SoloRushColors.ElectricCyan,
                        onClick = onToggleMusic
                    )
                    TogglePill(
                        label = if (state.hapticsEnabled) "VIBE" else "VIBE OFF",
                        active = state.hapticsEnabled,
                        activeColor = SoloRushColors.WarningYellow,
                        onClick = onToggleHaptics
                    )
                }
            }

            // Main Content: Left Equipped Loadout + Audio Mixer + Emotes | Right Weapon Row + Start Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left column: Equipped Gun Preview with Tactical Stat Bars + Emote Selector
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SoloRushColors.SurfaceDark)
                            .border(1.3.dp, SoloRushColors.CyanBorder, RoundedCornerShape(14.dp))
                            .padding(11.dp)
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
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.2.sp
                                    )
                                    Text(
                                        text = selectedWeapon.displayName,
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                                Text(
                                    text = selectedWeapon.tag,
                                    color = SoloRushColors.ElectricCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            WeaponPreviewGraphic(
                                weapon = selectedWeapon,
                                isSelected = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                            )

                            // Compact neon weapon performance bars
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                WeaponStatBar(
                                    label = "DMG",
                                    ratio = (selectedWeapon.damage / 60f).coerceIn(0f, 1f),
                                    valueText = "${selectedWeapon.damage}",
                                    color = SoloRushColors.TacticalRedOrange
                                )
                                WeaponStatBar(
                                    label = "RATE",
                                    ratio = ((600f - selectedWeapon.fireIntervalMs) / 520f).coerceIn(0.15f, 1f),
                                    valueText = if (selectedWeapon.isFullAuto) "AUTO" else "SEMI",
                                    color = SoloRushColors.ElectricCyan
                                )
                                WeaponStatBar(
                                    label = "MAG",
                                    ratio = (selectedWeapon.magSize / 30f).coerceIn(0f, 1f),
                                    valueText = "${selectedWeapon.magSize}",
                                    color = SoloRushColors.NeonGreen
                                )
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
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EMOTE",
                            color = SoloRushColors.TextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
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
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${emote.symbol} ${emote.label}",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Right column: 4-Weapon Selector + Independent Audio Sliders + Start Controls
                Column(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SELECT WEAPON",
                            color = SoloRushColors.TextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                    // Compact Lobby Audio Level Row (independent SFX / BGM volume)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoloRushColors.SurfaceDark)
                            .border(1.dp, SoloRushColors.SubtleBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LobbyVolumeMini(
                            label = "SFX",
                            value = if (state.audioEnabled) state.sfxVolume else 0f,
                            color = SoloRushColors.NeonGreen,
                            onChange = onSfxVolumeChange,
                            modifier = Modifier.weight(1f)
                        )
                        LobbyVolumeMini(
                            label = "BGM",
                            value = if (state.musicEnabled) state.musicVolume else 0f,
                            color = SoloRushColors.ElectricCyan,
                            onChange = onMusicVolumeChange,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Difficulty Mode Toggle: EASY (Stable Targets) vs HARD (Moving Targets)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoloRushColors.SurfaceDark)
                            .border(1.dp, SoloRushColors.SubtleBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MODE",
                            color = SoloRushColors.TextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        DifficultyMode.entries.forEach { mode ->
                            val isSelected = state.player.difficulty == mode
                            val accent = if (mode == DifficultyMode.EASY) {
                                SoloRushColors.NeonGreen
                            } else {
                                SoloRushColors.TacticalRedOrange
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.22f)
                                        else Color.White.copy(alpha = 0.04f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.4.dp else 1.dp,
                                        color = if (isSelected) accent else SoloRushColors.SubtleBorder,
                                        shape = RoundedCornerShape(7.dp)
                                    )
                                    .clickable { onSelectDifficulty(mode) }
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${mode.label} · ${mode.subtitle}",
                                    color = if (isSelected) accent else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.7.sp,
                                    maxLines = 1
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
                                .padding(horizontal = 12.dp, vertical = 6.dp),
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
                                .weight(0.44f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SoloRushColors.SurfaceDark)
                                .border(1.dp, SoloRushColors.SubtleBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "LOCAL MULTIPLAYER",
                                    color = Color(0x77FFFFFF),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "COMING SOON",
                                    color = SoloRushColors.ElectricCyan.copy(alpha = 0.55f),
                                    fontSize = 8.sp,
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
                                .weight(0.56f)
                                .height(46.dp)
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
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 3.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showProfile) {
            ProfileOverlay(
                profile = state.profile,
                onResetStats = onResetProfileStats,
                onDismiss = { showProfile = false }
            )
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
        SoloRushColors.ElectricCyan.copy(alpha = 0.16f)
    } else {
        SoloRushColors.SurfaceDark
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (isSelected) 1.8.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = weapon.shortName,
            color = if (isSelected) SoloRushColors.ElectricCyan else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            maxLines = 1
        )
        WeaponPreviewGraphic(
            weapon = weapon,
            isSelected = isSelected,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${weapon.damage} DMG",
                color = SoloRushColors.TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${weapon.magSize} RD",
                color = if (isSelected) Color.White else SoloRushColors.TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun WeaponStatBar(label: String, ratio: Float, valueText: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = SoloRushColors.TextMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .background(color)
            )
        }
        Text(
            text = valueText,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun LobbyVolumeMini(
    label: String,
    value: Float,
    color: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.width(26.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            ),
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
        )
        Text(
            text = "${(value * 100).toInt()}%",
            color = SoloRushColors.TextMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.width(30.dp)
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SoloRushColors.SurfaceDark)
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, color = SoloRushColors.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Text(text = value, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun TogglePill(label: String, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    val color = if (active) activeColor else SoloRushColors.TextMuted
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SoloRushColors.SurfaceDark)
            .border(
                1.dp,
                if (active) activeColor.copy(alpha = 0.65f) else SoloRushColors.SubtleBorder,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(text = label, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}
