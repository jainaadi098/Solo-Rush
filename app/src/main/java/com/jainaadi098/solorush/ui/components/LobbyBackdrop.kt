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
 * LobbyScreen backdrop using the bundled lobby_bg.png drawable overlaid with subtle
 * animated Compose Canvas telemetry arcs, soft cyan/orange ambient glow, and rising sparks.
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

    val particles = remember {
        val rng = Random(42)
        List(28) { idx ->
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

        // Subtle animated glow, corner telemetry rings, and drifting spark particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Gentle dark vignette so center UI stays crisp and legible
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SoloRushColors.Obsidian.copy(alpha = 0.32f),
                        SoloRushColors.Obsidian.copy(alpha = 0.62f)
                    ),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = w * 0.62f
                )
            )

            // Pulsing floor cyan platform glow
            val glowAlpha = 0.08f + pulse * 0.11f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SoloRushColors.ElectricCyan.copy(alpha = glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.86f),
                    radius = w * 0.32f
                ),
                radius = w * 0.32f,
                center = Offset(w * 0.5f, h * 0.86f)
            )

            // Subtle corner radar arcs
            val arcRadius = minOf(w, h) * 0.36f
            val sweepAngle = 36f + pulse * 14f
            drawArc(
                color = SoloRushColors.ElectricCyan.copy(alpha = 0.16f + pulse * 0.08f),
                startAngle = 14f + progress * 120f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(-arcRadius * 0.35f, -arcRadius * 0.35f),
                size = Size(arcRadius, arcRadius),
                style = Stroke(width = 2.2f)
            )
            drawArc(
                color = SoloRushColors.TacticalRedOrange.copy(alpha = 0.16f + pulse * 0.08f),
                startAngle = 190f - progress * 90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(w - arcRadius * 0.65f, -arcRadius * 0.35f),
                size = Size(arcRadius, arcRadius),
                style = Stroke(width = 2.2f)
            )

            // Drifting ambient cyan/red-orange bokeh sparks
            val tau = (Math.PI * 2.0).toFloat()
            for (p in particles) {
                val yNorm = (1f - ((p.yOffset + progress * p.speed) % 1f))
                val swayX = sin(progress * tau + p.phase) * 18f
                val px = p.xFrac * w + swayX
                val py = yNorm * h

                // Fade softly at top/bottom edges
                val edgeFade = (minOf(yNorm, 1f - yNorm) * 5f).coerceIn(0f, 1f)
                val alpha = p.alphaBase * edgeFade * (0.7f + 0.3f * sin(progress * tau * 2f + p.phase))
                val color = if (p.isOrange) SoloRushColors.TacticalRedOrange else SoloRushColors.ElectricCyan

                // Soft outer halo
                drawCircle(
                    color = color.copy(alpha = alpha * 0.3f),
                    radius = p.radius * 3.0f,
                    center = Offset(px, py)
                )
                // Bright core spark
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = p.radius,
                    center = Offset(px, py)
                )
            }
        }
    }
}
