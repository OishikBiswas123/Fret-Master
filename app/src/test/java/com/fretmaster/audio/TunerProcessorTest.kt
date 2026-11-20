package com.fretmaster.audio

import com.fretmaster.data.model.GUITAR_STRINGS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TunerProcessorTest {

    private val highE = GUITAR_STRINGS.last()

    @Test
    fun `calibrated reference is in tune at its own frequency`() {
        val a4 = 442f
        val targetFrequency = highE.frequency * (a4 / 440f)
        val reading = computeTunerReading(targetFrequency, highE, a4 = a4)
        assertTrue("cents was ${reading.cents}", abs(reading.cents) < 0.1f)
        assertEquals(TunerStatus.IN_TUNE, reading.status)
    }

    @Test
    fun `standard reference reports the expected cents at 442 Hz target`() {
        val targetFrequency = highE.frequency * (442f / 440f)
        val reading = computeTunerReading(targetFrequency, highE, a4 = 440f)
        assertTrue("cents was ${reading.cents}", abs(reading.cents - 7.85f) < 0.2f)
    }

    @Test
    fun `nearest string follows the calibration`() {
        val a4 = 442f
        val scaledHighE = highE.frequency * (a4 / 440f)
        assertEquals(highE.name, resolveNearestString(scaledHighE, a4).name)
    }

    @Test
    fun `smoothed cents override wins over raw cents`() {
        val reading = computeTunerReading(highE.frequency * 1.02f, highE, centsOverride = 0f)
        assertEquals(TunerStatus.IN_TUNE, reading.status)
        assertEquals(0f, reading.cents, 0.001f)
    }
}
