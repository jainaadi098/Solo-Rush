package com.jainaadi098.solorush.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.jainaadi098.solorush.R
import com.jainaadi098.solorush.ui.theme.SoloRushColors
import kotlin.math.sin
import kotlin.random.Random

private data class AmbientParticle(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val radius: Float,
    val isOrange: Boolean,
    val alphaBase: Float,
    val phase: Float
)

/**
 * Dynamic Dark Tactical Neon Lobby backdrop combining lobby_bg.png with subtle animated
 * Compose Canvas scanline sweep, corner telemetry arcs, floor cyan glow, and bokeh sparks.
 */
@Composable
fun LobbyBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "lobby_ambient")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particles_phase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val scan by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_sweep"
    )

    val particles = remember {
        val rng = Random(42)
        List(32) { idx ->
            AmbientParticle(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.25f + rng.nextFloat() * 0.65f,
                radius = 1.6f + rng.nextFloat() * 3.6f,
                isOrange = idx % 3 == 0,
                alphaBase = 0.28f + rng.nextFloat() * 0.45f,
                phase = rng.nextFloat() * (Math.PI * 2.0).toFloat()
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Primary static artwork background
        Image(
            painter = painterResource(id = R.drawable.lobby_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle animated glow, scanline, corner telemetry rings, and drifting sparks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Gentle dark vignette so center UI stays crisp and legible
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SoloRushColors.Obsidian.copy(alpha = 0.30f),
                        SoloRushColors.Obsidian.copy(alpha = 0.64f)
                    ),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = w * 0.62f
                )
            )

            // Subtle traveling horizontal tactical scan sweep
            val scanY = scan * h
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        SoloRushColors.ElectricCyan.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = scanY - 42f,
                    endY = scanY + 42f
                ),
                topLeft = Offset(0f, scanY - 42f),
                size = Size(w, 84f)
            )

            // Pulsing floor cyan platform glow
            val glowAlpha = 0.08f + pulse * 0.13f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SoloRushColors.ElectricCyan.copy(alpha = glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.86f),
                    radius = w * 0.34f
                ),
                radius = w * 0.34f,
                center = Offset(w * 0.5f, h * 0.86f)
            )

            // Dual counter-rotating corner radar arcs
            val arcRadius = minOf(w, h) * 0.38f
            val sweepAngle = 38f + pulse * 14f
            drawArc(
                color = SoloRushColors.ElectricCyan.copy(alpha = 0.18f + pulse * 0.10f),
                startAngle = 14f + progress * 120f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(-arcRadius * 0.35f, -arcRadius * 0.35f),
                size = Size(arcRadius, arcRadius),
                style = Stroke(width = 2.4f)
            )
            drawArc(
                color = SoloRushColors.TacticalRedOrange.copy(alpha = 0.18f + pulse * 0.10f),
                startAngle = 190f - progress * 90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(w - arcRadius * 0.65f, -arcRadius * 0.35f),
                size = Size(arcRadius, arcRadius),
                style = Stroke(width = 2.4f)
            )

            // Subtle corner L-brackets framing the lobby HUD
            val bMargin = 14f
            val bLen = 22f
            val bColor = SoloRushColors.ElectricCyan.copy(alpha = 0.25f + pulse * 0.15f)
            drawLine(bColor, Offset(bMargin, bMargin), Offset(bMargin + bLen, bMargin), 2f)
            drawLine(bColor, Offset(bMargin, bMargin), Offset(bMargin, bMargin + bLen), 2f)
            drawLine(bColor, Offset(w - bMargin, bMargin), Offset(w - bMargin - bLen, bMargin), 2f)
            drawLine(bColor, Offset(w - bMargin, bMargin), Offset(w - bMargin, bMargin + bLen), 2f)
            drawLine(bColor, Offset(bMargin, h - bMargin), Offset(bMargin + bLen, h - bMargin), 2f)
            drawLine(bColor, Offset(bMargin, h - bMargin), Offset(bMargin, h - bMargin - bLen), 2f)
            drawLine(bColor, Offset(w - bMargin, h - bMargin), Offset(w - bMargin - bLen, h - bMargin), 2f)
            drawLine(bColor, Offset(w - bMargin, h - bMargin), Offset(w - bMargin, h - bMargin - bLen), 2f)

            // Drifting ambient cyan/red-orange bokeh sparks
            val tau = (Math.PI * 2.0).toFloat()
            for (p in particles) {
                val yNorm = (1f - ((p.yOffset + progress * p.speed) % 1f))
                val swayX = sin(progress * tau + p.phase) * 18f
                val px = p.xFrac * w + swayX
                val py = yNorm * h

                val edgeFade = (minOf(yNorm, 1f - yNorm) * 5f).coerceIn(0f, 1f)
                val alpha = p.alphaBase * edgeFade * (0.7f + 0.3f * sin(progress * tau * 2f + p.phase))
                val color = if (p.isOrange) SoloRushColors.TacticalRedOrange else SoloRushColors.ElectricCyan

                drawCircle(
                    color = color.copy(alpha = alpha * 0.32f),
                    radius = p.radius * 3.0f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = p.radius,
                    center = Offset(px, py)
                )
            }
        }
    }
}
