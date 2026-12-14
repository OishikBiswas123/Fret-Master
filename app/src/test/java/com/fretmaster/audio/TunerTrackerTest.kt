package com.fretmaster.audio

import com.fretmaster.data.model.GUITAR_STRINGS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TunerTrackerTest {

    private val strings = GUITAR_STRINGS
    private val lowE = strings[0] // E2, midi 40
    private val a2 = strings[1]
    private val g3 = strings[3]
    private val highE = strings[5]

    private fun at(targetMidi: Int, cents: Float): Float {
        val base = 440.0 * Math.pow(2.0, (targetMidi - 69) / 12.0)
        return (base * Math.pow(2.0, cents.toDouble() / 1200.0)).toFloat()
    }

    @Test
    fun `in tune string is added to the tuned set`() {
        val tracker = TunerTracker()
        var reading: TunerReading? = null
        repeat(4) { reading = tracker.onPitch(lowE.frequency, strings) }
        assertEquals(TunerStatus.IN_TUNE, reading!!.status)
        assertTrue(tracker.tunedStrings().contains(lowE.label))
    }

    @Test
    fun `a string that drifts past the hysteresis is un-ticked`() {
        val tracker = TunerTracker()
        repeat(6) { tracker.onPitch(lowE.frequency, strings) }
        assertTrue(tracker.tunedStrings().contains(lowE.label))

        var reading: TunerReading? = null
        repeat(5) { reading = tracker.onPitch(at(lowE.midi, 12f), strings) }

        assertEquals(TunerStatus.HIGH, reading!!.status)
        assertFalse(tracker.tunedStrings().contains(lowE.label))
    }

    @Test
    fun `all tuned clears when one string drifts`() {
        val tracker = TunerTracker()
        for (string in strings) {
            repeat(8) { tracker.onPitch(string.frequency, strings) }
        }
        assertEquals(strings.map { it.label }.toSet(), tracker.tunedStrings())

        // Move back to the low E and pull it 20 cents sharp.
        repeat(8) { tracker.onPitch(at(lowE.midi, 20f), strings) }
        assertFalse(tracker.tunedStrings().contains(lowE.label))
    }

    @Test
    fun `a single stray detection does not change the locked string`() {
        val tracker = TunerTracker()
        repeat(5) { tracker.onPitch(lowE.frequency, strings) }
        val stray = tracker.onPitch(g3.frequency, strings)
        assertEquals(lowE.label, stray!!.targetString?.label)

        val back = tracker.onPitch(lowE.frequency, strings)
        assertEquals(lowE.label, back!!.targetString?.label)
        assertEquals(TunerStatus.IN_TUNE, back.status)
    }

    @Test
    fun `three consistent frames switch the locked string`() {
        val tracker = TunerTracker()
        repeat(5) { tracker.onPitch(lowE.frequency, strings) }
        tracker.onPitch(g3.frequency, strings)
        tracker.onPitch(g3.frequency, strings)
        val switched = tracker.onPitch(g3.frequency, strings)
        assertEquals(g3.label, switched!!.targetString?.label)
    }

    @Test
    fun `a second-harmonic detection is folded onto the fundamental`() {
        val tracker = TunerTracker()
        val reading = tracker.onPitch(lowE.frequency * 2f, strings)
        assertEquals(lowE.label, reading!!.targetString?.label)
        val cents = PitchDetector.centsOff(reading.frequency, lowE.midi)
        assertTrue("expected folded fundamental, got ${reading.frequency} Hz", abs(cents) < 2f)
    }

    @Test
    fun `smoothing follows a step within a few frames`() {
        val tracker = TunerTracker()
        repeat(5) { tracker.onPitch(lowE.frequency, strings) }
        var reading: TunerReading? = null
        repeat(4) { reading = tracker.onPitch(at(lowE.midi, 20f), strings) }
        assertTrue("smoothed cents were ${reading!!.cents}", reading.cents > 17f)
    }

    @Test
    fun `a peg turn reads flat then centre then sharp`() {
        val tracker = TunerTracker()
        var reading: TunerReading? = null
        repeat(4) { reading = tracker.onPitch(at(lowE.midi, -20f), strings) }
        assertEquals(TunerStatus.LOW, reading!!.status)
        assertFalse(tracker.tunedStrings().contains(lowE.label))

        repeat(6) { reading = tracker.onPitch(lowE.frequency, strings) }
        assertEquals(TunerStatus.IN_TUNE, reading!!.status)
        assertTrue(tracker.tunedStrings().contains(lowE.label))

        repeat(5) { reading = tracker.onPitch(at(lowE.midi, 20f), strings) }
        assertEquals(TunerStatus.HIGH, reading!!.status)
        assertFalse(tracker.tunedStrings().contains(lowE.label))
    }

    @Test
    fun `silence becomes stale after the configured frames`() {
        val tracker = TunerTracker()
        repeat(7) { assertFalse(tracker.onSilence()) }
        assertTrue(tracker.onSilence())
    }

    @Test
    fun `manual mode measures against the selected string`() {
        val tracker = TunerTracker()
        val reading = tracker.onPitch(highE.frequency, strings, manualTarget = lowE)
        assertEquals(lowE.label, reading!!.targetString?.label)
        assertEquals(TunerStatus.HIGH, reading.status)
    }
}
