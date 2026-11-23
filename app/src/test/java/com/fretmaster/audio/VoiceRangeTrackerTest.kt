package com.fretmaster.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceRangeTrackerTest {

    private fun tracker() = VoiceRangeTracker()

    private fun VoiceRangeTracker.sing(midi: Double, fromMs: Long, frames: Int, stepMs: Long = 50L): Long {
        var now = fromMs
        repeat(frames) {
            onPitch(midi, now)
            now += stepMs
        }
        return now
    }

    private fun rangeOf(finish: VoiceRangeTracker.Finish?): Pair<Int, Int> {
        assertTrue("expected a finished range but was $finish", finish is VoiceRangeTracker.Finish.Range)
        val range = finish as VoiceRangeTracker.Finish.Range
        return range.lowMidi to range.highMidi
    }

    @Test
    fun `melody from C3 to E4 reports both extremes`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.sing(48.0, 200L, frames = 5)   // C3
        tracker.sing(55.0, 500L, frames = 4)   // G3
        tracker.sing(60.0, 800L, frames = 4)   // C4
        tracker.sing(64.0, 1100L, frames = 5)  // E4

        val finish = tracker.finish()
        assertEquals(48 to 64, rangeOf(finish))
    }

    @Test
    fun `single octave glitch frame is ignored`() {
        val tracker = tracker()
        tracker.start(0L)
        var now = tracker.sing(60.0, 200L, frames = 6) // C4
        tracker.onPitch(72.0, now)                      // stray octave spike
        now = tracker.sing(60.0, now + 50L, frames = 4)

        val finish = tracker.finish()
        assertEquals(60 to 60, rangeOf(finish))
    }

    @Test
    fun `a held note counts once it has three frames`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.onPitch(57.0, 200L)
        tracker.onPitch(57.0, 250L)
        assertNull("two frames should not count yet", tracker.snapshot(300L).lowMidi)

        tracker.onPitch(57.0, 300L)
        val snapshot = tracker.snapshot(350L)
        assertEquals(57, snapshot.lowMidi)
        assertEquals(57, snapshot.highMidi)
        assertTrue(snapshot.hasVoice)
    }

    @Test
    fun `finish keeps a short blip even below the frame threshold`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.onPitch(55.0, 200L)

        val finish = tracker.finish()
        assertEquals(55 to 55, rangeOf(finish))
    }

    @Test
    fun `scan finishes automatically after a pause`() {
        val tracker = tracker()
        tracker.start(0L)
        val stopMs = tracker.sing(60.0, 1000L, frames = 4) // last frame at 1150
        assertNull("still within the pause window", tracker.tick(stopMs + 100L))

        val finish = tracker.tick(stopMs + 2300L)
        assertEquals(60 to 60, rangeOf(finish))
    }

    @Test
    fun `does not finish during the opening moments`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.sing(60.0, 200L, frames = 4) // last frame at 350
        assertNull("minimum listening time not reached", tracker.tick(800L))
    }

    @Test
    fun `silence only reports no voice at the listening cap`() {
        val tracker = tracker()
        tracker.start(0L)
        assertNull(tracker.tick(5_000L))
        assertEquals(VoiceRangeTracker.Finish.NoVoice, tracker.tick(20_000L))
    }

    @Test
    fun `warmup frames are ignored`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.onPitch(60.0, 50L) // inside the 120 ms warmup

        assertEquals(VoiceRangeTracker.Finish.NoVoice, tracker.tick(20_000L))
        assertEquals(VoiceRangeTracker.Finish.NoVoice, tracker.finish())
    }

    @Test
    fun `cap ends the scan with the range heard so far`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.sing(48.0, 200L, frames = 4)
        val finish = tracker.tick(20_000L)
        assertEquals(48 to 48, rangeOf(finish))
    }
}
