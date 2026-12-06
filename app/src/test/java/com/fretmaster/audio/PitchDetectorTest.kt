package com.fretmaster.audio

import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchDetectorTest {

    private val sampleRate = 44100

    private fun sine(frequency: Float, size: Int = 4096, amplitude: Float = 0.5f): ShortArray {
        return ShortArray(size) { i ->
            val value = amplitude * sin(2.0 * PI * frequency * i / sampleRate)
            (value * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun assertDetects(frequency: Float, minFrequency: Float = 60f) {
        val detector = PitchDetector(sampleRate)
        val result = detector.detect(sine(frequency), minFrequency = minFrequency, maxWindow = 4096)
        assertNotNull("no pitch detected for $frequency Hz", result)
        val errorCents = 1200.0 * kotlin.math.log2(result!!.frequency / frequency)
        assertTrue(
            "detected ${result.frequency} Hz for $frequency Hz (error ${errorCents} cents)",
            kotlin.math.abs(errorCents) < 15.0,
        )
    }

    @Test
    fun `detects guitar string frequencies`() {
        assertDetects(82.41f)
        assertDetects(110.0f)
        assertDetects(146.83f)
        assertDetects(196.0f)
        assertDetects(246.94f)
        assertDetects(329.63f)
        assertDetects(440.0f)
    }

    @Test
    fun `detects low bass frequencies with the extended window`() {
        assertDetects(41.2f, minFrequency = 35f)
        assertDetects(55.0f, minFrequency = 35f)
        assertDetects(73.42f, minFrequency = 35f)
        assertDetects(98.0f, minFrequency = 35f)
    }

    @Test
    fun `detects quiet signals`() {
        val detector = PitchDetector(sampleRate)
        val result = detector.detect(sine(196.0f, amplitude = 0.05f))
        assertNotNull("quiet signal should still be detected", result)
    }

    @Test
    fun `silence returns no pitch`() {
        val detector = PitchDetector(sampleRate)
        assertTrue(detector.detect(ShortArray(4096)) == null)
    }

    @Test
    fun `centsOff is zero at the target frequency`() {
        val cents = PitchDetector.centsOff(440f, 69)
        assertTrue(kotlin.math.abs(cents) < 0.01f)
    }
}
