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

    private fun VoiceRangeTracker.finishedRange(): VoiceRangeTracker.Finish.Range {
        val finish = finish()
        assertTrue("expected a finished range but was $finish", finish is VoiceRangeTracker.Finish.Range)
        return finish as VoiceRangeTracker.Finish.Range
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

        val range = tracker.finishedRange()
        assertEquals(48, range.lowMidi)
        assertEquals(64, range.highMidi)
        assertEquals(48, range.comfortableLowMidi)
        assertEquals(64, range.comfortableHighMidi)
    }

    @Test
    fun `single octave glitch frame is ignored`() {
        val tracker = tracker()
        tracker.start(0L)
        var now = tracker.sing(60.0, 200L, frames = 6) // C4
        tracker.onPitch(72.0, now)                      // stray octave spike
        now = tracker.sing(60.0, now + 50L, frames = 4)

        val range = tracker.finishedRange()
        assertEquals(60, range.lowMidi)
        assertEquals(60, range.highMidi)
        assertEquals(60, range.comfortableLowMidi)
        assertEquals(60, range.comfortableHighMidi)
    }

    @Test
    fun `comfortable range trims briefly touched edge notes`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.sing(48.0, 200L, frames = 3)   // C3 briefly
        tracker.sing(60.0, 500L, frames = 30)  // C4 comfortably
        tracker.sing(72.0, 2200L, frames = 3)  // C5 briefly

        val range = tracker.finishedRange()
        assertEquals("full range keeps held edges", 48 to 72, range.lowMidi to range.highMidi)
        assertEquals("comfortable range trims both edges", 60 to 60, range.comfortableLowMidi to range.comfortableHighMidi)
    }

    @Test
    fun `comfortable range keeps notes that were genuinely held`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.sing(48.0, 200L, frames = 10)
        tracker.sing(60.0, 800L, frames = 40)
        tracker.sing(72.0, 2900L, frames = 10)

        val range = tracker.finishedRange()
        assertEquals(48 to 72, range.comfortableLowMidi to range.comfortableHighMidi)
    }

    @Test
    fun `comfortable range ignores one-frame spikes`() {
        val tracker = tracker()
        tracker.start(0L)
        val now = tracker.sing(60.0, 200L, frames = 6)
        tracker.onPitch(72.0, now) // single stray frame, not held

        val range = tracker.finishedRange()
        assertEquals(60, range.comfortableLowMidi)
        assertEquals(60, range.comfortableHighMidi)
    }

    @Test
    fun `voiced time spans the first and last pitch`() {
        val tracker = tracker()
        tracker.start(0L)
        tracker.sing(48.0, 500L, frames = 4)   // 500..650
        tracker.sing(64.0, 3000L, frames = 4)  // 3000..3150

        assertEquals(2650L, tracker.finishedRange().voicedMs)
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

        assertEquals(55 to 55, rangeOf(tracker.finish()))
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

    @Test
    fun `comfortable range is unavailable before any pitch`() {
        val tracker = tracker()
        tracker.start(0L)
        assertNull(tracker.comfortableRange())
    }
}
