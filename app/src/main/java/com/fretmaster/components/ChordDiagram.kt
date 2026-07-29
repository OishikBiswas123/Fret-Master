package com.fretmaster.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.fretmaster.data.model.ChordShape

@Composable
fun ChordDiagram(
    chord: ChordShape,
    modifier: Modifier = Modifier.size(160.dp, 180.dp),
) {
    Canvas(modifier = modifier) {
        val stringCount = 6
        val fretCount = 5
        val stringSpacing = size.width / (stringCount + 1)
        val fretSpacing = size.height / (fretCount + 1)
        val topMargin = fretSpacing * 1.2f
        val stringStartX = stringSpacing
        val stringEndX = stringSpacing * stringCount

        for (fret in 0..fretCount) {
            val y = topMargin + fret * fretSpacing
            drawLine(
                color = Color.DarkGray,
                start = Offset(stringStartX, y),
                end = Offset(stringEndX, y),
                strokeWidth = if (fret == 0) 3f else 1.5f,
            )
        }

        for (string in 0 until stringCount) {
            val x = stringSpacing * (string + 1)
            drawLine(
                color = Color.DarkGray,
                start = Offset(x, topMargin),
                end = Offset(x, topMargin + fretCount * fretSpacing),
                strokeWidth = 1.5f,
            )
        }

        for (string in 0 until stringCount) {
            val fret = chord.frets.getOrElse(string) { -1 }
            val x = stringSpacing * (string + 1)

            if (fret == -1) {
                val y = topMargin - fretSpacing * 0.5f
                drawCircle(Color.Gray, radius = 4f, center = Offset(x, y), style = Stroke(2f))
                drawLine(Color.Gray, Offset(x - 3f, y - 3f), Offset(x + 3f, y + 3f), strokeWidth = 2f)
                drawLine(Color.Gray, Offset(x + 3f, y - 3f), Offset(x - 3f, y + 3f), strokeWidth = 2f)
            } else if (fret == 0) {
                val y = topMargin - fretSpacing * 0.5f
                drawCircle(Color.Gray, radius = 4f, center = Offset(x, y), style = Stroke(2f))
            } else {
                val y = topMargin + (fret - 1) * fretSpacing + fretSpacing * 0.5f
                drawCircle(
                    color = Color(0xFF333333),
                    radius = fretSpacing * 0.35f,
                    center = Offset(x, y),
                )

                val finger = chord.fingers.getOrElse(string) { 0 }
                if (finger > 0) {
                    drawFingerNumber(finger.toString(), Offset(x, y), fretSpacing)
                }
            }
        }
    }
}

private fun DrawScope.drawFingerNumber(text: String, center: Offset, fretSpacing: Float) {
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = fretSpacing * 0.35f
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(
        text,
        center.x,
        center.y + paint.textSize * 0.35f,
        paint,
    )
}
