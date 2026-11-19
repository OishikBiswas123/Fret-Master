package com.fretmaster.music

val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

val FLAT_NAMES = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

/** Natural note letter → pitch class. */
private val NATURAL_PITCH = mapOf(
    'C' to 0,
    'D' to 2,
    'E' to 4,
    'F' to 5,
    'G' to 7,
    'A' to 9,
    'B' to 11,
)

/**
 * Converts a note name such as "C", "F#", "Bb" to its pitch class (0..11),
 * or -1 when the input is not a valid note.
 *
 * Accidentals are applied explicitly so every flat lands on the correct
 * pitch class (Db = 1, Eb = 3, Gb = 6, Ab = 8, Bb = 10).
 */
fun noteToIndex(note: String): Int {
    val trimmed = note.trim()
    if (trimmed.isEmpty()) return -1
    val natural = NATURAL_PITCH[trimmed[0].uppercaseChar()] ?: return -1
    var pitch = natural
    for (i in 1 until trimmed.length) {
        when (trimmed[i]) {
            '#', '♯' -> pitch += 1
            'b', '♭' -> pitch -= 1
            else -> return -1
        }
    }
    return ((pitch % 12) + 12) % 12
}

/** True when the note name uses a flat accidental. */
fun isFlatNote(note: String): Boolean = note.trim().contains('b') || note.trim().contains('♭')

fun transposeNote(note: String, semitones: Int, useFlats: Boolean = false): String {
    val index = noteToIndex(note)
    if (index < 0) return note
    val newIndex = ((index + semitones) % 12 + 12) % 12
    return if (useFlats) FLAT_NAMES[newIndex] else NOTE_NAMES[newIndex]
}

/** All twelve chromatic roots in the requested spelling. */
fun chromaticRoots(useFlats: Boolean): List<String> = if (useFlats) FLAT_NAMES else NOTE_NAMES

fun midiToNoteName(midi: Int): String {
    val octave = (midi / 12) - 1
    return "${NOTE_NAMES[midi % 12]}$octave"
}

fun frequencyToMidi(freq: Float): Double = 12.0 * (Math.log((freq / 440.0).toDouble()) / Math.log(2.0)) + 69.0

fun midiToFreq(midi: Int): Float = (440.0f * Math.pow(2.0, (midi - 69) / 12.0)).toFloat()

/** Shortest signed distance from [fromPitch] to [toPitch] within -6..+6. */
fun shortestSemitoneOffset(fromPitch: Int, toPitch: Int): Int {
    var diff = (toPitch - fromPitch) % 12
    if (diff > 6) diff -= 12
    if (diff < -6) diff += 12
    return diff
}
