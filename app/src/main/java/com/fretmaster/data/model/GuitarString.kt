package com.fretmaster.data.model

data class GuitarStringDef(
    val name: String,
    val octave: Int,
    val midi: Int,
    val frequency: Float,
) {
    /** Unique, octave-aware label such as `E2` or `G4`. */
    val label: String get() = "$name$octave"
}

val GUITAR_STRINGS = listOf(
    GuitarStringDef("E", 2, 40, 82.41f),
    GuitarStringDef("A", 2, 45, 110.0f),
    GuitarStringDef("D", 3, 50, 146.83f),
    GuitarStringDef("G", 3, 55, 196.0f),
    GuitarStringDef("B", 3, 59, 246.94f),
    GuitarStringDef("E", 4, 64, 329.63f),
)

val BASS_STRINGS = listOf(
    GuitarStringDef("E", 1, 28, 41.20f),
    GuitarStringDef("A", 1, 33, 55.0f),
    GuitarStringDef("D", 2, 38, 73.42f),
    GuitarStringDef("G", 2, 43, 98.0f),
)

val UKULELE_STRINGS = listOf(
    GuitarStringDef("G", 4, 67, 392.0f),
    GuitarStringDef("C", 4, 60, 261.63f),
    GuitarStringDef("E", 4, 64, 329.63f),
    GuitarStringDef("A", 4, 69, 440.0f),
)

enum class TunerInstrument(val title: String) {
    GUITAR("Guitar"),
    BASS("Bass"),
    UKULELE("Ukulele");

    val strings: List<GuitarStringDef>
        get() = when (this) {
            GUITAR -> GUITAR_STRINGS
            BASS -> BASS_STRINGS
            UKULELE -> UKULELE_STRINGS
        }
}
