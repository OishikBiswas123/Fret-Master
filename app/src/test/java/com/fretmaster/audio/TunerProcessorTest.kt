package com.fretmaster.audio

import com.fretmaster.data.model.BASS_STRINGS
import com.fretmaster.data.model.GUITAR_STRINGS
import com.fretmaster.data.model.UKULELE_STRINGS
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
        assertEquals(highE.label, resolveNearestString(scaledHighE, a4 = a4).label)
    }

    @Test
    fun `smoothed cents override wins over raw cents`() {
        val reading = computeTunerReading(highE.frequency * 1.02f, highE, centsOverride = 0f)
        assertEquals(TunerStatus.IN_TUNE, reading.status)
        assertEquals(0f, reading.cents, 0.001f)
    }

    @Test
    fun `bass low E maps to E1 with the bass tuning`() {
        assertEquals("E1", resolveNearestString(41.2f, BASS_STRINGS).label)
        assertEquals("G2", resolveNearestString(98.0f, BASS_STRINGS).label)
    }

    @Test
    fun `ukulele strings use high G labelling`() {
        assertEquals("G4", resolveNearestString(392.0f, UKULELE_STRINGS).label)
        assertEquals("C4", resolveNearestString(261.63f, UKULELE_STRINGS).label)
        assertEquals("A4", resolveNearestString(440.0f, UKULELE_STRINGS).label)
    }

    @Test
    fun `guitar low and high E are distinguishable by label`() {
        assertEquals("E2", resolveStringByName("E2")?.label)
        assertEquals("E4", resolveStringByName("E4")?.label)
        assertEquals("B3", resolveStringByName("B3")?.label)
    }

    @Test
    fun `compute reading uses the supplied tuning`() {
        val lowBassE = BASS_STRINGS.first()
        val reading = computeTunerReading(41.2f, lowBassE, strings = BASS_STRINGS)
        assertEquals(TunerStatus.IN_TUNE, reading.status)
        assertEquals("E1", reading.targetString?.label)
    }
}
