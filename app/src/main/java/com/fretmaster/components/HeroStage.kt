package com.fretmaster.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.fretmaster.ui.theme.DeepBlack
import com.fretmaster.ui.theme.ElectricBlue
import com.fretmaster.ui.theme.InkBlack
import com.fretmaster.ui.theme.NeonCoral
import com.fretmaster.ui.theme.NeonCyan
import com.fretmaster.ui.theme.NeonPink
import com.fretmaster.ui.theme.NeonViolet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal const val HERO_TAU = (PI * 2.0).toFloat()

private val HeroAmber = Color(0xFFFF9E5E)

// ---------------------------------------------------------------------------
// Particle + cloud tables. Everything is deterministic so the stage looks the
// same on every launch, and motion is derived from one shared clock.
// ---------------------------------------------------------------------------

internal data class HeroMote(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val sway: Int,
    val phase: Float,
    val color: Int,
    val depth: Float,
    val twinkle: Int,
)

internal data class HeroCloud(
    val x: Float,
    val y: Float,
    val radius: Float,
    val sprite: Int,
    val alpha: Float,
    val driftX: Float,
    val driftY: Float,
    val speed: Int,
    val phase: Float,
)

private val HeroClouds = listOf(
    HeroCloud(0.00f, 0.24f, 0.52f, 5, 0.24f, 0.095f, 0.050f, 1, 0.10f),
    HeroCloud(0.06f, 0.62f, 0.46f, 6, 0.18f, 0.110f, 0.055f, 2, 0.45f),
    HeroCloud(0.15f, 0.38f, 0.36f, 5, 0.16f, 0.080f, 0.040f, 1, 0.75f),
    HeroCloud(0.24f, 0.15f, 0.40f, 1, 0.18f, 0.090f, 0.055f, 2, 0.20f),
    HeroCloud(0.32f, 0.72f, 0.44f, 2, 0.18f, 0.100f, 0.045f, 1, 0.60f),
    HeroCloud(0.45f, 0.32f, 0.50f, 2, 0.21f, 0.080f, 0.055f, 2, 0.85f),
    HeroCloud(0.55f, 0.68f, 0.42f, 1, 0.18f, 0.105f, 0.048f, 1, 0.35f),
    HeroCloud(0.64f, 0.18f, 0.46f, 3, 0.20f, 0.100f, 0.055f, 2, 0.55f),
    HeroCloud(0.75f, 0.52f, 0.52f, 3, 0.22f, 0.110f, 0.045f, 1, 0.05f),
    HeroCloud(0.86f, 0.27f, 0.54f, 0, 0.18f, 0.100f, 0.055f, 2, 0.70f),
    HeroCloud(0.95f, 0.65f, 0.44f, 3, 0.20f, 0.085f, 0.048f, 1, 0.30f),
    HeroCloud(1.02f, 0.42f, 0.46f, 0, 0.16f, 0.095f, 0.040f, 2, 0.90f),
    HeroCloud(0.50f, 0.90f, 0.40f, 2, 0.16f, 0.080f, 0.040f, 1, 0.50f),
    // Mid-size puffs filling the gaps between the big clouds.
    HeroCloud(0.11f, 0.08f, 0.26f, 1, 0.17f, 0.090f, 0.045f, 1, 0.30f),
    HeroCloud(0.40f, 0.06f, 0.24f, 2, 0.16f, 0.100f, 0.050f, 2, 0.65f),
    HeroCloud(0.58f, 0.40f, 0.26f, 0, 0.15f, 0.080f, 0.040f, 1, 0.15f),
    HeroCloud(0.70f, 0.78f, 0.28f, 3, 0.16f, 0.090f, 0.045f, 2, 0.80f),
    HeroCloud(0.28f, 0.88f, 0.30f, 6, 0.14f, 0.080f, 0.035f, 1, 0.40f),
    HeroCloud(0.90f, 0.10f, 0.30f, 0, 0.14f, 0.090f, 0.050f, 2, 0.25f),
    HeroCloud(0.48f, 0.55f, 0.22f, 1, 0.13f, 0.070f, 0.040f, 1, 0.95f),
)

private fun buildMotes(count: Int, seed: Int, foreground: Boolean): List<HeroMote> {
    val rnd = Random(seed)
    val palette = if (foreground) intArrayOf(0, 1, 4, 5) else intArrayOf(0, 1, 2, 3, 4, 5, 6)
    return List(count) {
        val depth = rnd.nextFloat().pow(1.55f)
        HeroMote(
            x = 0.02f + rnd.nextFloat() * 0.96f,
            y = rnd.nextFloat(),
            size = (if (foreground) 2.2f else 0.6f) +
                depth * (if (foreground) 4.4f else 2.8f),
            speed = (if (foreground) 0.55f else 0.16f) +
                depth * (if (foreground) 1.15f else 0.45f),
            sway = 1 + rnd.nextInt(4),
            phase = rnd.nextFloat() * HERO_TAU,
            color = palette[rnd.nextInt(palette.size)],
            depth = depth,
            twinkle = 4 + rnd.nextInt(6),
        )
    }
}

// ---------------------------------------------------------------------------
// Sprite cache: a soft white-hot dot tinted once per palette colour. Drawing a
// bitmap is much cheaper than allocating a radial-gradient shader per mote.
// ---------------------------------------------------------------------------

internal class HeroSprites(private val dots: List<ImageBitmap>) {
    fun dot(index: Int): ImageBitmap = dots[index]
}

private fun glowDot(color: Color, size: Int = 160): ImageBitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val argb = color.toArgb()
    paint.shader = RadialGradient(
        size / 2f,
        size / 2f,
        size / 2f,
        intArrayOf(
            argb,
            color.copy(alpha = 0.55f).toArgb(),
            color.copy(alpha = 0.12f).toArgb(),
            Color.Transparent.toArgb(),
        ),
        floatArrayOf(0f, 0.22f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
    return bmp.asImageBitmap()
}

@Composable
internal fun rememberHeroSprites(): HeroSprites {
    return remember {
        HeroSprites(
            listOf(
                glowDot(NeonCyan),
                glowDot(NeonPink),
                glowDot(NeonViolet),
                glowDot(ElectricBlue),
                glowDot(Color.White),
                glowDot(NeonCoral),
                glowDot(HeroAmber),
            ),
        )
    }
}

@Composable
internal fun rememberHeroClouds(): List<HeroCloud> = remember { HeroClouds }

@Composable
internal fun rememberHeroMotes(foreground: Boolean): List<HeroMote> {
    return remember(foreground) {
        buildMotes(
            count = if (foreground) 26 else 88,
            seed = if (foreground) 421 else 117,
            foreground = foreground,
        )
    }
}

@Composable
internal fun rememberHeroRibbons(): List<Path> = remember { List(3) { Path() } }

@Composable
internal fun rememberHeroMeasures(): List<PathMeasure> = remember { List(3) { PathMeasure() } }

// ---------------------------------------------------------------------------
// Backdrop: stage light, EQ flanks, drifting smoke, neon ribbons, dust.
// ---------------------------------------------------------------------------

internal fun DrawScope.drawHeroBackdrop(
    clouds: List<HeroCloud>,
    motes: List<HeroMote>,
    sprites: HeroSprites,
    ribbonPaths: List<Path>,
    ribbonMeasures: List<PathMeasure>,
    t: Float,
) {
    drawInkVeil()
    drawStageLight(sprites)
    drawBeams(t)
    drawEqFlanks(t)
    drawClouds(clouds, sprites, t)
    drawRibbons(ribbonPaths, ribbonMeasures, sprites, t)
    drawMotes(motes, sprites, t)
}

internal fun DrawScope.drawHeroForeground(
    motes: List<HeroMote>,
    sprites: HeroSprites,
    t: Float,
) {
    drawMotes(motes, sprites, t)
    drawVignette()
}

/**
 * Pushes the page backdrop towards black before any light is added, so the
 * clouds, ribbons and dust read as objects glowing in a dark room. The top and
 * bottom edges stay transparent so the stage melts into the page.
 */
private fun DrawScope.drawInkVeil() {
    drawRect(
        brush = Brush.verticalGradient(
            0.00f to Color.Transparent,
            0.06f to InkBlack.copy(alpha = 0.58f),
            0.50f to InkBlack.copy(alpha = 0.66f),
            0.80f to InkBlack.copy(alpha = 0.48f),
            1.00f to Color.Transparent,
        ),
    )
}

private fun DrawScope.drawStageLight(sprites: HeroSprites) {
    val w = size.width
    val h = size.height

    fun pool(cx: Float, cy: Float, radius: Float, sprite: Int, alpha: Float) {
        val d = (radius * 2f).roundToInt()
        drawImage(
            image = sprites.dot(sprite),
            dstOffset = IntOffset((cx - radius).roundToInt(), (cy - radius).roundToInt()),
            dstSize = IntSize(d, d),
            alpha = alpha,
            blendMode = BlendMode.Screen,
        )
    }

    pool(w * 0.00f, h * 0.50f, w * 0.80f, 5, 0.23f)
    pool(w * 0.08f, h * 0.78f, w * 0.58f, 6, 0.12f)
    pool(w * 1.00f, h * 0.36f, w * 0.82f, 3, 0.25f)
    pool(w * 0.82f, h * 0.14f, w * 0.60f, 2, 0.15f)
    pool(w * 0.50f, h * 0.42f, w * 0.52f, 1, 0.11f)

    // Soft stage-floor spill, squeezed from the same cached glow sprite.
    val floorW = w * 1.10f
    val floorH = h * 0.40f
    drawImage(
        image = sprites.dot(1),
        dstOffset = IntOffset(((w - floorW) / 2f).roundToInt(), (h * 0.58f).roundToInt()),
        dstSize = IntSize(floorW.roundToInt(), floorH.roundToInt()),
        alpha = 0.13f,
        blendMode = BlendMode.Screen,
    )
}

private fun DrawScope.drawBeams(t: Float) {
    val w = size.width
    val h = size.height
    val floor = h * 0.80f

    for (i in 0 until 3) {
        val sway = sin(t * HERO_TAU * (2 + i) + i * 1.7f)
        val topX = w * (0.28f + 0.22f * i) + sway * w * 0.025f
        val bottomX = topX + sway * w * 0.09f + (i - 1) * w * 0.05f
        val color = when (i) {
            0 -> NeonCoral
            1 -> NeonPink
            else -> NeonCyan
        }
        // Nested trapezoids fake a soft horizontal falloff without a second shader.
        for (step in 0 until 3) {
            val k = 1f - step * 0.30f
            val path = Path().apply {
                moveTo(topX - w * 0.026f * k, 0f)
                lineTo(topX + w * 0.026f * k, 0f)
                lineTo(bottomX + w * 0.15f * k, floor)
                lineTo(bottomX - w * 0.15f * k, floor)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    listOf(
                        color.copy(alpha = 0.050f),
                        color.copy(alpha = 0.018f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = floor,
                ),
                blendMode = BlendMode.Screen,
            )
        }
    }
}

private fun DrawScope.drawEqFlanks(t: Float) {
    val barHeight = 2.4.dp.toPx()
    val gap = 5.0.dp.toPx()
    val bars = 8
    val top = size.height * 0.33f

    for (side in 0..1) {
        for (col in 0..1) {
            val speed = 3 + col * 2 + side
            for (i in 0 until bars) {
                val v = abs(sin(t * HERO_TAU * speed + i * 0.55f + side * 1.3f + col * 0.9f))
                val len = 5.dp.toPx() + 22.dp.toPx() * v
                val y = top + i * (barHeight + gap)
                val edge = 7.dp.toPx() + col * 15.dp.toPx()
                val x = if (side == 0) edge else size.width - edge - len
                val color = if (side == 0) {
                    if (col == 0) NeonCoral else NeonPink
                } else {
                    if (col == 0) NeonCyan else ElectricBlue
                }
                drawRoundRect(
                    color = color.copy(alpha = 0.07f + 0.22f * v),
                    topLeft = Offset(x, y),
                    size = Size(len, barHeight),
                    cornerRadius = CornerRadius(barHeight / 2f),
                )
            }
        }
    }
}

private fun DrawScope.drawClouds(clouds: List<HeroCloud>, sprites: HeroSprites, t: Float) {
    val w = size.width
    val h = size.height
    for (c in clouds) {
        val angle = t * HERO_TAU * c.speed * 2.4f + c.phase
        val cx = (c.x + cos(angle) * c.driftX) * w
        val cy = (c.y + sin(angle * 0.83f) * c.driftY) * h
        val radius = c.radius * w
        val pulse = 0.80f + 0.20f * sin(angle + c.phase * 2.1f)
        val alpha = c.alpha * pulse * 1.22f
        val sprite = sprites.dot(c.sprite)

        cloudPuff(cx, cy, radius, sprite, alpha)
        cloudPuff(
            x = cx + cos(angle + 1.4f) * radius * 0.46f,
            y = cy + sin(angle + 1.4f) * radius * 0.30f,
            radius = radius * (0.58f + 0.06f * sin(angle * 1.3f)),
            sprite = sprite,
            alpha = alpha * 0.70f,
        )
        cloudPuff(
            x = cx + cos(angle - 2.1f) * radius * 0.38f,
            y = cy + sin(angle - 2.1f) * radius * 0.34f,
            radius = radius * 0.44f,
            sprite = sprite,
            alpha = alpha * 0.48f,
        )
    }
}

private fun DrawScope.cloudPuff(x: Float, y: Float, radius: Float, sprite: ImageBitmap, alpha: Float) {
    val d = (radius * 2f).roundToInt()
    drawImage(
        image = sprite,
        dstOffset = IntOffset((x - radius).roundToInt(), (y - radius).roundToInt()),
        dstSize = IntSize(d, d),
        alpha = alpha,
        blendMode = BlendMode.Screen,
    )
}

private fun DrawScope.drawRibbons(
    paths: List<Path>,
    measures: List<PathMeasure>,
    sprites: HeroSprites,
    t: Float,
) {
    val w = size.width
    val h = size.height

    for (i in 0..2) {
        val path = paths[i]
        val a = sin(t * HERO_TAU + i * 1.9f)
        val b = cos(t * HERO_TAU * 2f + i * 1.3f)
        path.reset()
        when (i) {
            0 -> {
                path.moveTo(-0.06f * w, 0.60f * h)
                path.cubicTo(
                    0.22f * w + 0.05f * w * a, 0.04f * h + 0.05f * h * b,
                    0.66f * w + 0.04f * w * b, 0.98f * h + 0.04f * h * a,
                    1.06f * w, 0.34f * h + 0.05f * h * a,
                )
            }
            1 -> {
                path.moveTo(0.04f * w, 0.90f * h)
                path.cubicTo(
                    0.28f * w + 0.05f * w * b, 0.60f * h + 0.08f * h * a,
                    0.38f * w + 0.06f * w * a, 0.04f * h + 0.04f * h * b,
                    0.66f * w, 0.12f * h,
                )
                path.cubicTo(
                    0.88f * w + 0.03f * w * a, 0.16f * h + 0.05f * h * b,
                    0.94f * w, 0.48f * h + 0.04f * h * a,
                    1.04f * w, 0.30f * h,
                )
            }
            else -> {
                path.moveTo(0.28f * w, 0.78f * h)
                path.cubicTo(
                    0.16f * w + 0.05f * w * a, 0.30f * h + 0.05f * h * b,
                    0.78f * w + 0.05f * w * b, 0.18f * h + 0.04f * h * a,
                    0.76f * w, 0.72f * h + 0.04f * h * b,
                )
            }
        }

        val start: Offset
        val end: Offset
        when (i) {
            0 -> {
                start = Offset(0f, h * 0.62f); end = Offset(w, h * 0.36f)
            }
            1 -> {
                start = Offset(0f, h * 0.82f); end = Offset(w, h * 0.38f)
            }
            else -> {
                start = Offset(w * 0.26f, h * 0.70f); end = Offset(w * 0.78f, h * 0.42f)
            }
        }
        val fill: List<Color> = when (i) {
            0 -> listOf(Color.Transparent, ElectricBlue.copy(alpha = 0.75f), NeonCyan.copy(alpha = 0.85f), Color.Transparent)
            1 -> listOf(Color.Transparent, NeonViolet.copy(alpha = 0.75f), NeonPink.copy(alpha = 0.85f), Color.Transparent)
            else -> listOf(Color.Transparent, NeonPink.copy(alpha = 0.70f), ElectricBlue.copy(alpha = 0.80f), Color.Transparent)
        }
        val brush = Brush.linearGradient(fill, start = start, end = end)
        val core = Brush.linearGradient(
            listOf(
                Color.Transparent,
                when (i) {
                    0 -> NeonCyan.copy(alpha = 0.55f)
                    1 -> NeonPink.copy(alpha = 0.55f)
                    else -> ElectricBlue.copy(alpha = 0.55f)
                },
                when (i) {
                    0 -> NeonCyan
                    1 -> NeonPink
                    else -> ElectricBlue
                },
                Color.Transparent,
            ),
            start = start,
            end = end,
        )

        drawPath(path, brush, alpha = 0.10f, style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, brush, alpha = 0.18f, style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, core, alpha = 0.72f, style = Stroke(width = 2f.dp.toPx(), cap = StrokeCap.Round))

        // A hot spark travelling along each ribbon.
        val measure = measures[i]
        measure.setPath(path, false)
        val length = measure.length
        if (length > 0f) {
            for (k in 0..1) {
                val u = ((t * 9f + i * 0.27f + k * 0.5f) % 1f + 1f) % 1f
                val pos = measure.getPosition(u * length)
                drawSpark(pos, sprites.dot(if (i == 1) 2 else 0))
            }
        }
    }
}

private fun DrawScope.drawSpark(pos: Offset, sprite: ImageBitmap) {
    val d = 18.dp.toPx().roundToInt()
    drawImage(
        image = sprite,
        dstOffset = IntOffset((pos.x - d / 2f).roundToInt(), (pos.y - d / 2f).roundToInt()),
        dstSize = IntSize(d, d),
        alpha = 0.85f,
        blendMode = BlendMode.Screen,
    )
    drawCircle(Color.White.copy(alpha = 0.9f), radius = 1.4.dp.toPx(), center = pos)
}

private fun DrawScope.drawMotes(motes: List<HeroMote>, sprites: HeroSprites, t: Float) {
    val w = size.width
    val h = size.height
    for (m in motes) {
        val y = ((m.y - t * m.speed) % 1f + 1f) % 1f
        val edge = smoothStep01(y / 0.09f) * smoothStep01((1f - y) / 0.09f)
        if (edge <= 0.001f) continue
        val x = m.x + sin(t * HERO_TAU * m.sway + m.phase) * (0.008f + 0.030f * m.depth)
        val twinkle = 0.5f + 0.5f * sin(t * HERO_TAU * m.twinkle + m.phase)
        val alpha = (0.17f + 0.72f * m.depth) * (0.35f + 0.65f * twinkle) * edge
        val center = Offset(x * w, y * h)
        val d = ((m.size * 4.6f + 1.6f).dp.toPx()).roundToInt()
        drawImage(
            image = sprites.dot(m.color),
            dstOffset = IntOffset((center.x - d / 2f).roundToInt(), (center.y - d / 2f).roundToInt()),
            dstSize = IntSize(d, d),
            alpha = alpha,
            blendMode = BlendMode.Screen,
        )
        if (m.depth > 0.82f) {
            drawCircle(
                Color.White.copy(alpha = alpha * 0.65f),
                radius = (m.size * 0.30f).dp.toPx(),
                center = center,
            )
        }
    }
}

private fun DrawScope.drawVignette() {
    // Edge falloff only; nothing is drawn at the bottom border, so the stage
    // blends into the scrolling page without a hard seam.
    drawRect(
        brush = Brush.horizontalGradient(
            0f to InkBlack.copy(alpha = 0.64f),
            0.17f to Color.Transparent,
            0.83f to Color.Transparent,
            1f to InkBlack.copy(alpha = 0.64f),
        ),
    )
    drawRect(
        brush = Brush.verticalGradient(
            0f to InkBlack.copy(alpha = 0.42f),
            0.24f to Color.Transparent,
        ),
    )
    drawRect(
        brush = Brush.verticalGradient(
            0.70f to Color.Transparent,
            0.88f to DeepBlack.copy(alpha = 0.18f),
            1.00f to Color.Transparent,
        ),
    )
}

private fun smoothStep01(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}
