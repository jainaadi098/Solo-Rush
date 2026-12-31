package com.jainaadi098.solorush.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jainaadi098.solorush.camera.RearCameraPreview
import com.jainaadi098.solorush.game.GameFrameSnapshot
import com.jainaadi098.solorush.ui.components.CompassLevelIndicator
import com.jainaadi098.solorush.ui.components.CrosshairOverlay
import com.jainaadi098.solorush.ui.components.RoomMiniMap
import com.jainaadi098.solorush.ui.components.WeaponOverlay
import com.jainaadi098.solorush.ui.components.drawOffscreenIndicator
import com.jainaadi098.solorush.ui.components.drawProjectedEnemy
import com.jainaadi098.solorush.ui.theme.SoloRushColors
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameScreen(
    state: GameFrameSnapshot,
    onViewportChanged: (Float, Float, Float) -> Unit,
    onFirePressed: () -> Unit,
    onFireReleased: () -> Unit,
    onReloadClick: () -> Unit,
    onSwitchWeaponClick: () -> Unit,
    onHealClick: () -> Unit,
    onEmoteClick: () -> Unit,
    onRecenterClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onNextWaveClick: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleMusic: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onPlayAgainClick: () -> Unit,
    onLobbyClick: () -> Unit
) {
    val density = LocalDensity.current.density
    val player = state.player
    val effects = state.effects

    val lowHpTransition = rememberInfiniteTransition(label = "low_hp_pulse")
    val lowHpPulse by lowHpTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "low_hp_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoloRushColors.Obsidian)
            .onSizeChanged { size ->
                onViewportChanged(size.width.toFloat(), size.height.toFloat(), density)
            }
    ) {
        // 1. Live Rear CameraX preview background
        RearCameraPreview(modifier = Modifier.fillMaxSize())

        // Slight dark tint to keep neon AR targets crisp in brightly lit rooms
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SoloRushColors.Obsidian.copy(alpha = 0.14f))
        )

        // 2. Lightweight 2D/flat AR Targets, HP Bars, Impact Rings, Particles & Offscreen Indicators
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(effects.shakeX.roundToInt(), effects.shakeY.roundToInt()) }
        ) {
            for (item in state.projectedEnemies) {
                if (item.projected.isInFront && item.projected.isOnScreen) {
                    drawProjectedEnemy(item, density)
                } else {
                    drawOffscreenIndicator(item, size.width, size.height, density)
                }
            }

            // Impact shock rings on drone hits
            for (ring in effects.impactRings) {
                val progress = (ring.ageSec / ring.durationSec).coerceIn(0f, 1f)
                val alpha = 1f - progress
                drawCircle(
                    color = Color(ring.colorHex).copy(alpha = alpha * 0.85f),
                    radius = 8f + ring.maxRadius * progress,
                    center = Offset(ring.x, ring.y),
                    style = Stroke(width = (3.5f * alpha).coerceAtLeast(0.8f))
                )
            }

            // Shatter particles
            for (p in effects.particles) {
                val lifeFrac = (1f - (p.ageSec / p.durationSec)).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(p.colorHex).copy(alpha = lifeFrac),
                    radius = p.size * (0.4f + lifeFrac * 0.6f),
                    center = Offset(p.x, p.y)
                )
            }
        }

        // 3. Floating Damage / Heal Numbers
        Box(modifier = Modifier.fillMaxSize()) {
            effects.floatingTexts.forEach { ft ->
                val alpha = (1f - (ft.ageSec / ft.durationSec)).coerceIn(0f, 1f)
                Text(
                    text = ft.text,
                    color = Color(ft.colorHex).copy(alpha = alpha),
                    fontSize = if (ft.isCrit) 20.sp else 16.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .offset { IntOffset(ft.x.roundToInt() - 24, ft.y.roundToInt() - 12) }
                )
            }
        }

        // 4. Weapon Silhouette Overlay (bob + recoil curve + reload dip + muzzle flash + tracer)
        WeaponOverlay(
            weapon = player.equippedWeapon,
            bobX = state.movement.bobOffsetX,
            bobY = state.movement.bobOffsetY,
            recoil = effects.recoilOffset,
            recoilLateral = effects.recoilLateral,
            recoilPitchDeg = effects.recoilPitchDeg,
            reloadProgress = player.reloadProgress,
            isReloading = player.isReloading,
            muzzleFlashAlpha = effects.muzzleFlashAlpha,
            muzzleFlashSeed = effects.muzzleFlashSeed,
            shellSparkAlpha = effects.shellSparkAlpha,
            tracerAlpha = effects.tracerAlpha
        )

        // 5. Damage Red Vignette / Low HP Pulse / Heal Green Edge Glow
        val dangerAlpha = maxOf(
            effects.damageVignetteAlpha * 0.55f,
            if (player.isLowHp && !player.isGameOver) lowHpPulse * 0.4f else 0f
        )
        if (dangerAlpha > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            SoloRushColors.TacticalRedOrange.copy(alpha = dangerAlpha)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.width * 0.58f
                    )
                )
            }
        }
        if (effects.healGlowAlpha > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            SoloRushColors.NeonGreen.copy(alpha = effects.healGlowAlpha * 0.42f)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.width * 0.6f
                    )
                )
            }
        }

        // 6. Center Crosshair & Hit Marker X
        CrosshairOverlay(
            isEnemyTargeted = state.isEnemyTargeted,
            dynamicSpread = state.movement.movementSpread + effects.crosshairBloom,
            hitMarkerAlpha = effects.hitMarkerAlpha,
            hitMarkerIsCrit = effects.hitMarkerIsCrit,
            hitMarkerIsKill = effects.hitMarkerIsKill
        )

        // 7. Emote Bounce Overlay (1.5s)
        val activeEmote = effects.activeEmote
        if (activeEmote != null) {
            val t = effects.emoteProgress
            val bounce = when {
                t < 0.18f -> (t / 0.18f) * 1.25f
                t < 0.30f -> 1.25f - ((t - 0.18f) / 0.12f) * 0.25f
                else -> 1.0f + sin(t * 14f) * 0.05f
            }
            val fadeOut = if (t > 0.72f) (1f - (t - 0.72f) / 0.28f).coerceIn(0f, 1f) else 1f
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-68).dp)
                    .scale(bounce)
                    .alpha(fadeOut)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SoloRushColors.SurfaceStrong)
                    .border(2.dp, Color(activeEmote.accentHex), RoundedCornerShape(18.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = activeEmote.symbol, fontSize = 28.sp)
                    Text(
                        text = activeEmote.label,
                        color = Color(activeEmote.accentHex),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                }
            }
        }

        // 8. PUBG-Style Two-Thumb HUD Controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // TOP LEFT: Pause Button + Mini Kill Feed
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HudChipButton(
                    label = "II PAUSE",
                    accent = Color.White,
                    onClick = onPauseClick
                )
                effects.killFeed.forEach { entry ->
                    val alpha = if (entry.ageSec > entry.durationSec - 0.6f) {
                        ((entry.durationSec - entry.ageSec) / 0.6f).coerceIn(0f, 1f)
                    } else 1f
                    Text(
                        text = entry.message,
                        color = Color(entry.colorHex).copy(alpha = alpha),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(SoloRushColors.SurfaceDark.copy(alpha = 0.72f * alpha))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // TOP CENTER: Wave, Remaining Enemies, Score, Timer + Minimal Combo Pill
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SoloRushColors.SurfaceDark)
                        .border(1.dp, SoloRushColors.CyanBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopStat("WAVE", "${player.wave}", SoloRushColors.ElectricCyan)
                    TopStat("LEFT", "${state.enemiesRemaining}", SoloRushColors.TacticalRedOrange)
                    TopStat("SCORE", "${player.score}", Color.White)
                    TopStat("TIME", formatTimer(player.roundTimeRemainingSec), SoloRushColors.NeonGreen)
                }

                if (player.comboCount >= 2) {
                    val comboColor = if (player.comboMultiplier >= 2.5f) {
                        SoloRushColors.TacticalRedOrange
                    } else {
                        SoloRushColors.WarningYellow
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(SoloRushColors.SurfaceDark)
                            .border(1.dp, comboColor.copy(alpha = 0.8f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format("x%.1f  •  %d STREAK", player.comboMultiplier, player.comboCount),
                            color = comboColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .width(92.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(player.comboTimerRatio)
                                    .background(comboColor)
                            )
                        }
                    }
                }
            }

            // TOP RIGHT: Re-center Button + Compact Top-View Room Mini-Map + Compass Level
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                HudChipButton(
                    label = "⌖ RE-CENTER",
                    accent = SoloRushColors.ElectricCyan,
                    onClick = onRecenterClick
                )
                RoomMiniMap(drones = state.projectedEnemies)
                CompassLevelIndicator(compass = state.compassLevel)
                if (!state.sensorAvailable) {
                    Text(
                        text = "No Gyro Detected",
                        color = SoloRushColors.TacticalRedOrange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(SoloRushColors.SurfaceDark)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // BOTTOM LEFT: Unlimited Health Kit (5s Cooldown Ring) & Emote Buttons
            Row(
                modifier = Modifier.align(Alignment.BottomStart),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isOnCooldown = player.medkitCooldownSec > 0.01f
                val isFullHp = player.hp >= player.maxHp
                val medBorder = when {
                    player.isHealing -> SoloRushColors.NeonGreen
                    isOnCooldown -> SoloRushColors.WarningYellow
                    isFullHp -> SoloRushColors.SubtleBorder
                    else -> SoloRushColors.NeonGreen
                }
                val medProgress = when {
                    player.isHealing -> player.healProgress
                    isOnCooldown -> player.medkitCooldownProgress
                    else -> 0f
                }
                val medProgressColor = if (player.isHealing) {
                    SoloRushColors.NeonGreen
                } else {
                    SoloRushColors.WarningYellow
                }
                CircularActionButton(
                    size = 64.dp,
                    borderColor = medBorder,
                    progress = medProgress,
                    progressColor = medProgressColor,
                    onClick = onHealClick
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when {
                                isOnCooldown -> "${kotlin.math.ceil(player.medkitCooldownSec).toInt()}s"
                                else -> "+"
                            },
                            color = when {
                                player.isHealing -> SoloRushColors.NeonGreen
                                isOnCooldown -> SoloRushColors.WarningYellow
                                isFullHp -> SoloRushColors.TextMuted
                                else -> SoloRushColors.NeonGreen
                            },
                            fontSize = if (isOnCooldown) 16.sp else 20.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = when {
                                player.isHealing -> "HEAL"
                                isOnCooldown -> "WAIT"
                                isFullHp -> "FULL"
                                else -> "MEDKIT"
                            },
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                CircularActionButton(
                    size = 56.dp,
                    borderColor = Color(player.equippedEmote.accentHex),
                    progress = 0f,
                    progressColor = Color(player.equippedEmote.accentHex),
                    onClick = onEmoteClick
                ) {
                    Text(text = player.equippedEmote.symbol, fontSize = 22.sp)
                }
            }

            // BOTTOM CENTER: Dual Shield + Health Tactical Indicators
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(250.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoloRushColors.SurfaceDark)
                    .border(1.2.dp, SoloRushColors.CyanBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Dual Shield Bar (0-50, #00F0FF)
                val shieldRatio = (player.shield.toFloat() / player.maxShield.toFloat()).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SHD",
                        color = SoloRushColors.ElectricCyan,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.width(24.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(shieldRatio)
                                .background(SoloRushColors.ElectricCyan)
                        )
                    }
                    Text(
                        text = "${player.shield}/${player.maxShield}",
                        color = SoloRushColors.ElectricCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.width(44.dp)
                    )
                }

                // Primary Health Bar (0-100, Green -> Yellow -> Red-Orange)
                val hpRatio = (player.hp.toFloat() / player.maxHp.toFloat()).coerceIn(0f, 1f)
                val hpColor = when {
                    hpRatio > 0.5f -> lerp(
                        SoloRushColors.WarningYellow,
                        SoloRushColors.NeonGreen,
                        (hpRatio - 0.5f) * 2f
                    )
                    else -> lerp(
                        SoloRushColors.TacticalRedOrange,
                        SoloRushColors.WarningYellow,
                        hpRatio * 2f
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "HP",
                        color = hpColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.width(24.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(hpRatio)
                                .background(hpColor)
                        )
                    }
                    Text(
                        text = "${player.hp}/${player.maxHp}",
                        color = hpColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        modifier = Modifier.width(44.dp)
                    )
                }
            }

            // BOTTOM RIGHT: Weapon Switch Pill + Reload Button + Large Thumb Fire Button
            Row(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                HudChipButton(
                    label = "⇄ ${player.equippedWeapon.shortName}",
                    accent = SoloRushColors.ElectricCyan,
                    onClick = onSwitchWeaponClick
                )
                CircularActionButton(
                    size = 64.dp,
                    borderColor = if (player.isReloading) SoloRushColors.WarningYellow else SoloRushColors.CyanBorder,
                    progress = if (player.isReloading) player.reloadProgress else 0f,
                    progressColor = SoloRushColors.ElectricCyan,
                    onClick = onReloadClick
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (player.isReloading) "..." else "${player.ammoInMag}/${player.equippedWeapon.magSize}",
                            color = if (player.ammoInMag <= 2 && !player.isReloading) {
                                SoloRushColors.TacticalRedOrange
                            } else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "RELOAD",
                            color = SoloRushColors.ElectricCyan,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Large Fire Button supporting both tap and press-and-hold (SMG auto-fire)
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    SoloRushColors.TacticalRedOrange.copy(alpha = 0.42f),
                                    SoloRushColors.SurfaceStrong
                                )
                            )
                        )
                        .border(
                            width = 2.6.dp,
                            color = if (state.isEnemyTargeted) SoloRushColors.TacticalRedOrange else SoloRushColors.ElectricCyan,
                            shape = CircleShape
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    onFirePressed()
                                    tryAwaitRelease()
                                    onFireReleased()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "FIRE",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = player.equippedWeapon.displayName,
                            color = SoloRushColors.ElectricCyan,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 9. Polished Pause Menu Overlay (Resume, Restart, SFX/Music Controls, Exit Lobby)
        if (player.isPaused && !player.isGameOver && !player.isWaveComplete) {
            PauseMenuOverlay(
                audioEnabled = state.audioEnabled,
                musicEnabled = state.musicEnabled,
                sfxVolume = state.sfxVolume,
                musicVolume = state.musicVolume,
                onResume = onResumeClick,
                onRestart = onPlayAgainClick,
                onRecenter = {
                    onRecenterClick()
                    onResumeClick()
                },
                onToggleAudio = onToggleAudio,
                onToggleMusic = onToggleMusic,
                onSfxVolumeChange = onSfxVolumeChange,
                onMusicVolumeChange = onMusicVolumeChange,
                onExitToLobby = onLobbyClick
            )
        }

        // 10. Wave-Completion Screen (stats breakdown, combo bonus & next-wave preview)
        val waveSummary = player.waveSummary
        if (player.isWaveComplete && waveSummary != null && !player.isGameOver) {
            WaveCompleteOverlay(
                summary = waveSummary,
                totalScore = player.score,
                onNextWave = onNextWaveClick
            )
        }

        // 11. Game Over / Round Summary Overlay
        if (player.isGameOver) {
            GameOverOverlay(
                player = player,
                newBestAchieved = state.newBestAchieved,
                onPlayAgain = onPlayAgainClick,
                onLobby = onLobbyClick
            )
        }
    }
}

@Composable
private fun HudChipButton(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SoloRushColors.SurfaceDark)
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun TopStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = SoloRushColors.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Text(text = value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun CircularActionButton(
    size: androidx.compose.ui.unit.Dp,
    borderColor: Color,
    progress: Float,
    progressColor: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(SoloRushColors.SurfaceDark)
            .border(1.6.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (progress > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 5.dp.toPx()
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = progress * 360f,
                    useCenter = false,
                    topLeft = Offset(strokeW * 0.5f, strokeW * 0.5f),
                    size = Size(this.size.width - strokeW, this.size.height - strokeW),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

@Composable
fun OverlayActionButton(
    label: String,
    bgColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.5.sp
        )
    }
}

private fun formatTimer(sec: Float): String {
    val total = sec.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return String.format("%d:%02d", m, s)
}
