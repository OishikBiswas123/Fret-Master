package com.fretmaster.data.model

/**
 * Instruments that have a chord library in Chord Lessons.
 *
 * Kept separate from [TunerInstrument] so the chord library only ever offers
 * instruments it actually has shapes for (no bass chords).
 */
enum class ChordInstrument(val title: String, val strings: List<GuitarStringDef>) {
    GUITAR("Guitar", GUITAR_STRINGS),
    UKULELE("Ukulele", UKULELE_STRINGS),
}
