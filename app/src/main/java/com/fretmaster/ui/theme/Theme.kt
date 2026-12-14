package com.fretmaster.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** True while Stage mode is on: pure black backgrounds, no ambient animation. */
val LocalStageMode = staticCompositionLocalOf { false }

private val ColorOnAccent = Color(0xFF04060D)

private val FretMasterColorScheme = darkColorScheme(
    primary = ElectricBlue,
    secondary = NeonCyan,
    tertiary = NeonPink,
    background = InkBlack,
    surface = DarkCharcoal,
    surfaceVariant = CardSurface,
    onPrimary = ColorOnAccent,
    onSecondary = ColorOnAccent,
    onTertiary = TextWhite,
    onBackground = TextWhite,
    onSurface = TextWhite,
    onSurfaceVariant = TextGray,
    outline = StrokeSubtle,
)

private val FretMasterShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun FretMasterTheme(
    stageMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme = if (stageMode) {
        FretMasterColorScheme.copy(
            background = Color.Black,
            surface = Color(0xFF05060A),
            surfaceVariant = Color(0xFF07080D),
        )
    } else {
        FretMasterColorScheme
    }
    CompositionLocalProvider(LocalStageMode provides stageMode) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            shapes = FretMasterShapes,
            content = content,
        )
    }
}
