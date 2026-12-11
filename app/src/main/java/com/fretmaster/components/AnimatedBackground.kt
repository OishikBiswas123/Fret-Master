package com.fretmaster.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.InkBlack
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Shared "neon stage" backdrop: a pitch-black room, drifting cloud haze and
 * three coloured light pools taken from the guitar artwork. Everything is
 * drawn with gradients and alpha only, so it stays cheap on older phones.
 */
@Composable
fun AnimatedBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "stage")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 52000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "cloudPhase",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    InkBlack,
                    Color(0xFF090C17),
                    Color(0xFF070911),
                    InkBlack,
                ),
            ),
        )

        // Light pools behind the instruments.
        pool(Offset(w * 0.12f, h * 0.18f), w * 0.95f, ElectricBlue, 0.16f)
        pool(Offset(w * 0.92f, h * 0.32f), w * 0.85f, NeonPink, 0.12f)
        pool(Offset(w * 0.50f, h * 0.92f), w * 1.05f, NeonViolet, 0.12f)

        // Faint diagonal stage beams.
        for (i in 0..4) {
            val x = w * (0.10f + i * 0.22f) + phase * 26f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        if (i % 2 == 0) NeonCyan.copy(alpha = 0.07f) else NeonPink.copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                ),
                start = Offset((x % (w + 120f)) - 60f, -h * 0.05f),
                end = Offset((x % (w + 120f)) - 160f, h * 1.05f),
                strokeWidth = 1.4f,
                cap = StrokeCap.Round,
            )
        }

        // Three parallax cloud bands, each drifting at its own speed.
        cloudBand(
            phase = phase,
            width = w,
            bandY = h * 0.16f,
            speed = 0.34f,
            color = ElectricBlue,
            radius = w * 0.28f,
            count = 4,
        )
        cloudBand(
            phase = phase,
            width = w,
            bandY = h * 0.44f,
            speed = 0.16f,
            color = NeonViolet,
            radius = w * 0.32f,
            count = 3,
        )
        cloudBand(
            phase = phase,
            width = w,
            bandY = h * 0.76f,
            speed = 0.26f,
            color = NeonPink,
            radius = w * 0.26f,
            count = 4,
        )

        // Sparse dust motes that catch the light.
        for (i in 0 until 24) {
            val fx = ((i * 137) % 1000) / 1000f
            val fy = ((i * 289) % 1000) / 1000f
            val twinkle = 0.04f + 0.09f * abs(sin(phase * PI.toFloat() * 2f + i))
            val color = when (i % 3) {
                0 -> NeonCyan
                1 -> NeonPink
                else -> Color.White
            }
            drawCircle(
                color = color.copy(alpha = twinkle),
                radius = 1.2f + (i % 3) * 0.6f,
                center = Offset(fx * w, fy * h),
            )
        }
    }
}

private fun DrawScope.pool(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.cloudBand(
    phase: Float,
    width: Float,
    bandY: Float,
    speed: Float,
    color: Color,
    radius: Float,
    count: Int,
) {
    val span = width + radius * 2f
    for (i in 0 until count) {
        val base = (i.toFloat() / count) * span
        val x = ((base + phase * speed * span) % span) - radius
        val bob = sin(i * 1.7f + phase * PI.toFloat() * 2f) * radius * 0.10f
        val center = Offset(x, bandY + bob)
        val alpha = 0.030f + 0.014f * (i % 3)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        // A smaller companion puff makes the cloud edges less perfect.
        val offset = radius * 0.58f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha * 0.8f), Color.Transparent),
                center = center + Offset(offset, -radius * 0.12f),
                radius = radius * 0.62f,
            ),
            radius = radius * 0.62f,
            center = center + Offset(offset, -radius * 0.12f),
        )
    }
}
