package com.fretmaster.data.model

data class GuitarStringDef(
    val name: String,
    val midi: Int,
    val frequency: Float,
)

val GUITAR_STRINGS = listOf(
    GuitarStringDef("E", 40, 82.41f),
    GuitarStringDef("A", 45, 110.0f),
    GuitarStringDef("D", 50, 146.83f),
    GuitarStringDef("G", 55, 196.0f),
    GuitarStringDef("B", 59, 246.94f),
    GuitarStringDef("e", 64, 329.63f),
)
