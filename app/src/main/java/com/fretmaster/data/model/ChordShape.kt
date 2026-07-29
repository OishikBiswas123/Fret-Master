package com.fretmaster.data.model

data class ChordShape(
    val name: String,
    val frets: List<Int>,
    val fingers: List<Int> = emptyList(),
    val baseFret: Int = 1,
    val category: String = "basic",
    val description: String = "",
)

data class ChordCategory(
    val name: String,
    val chords: List<ChordShape>,
)
