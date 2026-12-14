package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyTheoryTest {

    @Test
    fun `C major has the expected diatonic chords`() {
        val chords = diatonicChords(rootPitch = 0, mode = KeyMode.MAJOR)
        assertEquals(listOf("C", "Dm", "Em", "F", "G", "Am", "Bdim"), chords.map { it.name })
        assertEquals(listOf("I", "ii", "iii", "IV", "V", "vi", "vii°"), chords.map { it.roman })
    }

    @Test
    fun `G major and A minor are spelled correctly`() {
        val g = diatonicChords(rootPitch = 7, mode = KeyMode.MAJOR)
        assertEquals(listOf("G", "Am", "Bm", "C", "D", "Em", "F#dim"), g.map { it.name })

        val aMinor = diatonicChords(rootPitch = 9, mode = KeyMode.MINOR)
        assertEquals(listOf("Am", "Bdim", "C", "Dm", "Em", "F", "G"), aMinor.map { it.name })
    }

    @Test
    fun `flat keys use flat spellings`() {
        val f = diatonicChords(rootPitch = 5, mode = KeyMode.MAJOR, useFlats = true)
        assertEquals(listOf("F", "Gm", "Am", "Bb", "C", "Dm", "Edim"), f.map { it.name })
    }

    @Test
    fun `relative keys are a minor third apart`() {
        assertEquals(9 to KeyMode.MINOR, relativeKey(0, KeyMode.MAJOR))
        assertEquals(0 to KeyMode.MAJOR, relativeKey(9, KeyMode.MINOR))
    }

    @Test
    fun `the circle covers all twelve keys`() {
        val circle = circleOfFifths()
        assertEquals(12, circle.size)
        assertEquals(12, circle.map { it.pitch }.toSet().size)
        assertEquals("C", circle.first().name)
    }

    @Test
    fun `capo fit keeps capo and shape in the same sounding key`() {
        for (low in listOf(40, 45, 50, 55, 60)) {
            val fit = fitCapoToVoice(low, low + 12)
            assertTrue("capo ${fit.capo} out of range", fit.capo in 0..11)
            assertEquals(fit.soundingPitch, (fit.shapePitch + fit.capo).mod(12))
            assertTrue("capo should stay practical", fit.capo <= 7)
        }
    }

    @Test
    fun `capo fit picks a key near the middle of the range`() {
        // G3..G4, centre G3. Sounding key should be G.
        val fit = fitCapoToVoice(55, 67)
        assertEquals("G", fit.soundingKey)
        assertEquals("G", fit.shapeKey)
        assertEquals(0, fit.capo)
    }

    @Test
    fun `capo for a sounding key stays practical`() {
        for (pitch in 0..11) {
            val (shape, capo) = capoForSoundingKey(pitch)
            assertTrue("capo $capo out of range for $pitch", capo in 0..7)
            assertEquals(pitch, (noteToIndex(shape) + capo).mod(12))
        }
    }

    @Test
    fun `progressions map onto the key chords`() {
        val chords = diatonicChords(7, KeyMode.MAJOR)
        val pop = progressionsFor(KeyMode.MAJOR).first { it.name == "Pop" }
        assertEquals(listOf("G", "D", "Em", "C"), pop.degrees.map { chords[it].name })
    }
}
