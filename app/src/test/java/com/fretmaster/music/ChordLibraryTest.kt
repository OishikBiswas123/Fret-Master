package com.fretmaster.music

import org.junit.Assert.assertTrue
import org.junit.Test

class ChordLibraryTest {

    private val openStrings = listOf(40, 45, 50, 55, 59, 64) // E2 A2 D3 G3 B3 E4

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

    @Test
    fun `every chord sounds the notes its name promises`() {
        val problems = mutableListOf<String>()
        getAllChords().forEach { chord ->
            val expected = expectedTones(chord.name) ?: return@forEach
            val root = noteToIndex(parseChord(chord.name.substringBefore(" "))?.root ?: "")
            val sounding = chord.frets.mapIndexedNotNull { index, fret ->
                if (fret >= 0) (openStrings[index] + fret) % 12 else null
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
    fun `library keeps a broad set of chord families`() {
        assertTrue("Chord library unexpectedly small", getAllChords().size >= 120)
        val names = getAllChords().map { it.name }.toSet()
        listOf("Cadd9", "C6", "Cmaj9", "C9", "Am9", "A7sus4", "Bm7b5", "E5", "C/E", "E7#9")
            .forEach { assertTrue("Missing $it", it in names) }
    }
}
