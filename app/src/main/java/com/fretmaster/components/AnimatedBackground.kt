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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.fretmaster.ui.theme.ElectricBlueDim
import com.fretmaster.ui.theme.NeonPurpleDim
import kotlin.random.Random

data class Particle(
    val x: Float,
    val y: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float,
    val color: Color,
)

@Composable
fun AnimatedBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bg")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    val particles = remember {
        List(30) {
            Particle(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                speed = 0.02f + Random.nextFloat() * 0.03f,
                size = 1f + Random.nextFloat() * 2.5f,
                alpha = 0.15f + Random.nextFloat() * 0.25f,
                color = if (Random.nextBoolean()) NeonPurpleDim else ElectricBlueDim,
            )
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        particles.forEachIndexed { index, p ->
            val yOffset = (phase * p.speed + index * 100f) % 1000f / 1000f
            val yPos = (p.y + yOffset) % 1f
            val alpha = p.alpha * (1f - kotlin.math.abs(yPos - 0.5f) * 1.5f).coerceAtLeast(0f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size,
                center = Offset(p.x * w, yPos * h),
            )
        }
    }
}
