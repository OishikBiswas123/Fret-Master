package com.fretmaster.data.model

enum class TimeSignature(val beats: Int, val noteValue: Int, val display: String) {
    TWO_FOUR(2, 4, "2/4"),
    THREE_FOUR(3, 4, "3/4"),
    FOUR_FOUR(4, 4, "4/4"),
    FIVE_FOUR(5, 4, "5/4"),
    SIX_EIGHT(6, 8, "6/8"),
    SEVEN_EIGHT(7, 8, "7/8"),
    NINE_EIGHT(9, 8, "9/8"),
    TWELVE_EIGHT(12, 8, "12/8"),
}

enum class Subdivision(val label: String, val beatDivision: Int) {
    QUARTER("Quarter", 1),
    EIGHTH("Eighth", 2),
    TRIPLET("Triplet", 3),
    SIXTEENTH("Sixteenth", 4),
}

enum class ClickSound(val label: String) {
    WOOD_BLOCK("Wood Block"),
    COWBELL("Cowbell"),
    STICK_CLICK("Stick Click"),
    ELECTRONIC("Electronic"),
    HI_HAT("Hi-Hat"),
    SNARE("Snare"),
}

data class MetronomePreset(
    val name: String,
    val bpm: Int = 120,
    val timeSignature: TimeSignature = TimeSignature.FOUR_FOUR,
    val subdivision: Subdivision = Subdivision.QUARTER,
    val clickSound: ClickSound = ClickSound.WOOD_BLOCK,
    val accentVolume: Float = 1.0f,
    val regularVolume: Float = 0.7f,
    val hapticOnAccent: Boolean = true,
)

data class BeatEvent(
    val measure: Int,
    val beat: Int,
    val totalBeats: Int,
    val isAccent: Boolean,
    val subdivisionIndex: Int = 0,
)

data class SessionStats(
    val durationMs: Long = 0,
    val startBpm: Int = 0,
    val endBpm: Int = 0,
    val totalBeats: Long = 0,
    val totalMeasures: Long = 0,
    val practiceMode: String = "Standard",
)
