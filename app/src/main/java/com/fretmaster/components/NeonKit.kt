package com.fretmaster.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.PrimarySweep
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle

/**
 * Glass surface with a neon hairline border. This is the single visual
 * building block behind every card, panel and sheet in the app.
 */
@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    shape: Shape = StudioShape,
    borderColors: List<Color> = PrimarySweep.map { it.copy(alpha = 0.45f) } + StrokeSubtle,
    borderWidth: Dp = 1.dp,
    fill: Brush? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                fill ?: Brush.verticalGradient(
                    listOf(
                        Color(0xFF151A2C).copy(alpha = 0.92f),
                        CardSurface.copy(alpha = 0.94f),
                    ),
                ),
            )
            .border(borderWidth, Brush.horizontalGradient(borderColors), shape),
    ) {
        content()
    }
}

/** A thin neon rule used under headers and between sections. */
@Composable
fun NeonHairline(
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(ElectricBlue, NeonViolet, NeonPink),
    height: Dp = 1.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.horizontalGradient(
                    colors.mapIndexed { index, color ->
                        if (index == 0 || index == colors.lastIndex) color.copy(alpha = 0.05f) else color.copy(alpha = 0.65f)
                    },
                ),
            ),
    )
}

/** Soft accent bloom placed behind icon tiles and hero artwork. */
fun neonGlow(accent: Color, alpha: Float = 0.22f): Brush = Brush.radialGradient(
    colors = listOf(accent.copy(alpha = alpha), Color.Transparent),
)

val NeonTileShape = RoundedCornerShape(16.dp)
val NeonPillShape = RoundedCornerShape(50)

/** Gradient grabber for bottom sheets. */
@Composable
fun NeonDragHandle() {
    Box(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .width(38.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(NeonCyan, NeonViolet, NeonPink))),
    )
}
