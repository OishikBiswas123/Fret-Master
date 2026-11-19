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
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonPurple
import com.fretmaster.ui.theme.StrokeSubtle

@Composable
fun AnimatedBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bg")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0B0D10),
                    Color(0xFF10151B),
                    Color(0xFF0B0D10),
                ),
            ),
        )

        val staffSpacing = h / 14f
        for (i in 0..14) {
            val y = i * staffSpacing + (phase * staffSpacing * 0.45f)
            drawLine(
                color = StrokeSubtle.copy(alpha = if (i % 3 == 0) 0.26f else 0.12f),
                start = Offset(0f, y % h),
                end = Offset(w, y % h),
                strokeWidth = 1f,
            )
        }

        for (i in 0..5) {
            val x = w * (0.12f + i * 0.18f) + phase * 34f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        if (i % 2 == 0) NeonPurple.copy(alpha = 0.16f) else ElectricBlue.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                ),
                start = Offset((x % (w + 80f)) - 40f, -h * 0.05f),
                end = Offset((x % (w + 80f)) - 120f, h * 1.05f),
                strokeWidth = 1.4f,
            )
        }
    }
}
