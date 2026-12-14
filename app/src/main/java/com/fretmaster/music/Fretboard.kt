package com.fretmaster.music

import com.fretmaster.data.model.GUITAR_STRINGS
import com.fretmaster.data.model.GuitarStringDef

/** A guitar neck definition. String 0 is the lowest-pitched string. */
data class FretboardTuning(
    val name: String,
    val strings: List<GuitarStringDef>,
) {
    val stringCount: Int get() = strings.size
    val openMidis: List<Int> get() = strings.map { it.midi }
}

val STANDARD_GUITAR = FretboardTuning(
    name = "Standard guitar",
    strings = GUITAR_STRINGS,
)

/** A string/fret pair chosen by the player, before it is turned into a note. */
data class FretPosition(val string: Int, val fret: Int)

/** A single sounding position on the neck. */
data class FrettedNote(
    val string: Int,
    val fret: Int,
    val midi: Int,
) {
    val pitchClass: Int get() = midi.mod(12)
}

fun midiAtPosition(tuning: FretboardTuning, string: Int, fret: Int): Int =
    tuning.strings[string].midi + fret

fun frettedNoteAt(tuning: FretboardTuning, string: Int, fret: Int): FrettedNote =
    FrettedNote(string = string, fret = fret, midi = midiAtPosition(tuning, string, fret))

fun noteNameAtPosition(
    tuning: FretboardTuning,
    string: Int,
    fret: Int,
    useFlats: Boolean = false,
): String {
    val names = if (useFlats) FLAT_NAMES else NOTE_NAMES
    return names[midiAtPosition(tuning, string, fret).mod(12)]
}

/** The lowest root note on a standard guitar, used by the scale player. */
fun lowestRootMidiOnGuitar(rootPitch: Int, tuning: FretboardTuning = STANDARD_GUITAR): Int {
    val lowest = tuning.openMidis.min()
    val highest = tuning.openMidis.max()
    for (midi in lowest..(highest + 12)) {
        if (midi.mod(12) == rootPitch.mod(12)) return midi
    }
    return lowest + rootPitch.mod(12)
}
