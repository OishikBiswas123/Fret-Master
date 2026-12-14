package com.fretmaster.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fretmaster.data.model.ChordShape

private val FretLineColor = Color(0xFF4A5578)
private val NutColor = Color(0xFF45E4FF)
private val DotColor = Color(0xFFF4F6FF)
private val BarreColor = Color(0xFFFF4FA3)
private val MarkerColor = Color(0xFF8E9BC2)

/**
 * Draws a chord diagram with a computed base fret, so shapes above the fifth
 * fret (all barre chords) render inside the frame instead of off-canvas.
 */
@Composable
fun ChordDiagram(
    chord: ChordShape,
    modifier: Modifier = Modifier.size(160.dp, 180.dp),
    leftHanded: Boolean = false,
) {
    val description = "${chord.name} chord diagram"
    Canvas(
        modifier = modifier.semantics { contentDescription = description },
    ) {
        val stringCount = chord.frets.size.coerceAtLeast(4)
        val fretCount = 5
        val stringSpacing = size.width / (stringCount + 1)
        val fretSpacing = size.height / (fretCount + 2)
        val topMargin = fretSpacing * 1.4f
        val stringStartX = stringSpacing
        val stringEndX = stringSpacing * stringCount
        // Mirror string positions for left-handed players. Text stays upright.
        fun xFor(index: Int): Float =
            if (leftHanded) size.width - stringSpacing * (index + 1) else stringSpacing * (index + 1)
        val fretTop = topMargin
        val fretBottom = topMargin + fretCount * fretSpacing

        val frettedNotes = chord.frets.filter { it > 0 }
        val maxFret = frettedNotes.maxOrNull() ?: 1
        val minFret = frettedNotes.minOrNull() ?: 1
        // Show the open position when it fits; otherwise scroll to the shape.
        val baseFret = if (maxFret <= fretCount) 1 else minFret

        // Fret lines.
        for (fret in 0..fretCount) {
            val y = topMargin + fret * fretSpacing
            drawLine(
                color = if (fret == 0 && baseFret == 1) NutColor else FretLineColor.copy(alpha = 0.58f),
                start = Offset(stringStartX, y),
                end = Offset(stringEndX, y),
                strokeWidth = if (fret == 0 && baseFret == 1) 5f else 2f,
            )
        }

        // Strings.
        for (string in 0 until stringCount) {
            val x = stringSpacing * (string + 1)
            drawLine(
                color = FretLineColor.copy(alpha = 0.76f),
                start = Offset(x, fretTop),
                end = Offset(x, fretBottom),
                strokeWidth = 2f,
            )
        }

        // Base fret marker ("5fr", "7fr", ...).
        if (baseFret > 1) {
            drawFretLabel("${baseFret}fr", Offset(stringStartX - 6f, topMargin + fretSpacing * 0.5f), fretSpacing)
        }

        // Barres: a true barre covers the lowest fretted fret across a run of
        // strings. Ukuleles only have four strings, so three is enough there.
        val minimumBarreStrings = if (stringCount <= 4) 3 else 4
        val atLowestFret = chord.frets.mapIndexedNotNull { index, fret ->
            if (fret == minFret && fret > 0) index else null
        }
        var barreRange: IntRange? = null
        if (atLowestFret.size >= 2) {
            val first = atLowestFret.min()
            val last = atLowestFret.max()
            val spanComplete = (first..last).all { chord.frets.getOrElse(it) { -1 } >= minFret }
            if (last - first + 1 >= minimumBarreStrings && spanComplete) barreRange = first..last
        }

        barreRange?.let { range ->
            val y = topMargin + (minFret - baseFret) * fretSpacing + fretSpacing * 0.5f
            val x1 = xFor(range.first)
            val x2 = xFor(range.last)
            val leftX = minOf(x1, x2)
            val width = kotlin.math.abs(x2 - x1)
            val radius = fretSpacing * 0.36f
            drawRoundRect(
                color = BarreColor,
                topLeft = Offset(leftX, y - radius),
                size = Size(width, radius * 2),
                cornerRadius = CornerRadius(radius, radius),
            )
        }

        // Open / muted markers and finger dots.
        for (string in 0 until stringCount) {
            val fret = chord.frets.getOrElse(string) { -1 }
            val x = xFor(string)
            val yOpen = topMargin - fretSpacing * 0.55f
            when {
                fret == -1 -> {
                    drawCircle(MarkerColor, radius = 5f, center = Offset(x, yOpen), style = Stroke(2.3f))
                    drawLine(MarkerColor, Offset(x - 4f, yOpen - 4f), Offset(x + 4f, yOpen + 4f), strokeWidth = 2.3f)
                    drawLine(MarkerColor, Offset(x + 4f, yOpen - 4f), Offset(x - 4f, yOpen + 4f), strokeWidth = 2.3f)
                }
                fret == 0 -> {
                    drawCircle(MarkerColor, radius = 5f, center = Offset(x, yOpen), style = Stroke(2.3f))
                }
                fret == minFret && barreRange?.contains(string) == true -> Unit
                fret >= baseFret && fret < baseFret + fretCount -> {
                    val y = topMargin + (fret - baseFret) * fretSpacing + fretSpacing * 0.5f
                    drawCircle(Color(0x6610182B), radius = fretSpacing * 0.43f, center = Offset(x + 1.5f, y + 2f))
                    drawCircle(DotColor, radius = fretSpacing * 0.38f, center = Offset(x, y))
                    val finger = chord.fingers.getOrElse(string) { 0 }
                    if (finger > 0) drawFingerNumber(finger.toString(), Offset(x, y), fretSpacing)
                }
            }
        }
    }
}

private fun DrawScope.drawFingerNumber(text: String, center: Offset, fretSpacing: Float) {
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.rgb(8, 10, 20)
        textSize = fretSpacing * 0.36f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(text, center.x, center.y + paint.textSize * 0.35f, paint)
}

private fun DrawScope.drawFretLabel(text: String, center: Offset, fretSpacing: Float) {
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.rgb(69, 228, 255)
        textSize = fretSpacing * 0.40f
        textAlign = android.graphics.Paint.Align.RIGHT
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(text, center.x, center.y + paint.textSize * 0.35f, paint)
}
