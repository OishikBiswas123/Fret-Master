package com.fretmaster.music

/** A scale that can be drawn across the fretboard. */
data class ScaleDefinition(
    val name: String,
    val shortName: String,
    /** Semitones above the root, in scale order. */
    val intervals: List<Int>,
    /** Human-readable degree formula, e.g. "1 2 ♭3 4 5 ♭6 ♭7". */
    val formula: String,
    val description: String,
)

val SCALE_LIBRARY = listOf(
    ScaleDefinition(
        name = "Major",
        shortName = "Major",
        intervals = listOf(0, 2, 4, 5, 7, 9, 11),
        formula = "1  2  3  4  5  6  7",
        description = "The bright, happy scale behind most Western music.",
    ),
    ScaleDefinition(
        name = "Natural minor",
        shortName = "Minor",
        intervals = listOf(0, 2, 3, 5, 7, 8, 10),
        formula = "1  2  ♭3  4  5  ♭6  ♭7",
        description = "The relative minor sound: darker, but built from the same notes as its major key.",
    ),
    ScaleDefinition(
        name = "Major pentatonic",
        shortName = "MajP",
        intervals = listOf(0, 2, 4, 7, 9),
        formula = "1  2  3  5  6",
        description = "Five notes that sound good almost anywhere, great for solos.",
    ),
    ScaleDefinition(
        name = "Minor pentatonic",
        shortName = "MinP",
        intervals = listOf(0, 3, 5, 7, 10),
        formula = "1  ♭3  4  5  ♭7",
        description = "The first scale most guitarists learn for rock and blues leads.",
    ),
    ScaleDefinition(
        name = "Blues",
        shortName = "Blues",
        intervals = listOf(0, 3, 5, 6, 7, 10),
        formula = "1  ♭3  4  ♭5  5  ♭7",
        description = "The minor pentatonic plus the blue note between the fourth and fifth.",
    ),
    ScaleDefinition(
        name = "Dorian",
        shortName = "Dorian",
        intervals = listOf(0, 2, 3, 5, 7, 9, 10),
        formula = "1  2  ♭3  4  5  6  ♭7",
        description = "A minor scale with a raised sixth; smooth over funk and modal rock.",
    ),
    ScaleDefinition(
        name = "Mixolydian",
        shortName = "Mixo",
        intervals = listOf(0, 2, 4, 5, 7, 9, 10),
        formula = "1  2  3  4  5  6  ♭7",
        description = "A major scale with a flat seventh; the classic dominant rock sound.",
    ),
    ScaleDefinition(
        name = "Lydian",
        shortName = "Lydian",
        intervals = listOf(0, 2, 4, 6, 7, 9, 11),
        formula = "1  2  3  ♯4  5  6  7",
        description = "A major scale with a raised fourth; dreamy and cinematic.",
    ),
    ScaleDefinition(
        name = "Phrygian",
        shortName = "Phryg",
        intervals = listOf(0, 1, 3, 5, 7, 8, 10),
        formula = "1  ♭2  ♭3  4  5  ♭6  ♭7",
        description = "A minor scale with a flat second; Spanish and metal flavours.",
    ),
    ScaleDefinition(
        name = "Harmonic minor",
        shortName = "Harm",
        intervals = listOf(0, 2, 3, 5, 7, 8, 11),
        formula = "1  2  ♭3  4  5  ♭6  7",
        description = "A minor scale with a raised seventh; strong classical and neoclassical sound.",
    ),
)

fun scalePitchClasses(rootPitch: Int, scale: ScaleDefinition): Set<Int> =
    scale.intervals.map { (rootPitch + it).mod(12) }.toSet()

/** 1-based scale degree for a pitch class, or null when it is outside the scale. */
fun scaleDegree(rootPitch: Int, pitchClass: Int, scale: ScaleDefinition): Int? {
    val relative = (pitchClass - rootPitch).mod(12)
    val index = scale.intervals.indexOf(relative)
    return if (index >= 0) index + 1 else null
}

/** Root-first MIDI notes for one octave, ending on the octave root. */
fun scaleMidiNotes(rootMidi: Int, scale: ScaleDefinition): List<Int> =
    scale.intervals.map { rootMidi + it } + (rootMidi + 12)

/** Names for the twelve chromatic roots, with the common flat spellings. */
val CHORD_ROOT_NAMES = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")

fun chromaticRootName(pitch: Int, useFlats: Boolean = false): String {
    val names = if (useFlats) FLAT_NAMES else NOTE_NAMES
    return names[pitch.mod(12)]
}

/** Keys normally written with flats: Db, Eb, F, Ab, Bb. */
fun prefersFlatsForRoot(rootPitch: Int): Boolean =
    rootPitch.mod(12) in setOf(1, 3, 5, 8, 10)
