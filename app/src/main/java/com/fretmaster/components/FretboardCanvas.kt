package com.fretmaster.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.fretmaster.music.FretboardTuning
import com.fretmaster.music.STANDARD_GUITAR
import com.fretmaster.ui.theme.InkBlack
import com.fretmaster.ui.theme.NeonCoral
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonMint
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextDimGray
import com.fretmaster.ui.theme.TextWhite
import kotlin.math.floor
import kotlin.math.min

/** How a fretted position should be drawn on the neck. */
enum class FretMarkKind {
    /** The root of the current scale or the chord's root. */
    ROOT,

    /** A scale tone that is not the root. */
    NOTE,

    /** A fret the player has chosen. */
    SELECTED,

    /** A correct answer in the ear-training quiz. */
    CORRECT,

    /** A wrong answer in the ear-training quiz. */
    WRONG,

    /** A dimmed reference note. */
    GHOST,
}

/** One labelled dot on the neck. */
data class FretMark(
    val string: Int,
    val fret: Int,
    val label: String = "",
    val kind: FretMarkKind = FretMarkKind.NOTE,
)

/**
 * The shared guitar neck used by the scale map, the reverse chord finder and the
 * ear-training quiz. The nut sits on the left for right-handed players and on the
 * right when [leftHanded] is on, matching the chord diagrams in Chord Lessons.
 */
@Composable
fun FretboardCanvas(
    marks: List<FretMark>,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(176.dp),
    tuning: FretboardTuning = STANDARD_GUITAR,
    fretCount: Int = 12,
    leftHanded: Boolean = false,
    accent: Color = NeonCyan,
    showStringNames: Boolean = true,
    showFretNumbers: Boolean = true,
    onFretTap: (string: Int, fret: Int) -> Unit = { _, _ -> },
) {
    val notePaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val smallPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }
    val markedPositions = remember(marks) {
        marks.map { it.string to it.fret }.toHashSet()
    }

    Canvas(
        modifier = modifier.pointerInput(leftHanded, fretCount, tuning) {
            detectTapGestures { offset ->
                val leftPad = 40.dp.toPx()
                val rightPad = 10.dp.toPx()
                val topPad = 14.dp.toPx()
                val bottomPad = 20.dp.toPx()
                val strings = tuning.stringCount
                val rowHeight = (size.height - topPad - bottomPad) / strings
                if (rowHeight <= 0f) return@detectTapGestures
                val string = floor((offset.y - topPad) / rowHeight).toInt()
                if (string !in 0 until strings) return@detectTapGestures

                val x = if (leftHanded) size.width - offset.x else offset.x
                val columnWidth = (size.width - leftPad - rightPad) / fretCount
                val fret = if (x <= leftPad) {
                    0
                } else {
                    floor((x - leftPad) / columnWidth).toInt() + 1
                }.coerceIn(0, fretCount)
                onFretTap(string, fret)
            }
        },
    ) {
        val left = 40.dp.toPx()
        val right = 10.dp.toPx()
        val top = 14.dp.toPx()
        val bottom = 20.dp.toPx()
        val boardLeft = left
        val boardRight = size.width - right
        val boardTop = top
        val boardBottom = size.height - bottom
        val boardWidth = boardRight - boardLeft
        val boardHeight = boardBottom - boardTop
        val strings = tuning.stringCount
        val rowHeight = boardHeight / strings
        val columnWidth = boardWidth / fretCount

        fun mirrorX(x: Float): Float = if (leftHanded) size.width - x else x

        fun stringY(index: Int): Float = boardTop + (index + 0.5f) * rowHeight

        fun noteX(fret: Int): Float = mirrorX(
            if (fret == 0) left * 0.5f else boardLeft + (fret - 0.5f) * columnWidth,
        )

        // The board itself.
        drawRoundRect(
            color = Color(0xFF080B14),
            topLeft = Offset(boardLeft, boardTop),
            size = Size(boardWidth, boardHeight),
            cornerRadius = CornerRadius(10.dp.toPx()),
        )

        // Inlay dots at the usual frets.
        val inlayColor = TextDimGray.copy(alpha = 0.35f)
        val inlayRadius = min(rowHeight, columnWidth) * 0.12f
        val centerY = boardTop + boardHeight / 2f
        for (fret in listOf(3, 5, 7, 9)) {
            drawCircle(
                color = inlayColor,
                radius = inlayRadius,
                center = Offset(mirrorX(boardLeft + (fret - 0.5f) * columnWidth), centerY),
            )
        }
        drawCircle(
            color = inlayColor,
            radius = inlayRadius,
            center = Offset(
                mirrorX(boardLeft + (12 - 0.5f) * columnWidth),
                boardTop + boardHeight * 0.34f,
            ),
        )
        drawCircle(
            color = inlayColor,
            radius = inlayRadius,
            center = Offset(
                mirrorX(boardLeft + (12 - 0.5f) * columnWidth),
                boardTop + boardHeight * 0.66f,
            ),
        )

        // Frets and the nut.
        for (fret in 0..fretCount) {
            val x = mirrorX(boardLeft + fret * columnWidth)
            val isNut = fret == 0
            drawLine(
                color = if (isNut) TextWhite.copy(alpha = 0.85f) else StrokeSubtle.copy(alpha = 0.85f),
                start = Offset(x, boardTop),
                end = Offset(x, boardBottom),
                strokeWidth = if (isNut) 4.dp.toPx() else 1.2.dp.toPx(),
            )
        }

        // Strings, thicker on the low end.
        for (string in 0 until strings) {
            val y = stringY(string)
            drawLine(
                color = TextWhite.copy(alpha = 0.55f),
                start = Offset(boardLeft, y),
                end = Offset(boardRight, y),
                strokeWidth = (2.6f - string * 0.28f).coerceAtLeast(0.9f).dp.toPx(),
            )
            if (showStringNames && (string to 0) !in markedPositions) {
                smallPaint.color = TextDimGray.toArgb()
                smallPaint.textSize = min(rowHeight * 0.36f, 11.dp.toPx())
                val labelY = y - (smallPaint.descent() + smallPaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(
                    tuning.strings[string].name,
                    mirrorX(left * 0.5f),
                    labelY,
                    smallPaint,
                )
            }
        }

        if (showFretNumbers) {
            smallPaint.color = TextDimGray.toArgb()
            smallPaint.textSize = min(columnWidth * 0.46f, 10.dp.toPx())
            for (fret in listOf(1, 3, 5, 7, 9, 12)) {
                if (fret > fretCount) continue
                drawContext.canvas.nativeCanvas.drawText(
                    fret.toString(),
                    mirrorX(boardLeft + (fret - 0.5f) * columnWidth),
                    size.height - bottom * 0.25f,
                    smallPaint,
                )
            }
        }

        // Note dots on top of everything.
        val dotRadius = min(rowHeight, columnWidth) * 0.37f
        notePaint.textSize = min(rowHeight * 0.52f, 11.dp.toPx())
        for (mark in marks) {
            if (mark.string !in 0 until strings || mark.fret !in 0..fretCount) continue
            val center = Offset(noteX(mark.fret), stringY(mark.string))
            val fill: Color
            val text: Color
            val outline: Color
            when (mark.kind) {
                FretMarkKind.ROOT -> {
                    fill = accent
                    text = InkBlack
                    outline = accent
                }
                FretMarkKind.NOTE -> {
                    fill = accent.copy(alpha = 0.18f)
                    text = TextWhite
                    outline = accent.copy(alpha = 0.75f)
                }
                FretMarkKind.SELECTED -> {
                    fill = NeonPink
                    text = TextWhite
                    outline = NeonPink
                }
                FretMarkKind.CORRECT -> {
                    fill = NeonMint
                    text = InkBlack
                    outline = NeonMint
                }
                FretMarkKind.WRONG -> {
                    fill = NeonCoral
                    text = TextWhite
                    outline = NeonCoral
                }
                FretMarkKind.GHOST -> {
                    fill = RaisedSurface.copy(alpha = 0.85f)
                    text = TextDimGray
                    outline = StrokeSubtle
                }
            }
            drawCircle(color = fill, radius = dotRadius, center = center)
            drawCircle(
                color = outline,
                radius = dotRadius,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4.dp.toPx()),
            )
            if (mark.label.isNotEmpty()) {
                notePaint.color = text.toArgb()
                val baseline = center.y - (notePaint.descent() + notePaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(mark.label, center.x, baseline, notePaint)
            }
        }
    }
}
