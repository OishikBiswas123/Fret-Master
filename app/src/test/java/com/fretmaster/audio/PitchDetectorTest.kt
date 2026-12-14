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

    private fun harmonicTone(
        fundamental: Float,
        size: Int = 4096,
        fundamentalAmp: Float = 0.10f,
        secondAmp: Float = 0.55f,
        thirdAmp: Float = 0.28f,
    ): ShortArray {
        return ShortArray(size) { i ->
            val t = i.toDouble() / sampleRate
            val value = fundamentalAmp * sin(2.0 * PI * fundamental * t) +
                    secondAmp * sin(2.0 * PI * fundamental * 2.0 * t) +
                    thirdAmp * sin(2.0 * PI * fundamental * 3.0 * t)
            (value * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun assertDetects(frequency: Float, minFrequency: Float = 60f, maxFrequency: Float = 1500f) {
        val detector = PitchDetector(sampleRate)
        val result = detector.detect(
            sine(frequency),
            minFrequency = minFrequency,
            maxWindow = 4096,
            maxFrequency = maxFrequency,
        )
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

    @Test
    fun `finds the fundamental when harmonics are louder than it`() {
        val detector = PitchDetector(sampleRate)
        val strings = floatArrayOf(82.41f, 110.0f, 146.83f, 196.0f, 246.94f, 329.63f)
        for (string in strings) {
            val result = detector.detect(
                harmonicTone(string),
                minFrequency = 60f,
                maxWindow = 4096,
                maxFrequency = 420f,
            )
            assertNotNull("no pitch detected for harmonic-rich $string Hz", result)
            val errorCents = 1200.0 * kotlin.math.log2(result!!.frequency / string)
            assertTrue(
                "harmonic-rich $string Hz read as ${result.frequency} Hz (${errorCents} cents)",
                kotlin.math.abs(errorCents) < 8.0,
            )
        }
    }

    @Test
    fun `tracks small cents deviations accurately`() {
        val detector = PitchDetector(sampleRate)
        val target = 82.41f
        for (offset in listOf(-40f, -20f, -8f, -3f, 3f, 8f, 20f, 40f)) {
            val frequency = (target * Math.pow(2.0, offset.toDouble() / 1200.0)).toFloat()
            val result = detector.detect(
                sine(frequency),
                minFrequency = 60f,
                maxWindow = 4096,
                maxFrequency = 420f,
            )
            assertNotNull("no pitch detected at ${offset} cents", result)
            val measured = PitchDetector.centsOff(result!!.frequency, 40)
            assertTrue(
                "asked for $offset cents but measured $measured",
                kotlin.math.abs(measured - offset) < 1.5f,
            )
        }
    }
}
