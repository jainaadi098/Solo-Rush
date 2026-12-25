package com.jainaadi098.solorush.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.jainaadi098.solorush.game.EnemyType
import com.jainaadi098.solorush.game.ProjectedEnemy
import com.jainaadi098.solorush.game.WeaponType
import com.jainaadi098.solorush.ui.theme.SoloRushColors
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawProjectedEnemy(item: ProjectedEnemy, density: Float) {
    val enemy = item.enemy
    val p = item.projected
    if (!p.isInFront || !p.isOnScreen) return

    val cx = p.screenX
    val cy = p.screenY
    val baseRadius = enemy.type.baseRadiusDp * density * enemy.spawnScale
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

    // Outer target lock glow ring (brighter when targeted or telegraphing)
    if (item.isTargeted || enemy.isTelegraphing) {
        drawCircle(
            color = (if (enemy.isTelegraphing) SoloRushColors.TacticalRedOrange else SoloRushColors.ElectricCyan)
                .copy(alpha = 0.25f + pulse * 0.25f),
            radius = baseRadius * (1.28f + pulse * 0.14f),
            center = Offset(cx, cy)
        )
    }

    when (enemy.type) {
        EnemyType.SCOUT_DRONE -> {
            // Hexagonal silhouette with high-contrast dark fill for low-light visibility
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val a = Math.toRadians((60.0 * i - 30.0))
                    val vx = cx + (cos(a) * baseRadius).toFloat()
                    val vy = cy + (sin(a) * baseRadius).toFloat()
                    if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
                }
                close()
            }
            drawPath(hex, color = SoloRushColors.Obsidian.copy(alpha = 0.84f))
            drawPath(hex, color = accentColor, style = Stroke(width = 3.2f * density / 2.2f))

            // Side rotor fins
            val finLen = baseRadius * 1.38f
            drawLine(
                color = accentColor.copy(alpha = 0.9f),
                start = Offset(cx - finLen, cy),
                end = Offset(cx - baseRadius * 0.72f, cy),
                strokeWidth = 3f * density / 2.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = accentColor.copy(alpha = 0.9f),
                start = Offset(cx + baseRadius * 0.72f, cy),
                end = Offset(cx + finLen, cy),
                strokeWidth = 3f * density / 2.2f,
                cap = StrokeCap.Round
            )

            // Glowing sensor eye core
            drawCircle(
                color = coreColor,
                radius = baseRadius * (0.34f + if (enemy.isTelegraphing) pulse * 0.1f else 0f),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White,
                radius = baseRadius * 0.14f,
                center = Offset(cx, cy)
            )
        }

        EnemyType.HEAVY_BOT -> {
            // Armored octagonal chassis
            val oct = Path().apply {
                val r = baseRadius * 1.05f
                for (i in 0 until 8) {
                    val a = Math.toRadians(45.0 * i + 22.5)
                    val vx = cx + (cos(a) * r).toFloat()
                    val vy = cy + (sin(a) * r).toFloat()
                    if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
                }
                close()
            }
            drawPath(oct, color = SoloRushColors.Obsidian.copy(alpha = 0.88f))
            drawPath(oct, color = accentColor, style = Stroke(width = 4.2f * density / 2.2f))

            // Inner armor plates
            val plateW = baseRadius * 1.48f
            val plateH = baseRadius * 0.56f
            drawRoundRect(
                color = Color(0xFF1B2438).copy(alpha = 0.92f),
                topLeft = Offset(cx - plateW * 0.5f, cy - plateH * 0.5f),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = accentColor.copy(alpha = 0.85f),
                topLeft = Offset(cx - plateW * 0.5f, cy - plateH * 0.5f),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2.4f)
            )

            // Twin visor eyes
            val eyeSpread = baseRadius * 0.32f
            drawCircle(coreColor, radius = baseRadius * 0.16f, center = Offset(cx - eyeSpread, cy))
            drawCircle(coreColor, radius = baseRadius * 0.16f, center = Offset(cx + eyeSpread, cy))
            drawCircle(Color.White, radius = baseRadius * 0.06f, center = Offset(cx - eyeSpread, cy))
            drawCircle(Color.White, radius = baseRadius * 0.06f, center = Offset(cx + eyeSpread, cy))

            // Heavy shoulder braces
            val shoulderOffset = baseRadius * 1.15f
            drawLine(
                color = SoloRushColors.ElectricCyan.copy(alpha = 0.85f),
                start = Offset(cx - shoulderOffset, cy - baseRadius * 0.45f),
                end = Offset(cx - shoulderOffset, cy + baseRadius * 0.45f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SoloRushColors.ElectricCyan.copy(alpha = 0.85f),
                start = Offset(cx + shoulderOffset, cy - baseRadius * 0.45f),
                end = Offset(cx + shoulderOffset, cy + baseRadius * 0.45f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }

        EnemyType.POPUP_TARGET -> {
            // Neon green bonus bullseye target
            drawCircle(
                color = SoloRushColors.Obsidian.copy(alpha = 0.82f),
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
            drawCircle(
                color = Color.White,
                radius = baseRadius * 0.24f,
                center = Offset(cx, cy)
            )
            // Rotating outer bonus arc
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

    // Telegraph progress ring around attacking enemy
    if (enemy.isTelegraphing) {
        drawArc(
            color = SoloRushColors.TacticalRedOrange,
            startAngle = -90f,
            sweepAngle = enemy.telegraphProgress * 360f,
            useCenter = false,
            topLeft = Offset(cx - baseRadius * 1.38f, cy - baseRadius * 1.38f),
            size = Size(baseRadius * 2.76f, baseRadius * 2.76f),
            style = Stroke(width = 4.2f, cap = StrokeCap.Round)
        )
    }

    // World-space Enemy HP Bar above enemy (fully visible when damaged, telegraphing, or targeted)
    val hpRatio = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
    val barAlpha = when {
        item.isTargeted || enemy.isTelegraphing || enemy.damageRevealSec > 0f -> 1f
        hpRatio < 1f -> 0.92f
        else -> 0.26f
    }

    val barW = baseRadius * 2.15f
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
    // Current HP fill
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

    val isWarning = item.enemy.isTelegraphing
    val pulse = 0.5f + 0.5f * sin(item.enemy.ageSec * 18f)
    val color = when {
        isWarning -> SoloRushColors.TacticalRedOrange
        item.enemy.type == EnemyType.POPUP_TARGET -> SoloRushColors.NeonGreen
        item.enemy.type == EnemyType.HEAVY_BOT -> SoloRushColors.TacticalRedOrange.copy(alpha = 0.85f)
        else -> SoloRushColors.ElectricCyan
    }

    val arrowSize = (if (isWarning) 13f + pulse * 3.5f else 10.5f) * density / 2.2f
    val angleDeg = Math.toDegrees(angle.toDouble()).toFloat()

    withTransform({
        translate(ix, iy)
        rotate(angleDeg, pivot = Offset.Zero)
    }) {
        val path = Path().apply {
            moveTo(arrowSize, 0f)
            lineTo(-arrowSize * 0.7f, -arrowSize * 0.72f)
            lineTo(-arrowSize * 0.35f, 0f)
            lineTo(-arrowSize * 0.7f, arrowSize * 0.72f)
            close()
        }
        drawPath(path, color = SoloRushColors.Obsidian.copy(alpha = 0.82f))
        drawPath(path, color = color.copy(alpha = if (isWarning) 0.75f + pulse * 0.25f else 0.9f))
        drawPath(path, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 1.6f))
    }
}

@Composable
fun CrosshairOverlay(
    isEnemyTargeted: Boolean,
    dynamicSpread: Float,
    hitMarkerAlpha: Float,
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

        // Crisp diagonal X hit marker (red-orange on kill)
        if (hitMarkerAlpha > 0.02f) {
            val hmColor = (if (hitMarkerIsKill) SoloRushColors.TacticalRedOrange else Color.White)
                .copy(alpha = hitMarkerAlpha)
            val hmInner = if (hitMarkerIsKill) 10f else 8f
            val hmOuter = if (hitMarkerIsKill) 25f else 19f
            val hmStroke = if (hitMarkerIsKill) 4.2f else 3.0f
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
 * with figure-8 bob, recoil kick, reload dip, muzzle flash, and bullet tracer spark.
 */
@Composable
fun WeaponOverlay(
    weapon: WeaponType,
    bobX: Float,
    bobY: Float,
    recoil: Float,
    reloadProgress: Float,
    isReloading: Boolean,
    muzzleFlashAlpha: Float,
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

        val anchorX = w * 0.63f + bobX + recoil * 14f
        val anchorY = h * 0.96f + bobY + recoil * 22f + reloadDip
        val scale = (minOf(w, h) / 420f).coerceIn(0.85f, 1.9f)

        val muzzleX = anchorX - 66f * scale
        val muzzleY = anchorY - 122f * scale

        // Bullet tracer spark racing toward center crosshair
        if (tracerAlpha > 0.04f) {
            val endX = w * 0.5f
            val endY = h * 0.5f
            drawLine(
                color = SoloRushColors.ElectricCyan.copy(alpha = tracerAlpha * 0.75f),
                start = Offset(muzzleX, muzzleY),
                end = Offset(endX, endY),
                strokeWidth = 3.2f * tracerAlpha + 1f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = tracerAlpha * 0.9f),
                start = Offset(muzzleX, muzzleY),
                end = Offset(muzzleX + (endX - muzzleX) * 0.6f, muzzleY + (endY - muzzleY) * 0.6f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )
        }

        // Muzzle flash burst (60-80ms)
        if (muzzleFlashAlpha > 0.04f) {
            val flashR = (if (weapon == WeaponType.SHOTGUN) 68f else 44f) * scale * (0.75f + muzzleFlashAlpha * 0.4f)
            drawCircle(
                color = SoloRushColors.TacticalRedOrange.copy(alpha = muzzleFlashAlpha * 0.5f),
                radius = flashR,
                center = Offset(muzzleX, muzzleY)
            )
            drawCircle(
                color = Color(0xFFFFD600).copy(alpha = muzzleFlashAlpha * 0.85f),
                radius = flashR * 0.58f,
                center = Offset(muzzleX, muzzleY)
            )
            drawCircle(
                color = Color.White.copy(alpha = muzzleFlashAlpha),
                radius = flashR * 0.28f,
                center = Offset(muzzleX, muzzleY)
            )
        }

        val kickAngle = -recoil * (if (weapon == WeaponType.SHOTGUN) 9f else 5.5f)
        withTransform({
            translate(anchorX, anchorY)
            rotate(kickAngle, pivot = Offset(0f, 0f))
            scale(scale, scale, pivot = Offset(0f, 0f))
        }) {
            val bodyColor = Color(0xFF0E1525)
            val outlineColor = SoloRushColors.ElectricCyan
            val accentColor = when (weapon) {
                WeaponType.PISTOL -> SoloRushColors.ElectricCyan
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
                    // Extended magazine bar
                    drawLine(accentColor, Offset(-36f, -62f), Offset(-48f, -24f), strokeWidth = 10f, cap = StrokeCap.Butt)
                    // Tactical rail accent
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
                    // Heavy barrel & pump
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
