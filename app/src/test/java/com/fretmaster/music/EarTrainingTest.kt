package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EarTrainingTest {

    @Test
    fun `interval labels are unique and semitones increase`() {
        assertEquals(EAR_INTERVALS.size, EAR_INTERVALS.map { it.label }.toSet().size)
        val semitones = EAR_INTERVALS.map { it.semitones }
        assertEquals(semitones.sorted(), semitones)
        assertTrue(semitones.all { it in 1..11 })
        assertTrue(EAR_INTERVALS.all { it.fullName.isNotBlank() })
    }

    @Test
    fun `the common intervals have the right distances`() {
        fun semitones(label: String) = EAR_INTERVALS.first { it.label == label }.semitones
        assertEquals(1, semitones("m2"))
        assertEquals(2, semitones("M2"))
        assertEquals(3, semitones("m3"))
        assertEquals(4, semitones("M3"))
        assertEquals(5, semitones("P4"))
        assertEquals(7, semitones("P5"))
        assertEquals(8, semitones("m6"))
        assertEquals(9, semitones("M6"))
        assertEquals(10, semitones("m7"))
        assertEquals(11, semitones("M7"))
    }

    @Test
    fun `chord qualities carry the expected intervals`() {
        fun quality(label: String) = EAR_CHORD_QUALITIES.first { it.label == label }
        assertEquals(listOf(0, 4, 7), quality("Major").intervals)
        assertEquals(listOf(0, 3, 7), quality("Minor").intervals)
        assertEquals(listOf(0, 3, 6), quality("Diminished").intervals)
        assertEquals(listOf(0, 4, 8), quality("Augmented").intervals)
        assertEquals(listOf(0, 5, 7), quality("Sus4").intervals)
        assertEquals(listOf(0, 4, 7, 10), quality("Dominant 7").intervals)
        assertEquals(listOf(0, 4, 7, 11), quality("Major 7").intervals)
        assertEquals(listOf(0, 3, 7, 10), quality("Minor 7").intervals)
    }

    @Test
    fun `chord midis are built from the root`() {
        val major = EAR_CHORD_QUALITIES.first { it.label == "Major" }
        assertEquals(listOf(48, 52, 55), major.midis(48))
        assertEquals(listOf(55, 59, 62), major.midis(55))
    }

    @Test
    fun `question roots stay in the guitar range`() {
        for (pitch in 0..11) {
            assertTrue(intervalRootMidi(pitch) in 45..56)
            assertTrue(chordRootMidi(pitch) in 48..59)
        }
    }

    @Test
    fun `every chord quality has at least three notes and a unique label`() {
        assertEquals(EAR_CHORD_QUALITIES.size, EAR_CHORD_QUALITIES.map { it.label }.toSet().size)
        assertTrue(EAR_CHORD_QUALITIES.all { it.intervals.size >= 3 })
        assertTrue(EAR_CHORD_QUALITIES.all { it.intervals.first() == 0 })
    }
}
