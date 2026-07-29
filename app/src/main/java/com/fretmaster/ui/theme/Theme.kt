package com.fretmaster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FretMasterColorScheme = darkColorScheme(
    primary = NeonPurple,
    secondary = ElectricBlue,
    tertiary = NeonPink,
    background = DeepBlack,
    surface = DarkCharcoal,
    surfaceVariant = CardSurface,
    onPrimary = TextWhite,
    onSecondary = TextWhite,
    onBackground = TextWhite,
    onSurface = TextWhite,
    onSurfaceVariant = TextGray,
    outline = CardBorderNeon,
)

@Composable
fun FretMasterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FretMasterColorScheme,
        content = content,
    )
}
