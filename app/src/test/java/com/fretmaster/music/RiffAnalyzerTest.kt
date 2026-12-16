package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class RiffAnalyzerTest {

    private val rate = 44_100

    private fun tone(frequency: Double, seconds: Double, amplitude: Double = 0.25): ShortArray {
        val count = (rate * seconds).toInt()
        return ShortArray(count) { index ->
            val value = sin(2.0 * PI * frequency * index / rate) * amplitude
            (value * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /** A simple I-IV-V-I arpeggio, the shape of a real practice loop. */
    private fun progression(loops: Int = 4): ShortArray {
        val c4 = 261.63
        val e4 = 329.63
        val g4 = 392.00
        val f4 = 349.23
        val a4 = 440.00
        val b4 = 493.88
        val d4 = 293.66
        val notes = listOf(
            c4, e4, g4,
            f4, a4, c4,
            g4, b4, d4,
            c4, e4, g4,
        )
        val perNote = 0.14
        val out = ShortArray((rate * perNote * notes.size * loops).toInt())
        var offset = 0
        repeat(loops) {
            notes.forEach { frequency ->
                val note = tone(frequency, perNote)
                note.copyInto(out, offset)
                offset += note.size
            }
        }
        return out
    }

    @Test
    fun `silence has nothing to report`() {
        val analysis = RiffAnalyzer.analyze(ShortArray(rate * 2), rate)
        assertTrue(analysis.isEmpty)
        assertNull(analysis.keyLabel)
        assertNull(analysis.bpmLabel)
    }

    @Test
    fun `white noise does not invent a key`() {
        val random = Random(11L)
        val noise = ShortArray(rate * 3) {
            ((random.nextDouble() * 2.0 - 1.0) * 0.12 * Short.MAX_VALUE).toInt().toShort()
        }
        val analysis = RiffAnalyzer.analyze(noise, rate)
        assertNull(analysis.keyPitch)
        assertNull(analysis.keyLabel)
    }

    @Test
    fun `a major progression is named as its major key`() {
        val analysis = RiffAnalyzer.analyze(progression(), rate)
        assertNotNull(analysis.keyPitch)
        assertEquals(0, analysis.keyPitch)
        assertEquals(false, analysis.isMinor)
        assertEquals("C major", analysis.keyLabel)
        assertTrue(analysis.confidence > 0.45f)
    }

    @Test
    fun `an a minor progression is named as minor`() {
        val notes = listOf(
            220.00, 261.63, 329.63,
            293.66, 349.23, 220.00,
            329.63, 415.30, 493.88,
            220.00, 261.63, 329.63,
        )
        val out = ShortArray((rate * 0.14 * notes.size * 4).toInt())
        var offset = 0
        repeat(4) {
            notes.forEach { frequency ->
                val note = tone(frequency, 0.14)
                note.copyInto(out, offset)
                offset += note.size
            }
        }
        val analysis = RiffAnalyzer.analyze(out, rate)
        assertEquals(9, analysis.keyPitch)
        assertTrue(analysis.isMinor)
        assertEquals("A minor", analysis.keyLabel)
    }

    @Test
    fun `an in-tune take reports little or no detune`() {
        val analysis = RiffAnalyzer.analyze(tone(440.0, 2.0), rate)
        val cents = analysis.centsOffset
        if (cents != null) {
            assertTrue("cents was $cents", abs(cents) < 12f)
        }
    }

    @Test
    fun `a take shorter than a frame returns an empty analysis`() {
        assertTrue(RiffAnalyzer.analyze(ShortArray(100), rate).isEmpty)
    }
}
