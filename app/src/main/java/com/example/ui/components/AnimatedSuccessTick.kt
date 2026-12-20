package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Aesthetic animated booking success badge:
 * 1) Expanding soft emerald glow ring
 * 2) Spring-filled vibrant green circle
 * 3) Crisp white right-tick (✓) smoothly drawn across the circle
 * 4) Subtle celebration dot burst
 */
@Composable
fun AnimatedGreenSuccessTick(
    size: Dp = 112.dp,
    primaryGreen: Color = Color(0xFF2E7D32),
    brightGreen: Color = Color(0xFF43A047),
    modifier: Modifier = Modifier
) {
    val circleFill = remember { Animatable(0f) }
    val ringPulse = remember { Animatable(0f) }
    val tickProgress = remember { Animatable(0f) }
    val sparkleProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            circleFill.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            ringPulse.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(200L)
            tickProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(280L)
            sparkleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Booking Confirmed Checkmark" }
            .testTag("animated_green_success_tick")
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.34f

            // Subtle burst dots around the circle
            val burstAlpha = (1f - sparkleProgress.value * 0.65f).coerceIn(0f, 1f)
            if (sparkleProgress.value > 0f) {
                val dotColors = listOf(
                    Color(0xFF66BB6A),
                    Color(0xFFFFCA28),
                    Color(0xFF26A69A),
                    Color(0xFFE91E63)
                )
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45.0) - 22.5)
                    val dist = baseRadius * (1.08f + sparkleProgress.value * 0.38f)
                    val dotCenter = Offset(
                        x = center.x + (cos(angle) * dist).toFloat(),
                        y = center.y + (sin(angle) * dist).toFloat()
                    )
                    drawCircle(
                        color = dotColors[i % dotColors.size].copy(alpha = burstAlpha),
                        radius = this.size.minDimension * (0.026f * (1f - sparkleProgress.value * 0.3f)),
                        center = dotCenter
                    )
                }
            }

            // Soft expanding emerald halo ring
            val haloRadius = baseRadius * (0.85f + ringPulse.value * 0.42f)
            drawCircle(
                color = brightGreen.copy(alpha = (0.28f * (1f - ringPulse.value * 0.45f)).coerceIn(0f, 0.3f)),
                radius = haloRadius,
                center = center
            )

            // Secondary gentle filled ring cushion
            drawCircle(
                color = Color(0xFFE8F5E9),
                radius = baseRadius * 1.16f * circleFill.value.coerceAtMost(1.08f),
                center = center
            )

            // Main rich green gradient circle fill
            val fillRadius = baseRadius * circleFill.value.coerceAtLeast(0f)
            if (fillRadius > 0f) {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(brightGreen, primaryGreen),
                        start = Offset(center.x - fillRadius, center.y - fillRadius),
                        end = Offset(center.x + fillRadius, center.y + fillRadius)
                    ),
                    radius = fillRadius,
                    center = center
                )
            }

            // Smoothly drawn white right checkmark tick (✓)
            if (tickProgress.value > 0f) {
                val tickPath = Path().apply {
                    moveTo(center.x - baseRadius * 0.42f, center.y + baseRadius * 0.02f)
                    lineTo(center.x - baseRadius * 0.12f, center.y + baseRadius * 0.32f)
                    lineTo(center.x + baseRadius * 0.44f, center.y - baseRadius * 0.28f)
                }
                val pathMeasure = PathMeasure()
                pathMeasure.setPath(tickPath, false)
                val drawnPath = Path()
                pathMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = pathMeasure.length * tickProgress.value,
                    destination = drawnPath,
                    startWithMoveTo = true
                )
                drawPath(
                    path = drawnPath,
                    color = Color.White,
                    style = Stroke(
                        width = this.size.minDimension * 0.072f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}
