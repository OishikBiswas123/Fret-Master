package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordRecognizerTest {

    private fun notes(vararg midis: Int): List<FrettedNote> =
        midis.mapIndexed { index, midi -> FrettedNote(string = index, fret = 0, midi = midi) }

    @Test
    fun `open C major is named C`() {
        val matches = identifyChord(notes(48, 52, 55, 60, 64))
        assertEquals("C", matches.first().name)
    }

    @Test
    fun `open A minor is named Am`() {
        val matches = identifyChord(notes(45, 48, 52, 57, 60, 64))
        assertEquals("Am", matches.first().name)
    }

    @Test
    fun `F barre chord is named F`() {
        val matches = identifyChord(notes(41, 48, 53, 57, 60, 65))
        assertEquals("F", matches.first().name)
    }

    @Test
    fun `open G D and E are named correctly`() {
        assertEquals("G", identifyChord(notes(43, 47, 50, 55, 59, 67)).first().name)
        assertEquals("D", identifyChord(notes(50, 57, 62, 66)).first().name)
        assertEquals("E", identifyChord(notes(40, 47, 52, 56, 59, 64)).first().name)
    }

    @Test
    fun `a B minor barre is named Bm`() {
        val matches = identifyChord(notes(47, 54, 59, 62, 66))
        assertEquals("Bm", matches.first().name)
    }

    @Test
    fun `power chord is named with a five`() {
        val matches = identifyChord(notes(40, 47))
        assertEquals("E5", matches.first().name)
    }

    @Test
    fun `C over E is written as a slash chord`() {
        val matches = identifyChord(notes(40, 48, 52, 55))
        assertEquals("C/E", matches.first().name)
    }

    @Test
    fun `the lowest note chooses between C6 and Am7`() {
        val c6 = identifyChord(notes(48, 52, 55, 57))
        assertEquals("C6", c6.first().name)

        val am7 = identifyChord(notes(45, 48, 52, 55))
        assertEquals("Am7", am7.first().name)
    }

    @Test
    fun `major seventh and suspended chords are recognised`() {
        assertEquals("Cmaj7", identifyChord(notes(48, 52, 55, 59)).first().name)
        assertEquals("Dsus4", identifyChord(notes(50, 57, 62, 67)).first().name)
    }

    @Test
    fun `shapes without a fifth fall back to the no5 name`() {
        val matches = identifyChord(notes(48, 52, 58))
        assertEquals("C7(no5)", matches.first().name)
    }

    @Test
    fun `an unrecognisable cluster returns no matches`() {
        assertTrue(identifyChord(notes(48, 49, 50)).isEmpty())
    }
}
