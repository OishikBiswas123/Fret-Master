package com.fretmaster.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.fretmaster.R
import com.fretmaster.ui.theme.DeepBlack
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.FretMasterFont
import com.fretmaster.ui.theme.NeonCoral
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonMint
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * The home stage: a living neon set with four instruments drifting through
 * coloured smoke, light ribbons and dust. One instrument is in the spotlight at
 * a time; the others orbit, breathe, tilt and fade around it.
 *
 * Motion is driven by two endless clocks and every animated value is read
 * inside a draw or graphics layer, so the hero never recomposes per frame.
 */
@Composable
fun NeonGuitarHero(modifier: Modifier = Modifier) {
    val ambient = rememberHeroPhase(120_000, "ambient")
    val spotlight = rememberHeroPhase(44_000, "spotlight")

    val sprites = rememberHeroSprites()
    val clouds = rememberHeroClouds()
    val backMotes = rememberHeroMotes(foreground = false)
    val frontMotes = rememberHeroMotes(foreground = true)
    val ribbons = rememberHeroRibbons()
    val measures = rememberHeroMeasures()

    // Recomputes only when the spotlight slot flips, so the z-order change is
    // a handful of compositions per cycle instead of one per frame.
    val featuredSlot by remember(spotlight) {
        derivedStateOf { (((spotlight.value * 4f) + 0.2f).toInt() % 4 + 4) % 4 }
    }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(70)
        entered = true
    }
    val entrance by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
        label = "heroEntrance",
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawHeroBackdrop(clouds, backMotes, sprites, ribbons, measures, ambient.value)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = entrance
                    scaleX = 0.93f + 0.07f * entrance
                    scaleY = 0.93f + 0.07f * entrance
                },
        ) {
            // Draw back-to-front explicitly; the featured instrument goes last so
            // a guitar behind can never paint over the body in front of it.
            val drawOrder = remember(featuredSlot) {
                HeroInstruments.indices.sortedBy { index ->
                    if (index == featuredSlot) 100f else HeroInstruments[index].baseZ
                }
            }
            drawOrder.forEach { index ->
                key(index) {
                    val spec = HeroInstruments[index]
                    HeroInstrument(
                        spec = spec,
                        index = index,
                        ambient = ambient,
                        spotlight = spotlight,
                    )
                }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            drawHeroForeground(frontMotes, sprites, ambient.value)
        }

        HeroContent(
            ambient = ambient,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun rememberHeroPhase(durationMillis: Int, label: String): State<Float> {
    val transition = rememberInfiniteTransition(label = "hero$label")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "${label}Phase",
    )
}

// ---------------------------------------------------------------------------
// Instruments
// ---------------------------------------------------------------------------

private data class HeroInstrumentSpec(
    val resId: Int,
    val height: Dp,
    val aspect: Float,
    val accent: Color,
    val baseZ: Float,
    val orbitX: Dp,
    val orbitY: Dp,
    val orbitSpeed: Int,
    val orbitPhase: Float,
    val satelliteScale: Float,
    val featuredScale: Float,
    val satelliteTilt: Float,
    val featuredDx: Dp,
    val featuredDy: Dp,
)

private val HeroInstruments = listOf(
    HeroInstrumentSpec(
        resId = R.drawable.electric_guitar_hero,
        height = 296.dp,
        aspect = 1054f / 1492f,
        accent = NeonCyan,
        baseZ = 4f,
        orbitX = 116.dp,
        orbitY = 30.dp,
        orbitSpeed = 3,
        orbitPhase = 0f,
        satelliteScale = 0.62f,
        featuredScale = 1f,
        satelliteTilt = 4f,
        featuredDx = (-6).dp,
        featuredDy = (-36).dp,
    ),
    HeroInstrumentSpec(
        resId = R.drawable.acoustic_guitar_hero,
        height = 272.dp,
        aspect = 617f / 1492f,
        accent = NeonPink,
        baseZ = 3f,
        orbitX = 128.dp,
        orbitY = 44.dp,
        orbitSpeed = 4,
        orbitPhase = 3.9f,
        satelliteScale = 0.60f,
        featuredScale = 0.96f,
        satelliteTilt = -8f,
        featuredDx = (-2).dp,
        featuredDy = (-30).dp,
    ),
    HeroInstrumentSpec(
        resId = R.drawable.bass_hero,
        height = 244.dp,
        aspect = 398f / 1054f,
        accent = NeonViolet,
        baseZ = 2f,
        orbitX = 148.dp,
        orbitY = 20.dp,
        orbitSpeed = 5,
        orbitPhase = 5.5f,
        satelliteScale = 0.58f,
        featuredScale = 0.92f,
        satelliteTilt = -5f,
        featuredDx = 10.dp,
        featuredDy = (-28).dp,
    ),
    HeroInstrumentSpec(
        resId = R.drawable.ukulele_hero,
        height = 152.dp,
        aspect = 309f / 777f,
        accent = NeonCoral,
        baseZ = 1f,
        orbitX = 152.dp,
        orbitY = 50.dp,
        orbitSpeed = 6,
        orbitPhase = 0.9f,
        satelliteScale = 0.60f,
        featuredScale = 0.86f,
        satelliteTilt = 9f,
        featuredDx = 8.dp,
        featuredDy = (-40).dp,
    ),
)

@Composable
private fun HeroInstrument(
    spec: HeroInstrumentSpec,
    index: Int,
    ambient: State<Float>,
    spotlight: State<Float>,
) {
    val context = LocalContext.current
    val width = spec.height * spec.aspect
    val glowBrush = remember(spec.accent) {
        Brush.radialGradient(
            listOf(
                spec.accent.copy(alpha = 0.26f),
                NeonViolet.copy(alpha = 0.08f),
                Color.Transparent,
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val t = ambient.value
                val weight = instrumentWeight(spotlight.value, index)
                val angle = t * HERO_TAU * spec.orbitSpeed + spec.orbitPhase

                val orbitX = cos(angle) * spec.orbitX.toPx()
                val orbitY = sin(angle) * spec.orbitY.toPx()
                val bobX = sin(t * HERO_TAU * 7f + index * 1.3f) * 4.dp.toPx()
                val bobY = cos(t * HERO_TAU * 6f + index * 0.7f) * 6.dp.toPx()
                val satelliteX = orbitX + bobX
                val satelliteY = orbitY + bobY

                val featuredX = spec.featuredDx.toPx()
                val featuredY = spec.featuredDy.toPx()
                translationX = satelliteX + (featuredX - satelliteX) * weight
                translationY = satelliteY + (featuredY - satelliteY) * weight

                // Deliberately left fully opaque: any transparency lets the
                // guitar behind show through the body of the one in front.
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(width)
                .height(spec.height)
                .graphicsLayer {
                    val t = ambient.value
                    val weight = instrumentWeight(spotlight.value, index)
                    val scale = spec.satelliteScale + (spec.featuredScale - spec.satelliteScale) * weight
                    val breathe = 1f + 0.018f * sin(t * HERO_TAU * 8f + index * 0.8f)
                    scaleX = scale * breathe
                    scaleY = scale * breathe

                    val satelliteTilt = spec.satelliteTilt + 3f * sin(t * HERO_TAU * 5f + index)
                    val featuredTilt = -6f + 1.5f * sin(t * HERO_TAU * 3f + index * 1.4f)
                    rotationZ = satelliteTilt + (featuredTilt - satelliteTilt) * weight
                },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(width * 1.55f)
                    .height(spec.height * 1.05f)
                    .background(glowBrush)
                    .graphicsLayer {
                        alpha = 0.32f + 0.68f * instrumentWeight(spotlight.value, index)
                    },
            )
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(spec.resId)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun instrumentWeight(spot: Float, index: Int): Float {
    val base = spot * 4f
    val slot = base.toInt()
    val frac = base - slot
    val current = slot % 4
    val next = (slot + 1) % 4
    val fadeStart = 0.80f
    return when (index) {
        current -> if (frac < fadeStart) 1f else 1f - smooth((frac - fadeStart) / (1f - fadeStart))
        next -> if (frac < fadeStart) 0f else smooth((frac - fadeStart) / (1f - fadeStart))
        else -> 0f
    }
}

private fun smooth(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

// ---------------------------------------------------------------------------
// Wordmark + copy
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroContent(ambient: State<Float>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale
            val base = (maxWidth.value * 0.118f).coerceIn(30f, 50f)
            HeroWordmark(fontSize = (base / fontScale).sp, ambient = ambient)
        }

        Spacer(Modifier.height(4.dp))
        KickerRow()
        Spacer(Modifier.height(8.dp))
        // Balanced hand-set break at default scale; natural wrapping once the
        // user enlarges text (a hard break would strand a word at 130%).
        val fontScale = LocalDensity.current.fontScale
        Text(
            text = if (fontScale > 1.15f) {
                "Your complete guitar & ukulele studio. 100% offline — no ads, no subscription, no account."
            } else {
                "Your complete guitar & ukulele studio.\n100% offline — no ads, no subscription, no account."
            },
            style = MaterialTheme.typography.bodyMedium.copy(
                color = TextGray.copy(alpha = 0.92f),
                lineHeight = 18.sp,
            ),
            textAlign = TextAlign.Center,
            maxLines = 4,
        )
        Spacer(Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            HeroStat(Icons.Default.GraphicEq, "${features.size} TOOLS", NeonCoral)
            HeroStat(Icons.Default.WifiOff, "100% OFFLINE", NeonMint)
            HeroStat(Icons.Default.Block, "NO ADS · NO SUBS", NeonCyan)
        }
    }
}

@Composable
private fun HeroWordmark(fontSize: TextUnit, ambient: State<Float>) {
    val base = MaterialTheme.typography.displayLarge.copy(
        fontFamily = FretMasterFont,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        lineHeight = fontSize * 1.08f,
        letterSpacing = 0.5.sp,
        textAlign = TextAlign.Center,
    )
    val fill = Brush.horizontalGradient(
        0f to NeonCoral,
        0.23f to NeonPink,
        0.50f to NeonViolet,
        0.76f to ElectricBlue,
        1f to NeonCyan,
    )
    val sheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.52f),
        0.26f to Color.White.copy(alpha = 0.10f),
        0.48f to Color.Transparent,
    )
    val extrusion = Color(0xFF1B0A2E)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { rotationZ = -1.1f },
        contentAlignment = Alignment.Center,
    ) {
        // Bloom.
        Text(
            text = "FRETMASTER",
            style = base.copy(
                color = NeonPink.copy(alpha = 0.02f),
                shadow = Shadow(NeonPink.copy(alpha = 0.55f), Offset.Zero, blurRadius = 40f),
            ),
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { alpha = 0.74f + 0.26f * sin(ambient.value * HERO_TAU * 3f) },
        )
        Text(
            text = "FRETMASTER",
            style = base.copy(
                color = NeonCyan.copy(alpha = 0.02f),
                shadow = Shadow(NeonCyan.copy(alpha = 0.32f), Offset.Zero, blurRadius = 26f),
            ),
            modifier = Modifier.align(Alignment.Center),
        )

        // Extruded body.
        for (layer in 5 downTo 1) {
            Text(
                text = "FRETMASTER",
                style = base.copy(color = extrusion.copy(alpha = 0.94f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = (layer * 1.15f).dp, y = (layer * 1.15f).dp),
            )
        }

        // Gradient face + metallic top light.
        Text(
            text = "FRETMASTER",
            style = base.copy(brush = fill),
            modifier = Modifier.align(Alignment.Center),
        )
        Text(
            text = "FRETMASTER",
            style = base.copy(brush = sheen),
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun KickerRow() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, NeonCyan.copy(alpha = 0.7f)),
                    ),
                ),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "GUITAR PRACTICE STUDIO",
            style = MaterialTheme.typography.labelSmall.copy(
                color = TextGray,
                letterSpacing = 1.8.sp,
            ),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(NeonPink.copy(alpha = 0.7f), Color.Transparent),
                    ),
                ),
        )
    }
}

@Composable
private fun HeroStat(icon: ImageVector, label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextWhite,
                    letterSpacing = 0.4.sp,
                    fontSize = 10.sp,
                ),
            )
        }
    }
}
