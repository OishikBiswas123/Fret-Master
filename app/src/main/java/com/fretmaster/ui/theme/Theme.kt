package com.fretmaster.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ColorOnAccent = Color(0xFF14100A)

private val FretMasterColorScheme = darkColorScheme(
    primary = BrassGold,
    secondary = ElectricBlue,
    tertiary = NeonPink,
    background = DeepBlack,
    surface = DarkCharcoal,
    surfaceVariant = CardSurface,
    onPrimary = ColorOnAccent,
    onSecondary = DeepBlack,
    onTertiary = TextWhite,
    onBackground = TextWhite,
    onSurface = TextWhite,
    onSurfaceVariant = TextGray,
    outline = StrokeSubtle,
)

private val FretMasterShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FretMasterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FretMasterColorScheme,
        typography = Typography,
        shapes = FretMasterShapes,
        content = content,
    )
}
