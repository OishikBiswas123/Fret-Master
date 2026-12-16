package com.fretmaster.audio

import com.fretmaster.music.DrumPattern
import com.fretmaster.music.DrumVoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrumPatternRendererTest {

    @Test
    fun `a step lasts a sixteenth note at the requested tempo`() {
        // 120 BPM: half a second per beat, an eighth of a second per 16th.
        assertEquals(5_512.5, DrumPatternRenderer.samplesPerStep(120, 44_100), 0.001)
        assertEquals(11_025.0, DrumPatternRenderer.samplesPerStep(60, 44_100), 0.001)
    }

    @Test
    fun `an empty groove renders silence of the right length`() {
        val rendered = DrumPatternRenderer.render(
            pattern = DrumPattern.empty(),
            bpm = 100,
            durationMs = 1_000,
            sampleRate = 8_000,
        )
        assertEquals(8_000, rendered.size)
        assertTrue(rendered.all { it.toInt() == 0 })
    }

    @Test
    fun `a kick pattern lands on the beat grid`() {
        val pattern = DrumPattern.empty().toggle(DrumVoice.KICK, 0)
        val rendered = DrumPatternRenderer.render(
            pattern = pattern,
            bpm = 120,
            durationMs = 3_000,
            sampleRate = 8_000,
        )
        assertEquals(24_000, rendered.size)

        val step = DrumPatternRenderer.samplesPerStep(120, 8_000)
        assertEquals(1_000.0, step, 0.001)
        // The kick is on step 0, so the next bar restates it 16 steps later.
        assertTrue(rendered.take(200).any { it.toInt() != 0 })
        assertTrue(rendered.drop(16_000).take(200).any { it.toInt() != 0 })
    }

    @Test
    fun `gain scales the overlay and never wraps`() {
        var pattern = DrumPattern.empty()
        DrumVoice.entries.forEach { voice -> pattern = pattern.toggle(voice, 0) }

        val loud = DrumPatternRenderer.render(pattern, bpm = 90, durationMs = 200, gain = 1f)
        val quiet = DrumPatternRenderer.render(pattern, bpm = 90, durationMs = 200, gain = 0.25f)
        val peakLoud = loud.maxOf { kotlin.math.abs(it.toInt()) }
        val peakQuiet = quiet.maxOf { kotlin.math.abs(it.toInt()) }

        assertTrue(peakLoud > 0)
        assertTrue(peakQuiet in 1 until peakLoud)
    }

    @Test
    fun `render length follows the requested duration`() {
        val rendered = DrumPatternRenderer.render(
            pattern = DrumPattern.empty().toggle(DrumVoice.KICK, 0),
            bpm = 240,
            durationMs = 100,
            sampleRate = 4_000,
        )
        assertEquals(400, rendered.size)
        assertFalse(rendered.isEmpty())
    }
}
