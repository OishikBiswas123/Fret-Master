package com.fretmaster.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonPurple
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun NeonGuitarHero(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hero")
    val glowIntensity by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow",
    )
    val ringPulse by transition.animateFloat(
        initialValue = 0.0f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ring",
    )
    val streakPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "streak",
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        NeonGuitarCanvas(
            glowIntensity = glowIntensity,
            ringPulse = ringPulse,
            streakPhase = streakPhase,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.58f)
                .padding(start = 28.dp, top = 36.dp)
                .align(Alignment.TopStart),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Fret",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 42.sp,
                        letterSpacing = 0.sp,
                        color = TextWhite,
                    ),
                )
                Text(
                    text = "Master",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 42.sp,
                        letterSpacing = 0.sp,
                        color = NeonPurple,
                    ),
                )
            }
            Text(
                text = "MASTER THE GUITAR",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    letterSpacing = 4.sp,
                    color = Color(0xFFC5B8DD),
                ),
            )
            Spacer(Modifier.height(34.dp))
            Text(
                text = "Your all-in-one companion\nto tune, learn and\nbecome a better guitarist.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = TextGray,
                    lineHeight = 24.sp,
                ),
            )
            Spacer(Modifier.height(28.dp))
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                color = NeonPurple.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, NeonPurple.copy(alpha = 0.95f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = Color(0xFFE2BDFF),
                        modifier = Modifier.size(25.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = "Let's Play",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun NeonGuitarCanvas(
    glowIntensity: Float,
    ringPulse: Float,
    streakPhase: Float,
    modifier: Modifier = Modifier,
) {
    val particles = remember {
        List(35) {
            ParticleData(
                x = 0.2f + Random.nextFloat() * 0.8f,
                y = Random.nextFloat(),
                speed = 0.005f + Random.nextFloat() * 0.015f,
                size = 1f + Random.nextFloat() * 2f,
                alpha = 0.1f + Random.nextFloat() * 0.25f,
                color = if (Random.nextFloat() > 0.5f) NeonPurple else ElectricBlue,
            )
        }
    }

    val streaks = remember {
        List(12) {
            StreakData(
                x = 0.35f + Random.nextFloat() * 0.55f,
                height = 0.3f + Random.nextFloat() * 0.5f,
                alpha = 0.04f + Random.nextFloat() * 0.08f,
                width = 0.5f + Random.nextFloat() * 1.5f,
                color = if (it % 3 == 0) NeonPurple else if (it % 3 == 1) ElectricBlue else NeonPink,
            )
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        streaks.forEach { s ->
            val x = s.x * w
            val startY = (1f - s.height) * h * (0.5f + 0.5f * sin((streakPhase * Math.PI * 2 + s.x * 5).toFloat()))
            val endY = startY + s.height * h * 0.4f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        s.color.copy(alpha = s.alpha * glowIntensity),
                        Color.Transparent,
                    ),
                    startY = startY,
                    endY = endY,
                ),
                start = Offset(x, startY),
                end = Offset(x, endY),
                strokeWidth = s.width,
            )
        }

        val guitarCx = w * 0.62f
        val guitarCy = h * 0.42f
        val guitarScale = minOf(w, h) / 500f

        drawPlatformBase(guitarCx, guitarCy + 120f * guitarScale, guitarScale, ringPulse, glowIntensity)

        drawGuitarSilhouette(guitarCx, guitarCy, guitarScale, glowIntensity)

        particles.forEach { p ->
            val yOffset = ((streakPhase * p.speed * 50f + p.y) % 1f)
            val y = yOffset * h
            val fade = (1f - kotlin.math.abs(y / h - 0.5f) * 1.5f).coerceAtLeast(0f)
            drawCircle(
                color = p.color.copy(alpha = p.alpha * fade * glowIntensity),
                radius = p.size,
                center = Offset(p.x * w, y),
            )
        }
    }
}

private fun DrawScope.drawPlatformBase(
    cx: Float,
    cy: Float,
    scale: Float,
    ringPulse: Float,
    glow: Float,
) {
    val platformWidth = 130f * scale
    val platformHeight = 12f * scale

    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                NeonPurple.copy(alpha = 0.25f * glow),
                ElectricBlue.copy(alpha = 0.12f * glow),
                Color.Transparent,
            ),
            center = Offset(cx, cy),
            radius = platformWidth,
        ),
        topLeft = Offset(cx - platformWidth, cy - platformHeight),
        size = Size(platformWidth * 2, platformHeight * 2),
    )

    for (i in 0..2) {
        val ringWidth = platformWidth * (0.6f + i * 0.2f)
        val ringHeight = platformHeight * (0.3f + i * 0.15f)
        val alpha = (0.15f - i * 0.04f) * glow * (0.7f + ringPulse * 0.3f)
        drawOval(
            color = NeonPurple.copy(alpha = alpha),
            topLeft = Offset(cx - ringWidth, cy - ringHeight),
            size = Size(ringWidth * 2, ringHeight * 2),
            style = Stroke(width = (1f + i * 0.3f) * scale),
        )
    }

    val accentRing = platformWidth * 1.1f
    drawOval(
        color = ElectricBlue.copy(alpha = 0.08f * glow),
        topLeft = Offset(cx - accentRing, cy - platformHeight * 0.5f),
        size = Size(accentRing * 2, platformHeight),
    )
}

private fun DrawScope.drawGuitarSilhouette(
    cx: Float,
    cy: Float,
    scale: Float,
    glow: Float,
) {
    val neckTop = cy - 180f * scale
    val neckBottom = cy - 40f * scale
    val neckWidth = 8f * scale
    val headstockTop = neckTop - 50f * scale

    val bodyTop = neckBottom - 10f * scale
    val bodyBottom = cy + 90f * scale
    val bodyWidth = 55f * scale

    val outerGlow = Stroke(width = 8f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val mainStroke = Stroke(width = 2.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val innerStroke = Stroke(width = 1.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val bodyPath = Path().apply {
        moveTo(cx - 12f * scale, bodyTop)
        cubicTo(
            cx - bodyWidth * 1.1f, bodyTop - 15f * scale,
            cx - bodyWidth * 1.2f, cy - 10f * scale,
            cx - bodyWidth * 0.9f, cy + 20f * scale,
        )
        cubicTo(
            cx - bodyWidth * 1.1f, cy + 45f * scale,
            cx - bodyWidth * 0.8f, bodyBottom - 5f * scale,
            cx - bodyWidth * 0.4f, bodyBottom,
        )
        cubicTo(
            cx - bodyWidth * 0.1f, bodyBottom + 8f * scale,
            cx + bodyWidth * 0.1f, bodyBottom + 8f * scale,
            cx + bodyWidth * 0.4f, bodyBottom,
        )
        cubicTo(
            cx + bodyWidth * 0.8f, bodyBottom - 5f * scale,
            cx + bodyWidth * 1.1f, cy + 45f * scale,
            cx + bodyWidth * 0.9f, cy + 20f * scale,
        )
        cubicTo(
            cx + bodyWidth * 1.2f, cy - 10f * scale,
            cx + bodyWidth * 1.1f, bodyTop - 15f * scale,
            cx + 12f * scale, bodyTop,
        )
        close()
    }

    val cutawayLeft = Path().apply {
        moveTo(cx - 12f * scale, bodyTop)
        cubicTo(
            cx - 20f * scale, bodyTop + 10f * scale,
            cx - 25f * scale, bodyTop + 30f * scale,
            cx - 15f * scale, bodyTop + 50f * scale,
        )
        moveTo(cx - 12f * scale, bodyTop)
        cubicTo(
            cx - 8f * scale, bodyTop + 15f * scale,
            cx - 5f * scale, bodyTop + 30f * scale,
            cx - 10f * scale, bodyTop + 45f * scale,
        )
    }

    val cutawayRight = Path().apply {
        moveTo(cx + 12f * scale, bodyTop)
        cubicTo(
            cx + 20f * scale, bodyTop + 10f * scale,
            cx + 25f * scale, bodyTop + 30f * scale,
            cx + 15f * scale, bodyTop + 50f * scale,
        )
        moveTo(cx + 12f * scale, bodyTop)
        cubicTo(
            cx + 8f * scale, bodyTop + 15f * scale,
            cx + 5f * scale, bodyTop + 30f * scale,
            cx + 10f * scale, bodyTop + 45f * scale,
        )
    }

    val neckPath = Path().apply {
        moveTo(cx - neckWidth, neckBottom)
        lineTo(cx - neckWidth, neckTop)
        lineTo(cx + neckWidth, neckTop)
        lineTo(cx + neckWidth, neckBottom)
        close()
    }

    val headstockPath = Path().apply {
        moveTo(cx - neckWidth, neckTop)
        cubicTo(
            cx - neckWidth * 1.5f, neckTop - 10f * scale,
            cx - neckWidth * 2f, headstockTop + 15f * scale,
            cx - neckWidth * 1.8f, headstockTop,
        )
        cubicTo(
            cx - neckWidth * 1.5f, headstockTop - 5f * scale,
            cx + neckWidth * 1.5f, headstockTop - 5f * scale,
            cx + neckWidth * 1.8f, headstockTop,
        )
        cubicTo(
            cx + neckWidth * 2f, headstockTop + 15f * scale,
            cx + neckWidth * 1.5f, neckTop - 10f * scale,
            cx + neckWidth, neckTop,
        )
        close()
    }

    drawPath(bodyPath, NeonPurple.copy(alpha = 0.12f * glow), style = outerGlow)
    drawPath(bodyPath, NeonPurple.copy(alpha = 0.6f * glow), style = mainStroke)
    drawPath(bodyPath, ElectricBlue.copy(alpha = 0.25f * glow), style = innerStroke)

    drawPath(neckPath, NeonPurple.copy(alpha = 0.08f * glow), style = outerGlow)
    drawPath(neckPath, NeonPurple.copy(alpha = 0.5f * glow), style = mainStroke)

    drawPath(headstockPath, NeonPurple.copy(alpha = 0.1f * glow), style = outerGlow)
    drawPath(headstockPath, NeonPurple.copy(alpha = 0.55f * glow), style = mainStroke)

    drawPath(cutawayLeft, ElectricBlue.copy(alpha = 0.2f * glow), style = innerStroke)
    drawPath(cutawayRight, ElectricBlue.copy(alpha = 0.2f * glow), style = innerStroke)

    for (i in 0 until 6) {
        val sx = cx + (i - 2.5f) * 2.8f * scale
        drawLine(
            color = ElectricBlue.copy(alpha = 0.15f * glow),
            start = Offset(sx, neckTop + 5f * scale),
            end = Offset(sx, neckBottom),
            strokeWidth = 0.5f * scale,
        )
    }

    for (i in 0 until 3) {
        val fretY = neckTop + (i + 1) * (neckBottom - neckTop) / 4f
        drawLine(
            color = TextWhite.copy(alpha = 0.08f * glow),
            start = Offset(cx - neckWidth, fretY),
            end = Offset(cx + neckWidth, fretY),
            strokeWidth = 0.8f * scale,
        )
    }

    val pickupWidth = 20f * scale
    val pickupHeight = 3f * scale
    for (i in 0 until 3) {
        val py = bodyTop + 25f * scale + i * 22f * scale
        drawOval(
            color = NeonPurple.copy(alpha = 0.3f * glow),
            topLeft = Offset(cx - pickupWidth, py - pickupHeight),
            size = Size(pickupWidth * 2, pickupHeight * 2),
            style = Stroke(width = 0.8f * scale),
        )
    }

    val knobCount = 3
    for (i in 0 until knobCount) {
        val kx = cx + 18f * scale
        val ky = cy + 35f * scale + i * 14f * scale
        drawCircle(
            color = NeonPurple.copy(alpha = 0.25f * glow),
            radius = 3f * scale,
            center = Offset(kx, ky),
            style = Stroke(width = 0.8f * scale),
        )
    }

    drawCircle(
        color = ElectricBlue.copy(alpha = 0.15f * glow),
        radius = 4f * scale,
        center = Offset(cx - 15f * scale, cy + 15f * scale),
        style = Stroke(width = 1f * scale),
    )
}

private data class ParticleData(
    val x: Float,
    val y: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float,
    val color: Color,
)

private data class StreakData(
    val x: Float,
    val height: Float,
    val alpha: Float,
    val width: Float,
    val color: Color,
)

