package com.fretmaster.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.fretmaster.R
import com.fretmaster.ui.theme.BrassGold
import com.fretmaster.ui.theme.CardSurface
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun NeonGuitarHero(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hero")
    val floatY by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "floatY",
    )
    val linePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "linePhase",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        Color(0xFF111820).copy(alpha = 0.72f),
                        Color.Transparent,
                    ),
                ),
            ),
    ) {
        HeroLinework(linePhase = linePhase, modifier = Modifier.fillMaxSize())

        AnimatedGuitar(
            modifier = Modifier
                .height(360.dp)
                .align(Alignment.CenterEnd)
                .padding(end = 0.dp)
                .graphicsLayer {
                    translationY = floatY.dp.toPx()
                    alpha = 0.98f
                },
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF0B0D10).copy(alpha = 0.90f),
                            Color(0xFF0B0D10).copy(alpha = 0.54f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.70f)
                .align(Alignment.CenterStart)
                .padding(start = 10.dp, top = 22.dp, bottom = 22.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = BrassGold.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.38f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = BrassGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Guitar practice studio", style = MaterialTheme.typography.labelMedium.copy(color = BrassGold))
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "FretMaster",
                style = MaterialTheme.typography.displayMedium.copy(
                    color = TextWhite,
                    fontWeight = FontWeight.ExtraBold,
                ),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tune, transpose, train rhythm, and learn chords from one focused workspace.",
                style = MaterialTheme.typography.bodyLarge.copy(color = TextGray),
            )

            Spacer(Modifier.height(22.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroStat(icon = Icons.Default.Speed, label = "Tempo")
                HeroStat(icon = Icons.Default.LibraryMusic, label = "Chords")
            }
        }
    }
}

@Composable
private fun HeroStat(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RaisedSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, StrokeSubtle),
    ) {
        Row(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium.copy(color = TextWhite))
        }
    }
}

@Composable
private fun AnimatedGuitar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(R.drawable.guitar_hero)
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

@Composable
private fun HeroLinework(linePhase: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        for (i in 0..8) {
            val y = h * (0.2f + i * 0.075f)
            drawLine(
                color = StrokeSubtle.copy(alpha = if (i % 2 == 0) 0.20f else 0.09f),
                start = Offset(0f, y),
                end = Offset(w, y + 26f),
                strokeWidth = 1f,
            )
        }

        for (i in 0..4) {
            val x = w * (0.48f + i * 0.11f) + linePhase * 36f
            drawLine(
                brush = Brush.verticalGradient(listOf(Color.Transparent, BrassGold.copy(alpha = 0.22f), Color.Transparent)),
                start = Offset(x, 0f),
                end = Offset(x - 80f, h),
                strokeWidth = 1.2f,
            )
        }

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(BrassGold.copy(alpha = 0.16f), CardSurface.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(w * 0.78f, h * 0.48f),
                radius = w * 0.58f,
            ),
        )
    }
}
