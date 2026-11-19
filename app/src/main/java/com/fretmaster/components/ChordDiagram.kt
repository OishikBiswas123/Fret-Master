package com.fretmaster.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.fretmaster.data.model.ChordShape

@Composable
fun ChordDiagram(chord: ChordShape, modifier: Modifier = Modifier.size(160.dp, 180.dp)) {
    Canvas(modifier = modifier) {
        val stringCount = 6
        val fretCount = 5
        val stringSpacing = size.width / (stringCount + 1)
        val fretSpacing = size.height / (fretCount + 1)
        val topMargin = fretSpacing * 1.2f
        val stringStartX = stringSpacing
        val stringEndX = stringSpacing * stringCount
        val lineColor = Color(0xFF7A8591)
        val nutColor = Color(0xFFD6A85C)
        val dotColor = Color(0xFFF5EFE4)
        val mutedColor = Color(0xFFA8B0B9)

        for (fret in 0..fretCount) {
            val y = topMargin + fret * fretSpacing
            drawLine(
                color = if (fret == 0) nutColor else lineColor.copy(alpha = 0.58f),
                start = Offset(stringStartX, y),
                end = Offset(stringEndX, y),
                strokeWidth = if (fret == 0) 5f else 2f,
            )
        }

        for (string in 0 until stringCount) {
            val x = stringSpacing * (string + 1)
            drawLine(lineColor.copy(alpha = 0.76f), Offset(x, topMargin), Offset(x, topMargin + fretCount * fretSpacing), strokeWidth = 2f)
        }

        for (string in 0 until stringCount) {
            val fret = chord.frets.getOrElse(string) { -1 }
            val x = stringSpacing * (string + 1)
            val yOpen = topMargin - fretSpacing * 0.5f
            if (fret == -1) {
                drawCircle(mutedColor, radius = 5f, center = Offset(x, yOpen), style = Stroke(2.3f))
                drawLine(mutedColor, Offset(x - 4f, yOpen - 4f), Offset(x + 4f, yOpen + 4f), strokeWidth = 2.3f)
                drawLine(mutedColor, Offset(x + 4f, yOpen - 4f), Offset(x - 4f, yOpen + 4f), strokeWidth = 2.3f)
            } else if (fret == 0) {
                drawCircle(mutedColor, radius = 5f, center = Offset(x, yOpen), style = Stroke(2.3f))
            } else {
                val y = topMargin + (fret - 1) * fretSpacing + fretSpacing * 0.5f
                drawCircle(Color(0x66313B46), radius = fretSpacing * 0.43f, center = Offset(x + 1.5f, y + 2f))
                drawCircle(dotColor, radius = fretSpacing * 0.38f, center = Offset(x, y))
                val finger = chord.fingers.getOrElse(string) { 0 }
                if (finger > 0) drawFingerNumber(finger.toString(), Offset(x, y), fretSpacing)
            }
        }
    }
}

private fun DrawScope.drawFingerNumber(text: String, center: Offset, fretSpacing: Float) {
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.rgb(20, 16, 10)
        textSize = fretSpacing * 0.36f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(text, center.x, center.y + paint.textSize * 0.35f, paint)
}
