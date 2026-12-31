package com.jainaadi098.solorush.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.jainaadi098.solorush.core.Projection3D
import com.jainaadi098.solorush.game.DroneBehavior
import com.jainaadi098.solorush.game.EnemyType
import com.jainaadi098.solorush.game.ProjectedEnemy
import com.jainaadi098.solorush.game.SwoopPhase
import com.jainaadi098.solorush.game.WeaponType
import com.jainaadi098.solorush.sensor.CompassLevelSnapshot
import com.jainaadi098.solorush.ui.theme.SoloRushColors
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Lightweight 2D/flat tactical Compose Canvas target renderer with distance-scaled
 * silhouettes, high-contrast neon borders for low-light rooms, telegraph warning rings,
 * and floating world-space HP bars with delayed white damage trail.
 */
fun DrawScope.drawProjectedEnemy(item: ProjectedEnemy, density: Float) {
    val enemy = item.enemy
    val p = item.projected
    if (!p.isInFront || !p.isOnScreen) return

    val cx = p.screenX
    val cy = p.screenY
    val depthScale = (5.0f / p.depth.coerceIn(2.0f, 10.0f)).coerceIn(0.62f, 1.48f)
    val baseRadius = enemy.type.baseRadiusDp * density * depthScale * enemy.spawnScale * 0.85f
    if (baseRadius <= 1f) return

    val pulse = 0.5f + 0.5f * sin(enemy.ageSec * (if (enemy.isTelegraphing) 20f else 5f))
    val isHitFlash = enemy.hitFlashSec > 0f

    val accentColor = when {
        isHitFlash -> Color.White
        enemy.isTelegraphing -> SoloRushColors.TacticalRedOrange
        enemy.type == EnemyType.HEAVY_BOT -> SoloRushColors.TacticalRedOrange
        enemy.type == EnemyType.POPUP_TARGET -> SoloRushColors.NeonGreen
        else -> SoloRushColors.ElectricCyan
    }

    val coreColor = when {
        isHitFlash -> Color.White
        enemy.isTelegraphing -> Color(0xFFFF6D00)
        enemy.type == EnemyType.HEAVY_BOT -> SoloRushColors.TacticalRedOrange
        enemy.type == EnemyType.POPUP_TARGET -> SoloRushColors.NeonGreen
        else -> SoloRushColors.TacticalRedOrange
    }

    // Subtle glow halo when targeted or telegraphing
    if (item.isTargeted || enemy.isTelegraphing) {
        drawCircle(
            color = (if (enemy.isTelegraphing) SoloRushColors.TacticalRedOrange else SoloRushColors.ElectricCyan)
                .copy(alpha = 0.24f + pulse * 0.24f),
            radius = baseRadius * (1.30f + pulse * 0.14f),
            center = Offset(cx, cy)
        )
    }

    when (enemy.type) {
        EnemyType.SCOUT_DRONE -> {
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val a = Math.toRadians(60.0 * i - 30.0)
                    val vx = cx + (cos(a) * baseRadius).toFloat()
                    val vy = cy + (sin(a) * baseRadius).toFloat()
                    if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
                }
                close()
            }
            drawPath(hex, color = SoloRushColors.Obsidian.copy(alpha = 0.86f))
            drawPath(hex, color = accentColor, style = Stroke(width = 3.2f * density / 2.2f))

            val finLen = baseRadius * 1.42f
            drawLine(
                color = accentColor.copy(alpha = 0.92f),
                start = Offset(cx - finLen, cy),
                end = Offset(cx - baseRadius * 0.72f, cy),
                strokeWidth = 3f * density / 2.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = accentColor.copy(alpha = 0.92f),
                start = Offset(cx + baseRadius * 0.72f, cy),
                end = Offset(cx + finLen, cy),
                strokeWidth = 3f * density / 2.2f,
                cap = StrokeCap.Round
            )

            drawCircle(
                color = coreColor,
                radius = baseRadius * (0.34f + if (enemy.isTelegraphing) pulse * 0.1f else 0f),
                center = Offset(cx, cy)
            )
            drawCircle(Color.White, radius = baseRadius * 0.14f, center = Offset(cx, cy))
        }

        EnemyType.HEAVY_BOT -> {
            val oct = Path().apply {
                val r = baseRadius * 1.06f
                for (i in 0 until 8) {
                    val a = Math.toRadians(45.0 * i + 22.5)
                    val vx = cx + (cos(a) * r).toFloat()
                    val vy = cy + (sin(a) * r).toFloat()
                    if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
                }
                close()
            }
            drawPath(oct, color = SoloRushColors.Obsidian.copy(alpha = 0.90f))
            drawPath(oct, color = accentColor, style = Stroke(width = 4.2f * density / 2.2f))

            val plateW = baseRadius * 1.48f
            val plateH = baseRadius * 0.56f
            drawRoundRect(
                color = Color(0xFF1B2438).copy(alpha = 0.94f),
                topLeft = Offset(cx - plateW * 0.5f, cy - plateH * 0.5f),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = accentColor.copy(alpha = 0.88f),
                topLeft = Offset(cx - plateW * 0.5f, cy - plateH * 0.5f),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2.4f)
            )

            val eyeSpread = baseRadius * 0.32f
            drawCircle(coreColor, radius = baseRadius * 0.16f, center = Offset(cx - eyeSpread, cy))
            drawCircle(coreColor, radius = baseRadius * 0.16f, center = Offset(cx + eyeSpread, cy))
            drawCircle(Color.White, radius = baseRadius * 0.06f, center = Offset(cx - eyeSpread, cy))
            drawCircle(Color.White, radius = baseRadius * 0.06f, center = Offset(cx + eyeSpread, cy))

            val shoulderOffset = baseRadius * 1.15f
            drawLine(
                color = SoloRushColors.ElectricCyan.copy(alpha = 0.88f),
                start = Offset(cx - shoulderOffset, cy - baseRadius * 0.45f),
                end = Offset(cx - shoulderOffset, cy + baseRadius * 0.45f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SoloRushColors.ElectricCyan.copy(alpha = 0.88f),
                start = Offset(cx + shoulderOffset, cy - baseRadius * 0.45f),
                end = Offset(cx + shoulderOffset, cy + baseRadius * 0.45f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }

        EnemyType.POPUP_TARGET -> {
            drawCircle(
                color = SoloRushColors.Obsidian.copy(alpha = 0.84f),
                radius = baseRadius,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = accentColor,
                radius = baseRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 3.2f)
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.85f),
                radius = baseRadius * 0.6f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.6f)
            )
            drawCircle(Color.White, radius = baseRadius * 0.24f, center = Offset(cx, cy))
            drawArc(
                color = SoloRushColors.NeonGreen,
                startAngle = enemy.ageSec * 140f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx - baseRadius * 1.22f, cy - baseRadius * 1.22f),
                size = Size(baseRadius * 2.44f, baseRadius * 2.44f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )
        }
    }

    // Target-lock corner ticks when under crosshair
    if (item.isTargeted && !enemy.isTelegraphing) {
        val lockColor = SoloRushColors.TacticalRedOrange.copy(alpha = 0.9f)
        val pad = baseRadius * 1.38f
        val bLen = baseRadius * 0.34f
        drawLine(lockColor, Offset(cx - pad, cy - pad), Offset(cx - pad + bLen, cy - pad), strokeWidth = 2.4f)
        drawLine(lockColor, Offset(cx - pad, cy - pad), Offset(cx - pad, cy - pad + bLen), strokeWidth = 2.4f)
        drawLine(lockColor, Offset(cx + pad, cy - pad), Offset(cx + pad - bLen, cy - pad), strokeWidth = 2.4f)
        drawLine(lockColor, Offset(cx + pad, cy - pad), Offset(cx + pad, cy - pad + bLen), strokeWidth = 2.4f)
        drawLine(lockColor, Offset(cx - pad, cy + pad), Offset(cx - pad + bLen, cy + pad), strokeWidth = 2.4f)
        drawLine(lockColor, Offset(cx - pad, cy + pad), Offset(cx - pad, cy + pad - bLen), strokeWidth = 2.4f)
        drawLine(lockColor, Offset(cx + pad, cy + pad), Offset(cx + pad - bLen, cy + pad), strokeWidth = 2.4f)
        drawLine(lockColor, Offset(cx + pad, cy + pad), Offset(cx + pad, cy + pad - bLen), strokeWidth = 2.4f)
    }

    // Telegraph progress ring around attacking target
    if (enemy.isTelegraphing) {
        drawArc(
            color = SoloRushColors.TacticalRedOrange.copy(alpha = 0.72f + pulse * 0.28f),
            startAngle = -90f,
            sweepAngle = enemy.telegraphProgress * 360f,
            useCenter = false,
            topLeft = Offset(cx - baseRadius * 1.40f, cy - baseRadius * 1.40f),
            size = Size(baseRadius * 2.80f, baseRadius * 2.80f),
            style = Stroke(width = 4.2f, cap = StrokeCap.Round)
        )
    }

    // World-space Enemy HP Bar above target
    val hpRatio = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
    val barAlpha = when {
        item.isTargeted || enemy.isTelegraphing || enemy.damageRevealSec > 0f -> 1f
        hpRatio < 1f -> 0.92f
        else -> 0.30f
    }

    val barW = (baseRadius * 2.1f).coerceIn(36f * density / 2.2f, 130f * density / 2.2f)
    val barH = 6f * density / 2.2f
    val barLeft = cx - barW * 0.5f
    val barTop = cy - baseRadius * 1.62f - barH

    drawRoundRect(
        color = SoloRushColors.Obsidian.copy(alpha = 0.78f * barAlpha),
        topLeft = Offset(barLeft - 1.5f, barTop - 1.5f),
        size = Size(barW + 3f, barH + 3f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Delayed white damage trail bar
    val trailW = (barW * enemy.trailHpRatio.coerceIn(0f, 1f))
    if (trailW > 0.5f) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.9f * barAlpha),
            topLeft = Offset(barLeft, barTop),
            size = Size(trailW, barH),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
    val hpColor = when {
        hpRatio > 0.6f -> SoloRushColors.NeonGreen
        hpRatio > 0.3f -> SoloRushColors.WarningYellow
        else -> SoloRushColors.TacticalRedOrange
    }
    val fillW = barW * hpRatio
    if (fillW > 0.5f) {
        drawRoundRect(
            color = hpColor.copy(alpha = barAlpha),
            topLeft = Offset(barLeft, barTop),
            size = Size(fillW, barH),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
}

fun DrawScope.drawOffscreenIndicator(
    item: ProjectedEnemy,
    screenWidth: Float,
    screenHeight: Float,
    density: Float
) {
    val p = item.projected
    if (p.isOnScreen) return

    val cx = screenWidth * 0.5f
    val cy = screenHeight * 0.5f
    val pad = 28f * density
    val rx = (cx - pad).coerceAtLeast(10f)
    val ry = (cy - pad).coerceAtLeast(10f)

    val angle = p.offscreenAngleRad
    val dirX = cos(angle)
    val dirY = sin(angle)

    // Map direction onto screen edge ellipse/rect clamp
    val scaleX = if (kotlin.math.abs(dirX) > 1e-4f) rx / kotlin.math.abs(dirX) else Float.MAX_VALUE
    val scaleY = if (kotlin.math.abs(dirY) > 1e-4f) ry / kotlin.math.abs(dirY) else Float.MAX_VALUE
    val t = minOf(scaleX, scaleY)
    val ix = (cx + dirX * t).coerceIn(pad, screenWidth - pad)
    val iy = (cy + dirY * t).coerceIn(pad, screenHeight - pad)

    val isUrgent = item.enemy.isTelegraphing ||
        item.enemy.burstShotsRemaining > 0 ||
        item.enemy.swoopPhase == SwoopPhase.APPROACH
    val pulse = 0.5f + 0.5f * sin(item.enemy.ageSec * 18f)
    val color = when {
        isUrgent -> SoloRushColors.TacticalRedOrange
        item.enemy.type == EnemyType.POPUP_TARGET -> SoloRushColors.NeonGreen
        item.enemy.type == EnemyType.HEAVY_BOT -> SoloRushColors.TacticalRedOrange.copy(alpha = 0.88f)
        else -> SoloRushColors.ElectricCyan
    }

    val arrowSize = (if (isUrgent) 14f + pulse * 4f else 11f) * density / 2.2f
    val angleDeg = Math.toDegrees(angle.toDouble()).toFloat()

    withTransform({
        translate(ix, iy)
        rotate(angleDeg, pivot = Offset.Zero)
    }) {
        if (isUrgent) {
            // Pulsing threat halo behind off-screen attacking/swooping drone chevron
            drawCircle(
                color = SoloRushColors.TacticalRedOrange.copy(alpha = 0.22f + pulse * 0.24f),
                radius = arrowSize * 1.45f,
                center = Offset.Zero
            )
        }
        val path = Path().apply {
            moveTo(arrowSize, 0f)
            lineTo(-arrowSize * 0.7f, -arrowSize * 0.72f)
            lineTo(-arrowSize * 0.35f, 0f)
            lineTo(-arrowSize * 0.7f, arrowSize * 0.72f)
            close()
        }
        drawPath(path, color = SoloRushColors.Obsidian.copy(alpha = 0.85f))
        drawPath(path, color = color.copy(alpha = if (isUrgent) 0.80f + pulse * 0.20f else 0.92f))
        drawPath(path, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = 1.6f))
    }
}

/**
 * Compact top-view room mini-map displaying the 4m/5m/7m/8m room range rings,
 * player's 65° FOV cone (facing up), and live drone positions rotated with the
 * player's camera-anchored orientation (lying-down safe).
 */
@Composable
fun RoomMiniMap(
    drones: List<ProjectedEnemy>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(92.dp)
            .clip(CircleShape)
            .background(SoloRushColors.SurfaceDark)
            .border(1.2.dp, SoloRushColors.CyanBorder, CircleShape)
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val maxRadiusPx = minOf(cx, cy) - 6f
        val maxRoomRangeM = 8.6f

        // Room range rings: 4m, 5m, 7m, 8m
        val rings = floatArrayOf(4f, 5f, 7f, 8f)
        for (distM in rings) {
            val rPx = (distM / maxRoomRangeM) * maxRadiusPx
            val alpha = if (distM == 8f || distM == 4f) 0.30f else 0.14f
            drawCircle(
                color = SoloRushColors.ElectricCyan.copy(alpha = alpha),
                radius = rPx,
                center = Offset(cx, cy),
                style = Stroke(width = if (distM == 8f) 1.5f else 1.0f)
            )
        }

        // Subtle cross axis lines
        drawLine(
            color = Color.White.copy(alpha = 0.10f),
            start = Offset(cx, cy - maxRadiusPx),
            end = Offset(cx, cy + maxRadiusPx),
            strokeWidth = 1f
        )
        drawLine(
            color = Color.White.copy(alpha = 0.10f),
            start = Offset(cx - maxRadiusPx, cy),
            end = Offset(cx + maxRadiusPx, cy),
            strokeWidth = 1f
        )

        // 65° horizontal FOV cone facing UP from player center
        val halfFovRad = Math.toRadians((Projection3D.DEFAULT_HORIZONTAL_FOV_DEG * 0.5f).toDouble())
        val coneDx = (sin(halfFovRad) * maxRadiusPx).toFloat()
        val coneDy = (cos(halfFovRad) * maxRadiusPx).toFloat()
        val conePath = Path().apply {
            moveTo(cx, cy)
            lineTo(cx - coneDx, cy - coneDy)
            lineTo(cx + coneDx, cy - coneDy)
            close()
        }
        drawPath(conePath, color = SoloRushColors.ElectricCyan.copy(alpha = 0.11f))
        drawLine(
            color = SoloRushColors.ElectricCyan.copy(alpha = 0.36f),
            start = Offset(cx, cy),
            end = Offset(cx - coneDx, cy - coneDy),
            strokeWidth = 1.2f
        )
        drawLine(
            color = SoloRushColors.ElectricCyan.copy(alpha = 0.36f),
            start = Offset(cx, cy),
            end = Offset(cx + coneDx, cy - coneDy),
            strokeWidth = 1.2f
        )

        // Active drone blips in current camera-relative XZ view space (+X right, -Z up)
        for (item in drones) {
            val e = item.enemy
            val vp = item.droneBasis.viewPos
            var dx = (vp.x / maxRoomRangeM) * maxRadiusPx
            var dy = (vp.z / maxRoomRangeM) * maxRadiusPx
            val distPx = hypot(dx, dy)
            val clampR = (maxRadiusPx - 5f).coerceAtLeast(1f)
            if (distPx > clampR) {
                val scale = clampR / distPx
                dx *= scale
                dy *= scale
            }
            val bx = cx + dx
            val by = cy + dy

            val isUrgent = e.isTelegraphing ||
                e.burstShotsRemaining > 0 ||
                e.swoopPhase == SwoopPhase.APPROACH
            val blipColor = when {
                isUrgent -> SoloRushColors.TacticalRedOrange
                e.type == EnemyType.POPUP_TARGET -> SoloRushColors.NeonGreen
                e.type == EnemyType.HEAVY_BOT -> SoloRushColors.TacticalRedOrange
                e.behavior == DroneBehavior.CLOSE_IN_SWOOP -> SoloRushColors.WarningYellow
                else -> SoloRushColors.ElectricCyan
            }
            val dotR = when {
                e.type == EnemyType.HEAVY_BOT -> 5.2f
                isUrgent -> 4.8f
                else -> 3.8f
            }

            if (isUrgent) {
                val pulse = 0.5f + 0.5f * sin(e.ageSec * 18f)
                drawCircle(
                    color = SoloRushColors.TacticalRedOrange.copy(alpha = 0.25f + pulse * 0.3f),
                    radius = dotR * (1.8f + pulse * 0.5f),
                    center = Offset(bx, by)
                )
            }
            drawCircle(color = blipColor, radius = dotR, center = Offset(bx, by))
            drawCircle(color = Color.White.copy(alpha = 0.8f), radius = dotR * 0.38f, center = Offset(bx, by))
        }

        // Player center chevron arrow pointing UP (current facing direction)
        val playerArrow = Path().apply {
            moveTo(cx, cy - 5.5f)
            lineTo(cx + 4.5f, cy + 4.5f)
            lineTo(cx, cy + 2f)
            lineTo(cx - 4.5f, cy + 4.5f)
            close()
        }
        drawPath(playerArrow, color = Color.White)
    }
}

/**
 * Compact mobile compass + artificial horizon bubble level indicator driven by
 * OrientationTracker (heading 0..359°, pitch, and roll relative to true gravity horizon).
 */
@Composable
fun CompassLevelIndicator(
    compass: CompassLevelSnapshot,
    modifier: Modifier = Modifier
) {
    val accent = if (compass.isLevel) SoloRushColors.NeonGreen else SoloRushColors.ElectricCyan
    val cardinal = compassCardinal(compass.headingDeg)
    val headingInt = compass.headingDeg.roundToInt() % 360

    Column(
        modifier = modifier
            .width(92.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SoloRushColors.SurfaceDark)
            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$cardinal $headingInt°",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(
                text = if (compass.isLevel) "LVL" else "TILT",
                color = accent,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        // Artificial horizon line + pitch/roll bubble gauge
        Canvas(
            modifier = Modifier
                .width(76.dp)
                .size(width = 76.dp, height = 18.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            // Reference track
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = Offset(0f, cy - 3f),
                size = Size(w, 6f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Center level tick marks
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(cx - 8f, cy - 5f),
                end = Offset(cx - 8f, cy + 5f),
                strokeWidth = 1.4f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(cx + 8f, cy - 5f),
                end = Offset(cx + 8f, cy + 5f),
                strokeWidth = 1.4f
            )

            // Tilted horizon bar responding to roll & pitch
            val pitchOffsetPx = (compass.pitchDeg / 35f).coerceIn(-1f, 1f) * 6f
            val clampedRoll = compass.rollDeg.coerceIn(-35f, 35f)
            withTransform({
                translate(cx, cy + pitchOffsetPx)
                rotate(-clampedRoll, pivot = Offset.Zero)
            }) {
                drawLine(
                    color = accent.copy(alpha = 0.85f),
                    start = Offset(-24f, 0f),
                    end = Offset(24f, 0f),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
            }

            // Moving bubble dot responding to roll
            val bubbleX = cx + (clampedRoll / 35f) * (w * 0.38f)
            drawCircle(
                color = accent,
                radius = 3.6f,
                center = Offset(bubbleX, cy)
            )
            drawCircle(
                color = Color.White,
                radius = 1.4f,
                center = Offset(bubbleX, cy)
            )
        }
    }
}

private fun compassCardinal(headingDeg: Float): String {
    val normalized = ((headingDeg % 360f) + 360f) % 360f
    return when {
        normalized < 22.5f || normalized >= 337.5f -> "N"
        normalized < 67.5f -> "NE"
        normalized < 112.5f -> "E"
        normalized < 157.5f -> "SE"
        normalized < 202.5f -> "S"
        normalized < 247.5f -> "SW"
        normalized < 292.5f -> "W"
        else -> "NW"
    }
}

@Composable
fun CrosshairOverlay(
    isEnemyTargeted: Boolean,
    dynamicSpread: Float,
    hitMarkerAlpha: Float,
    hitMarkerIsCrit: Boolean,
    hitMarkerIsKill: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val gap = (8f + dynamicSpread * 0.75f).coerceIn(8f, 34f)
        val lineLen = 13f
        val primaryColor = if (isEnemyTargeted) SoloRushColors.TacticalRedOrange else SoloRushColors.ElectricCyan

        // High-contrast dark outline behind ticks for bright/dark rooms
        val outlineStroke = 5.4f
        val coreStroke = 2.6f

        val dirs = listOf(
            Offset(1f, 0f),
            Offset(-1f, 0f),
            Offset(0f, 1f),
            Offset(0f, -1f)
        )
        for (d in dirs) {
            val s = Offset(cx + d.x * gap, cy + d.y * gap)
            val e = Offset(cx + d.x * (gap + lineLen), cy + d.y * (gap + lineLen))
            drawLine(SoloRushColors.Obsidian.copy(alpha = 0.85f), s, e, strokeWidth = outlineStroke, cap = StrokeCap.Round)
            drawLine(primaryColor, s, e, strokeWidth = coreStroke, cap = StrokeCap.Round)
        }

        // Center dot
        drawCircle(SoloRushColors.Obsidian.copy(alpha = 0.9f), radius = 4.2f, center = Offset(cx, cy))
        drawCircle(if (isEnemyTargeted) SoloRushColors.TacticalRedOrange else Color.White, radius = 2.2f, center = Offset(cx, cy))

        // Crisp diagonal X hit marker (red-orange on kill, gold on crit, white on normal hit)
        if (hitMarkerAlpha > 0.02f) {
            val hmColor = when {
                hitMarkerIsKill -> SoloRushColors.TacticalRedOrange
                hitMarkerIsCrit -> SoloRushColors.WarningYellow
                else -> Color.White
            }.copy(alpha = hitMarkerAlpha)
            val hmInner = if (hitMarkerIsKill) 10f else 8f
            val hmOuter = if (hitMarkerIsKill) 26f else if (hitMarkerIsCrit) 22f else 19f
            val hmStroke = if (hitMarkerIsKill) 4.4f else if (hitMarkerIsCrit) 3.6f else 3.0f
            val diags = listOf(
                Offset(1f, 1f),
                Offset(-1f, 1f),
                Offset(1f, -1f),
                Offset(-1f, -1f)
            )
            for (d in diags) {
                val s = Offset(cx + d.x * hmInner, cy + d.y * hmInner)
                val e = Offset(cx + d.x * hmOuter, cy + d.y * hmOuter)
                drawLine(hmColor, s, e, strokeWidth = hmStroke, cap = StrokeCap.Round)
            }
        }
    }
}

/**
 * Procedural minimalist weapon silhouette anchored at bottom-right/center-bottom
 * with figure-8 sway bob, per-weapon recoil kickback/climb/lateral drift,
 * reload dip, multi-spike muzzle flash, shell spark ejection, and bullet tracer.
 */
@Composable
fun WeaponOverlay(
    weapon: WeaponType,
    bobX: Float,
    bobY: Float,
    recoil: Float,
    recoilLateral: Float,
    recoilPitchDeg: Float,
    reloadProgress: Float,
    isReloading: Boolean,
    muzzleFlashAlpha: Float,
    muzzleFlashSeed: Float,
    shellSparkAlpha: Float,
    tracerAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Reload dip animation (down then back up)
        val reloadDip = if (isReloading) {
            sin(reloadProgress * Math.PI).toFloat() * h * 0.24f
        } else 0f

        val anchorX = w * 0.63f + bobX + recoil * 15f + recoilLateral * 1.4f
        val anchorY = h * 0.96f + bobY + recoil * 24f + reloadDip
        val scale = (minOf(w, h) / 420f).coerceIn(0.85f, 1.9f)

        val muzzleX = when (weapon) {
            WeaponType.ASSAULT_RIFLE -> anchorX - 118f * scale
            WeaponType.SHOTGUN -> anchorX - 108f * scale
            WeaponType.SMG -> anchorX - 90f * scale
            WeaponType.PISTOL -> anchorX - 66f * scale
        }
        val muzzleY = when (weapon) {
            WeaponType.ASSAULT_RIFLE -> anchorY - 140f * scale
            WeaponType.SHOTGUN -> anchorY - 132f * scale
            else -> anchorY - 122f * scale
        }

        // Bullet tracer spark racing toward center crosshair
        if (tracerAlpha > 0.04f) {
            val endX = w * 0.5f
            val endY = h * 0.5f
            drawLine(
                color = SoloRushColors.ElectricCyan.copy(alpha = tracerAlpha * 0.78f),
                start = Offset(muzzleX, muzzleY),
                end = Offset(endX, endY),
                strokeWidth = 3.2f * tracerAlpha + 1f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = tracerAlpha * 0.92f),
                start = Offset(muzzleX, muzzleY),
                end = Offset(muzzleX + (endX - muzzleX) * 0.62f, muzzleY + (endY - muzzleY) * 0.62f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )
        }

        // Crisp multi-spike muzzle flash burst
        if (muzzleFlashAlpha > 0.04f) {
            val flashR = when (weapon) {
                WeaponType.SHOTGUN -> 68f
                WeaponType.ASSAULT_RIFLE -> 52f
                WeaponType.PISTOL -> 42f
                WeaponType.SMG -> 36f
            } * scale * (0.78f + muzzleFlashAlpha * 0.38f)

            withTransform({
                translate(muzzleX, muzzleY)
                rotate(muzzleFlashSeed, pivot = Offset.Zero)
            }) {
                // Soft outer orange halo
                drawCircle(
                    color = SoloRushColors.TacticalRedOrange.copy(alpha = muzzleFlashAlpha * 0.48f),
                    radius = flashR * 0.92f,
                    center = Offset.Zero
                )
                // 6-spike tactical flash star
                val spikes = 6
                val star = Path().apply {
                    for (i in 0 until spikes * 2) {
                        val a = Math.toRadians(i * (180.0 / spikes))
                        val r = if (i % 2 == 0) flashR * 1.15f else flashR * 0.34f
                        val px = (cos(a) * r).toFloat()
                        val py = (sin(a) * r).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(star, color = Color(0xFFFFD600).copy(alpha = muzzleFlashAlpha * 0.90f))
                drawCircle(
                    color = Color.White.copy(alpha = muzzleFlashAlpha),
                    radius = flashR * 0.28f,
                    center = Offset.Zero
                )
            }
        }

        // Tiny ejected brass spark drifting right/up out of ejection port
        if (shellSparkAlpha > 0.04f) {
            val progress = 1f - shellSparkAlpha
            val sx = anchorX - 18f * scale + progress * 92f * scale
            val sy = anchorY - 76f * scale - progress * 58f * scale + progress * progress * 85f * scale
            drawCircle(
                color = Color(0xFFFFD600).copy(alpha = shellSparkAlpha * 0.9f),
                radius = 3.2f * scale,
                center = Offset(sx, sy)
            )
        }

        val kickAngle = -recoilPitchDeg.coerceIn(0f, 16f)
        withTransform({
            translate(anchorX, anchorY)
            rotate(kickAngle, pivot = Offset(0f, 0f))
            scale(scale, scale, pivot = Offset(0f, 0f))
        }) {
            val bodyColor = Color(0xFF0E1525)
            val outlineColor = SoloRushColors.ElectricCyan
            val accentColor = when (weapon) {
                WeaponType.PISTOL -> SoloRushColors.ElectricCyan
                WeaponType.ASSAULT_RIFLE -> Color(0xFF3BF5FF)
                WeaponType.SMG -> SoloRushColors.NeonGreen
                WeaponType.SHOTGUN -> SoloRushColors.TacticalRedOrange
            }

            when (weapon) {
                WeaponType.PISTOL -> {
                    val path = Path().apply {
                        moveTo(-8f, 20f)
                        lineTo(-22f, -66f)
                        lineTo(-86f, -110f)
                        lineTo(-76f, -134f)
                        lineTo(28f, -72f)
                        lineTo(42f, 20f)
                        close()
                    }
                    drawPath(path, bodyColor)
                    drawPath(path, outlineColor, style = Stroke(width = 3.2f))
                    drawLine(accentColor, Offset(-68f, -114f), Offset(10f, -66f), strokeWidth = 4f, cap = StrokeCap.Round)
                }

                WeaponType.ASSAULT_RIFLE -> {
                    // Long tactical carbine body with angled handguard, optic sight & mag
                    val path = Path().apply {
                        moveTo(6f, 28f)
                        lineTo(-16f, -48f)
                        lineTo(-132f, -124f)
                        lineTo(-120f, -148f)
                        lineTo(-34f, -94f)
                        lineTo(-24f, -106f) // Optic sight housing
                        lineTo(2f, -90f)
                        lineTo(4f, -74f)
                        lineTo(44f, -48f)
                        lineTo(64f, 28f)
                        close()
                    }
                    drawPath(path, bodyColor)
                    drawPath(path, outlineColor, style = Stroke(width = 3.2f))
                    // Curved tactical magazine & rail glow
                    drawLine(accentColor, Offset(-42f, -70f), Offset(-56f, -20f), strokeWidth = 10f, cap = StrokeCap.Round)
                    drawLine(accentColor, Offset(-116f, -132f), Offset(22f, -48f), strokeWidth = 3.6f, cap = StrokeCap.Round)
                    // Holographic sight dot accent
                    drawCircle(SoloRushColors.TacticalRedOrange, radius = 3.5f, center = Offset(-12f, -92f))
                }

                WeaponType.SMG -> {
                    val path = Path().apply {
                        moveTo(0f, 24f)
                        lineTo(-18f, -52f)
                        lineTo(-104f, -106f)
                        lineTo(-92f, -132f)
                        lineTo(38f, -64f)
                        lineTo(56f, 24f)
                        close()
                    }
                    drawPath(path, bodyColor)
                    drawPath(path, outlineColor, style = Stroke(width = 3.2f))
                    drawLine(accentColor, Offset(-36f, -62f), Offset(-48f, -24f), strokeWidth = 10f, cap = StrokeCap.Butt)
                    drawLine(accentColor, Offset(-88f, -116f), Offset(20f, -56f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                }

                WeaponType.SHOTGUN -> {
                    val path = Path().apply {
                        moveTo(8f, 28f)
                        lineTo(-20f, -52f)
                        lineTo(-124f, -112f)
                        lineTo(-108f, -142f)
                        lineTo(44f, -58f)
                        lineTo(66f, 28f)
                        close()
                    }
                    drawPath(path, bodyColor)
                    drawPath(path, accentColor, style = Stroke(width = 3.8f))
                    drawLine(SoloRushColors.ElectricCyan, Offset(-112f, -124f), Offset(-24f, -72f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(-74f, -84f), Offset(-40f, -64f), strokeWidth = 11f, cap = StrokeCap.Round)
                }
            }
        }
    }
}

/**
 * Compact side-profile weapon silhouette for Lobby weapon selection cards.
 */
@Composable
fun WeaponPreviewGraphic(
    weapon: WeaponType,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = if (isSelected) SoloRushColors.ElectricCyan else Color(0x99FFFFFF)
        val accent = when (weapon) {
            WeaponType.PISTOL -> SoloRushColors.ElectricCyan
            WeaponType.ASSAULT_RIFLE -> Color(0xFF3BF5FF)
            WeaponType.SMG -> SoloRushColors.NeonGreen
            WeaponType.SHOTGUN -> SoloRushColors.TacticalRedOrange
        }

        when (weapon) {
            WeaponType.PISTOL -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.24f)
                    lineTo(w * 0.78f, h * 0.24f)
                    lineTo(w * 0.78f, h * 0.46f)
                    lineTo(w * 0.42f, h * 0.46f)
                    lineTo(w * 0.34f, h * 0.84f)
                    lineTo(w * 0.18f, h * 0.84f)
                    close()
                }
                drawPath(p, Color(0xFF141D30))
                drawPath(p, stroke, style = Stroke(width = 2.6f))
                drawLine(accent, Offset(w * 0.26f, h * 0.34f), Offset(w * 0.72f, h * 0.34f), strokeWidth = 3f)
            }

            WeaponType.ASSAULT_RIFLE -> {
                val p = Path().apply {
                    moveTo(w * 0.05f, h * 0.34f)
                    lineTo(w * 0.34f, h * 0.34f)
                    lineTo(w * 0.38f, h * 0.20f) // Optic sight
                    lineTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.52f, h * 0.34f)
                    lineTo(w * 0.94f, h * 0.34f)
                    lineTo(w * 0.94f, h * 0.46f)
                    lineTo(w * 0.62f, h * 0.46f)
                    lineTo(w * 0.56f, h * 0.86f) // Curved mag
                    lineTo(w * 0.46f, h * 0.84f)
                    lineTo(w * 0.49f, h * 0.48f)
                    lineTo(w * 0.34f, h * 0.48f)
                    lineTo(w * 0.27f, h * 0.78f)
                    lineTo(w * 0.16f, h * 0.78f)
                    lineTo(w * 0.20f, h * 0.50f)
                    lineTo(w * 0.05f, h * 0.60f)
                    close()
                }
                drawPath(p, Color(0xFF141D30))
                drawPath(p, stroke, style = Stroke(width = 2.4f))
                drawLine(accent, Offset(w * 0.22f, h * 0.40f), Offset(w * 0.86f, h * 0.40f), strokeWidth = 2.6f)
            }

            WeaponType.SMG -> {
                val p = Path().apply {
                    moveTo(w * 0.10f, h * 0.32f)
                    lineTo(w * 0.88f, h * 0.32f)
                    lineTo(w * 0.88f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.58f, h * 0.88f)
                    lineTo(w * 0.48f, h * 0.88f)
                    lineTo(w * 0.50f, h * 0.50f)
                    lineTo(w * 0.32f, h * 0.50f)
                    lineTo(w * 0.26f, h * 0.82f)
                    lineTo(w * 0.14f, h * 0.82f)
                    close()
                }
                drawPath(p, Color(0xFF141D30))
                drawPath(p, stroke, style = Stroke(width = 2.6f))
                drawLine(accent, Offset(w * 0.16f, h * 0.40f), Offset(w * 0.82f, h * 0.40f), strokeWidth = 3f)
            }

            WeaponType.SHOTGUN -> {
                val p = Path().apply {
                    moveTo(w * 0.08f, h * 0.52f)
                    lineTo(w * 0.28f, h * 0.32f)
                    lineTo(w * 0.92f, h * 0.32f)
                    lineTo(w * 0.92f, h * 0.46f)
                    lineTo(w * 0.70f, h * 0.46f)
                    lineTo(w * 0.68f, h * 0.56f)
                    lineTo(w * 0.36f, h * 0.56f)
                    lineTo(w * 0.12f, h * 0.78f)
                    close()
                }
                drawPath(p, Color(0xFF141D30))
                drawPath(p, stroke, style = Stroke(width = 2.6f))
                drawLine(accent, Offset(w * 0.42f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = 6f, cap = StrokeCap.Round)
            }
        }
    }
}
