package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Test

class PracticeSpeedTest {

    @Test
    fun `speeds clamp to the supported half to double range`() {
        assertEquals(MIN_PRACTICE_SPEED, sanitizePracticeSpeed(0.1f), 0.0001f)
        assertEquals(MAX_PRACTICE_SPEED, sanitizePracticeSpeed(2.5f), 0.0001f)
        assertEquals(0.8f, sanitizePracticeSpeed(0.8f), 0.0001f)
        assertEquals(1.5f, sanitizePracticeSpeed(1.5f), 0.0001f)
    }

    @Test
    fun `common speeds read the way players expect`() {
        assertEquals("0.5×", formatPracticeSpeed(0.5f))
        assertEquals("0.65×", formatPracticeSpeed(0.65f))
        assertEquals("0.75×", formatPracticeSpeed(0.75f))
        assertEquals("0.9×", formatPracticeSpeed(0.9f))
        assertEquals("1×", formatPracticeSpeed(1f))
        assertEquals("1.25×", formatPracticeSpeed(1.25f))
        assertEquals("1.5×", formatPracticeSpeed(1.5f))
        assertEquals("2×", formatPracticeSpeed(2f))
    }

    @Test
    fun `out of range input is clamped before formatting`() {
        assertEquals("0.5×", formatPracticeSpeed(0f))
        assertEquals("2×", formatPracticeSpeed(2.5f))
    }

    @Test
    fun `rounding never leaves a long decimal tail`() {
        assertEquals("0.67×", formatPracticeSpeed(0.6666f))
        assertEquals("0.83×", formatPracticeSpeed(0.8333f))
    }

    @Test
    fun `pitch shifts clamp to one octave either way`() {
        assertEquals(-12, sanitizePitchSemitones(-30))
        assertEquals(12, sanitizePitchSemitones(30))
        assertEquals(3, sanitizePitchSemitones(3))
    }

    @Test
    fun `semitone factors follow equal temperament`() {
        assertEquals(1f, pitchFactorForSemitones(0), 0.0001f)
        assertEquals(2f, pitchFactorForSemitones(12), 0.0001f)
        assertEquals(0.5f, pitchFactorForSemitones(-12), 0.0001f)
        assertEquals(1.059463f, pitchFactorForSemitones(1), 0.0001f)
        assertEquals(1.498307f, pitchFactorForSemitones(7), 0.0001f)
    }

    @Test
    fun `pitch labels read clearly`() {
        assertEquals("0 st", formatPitchSemitones(0))
        assertEquals("+3 st", formatPitchSemitones(3))
        assertEquals("-5 st", formatPitchSemitones(-5))
        assertEquals("+12 st", formatPitchSemitones(20))
        assertEquals("0", formatPitchChip(0))
        assertEquals("+2", formatPitchChip(2))
        assertEquals("-5", formatPitchChip(-5))
    }
}
