package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicTheoryTest {

    @Test
    fun `naturals map to correct pitch classes`() {
        assertEquals(0, noteToIndex("C"))
        assertEquals(2, noteToIndex("D"))
        assertEquals(4, noteToIndex("E"))
        assertEquals(5, noteToIndex("F"))
        assertEquals(7, noteToIndex("G"))
        assertEquals(9, noteToIndex("A"))
        assertEquals(11, noteToIndex("B"))
    }

    @Test
    fun `sharps map to correct pitch classes`() {
        assertEquals(1, noteToIndex("C#"))
        assertEquals(3, noteToIndex("D#"))
        assertEquals(6, noteToIndex("F#"))
        assertEquals(8, noteToIndex("G#"))
        assertEquals(10, noteToIndex("A#"))
    }

    @Test
    fun `flats map to correct pitch classes`() {
        assertEquals(1, noteToIndex("Db"))
        assertEquals(3, noteToIndex("Eb"))
        assertEquals(6, noteToIndex("Gb"))
        assertEquals(8, noteToIndex("Ab"))
        assertEquals(10, noteToIndex("Bb"))
    }

    @Test
    fun `invalid notes return minus one`() {
        assertEquals(-1, noteToIndex(""))
        assertEquals(-1, noteToIndex("H"))
        assertEquals(-1, noteToIndex("C##x"))
    }

    @Test
    fun `transpose wraps both directions`() {
        assertEquals("A", transposeNote("G", 2))
        assertEquals("F", transposeNote("G", -2))
        assertEquals("B", transposeNote("C", -1))
        assertEquals("C", transposeNote("B", 1))
        assertEquals("Db", transposeNote("C", 1, useFlats = true))
    }

    @Test
    fun `every root transposes by plus one and back`() {
        for (root in chromaticRoots(useFlats = false)) {
            val up = transposeNote(root, 1)
            val back = transposeNote(up, -1)
            assertEquals(root, back)
        }
    }

    @Test
    fun `shortest offset stays within six semitones`() {
        assertEquals(0, shortestSemitoneOffset(0, 0))
        assertEquals(1, shortestSemitoneOffset(0, 1))
        assertEquals(-1, shortestSemitoneOffset(0, 11))
        assertEquals(6, shortestSemitoneOffset(0, 6))
        assertEquals(-6, shortestSemitoneOffset(6, 0))
    }

    @Test
    fun `requested key is reached from any starting key`() {
        val targets = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")
        val roots = chromaticRoots(useFlats = false)
        for (from in roots) {
            for (target in targets) {
                val offset = shortestSemitoneOffset(noteToIndex(from), noteToIndex(target))
                assertTrue("offset for $from -> $target out of range: $offset", offset in -6..6)
                assertEquals(
                    "transposing $from by $offset should land on $target",
                    NOTE_NAMES[noteToIndex(target)],
                    transposeNote(from, offset),
                )
            }
        }
    }
}

class ChordParserTest {

    @Test
    fun `valid chord tokens are recognised`() {
        val valid = listOf(
            "C", "G", "Am", "F#m", "Bbmaj7", "Dm7", "G7", "Csus4", "Eadd9",
            "F#m7b5", "Bdim7", "Caug", "C6/9", "D/F#", "E/G#", "A7b9",
        )
        valid.forEach { assertTrue("expected $it to be a chord", isChordToken(it)) }
    }

    @Test
    fun `ordinary words are not chord tokens`() {
        val invalid = listOf("Good", "Amazing", "Be", "Cab", "Hello", "Glory", "Nope")
        invalid.forEach { assertFalse("expected $it not to be a chord", isChordToken(it)) }
    }

    @Test
    fun `chord lines are detected`() {
        assertTrue(isChordLine("G  D  Em  C"))
        assertTrue(isChordLine("Am   F   C   G"))
        assertFalse(isChordLine("Twinkle twinkle little star"))
        assertFalse(isChordLine(""))
    }

    @Test
    fun `transposition preserves whitespace exactly`() {
        val input = "G  D  Em  C\nTwinkle twinkle little star"
        val output = transposeText(input, 2, Notation.SHARP)
        assertEquals("A  E  F#m  D\nTwinkle twinkle little star", output)
    }

    @Test
    fun `transposition does not concatenate chords`() {
        assertEquals("A E F#m D", transposeText("G D Em C", 2, Notation.SHARP))
    }

    @Test
    fun `lyric lines are never transposed`() {
        val input = "Amazing grace how sweet the sound\nG  C  G"
        val output = transposeText(input, 2, Notation.SHARP)
        assertTrue(output.startsWith("Amazing grace how sweet the sound"))
        assertEquals("A  D  A", output.lines()[1])
    }

    @Test
    fun `all roots transpose correctly by every offset`() {
        for (root in chromaticRoots(useFlats = false)) {
            for (offset in -6..6) {
                val transposed = transposeNote(root, offset)
                val expected = transposeNote(transposed, -offset)
                assertEquals("round trip failed for $root at $offset", root, expected)
            }
        }
    }

    @Test
    fun `flat notation is used when requested`() {
        assertEquals("Bb F Gm Eb", transposeText("G D Em C", 3, Notation.FLAT))
    }

    @Test
    fun `slash chords transpose both root and bass`() {
        assertEquals("E/A", transposeText("D/G", 2, Notation.SHARP))
        assertEquals("B/D", transposeText("A/C", 2, Notation.FLAT))
    }

    @Test
    fun `smart notation follows the chart spelling`() {
        val flatChart = "F  Bb  C  Bb"
        assertEquals("G  C  D  C", transposeText(flatChart, 2, Notation.SMART))
        val sharpChart = "G  D  Em  C"
        assertEquals("A  E  F#m  D", transposeText(sharpChart, 2, Notation.SMART))
    }

    @Test
    fun `no chord marker is left alone`() {
        assertEquals("N.C.", transposeText("N.C.", 5, Notation.SHARP))
    }

    @Test
    fun `parse chord splits root quality and bass`() {
        val parsed = parseChord("F#m7b5/A")
        assertEquals("F#", parsed?.root)
        assertEquals("m7b5", parsed?.quality)
        assertEquals("A", parsed?.bassNote)
        assertNull(parseChord("Hello"))
    }
}
