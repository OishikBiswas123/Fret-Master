package com.fretmaster.audio

import com.fretmaster.data.model.GUITAR_STRINGS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Runs the same detector + tracker pipeline the tuner screen uses against
 * synthetic plucks. This is the closest we can get to "plug in a guitar" in a
 * JVM unit test: a decaying, harmonic-rich tone with a little noise.
 */
class TunerPipelineTest {

    private val sampleRate = 44100
    private val range = 58f to 400f

    private fun pluck(
        frequency: Float,
        size: Int = 4096,
        amplitude: Float = 0.35f,
        noise: Float = 0.004f,
    ): ShortArray {
        val random = Random(42)
        return ShortArray(size) { i ->
            val t = i.toDouble() / sampleRate
            val decay = exp(-2.4 * t)
            val fundamental = 0.45 * sin(2.0 * PI * frequency * t)
            val second = 0.55 * sin(2.0 * PI * frequency * 2.0 * t + 0.3)
            val third = 0.30 * sin(2.0 * PI * frequency * 3.0 * t + 0.9)
            val fourth = 0.16 * sin(2.0 * PI * frequency * 4.0 * t + 1.4)
            val hiss = noise * (random.nextFloat() * 2f - 1f)
            val value = amplitude * decay * (fundamental + second + third + fourth) + hiss
            (value.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun centsAt(midi: Int, cents: Float, a4: Float = 440f): Float {
        val base = a4.toDouble() * Math.pow(2.0, (midi - 69) / 12.0)
        return (base * Math.pow(2.0, cents.toDouble() / 1200.0)).toFloat()
    }

    private fun measure(frequency: Float, a4: Float = 440f): TunerReading {
        val detector = PitchDetector(sampleRate, a4)
        val tracker = TunerTracker()
        var reading: TunerReading? = null
        repeat(5) {
            val pitch = detector.detect(
                audioBuffer = pluck(frequency),
                minFrequency = range.first,
                maxWindow = 4096,
                maxFrequency = range.second,
            )
            assertNotNull("no pitch detected for $frequency Hz", pitch)
            reading = tracker.onPitch(pitch!!.frequency, GUITAR_STRINGS, a4)
        }
        return reading!!
    }

    @Test
    fun `every guitar string locks in tune from a realistic pluck`() {
        for (string in GUITAR_STRINGS) {
            val reading = measure(string.frequency)
            assertEquals(
                "string ${string.label} locked ${reading.targetString?.label}",
                string.label,
                reading.targetString?.label,
            )
            assertTrue(
                "string ${string.label} read ${reading.cents} cents",
                abs(reading.cents) <= 2f,
            )
            assertEquals(TunerStatus.IN_TUNE, reading.status)
        }
    }

    @Test
    fun `ten cents flat and sharp are measured with the correct sign`() {
        for (string in GUITAR_STRINGS) {
            val flat = measure(centsAt(string.midi, -10f))
            assertEquals("${string.label} flat locked off-string", string.label, flat.targetString?.label)
            assertTrue("${string.label} flat read ${flat.cents}", flat.cents < -7f && flat.cents > -13f)
            assertEquals(TunerStatus.LOW, flat.status)

            val sharp = measure(centsAt(string.midi, 10f))
            assertEquals("${string.label} sharp locked off-string", string.label, sharp.targetString?.label)
            assertTrue("${string.label} sharp read ${sharp.cents}", sharp.cents > 7f && sharp.cents < 13f)
            assertEquals(TunerStatus.HIGH, sharp.status)
        }
    }

    @Test
    fun `a calibrated a4 still locks and reads in tune`() {
        val a4 = 432f
        for (string in GUITAR_STRINGS) {
            val target = (string.frequency * (a4 / 440f))
            val reading = measure(target, a4)
            assertEquals(string.label, reading.targetString?.label)
            assertTrue("string ${string.label} at A4=$a4 read ${reading.cents}", abs(reading.cents) <= 2f)
        }
    }

    @Test
    fun `a decaying pluck does not drift away from centre`() {
        // Louder attack then a much quieter tail, like a real string settling.
        val detector = PitchDetector(sampleRate)
        val tracker = TunerTracker()
        val string = GUITAR_STRINGS[3] // G3
        var reading: TunerReading? = null
        repeat(8) { frame ->
            val amplitude = 0.5f * (1f - frame * 0.09f)
            val pitch = detector.detect(
                audioBuffer = pluck(string.frequency, amplitude = amplitude),
                minFrequency = range.first,
                maxWindow = 4096,
                maxFrequency = range.second,
            )
            assertNotNull("lost the pluck at frame $frame", pitch)
            reading = tracker.onPitch(pitch!!.frequency, GUITAR_STRINGS)
        }
        assertEquals(string.label, reading!!.targetString?.label)
        assertTrue("decaying pluck drifted to ${reading!!.cents}", abs(reading!!.cents) <= 2f)
    }
}
