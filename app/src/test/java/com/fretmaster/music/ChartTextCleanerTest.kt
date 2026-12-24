package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartTextCleanerTest {

    @Test
    fun `bar lines are stripped and chord line is rebuilt`() {
        assertEquals("G D Em C", cleanOcrChart("| G | D | Em | C |"))
    }

    @Test
    fun `glued bars split chords`() {
        assertEquals("G D Em C", cleanOcrChart("G|D|Em|C"))
    }

    @Test
    fun `repeat marks and dashes act as separators`() {
        assertEquals("G D Em", cleanOcrChart("||: G - D — Em :||"))
    }

    @Test
    fun `common ocr misreads are repaired`() {
        assertEquals("Am Dm7 Fm", cleanOcrChart("Arn  Drn7  Frn"))
    }

    @Test
    fun `wrapped chords and trailing punctuation are cleaned`() {
        assertEquals("G Am D7 C", cleanOcrChart("(G) [Am] {D7} C,"))
    }

    @Test
    fun `parenthesised chord qualities are preserved`() {
        val cleaned = cleanOcrChart("C(add9) G")
        assertEquals("C(add9) G", cleaned)
        assertTrue(isChordLine(cleaned))
    }

    @Test
    fun `no chord marker is preserved and still transposes`() {
        val cleaned = cleanOcrChart("N.C.  G")
        assertEquals("N.C. G", cleaned)
        assertEquals("N.C. A", transposeText(cleaned, 2, Notation.SHARP))
    }

    @Test
    fun `lyric lines and section headers are left untouched`() {
        val input = "Verse 1\nG D Em C\nAmazing grace how sweet the sound\n| G | D |\nChorus:"
        val expected = "Verse 1\nG D Em C\nAmazing grace how sweet the sound\nG D\nChorus:"
        assertEquals(expected, cleanOcrChart(input))
    }

    @Test
    fun `mixed chord and lyric tokens are not rewritten`() {
        val line = "G D Em Twinkle"
        assertEquals(line, cleanOcrChart(line))
        assertFalse(isChordLine(cleanOcrChart(line)))
    }

    @Test
    fun `unicode accidentals and non breaking spaces are normalised`() {
        val input = "F\u266Fm\u00A0\u00A0B\u266D   D\u266F"
        assertEquals("F#m Bb D#", cleanOcrChart(input))
    }

    @Test
    fun `blank lines collapse and edges are trimmed`() {
        val input = "\n\nG D\n\n\n\nEm C\n\n"
        assertEquals("G D\n\nEm C", cleanOcrChart(input))
    }

    @Test
    fun `cleaned chart transposes like a typed chart`() {
        val cleaned = cleanOcrChart("| G | D | Em | C |\nTwinkle twinkle little star")
        assertEquals("A E F#m D\nTwinkle twinkle little star", transposeText(cleaned, 2, Notation.SHARP))
    }

    @Test
    fun `slash chords survive cleaning and transpose together`() {
        val cleaned = cleanOcrChart("| G/B | C | D/F# |")
        assertEquals("G/B C D/F#", cleaned)
        assertEquals("A/C# D E/G#", transposeText(cleaned, 2, Notation.SHARP))
    }

    @Test
    fun `joining pages drops blank pages and separates with a blank line`() {
        val joined = joinImportedPages(listOf("G D\nla la", "   ", "\n", "Em C\noh oh"))
        assertEquals("G D\nla la\n\nEm C\noh oh", joined)
    }

    @Test
    fun `append adds the import after the existing chart`() {
        assertEquals("G D\n\nEm C", appendImportedText("G D", "Em C"))
        assertEquals("Em C", appendImportedText("", "Em C"))
        assertEquals("G D", appendImportedText("G D", "   "))
        assertEquals("G D\n\nEm C", appendImportedText("G D\n", "\nEm C\n"))
    }
}
