package com.fretmaster.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Neon Stage palette, sampled from the guitar artwork in res/drawable-nodpi:
// every render sweeps from cyan through blue and violet into pink and coral.
// ---------------------------------------------------------------------------

val InkBlack = Color(0xFF05060B)
val DeepBlack = InkBlack
val DarkCharcoal = Color(0xFF080B14)
val CardSurface = Color(0xFF0B0E18)
val RaisedSurface = Color(0xFF121628)
val StrokeSubtle = Color(0xFF252D45)

val NeonCyan = Color(0xFF45E4FF)
val ElectricBlue = Color(0xFF3D7BFF)
val NeonViolet = Color(0xFF8A5CFF)
val NeonPink = Color(0xFFFF4FA3)
val NeonCoral = Color(0xFFFF6B6B)

/** Only used for a successful, in-tune state. */
val NeonMint = Color(0xFF3AF2C6)

val TextWhite = Color(0xFFF4F6FF)
val TextGray = Color(0xFFA6AFC7)
val TextDimGray = Color(0xFF667089)

// Legacy colour names kept so the tool screens keep compiling while they are
// migrated onto the new tokens above.
val BrassGold = ElectricBlue
val FretGreen = NeonMint
val NeonPurple = NeonViolet
val WarmIvory = Color(0xFFF4F6FF)

val NeonPurpleDim = Color(0x338A5CFF)
val ElectricBlueDim = Color(0x333D7BFF)

val CardBorderNeon = Color(0xFF2B3350)
val GlowPurple = Color(0x338A5CFF)
val GlowBlue = Color(0x333D7BFF)
val GlowPink = Color(0x33FF4FA3)

/** Full left-to-right sweep that matches the neon guitar outlines. */
val NeonSweep = listOf(NeonCyan, ElectricBlue, NeonViolet, NeonPink, NeonCoral)

/** Short sweep for buttons, borders and selected states. */
val PrimarySweep = listOf(ElectricBlue, NeonViolet, NeonPink)
