package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScaleLibraryTest {

    @Test
    fun `C major has the expected pitch classes`() {
        val major = SCALE_LIBRARY.first { it.name == "Major" }
        assertEquals(setOf(0, 2, 4, 5, 7, 9, 11), scalePitchClasses(0, major))
    }

    @Test
    fun `A natural minor is the relative minor of C major`() {
        val minor = SCALE_LIBRARY.first { it.name == "Natural minor" }
        assertEquals(setOf(9, 11, 0, 2, 4, 5, 7), scalePitchClasses(9, minor))
    }

    @Test
    fun `C blues contains the blue note`() {
        val blues = SCALE_LIBRARY.first { it.name == "Blues" }
        assertEquals(setOf(0, 3, 5, 6, 7, 10), scalePitchClasses(0, blues))
    }

    @Test
    fun `scale degrees count from the root`() {
        val major = SCALE_LIBRARY.first { it.name == "Major" }
        assertEquals(1, scaleDegree(0, 0, major))
        assertEquals(3, scaleDegree(0, 4, major))
        assertEquals(7, scaleDegree(0, 11, major))
        assertEquals(null, scaleDegree(0, 1, major))
    }

    @Test
    fun `one octave of C major is the expected MIDI sequence`() {
        val major = SCALE_LIBRARY.first { it.name == "Major" }
        assertEquals(listOf(48, 50, 52, 53, 55, 57, 59, 60), scaleMidiNotes(48, major))
    }

    @Test
    fun `every scale has notes and a readable formula`() {
        for (scale in SCALE_LIBRARY) {
            assertTrue(scale.intervals.size in 5..7)
            assertTrue(scale.formula.isNotBlank())
            assertTrue(scale.description.isNotBlank())
            assertNotNull(scale.shortName)
        }
    }

    @Test
    fun `flat keys are spelled with flats`() {
        assertTrue(prefersFlatsForRoot(5))
        assertTrue(prefersFlatsForRoot(10))
        assertTrue(!prefersFlatsForRoot(7))
    }
}
