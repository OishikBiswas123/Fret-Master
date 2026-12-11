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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.fretmaster.R
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.InkBlack
import com.fretmaster.ui.theme.NeonCoral
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonSweep
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.StrokeSubtle
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

/**
 * Home stage: the four neon instruments drift above animated cloud haze,
 * under a gradient wordmark. Purely decorative — the settings button and all
 * navigation live in HomeScreen.
 */
@Composable
fun NeonGuitarHero(modifier: Modifier = Modifier) {
    val floatSlow by rememberFloat(durationMillis = 5200, distance = 5f)
    val floatMedium by rememberFloat(durationMillis = 4200, distance = 6f)
    val floatFast by rememberFloat(durationMillis = 3600, distance = 4f)
    val floatLite by rememberFloat(durationMillis = 6100, distance = 5f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF0A0D1A).copy(alpha = 0.35f), Color.Transparent),
                ),
            ),
    ) {
        StageGlow(Modifier.fillMaxSize())

        // Instruments are laid out like a band on stage.
        Instrument(
            resId = R.drawable.acoustic_guitar_hero,
            height = 230.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-26).dp, y = 34.dp)
                .graphicsLayer { translationY = floatSlow.dp.toPx() },
        )
        Instrument(
            resId = R.drawable.electric_guitar_hero,
            height = 300.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 34.dp, y = (-10).dp)
                .graphicsLayer { translationY = floatMedium.dp.toPx() },
        )
        Instrument(
            resId = R.drawable.ukulele_hero,
            height = 128.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 132.dp, y = 18.dp)
                .graphicsLayer { translationY = floatFast.dp.toPx() },
        )
        Instrument(
            resId = R.drawable.bass_hero,
            height = 196.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 6.dp, y = 176.dp)
                .graphicsLayer { translationY = floatLite.dp.toPx() },
        )

        // Scrim so the wordmark stays legible over the instruments and the
        // stage melts into the page instead of ending on a hard edge.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.42f to Color.Transparent,
                        0.68f to InkBlack.copy(alpha = 0.62f),
                        0.88f to InkBlack.copy(alpha = 0.55f),
                        1f to Color.Transparent,
                    ),
                ),
        )

        // Stage label, tucked into the top-left corner.
        Surface(
            shape = RoundedCornerShape(50),
            color = NeonCyan.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 4.dp, top = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    "GUITAR PRACTICE STUDIO",
                    style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan, letterSpacing = 1.4.sp),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 20.dp),
        ) {
            Text(
                text = "FRETMASTER",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    letterSpacing = 2.sp,
                    brush = Brush.linearGradient(NeonSweep),
                ),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tune, transpose, train rhythm and learn chords in one neon-lit studio.",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
            )

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroStat(icon = Icons.Default.GraphicEq, label = "5 tools", accent = NeonPink)
                HeroStat(icon = Icons.Default.LibraryMusic, label = "Guitar · Uke", accent = NeonViolet)
            }
        }
    }
}

@Composable
private fun rememberFloat(durationMillis: Int, distance: Float) = run {
    val transition = rememberInfiniteTransition(label = "float")
    transition.animateFloat(
        initialValue = -distance,
        targetValue = distance,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "floatY",
    )
}

@Composable
private fun Instrument(
    resId: Int,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(resId)
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.height(height),
    )
}

@Composable
private fun HeroStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(7.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(color = TextWhite))
        }
    }
}

/** Neon horizon and the soft light spill under the instruments. */
@Composable
private fun StageGlow(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val horizon = h * 0.56f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricBlue.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(w * 0.30f, horizon),
                radius = w * 0.66f,
            ),
            radius = w * 0.66f,
            center = Offset(w * 0.30f, horizon),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonPink.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(w * 0.80f, horizon),
                radius = w * 0.62f,
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.80f, horizon),
        )

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, NeonCyan.copy(alpha = 0.55f), NeonPink.copy(alpha = 0.55f), Color.Transparent),
            ),
            start = Offset(0f, horizon),
            end = Offset(w, horizon),
            strokeWidth = 1.4f,
        )

        // Mirrored floor shimmer.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    NeonPink.copy(alpha = 0.06f),
                    Color.Transparent,
                ),
                startY = horizon,
                endY = h,
            ),
            topLeft = Offset(0f, horizon),
            size = androidx.compose.ui.geometry.Size(w, h - horizon),
        )

        // A couple of faint stage beams.
        for (i in 0..2) {
            val x = w * (0.22f + i * 0.28f)
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(NeonCoral.copy(alpha = 0.10f), Color.Transparent),
                ),
                start = Offset(x, 0f),
                end = Offset(x + w * 0.12f, horizon),
                strokeWidth = 1f,
            )
        }

        drawCircle(
            color = StrokeSubtle.copy(alpha = 0.35f),
            radius = 2f,
            center = Offset(w * 0.5f, horizon + 1f),
        )
    }
}
