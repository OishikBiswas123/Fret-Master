package com.fretmaster.music

import com.fretmaster.data.model.ChordCategory
import com.fretmaster.data.model.ChordInstrument
import com.fretmaster.data.model.UKULELE_STRINGS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordLibraryTest {

    private val guitarOpenStrings = listOf(40, 45, 50, 55, 59, 64) // E2 A2 D3 G3 B3 E4
    private val ukuleleOpenStrings = UKULELE_STRINGS.map { it.midi } // G4 C4 E4 A4

    private fun expectedTones(name: String): Set<Int>? {
        val parsed = parseChord(name.substringBefore(" ")) ?: return null
        val root = noteToIndex(parsed.root)
        if (root < 0) return null
        val intervals = when (parsed.quality) {
            "", "maj", "M" -> listOf(0, 4, 7)
            "m", "min" -> listOf(0, 3, 7)
            "7" -> listOf(0, 4, 7, 10)
            "maj7" -> listOf(0, 4, 7, 11)
            "m7" -> listOf(0, 3, 7, 10)
            "dim" -> listOf(0, 3, 6)
            "dim7" -> listOf(0, 3, 6, 9)
            "aug", "+" -> listOf(0, 4, 8)
            "sus2" -> listOf(0, 2, 7)
            "sus4" -> listOf(0, 5, 7)
            "add9" -> listOf(0, 2, 4, 7)
            "madd9" -> listOf(0, 2, 3, 7)
            "6" -> listOf(0, 4, 7, 9)
            "m6" -> listOf(0, 3, 7, 9)
            "9" -> listOf(0, 2, 4, 7, 10)
            "maj9" -> listOf(0, 2, 4, 7, 11)
            "m9" -> listOf(0, 2, 3, 7, 10)
            "7sus4" -> listOf(0, 5, 7, 10)
            "m7b5" -> listOf(0, 3, 6, 10)
            "5" -> listOf(0, 7)
            "7#9" -> listOf(0, 3, 4, 7, 10)
            else -> return null
        }
        val tones = intervals.mapTo(mutableSetOf()) { (root + it) % 12 }
        parsed.bassNote?.let { bass ->
            val bassIndex = noteToIndex(bass)
            if (bassIndex >= 0) tones += bassIndex
        }
        return tones
    }

    private fun assertLibrarySoundsCorrect(
        categories: List<ChordCategory>,
        openStrings: List<Int>,
    ) {
        val problems = mutableListOf<String>()
        getAllChords(categories).forEach { chord ->
            val expected = expectedTones(chord.name) ?: return@forEach
            val root = noteToIndex(parseChord(chord.name.substringBefore(" "))?.root ?: "")
            val sounding = chord.frets.mapIndexedNotNull { index, fret ->
                if (fret >= 0 && index < openStrings.size) {
                    (openStrings[index] + fret) % 12
                } else {
                    null
                }
            }.toSet()

            val extra = sounding - expected
            val missingRoot = root >= 0 && root !in sounding
            if (extra.isNotEmpty() || missingRoot) {
                problems += "${chord.name}: sounds ${sounding.sorted()}, expected ${expected.sorted()}" +
                    (if (extra.isNotEmpty()) ", extra ${extra.sorted()}" else "") +
                    (if (missingRoot) ", missing root" else "")
            }
        }
        assertTrue("Chord library data problems:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `guitar chords sound the notes their names promise`() {
        assertLibrarySoundsCorrect(guitarChordCategories, guitarOpenStrings)
    }

    @Test
    fun `ukulele chords sound the notes their names promise`() {
        assertLibrarySoundsCorrect(ukuleleChordCategories, ukuleleOpenStrings)
    }

    @Test
    fun `library keeps a broad set of guitar chord families`() {
        assertTrue("Guitar library unexpectedly small", getAllChords(guitarChordCategories).size >= 120)
        val names = getAllChords(guitarChordCategories).map { it.name }.toSet()
        listOf("Cadd9", "C6", "Cmaj9", "C9", "Am9", "A7sus4", "Bm7b5", "E5", "C/E", "E7#9")
            .forEach { assertTrue("Missing $it", it in names) }
    }

    @Test
    fun `ukulele library covers core chords and uses four strings`() {
        val chords = getAllChords(ukuleleChordCategories)
        assertTrue("Ukulele library unexpectedly small", chords.size >= 80)
        chords.forEach { chord ->
            assertEquals("${chord.name} should have 4 strings", 4, chord.frets.size)
        }
        val names = chords.map { it.name }.toSet()
        listOf("C", "Am", "F", "G", "G7", "Dm", "E7", "Cmaj7", "Am7", "C6", "Csus4", "Cadd9")
            .forEach { assertTrue("Missing $it", it in names) }
    }

    @Test
    fun `instrument selection maps to the right library`() {
        assertEquals(guitarChordCategories, chordCategoriesFor(ChordInstrument.GUITAR))
        assertEquals(ukuleleChordCategories, chordCategoriesFor(ChordInstrument.UKULELE))
    }
}
