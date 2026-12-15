package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Test

class PracticeSpeedTest {

    @Test
    fun `speeds clamp to the supported half to full range`() {
        assertEquals(MIN_PRACTICE_SPEED, sanitizePracticeSpeed(0.1f), 0.0001f)
        assertEquals(MAX_PRACTICE_SPEED, sanitizePracticeSpeed(1.6f), 0.0001f)
        assertEquals(0.8f, sanitizePracticeSpeed(0.8f), 0.0001f)
    }

    @Test
    fun `common speeds read the way players expect`() {
        assertEquals("0.5×", formatPracticeSpeed(0.5f))
        assertEquals("0.65×", formatPracticeSpeed(0.65f))
        assertEquals("0.75×", formatPracticeSpeed(0.75f))
        assertEquals("0.9×", formatPracticeSpeed(0.9f))
        assertEquals("1×", formatPracticeSpeed(1f))
    }

    @Test
    fun `out of range input is clamped before formatting`() {
        assertEquals("0.5×", formatPracticeSpeed(0f))
        assertEquals("1×", formatPracticeSpeed(2.5f))
    }

    @Test
    fun `rounding never leaves a long decimal tail`() {
        assertEquals("0.67×", formatPracticeSpeed(0.6666f))
        assertEquals("0.83×", formatPracticeSpeed(0.8333f))
    }
}
