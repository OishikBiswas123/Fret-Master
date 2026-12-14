package com.fretmaster.music

/** An interval the ear-training screen can ask about. */
data class EarInterval(
    val label: String,
    val semitones: Int,
    val fullName: String,
)

/** The intervals offered in the quiz. Kept to the ones guitarists meet first. */
val EAR_INTERVALS = listOf(
    EarInterval("m2", 1, "minor 2nd"),
    EarInterval("M2", 2, "major 2nd"),
    EarInterval("m3", 3, "minor 3rd"),
    EarInterval("M3", 4, "major 3rd"),
    EarInterval("P4", 5, "perfect 4th"),
    EarInterval("P5", 7, "perfect 5th"),
    EarInterval("m6", 8, "minor 6th"),
    EarInterval("M6", 9, "major 6th"),
    EarInterval("m7", 10, "minor 7th"),
    EarInterval("M7", 11, "major 7th"),
)

/** A chord quality the ear-training screen can ask about. */
data class EarChordQuality(
    val label: String,
    val intervals: List<Int>,
) {
    fun midis(rootMidi: Int): List<Int> = intervals.map { rootMidi + it }
}

val EAR_CHORD_QUALITIES = listOf(
    EarChordQuality("Major", listOf(0, 4, 7)),
    EarChordQuality("Minor", listOf(0, 3, 7)),
    EarChordQuality("Diminished", listOf(0, 3, 6)),
    EarChordQuality("Augmented", listOf(0, 4, 8)),
    EarChordQuality("Sus4", listOf(0, 5, 7)),
    EarChordQuality("Dominant 7", listOf(0, 4, 7, 10)),
    EarChordQuality("Major 7", listOf(0, 4, 7, 11)),
    EarChordQuality("Minor 7", listOf(0, 3, 7, 10)),
)

/** A random interval question root that sits comfortably in the guitar's range. */
fun intervalRootMidi(pitchClass: Int): Int = 45 + pitchClass.mod(12)

/** A random chord question root that keeps the voicing around the middle of the neck. */
fun chordRootMidi(pitchClass: Int): Int = 48 + pitchClass.mod(12)
