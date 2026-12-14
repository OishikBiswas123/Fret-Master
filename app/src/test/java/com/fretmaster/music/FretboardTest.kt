package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FretboardTest {

    @Test
    fun `standard tuning opens on the expected pitches`() {
        assertEquals(listOf(40, 45, 50, 55, 59, 64), STANDARD_GUITAR.openMidis)
        assertEquals(6, STANDARD_GUITAR.stringCount)
    }

    @Test
    fun `positions map to the right midi notes`() {
        assertEquals(40, midiAtPosition(STANDARD_GUITAR, 0, 0))
        assertEquals(48, midiAtPosition(STANDARD_GUITAR, 1, 3))
        assertEquals(64, midiAtPosition(STANDARD_GUITAR, 5, 0))
        assertEquals(67, midiAtPosition(STANDARD_GUITAR, 5, 3))
    }

    @Test
    fun `note names use sharps or flats on request`() {
        assertEquals("C", noteNameAtPosition(STANDARD_GUITAR, 1, 3))
        assertEquals("Db", noteNameAtPosition(STANDARD_GUITAR, 1, 4, useFlats = true))
        assertEquals("A", noteNameAtPosition(STANDARD_GUITAR, 0, 5))
    }

    @Test
    fun `a fretted note knows its pitch class`() {
        val note = frettedNoteAt(STANDARD_GUITAR, 5, 3)
        assertEquals(67, note.midi)
        assertEquals(7, note.pitchClass)
    }

    @Test
    fun `the lowest root sits on the guitar neck`() {
        assertEquals(40, lowestRootMidiOnGuitar(4))
        assertEquals(48, lowestRootMidiOnGuitar(0))
        assertEquals(47, lowestRootMidiOnGuitar(11))
        for (pitch in 0..11) {
            assertTrue(lowestRootMidiOnGuitar(pitch) in 40..51)
        }
    }
}
