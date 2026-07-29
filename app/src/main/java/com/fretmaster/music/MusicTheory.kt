package com.fretmaster.music

val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

val FLAT_NAMES = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

fun noteToIndex(note: String): Int {
    val clean = note.trim().take(2).let { n ->
        if (n.length == 2 && n[1] == 'b') {
            "${n[0]}${NOTE_NAMES[(NOTE_NAMES.indexOf("${n[0]}#") + 11) % 12]}"
        } else n
    }
    return NOTE_NAMES.indexOf(clean).let { if (it < 0) NOTE_NAMES.indexOf(note.take(1)) else it }
}

fun transposeNote(note: String, semitones: Int, useFlats: Boolean = false): String {
    val index = noteToIndex(note)
    if (index < 0) return note
    val newIndex = ((index + semitones) % 12 + 12) % 12
    return if (useFlats) FLAT_NAMES[newIndex] else NOTE_NAMES[newIndex]
}

fun midiToNoteName(midi: Int): String {
    val octave = (midi / 12) - 1
    return "${NOTE_NAMES[midi % 12]}$octave"
}

fun frequencyToMidi(freq: Float): Double = 12.0 * (Math.log((freq / 440.0).toDouble()) / Math.log(2.0)) + 69.0

fun midiToFreq(midi: Int): Float = (440.0f * Math.pow(2.0, (midi - 69) / 12.0)).toFloat()
