package com.fretmaster.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Hand-built two-tone glyphs for the home-screen tool cards. Every icon is
 * drawn on the same 24-unit grid with the same rounded stroke language so the
 * set feels bespoke to FretMaster instead of pulled from a generic icon pack.
 */
@Composable
fun ToolGlyph(route: String, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val p = GlyphPen(this, accent)
        when (route) {
            "transposer" -> drawTransposer(p)
            "songbook" -> drawSongbook(p)
            "tuner" -> drawTuner(p)
            "scale_finder" -> drawScaleFinder(p)
            "metronome" -> drawMetronome(p)
            "drum_machine" -> drawDrumMachine(p)
            "riff_recorder" -> drawRiffRecorder(p)
            "slow_downer" -> drawSlowDowner(p)
            "fretboard_map" -> drawFretboardMap(p)
            "chord_finder" -> drawChordFinder(p)
            "ear_training" -> drawEarTraining(p)
            "learner" -> drawChordLessons(p)
            "circle_of_fifths" -> drawCircleOfFifths(p)
        }
    }
}

private class GlyphPen(
    val scope: DrawScope,
    val accent: Color,
) {
    val u: Float = min(scope.size.width, scope.size.height) / 24f
    val hi: Color = Color.White.copy(alpha = 0.92f)
    val soft: Color = accent.copy(alpha = 0.5f)
    val ink: Color = Color(0xFF0B0E18)

    fun line(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        color: Color = accent,
        width: Float = 1.8f,
        glow: Boolean = true,
    ) {
        val start = Offset(x1 * u, y1 * u)
        val end = Offset(x2 * u, y2 * u)
        if (glow) {
            scope.drawLine(
                color.copy(alpha = 0.16f),
                start,
                end,
                strokeWidth = (width + 2.4f) * u,
                cap = StrokeCap.Round,
            )
        }
        scope.drawLine(color, start, end, strokeWidth = width * u, cap = StrokeCap.Round)
    }

    fun path(
        color: Color = accent,
        width: Float = 1.8f,
        fill: Boolean = false,
        glow: Boolean = true,
        block: Path.(Float) -> Unit,
    ) {
        val p = Path()
        p.block(u)
        if (fill) {
            if (glow) scope.drawPath(p, color.copy(alpha = 0.18f))
            scope.drawPath(p, color)
        } else {
            if (glow) {
                scope.drawPath(
                    p,
                    color.copy(alpha = 0.16f),
                    style = Stroke(width = (width + 2.4f) * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            scope.drawPath(
                p,
                color,
                style = Stroke(width = width * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }

    fun circle(
        cx: Float,
        cy: Float,
        r: Float,
        color: Color = accent,
        fill: Boolean = true,
        width: Float = 1.8f,
        glow: Boolean = true,
    ) {
        val center = Offset(cx * u, cy * u)
        if (fill) {
            if (glow) scope.drawCircle(color.copy(alpha = 0.20f), radius = (r + 1.3f) * u, center = center)
            scope.drawCircle(color, radius = r * u, center = center)
        } else {
            if (glow) {
                scope.drawCircle(
                    color.copy(alpha = 0.14f),
                    radius = r * u,
                    center = center,
                    style = Stroke(width = (width + 2.4f) * u),
                )
            }
            scope.drawCircle(color, radius = r * u, center = center, style = Stroke(width = width * u))
        }
    }

    fun rect(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        radius: Float = 2f,
        color: Color = accent,
        fill: Boolean = false,
        width: Float = 1.8f,
        glow: Boolean = true,
    ) {
        val topLeft = Offset(x * u, y * u)
        val size = Size(w * u, h * u)
        val corner = CornerRadius(radius * u, radius * u)
        if (fill) {
            if (glow) {
                scope.drawRoundRect(
                    color.copy(alpha = 0.20f),
                    topLeft = Offset((x - 0.5f) * u, (y - 0.5f) * u),
                    size = Size((w + 1f) * u, (h + 1f) * u),
                    cornerRadius = corner,
                )
            }
            scope.drawRoundRect(color, topLeft = topLeft, size = size, cornerRadius = corner)
        } else {
            if (glow) {
                scope.drawRoundRect(
                    color.copy(alpha = 0.14f),
                    topLeft = topLeft,
                    size = size,
                    cornerRadius = corner,
                    style = Stroke(width = (width + 2.4f) * u),
                )
            }
            scope.drawRoundRect(
                color,
                topLeft = topLeft,
                size = size,
                cornerRadius = corner,
                style = Stroke(width = width * u),
            )
        }
    }

    fun oval(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        color: Color = accent,
        fill: Boolean = false,
        width: Float = 1.8f,
        glow: Boolean = false,
    ) {
        val topLeft = Offset(x * u, y * u)
        val size = Size(w * u, h * u)
        val style = if (fill) {
            if (glow) {
                scope.drawOval(color.copy(alpha = 0.18f), topLeft, size)
            }
            null
        } else {
            Stroke(width = width * u)
        }
        scope.drawOval(color, topLeft, size, style = style ?: androidx.compose.ui.graphics.drawscope.Fill)
    }

    fun arc(
        cx: Float,
        cy: Float,
        r: Float,
        start: Float,
        sweep: Float,
        color: Color = accent,
        width: Float = 1.8f,
        glow: Boolean = true,
    ) {
        val topLeft = Offset((cx - r) * u, (cy - r) * u)
        val size = Size(2 * r * u, 2 * r * u)
        if (glow) {
            scope.drawArc(
                color.copy(alpha = 0.16f),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = size,
                style = Stroke(width = (width + 2.4f) * u, cap = StrokeCap.Round),
            )
        }
        scope.drawArc(
            color,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = size,
            style = Stroke(width = width * u, cap = StrokeCap.Round),
        )
    }

    fun arcRect(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        start: Float,
        sweep: Float,
        color: Color = accent,
        width: Float = 1.8f,
        glow: Boolean = true,
    ) {
        val topLeft = Offset(x * u, y * u)
        val size = Size(w * u, h * u)
        if (glow) {
            scope.drawArc(
                color.copy(alpha = 0.16f),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = size,
                style = Stroke(width = (width + 2.4f) * u, cap = StrokeCap.Round),
            )
        }
        scope.drawArc(
            color,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = size,
            style = Stroke(width = width * u, cap = StrokeCap.Round),
        )
    }
}

private fun Path.moveU(x: Float, y: Float, u: Float) = moveTo(x * u, y * u)
private fun Path.lineU(x: Float, y: Float, u: Float) = lineTo(x * u, y * u)
private fun Path.cubicU(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    x3: Float,
    y3: Float,
    u: Float,
) = cubicTo(x1 * u, y1 * u, x2 * u, y2 * u, x3 * u, y3 * u)

// ---------------------------------------------------------------------------
// Individual glyphs
// ---------------------------------------------------------------------------

private fun drawTransposer(p: GlyphPen) {
    // A note being shifted up and down.
    p.circle(7.0f, 16.2f, 2.2f, p.accent)
    p.line(8.9f, 15.7f, 8.9f, 5.2f, p.accent, 2.0f)
    p.path(p.accent, 1.8f) { u ->
        moveU(8.9f, 5.2f, u)
        cubicU(11.4f, 5.2f, 12.8f, 6.2f, 12.8f, 8.4f, u)
    }
    p.line(15.7f, 14.8f, 15.7f, 5.4f, p.hi, 1.8f)
    p.path(p.hi, 1.8f) { u ->
        moveU(13.6f, 7.5f, u)
        lineU(15.7f, 5.4f, u)
        lineU(17.8f, 7.5f, u)
    }
    p.line(19.7f, 9.2f, 19.7f, 18.6f, p.hi, 1.8f)
    p.path(p.hi, 1.8f) { u ->
        moveU(17.6f, 16.5f, u)
        lineU(19.7f, 18.6f, u)
        lineU(21.8f, 16.5f, u)
    }
}

private fun drawSongbook(p: GlyphPen) {
    p.rect(4.5f, 3.5f, 14f, 17f, radius = 2.2f, color = p.hi, width = 1.8f)
    p.line(8.2f, 4.2f, 8.2f, 19.8f, p.accent, 2.0f)
    p.path(p.accent, fill = true) { u ->
        moveU(14.2f, 3.5f, u)
        lineU(18.8f, 3.5f, u)
        lineU(18.8f, 11.0f, u)
        lineU(16.5f, 9.2f, u)
        lineU(14.2f, 11.0f, u)
        close()
    }
    p.line(11.2f, 14.3f, 16.2f, 14.3f, p.soft, 1.4f, glow = false)
    p.line(11.2f, 17.0f, 15.0f, 17.0f, p.soft, 1.4f, glow = false)
}

private fun drawTuner(p: GlyphPen) {
    // Tuning fork: two prongs, curved base, stem and foot.
    p.line(8f, 4.2f, 8f, 10f, p.accent, 2.0f)
    p.line(16f, 4.2f, 16f, 10f, p.accent, 2.0f)
    p.arc(12f, 10f, 4f, 0f, 180f, p.accent, 2.0f)
    p.line(12f, 14f, 12f, 20f, p.hi, 1.9f)
    p.circle(8f, 4.2f, 1.1f, p.hi, glow = false)
    p.circle(16f, 4.2f, 1.1f, p.hi, glow = false)
    p.circle(12f, 20.4f, 1.5f, p.hi, glow = false)
}

private fun drawScaleFinder(p: GlyphPen) {
    // Four rising note-steps, like a scale climbing the neck.
    val tops = floatArrayOf(15.5f, 12f, 8.5f, 5f)
    val xs = floatArrayOf(4.8f, 9.5f, 14.2f, 18.9f)
    for (i in tops.indices) {
        val color = if (i == 3) p.hi else p.accent
        p.line(xs[i], tops[i], xs[i], 19.6f, color, 1.9f)
        p.circle(xs[i], tops[i], 1.9f, color)
    }
    p.line(3.2f, 21.2f, 20.8f, 21.2f, p.soft, 1.5f, glow = false)
}

private fun drawMetronome(p: GlyphPen) {
    p.path(p.hi, 1.8f) { u ->
        moveU(6.2f, 20f, u)
        lineU(9f, 6f, u)
        cubicU(9.2f, 4.6f, 10.2f, 4f, 12f, 4f, u)
        cubicU(13.8f, 4f, 14.8f, 4.6f, 15f, 6f, u)
        lineU(17.8f, 20f, u)
        lineU(6.2f, 20f, u)
        close()
    }
    p.line(4.4f, 20f, 19.6f, 20f, p.accent, 2.2f)
    p.line(12f, 18.2f, 15.2f, 6.4f, p.accent, 2.0f)
    p.circle(14.6f, 8.7f, 1.9f, p.accent)
}

private fun drawDrumMachine(p: GlyphPen) {
    // Crossed sticks over a snare drum.
    p.line(4.2f, 3.2f, 12.1f, 10f, p.hi, 1.9f)
    p.line(19.8f, 3.2f, 11.9f, 10f, p.accent, 1.9f)
    p.oval(5.5f, 9.3f, 13f, 4.4f, p.accent.copy(alpha = 0.28f), fill = true, glow = false)
    p.oval(5.5f, 9.3f, 13f, 4.4f, p.hi, width = 1.8f)
    p.line(5.5f, 11.5f, 5.5f, 16.5f, p.accent, 1.8f)
    p.line(18.5f, 11.5f, 18.5f, 16.5f, p.accent, 1.8f)
    p.arcRect(5.5f, 14.4f, 13f, 4.4f, 0f, 180f, p.accent, 1.8f)
}

private fun drawRiffRecorder(p: GlyphPen) {
    p.rect(9.2f, 3.4f, 5.6f, 9.8f, radius = 2.8f, color = p.accent, fill = true)
    p.line(12f, 5.6f, 12f, 11f, Color.White.copy(alpha = 0.45f), 1.1f, glow = false)
    p.arc(12f, 10.8f, 6f, 0f, 180f, p.hi, 1.8f)
    p.line(12f, 16.8f, 12f, 20.4f, p.hi, 1.8f)
    p.line(8.4f, 20.4f, 15.6f, 20.4f, p.hi, 1.8f)
}

private fun drawSlowDowner(p: GlyphPen) {
    // A tempo/pitch dial with a bright active arc and needle.
    p.circle(12f, 12f, 8.4f, p.hi, fill = false, width = 1.7f, glow = false)
    p.arc(12f, 12f, 8.4f, -90f, 130f, p.accent, 2.0f)
    for (angle in floatArrayOf(45f, 135f, 225f)) {
        val rad = Math.toRadians(angle.toDouble())
        val x1 = 12f + 6.9f * cos(rad).toFloat()
        val y1 = 12f + 6.9f * sin(rad).toFloat()
        val x2 = 12f + 8.1f * cos(rad).toFloat()
        val y2 = 12f + 8.1f * sin(rad).toFloat()
        p.line(x1, y1, x2, y2, p.soft, 1.2f, glow = false)
    }
    p.line(12f, 12f, 8.2f, 7.8f, p.accent, 2.2f)
    p.circle(12f, 12f, 2.2f, p.accent)
    p.circle(12f, 12f, 0.8f, p.hi, glow = false)
}

private fun drawFretboardMap(p: GlyphPen) {
    p.rect(2.5f, 7.2f, 19f, 9.6f, radius = 2.4f, color = p.hi, width = 1.8f)
    for (x in floatArrayOf(7f, 11.5f, 16f)) {
        p.line(x, 7.8f, x, 16.2f, p.accent.copy(alpha = 0.55f), 1.2f, glow = false)
    }
    for (y in floatArrayOf(10.4f, 13.6f)) {
        p.line(3.2f, y, 20.8f, y, p.accent.copy(alpha = 0.35f), 1.0f, glow = false)
    }
    p.circle(4.9f, 10.4f, 1.75f, p.accent)
    p.circle(9.3f, 13.6f, 1.75f, p.hi)
    p.circle(13.8f, 10.4f, 1.75f, p.accent)
    p.circle(18.4f, 13.6f, 1.75f, p.accent)
}

private fun drawChordFinder(p: GlyphPen) {
    p.rect(3.2f, 3.8f, 8.6f, 8.8f, radius = 1.8f, color = p.hi, width = 1.6f)
    p.line(6.1f, 4.3f, 6.1f, 12.1f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.line(9f, 4.3f, 9f, 12.1f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.line(3.7f, 7.4f, 11.3f, 7.4f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.line(3.7f, 10.3f, 11.3f, 10.3f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.circle(4.65f, 8.85f, 1.35f, p.accent)
    p.circle(7.55f, 11.45f, 1.35f, p.hi)
    p.circle(15.6f, 15.6f, 4.3f, p.accent, fill = false, width = 2.0f)
    p.line(18.7f, 18.7f, 21.2f, 21.2f, p.accent, 2.4f)
    p.line(13.9f, 14.7f, 14.8f, 13.4f, p.hi, 1.2f, glow = false)
}

private fun drawEarTraining(p: GlyphPen) {
    p.path(p.hi, 1.8f) { u ->
        moveU(11.4f, 3.6f, u)
        cubicU(6.4f, 3.5f, 4.2f, 7.4f, 5.4f, 11.4f, u)
        cubicU(6.1f, 13.4f, 7.4f, 14.4f, 7.4f, 16.6f, u)
        cubicU(7.4f, 18.9f, 9.2f, 20.3f, 11.3f, 20.2f, u)
        cubicU(13.2f, 20.1f, 14.1f, 18.7f, 14.0f, 17.2f, u)
    }
    p.path(p.accent, 1.8f) { u ->
        moveU(10.3f, 8.1f, u)
        cubicU(12.5f, 8.1f, 12.7f, 10.8f, 11.0f, 12.0f, u)
        cubicU(9.9f, 12.8f, 9.8f, 14.0f, 9.9f, 15.0f, u)
    }
    p.arc(13.2f, 9.2f, 4.6f, -42f, 84f, p.accent, 1.8f)
    p.arc(13.2f, 9.2f, 7.6f, -38f, 76f, p.soft, 1.5f, glow = false)
}

private fun drawChordLessons(p: GlyphPen) {
    p.rect(3.2f, 3f, 12f, 16.6f, radius = 2.2f, color = p.hi, width = 1.8f)
    p.line(7.2f, 3.5f, 7.2f, 19.1f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.line(11.2f, 3.5f, 11.2f, 19.1f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.line(3.7f, 7.4f, 14.7f, 7.4f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.line(3.7f, 11.8f, 14.7f, 11.8f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.line(3.7f, 16.2f, 14.7f, 16.2f, p.accent.copy(alpha = 0.45f), 1.0f, glow = false)
    p.circle(9.2f, 9.6f, 1.75f, p.accent)
    p.circle(13f, 14f, 1.75f, p.hi)
    p.circle(17.7f, 17.5f, 4.4f, p.accent)
    p.path(p.ink, fill = true, glow = false) { u ->
        moveU(16.7f, 15.4f, u)
        lineU(19.8f, 17.5f, u)
        lineU(16.7f, 19.6f, u)
        close()
    }
    p.circle(17.7f, 17.5f, 4.4f, p.hi.copy(alpha = 0.5f), fill = false, width = 1.2f, glow = false)
}

private fun drawCircleOfFifths(p: GlyphPen) {
    p.circle(12f, 12f, 8.4f, p.hi, fill = false, width = 1.7f, glow = false)
    for (i in 0 until 6) {
        val rad = Math.toRadians((i * 60 - 90).toDouble())
        val x1 = 12f + 3.2f * cos(rad).toFloat()
        val y1 = 12f + 3.2f * sin(rad).toFloat()
        val x2 = 12f + 8.4f * cos(rad).toFloat()
        val y2 = 12f + 8.4f * sin(rad).toFloat()
        p.line(x1, y1, x2, y2, p.accent.copy(alpha = 0.45f), 1.1f, glow = false)
    }
    p.circle(12f, 12f, 3f, p.accent.copy(alpha = 0.22f), glow = false)
    p.circle(12f, 12f, 3f, p.accent, fill = false, width = 1.6f, glow = false)
    p.circle(12f, 3.6f, 1.9f, p.accent)
    p.circle(12f, 12f, 1.3f, p.hi, glow = false)
    p.circle(19.27f, 16.2f, 1.2f, p.soft, glow = false)
}
