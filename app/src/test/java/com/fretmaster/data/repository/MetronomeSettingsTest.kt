package com.fretmaster.data.repository

import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetronomeSettingsTest {

    @Test
    fun `defaults match the metronome screen`() {
        val defaults = MetronomeSettings()

        assertEquals(120, defaults.bpm)
        assertEquals(TimeSignature.FOUR_FOUR, defaults.timeSignature)
        assertEquals(Subdivision.QUARTER, defaults.subdivision)
        assertEquals(ClickSound.WOOD_BLOCK, defaults.clickSound)
        assertEquals(1.0f, defaults.accentVolume, 0.0001f)
        assertEquals(0.7f, defaults.regularVolume, 0.0001f)
        assertTrue(defaults.hapticOnAccent)
    }

    @Test
    fun `bpm is clamped to the supported range`() {
        assertEquals(20, MetronomeSettings(bpm = 4).sanitized().bpm)
        assertEquals(300, MetronomeSettings(bpm = 999).sanitized().bpm)
        assertEquals(150, MetronomeSettings(bpm = 150).sanitized().bpm)
    }

    @Test
    fun `volumes are clamped and other choices are preserved`() {
        val sanitized = MetronomeSettings(
            bpm = 96,
            timeSignature = TimeSignature.THREE_FOUR,
            subdivision = Subdivision.TRIPLET,
            clickSound = ClickSound.COWBELL,
            accentVolume = -1f,
            regularVolume = 4f,
            hapticOnAccent = false,
        ).sanitized()

        assertEquals(96, sanitized.bpm)
        assertEquals(TimeSignature.THREE_FOUR, sanitized.timeSignature)
        assertEquals(Subdivision.TRIPLET, sanitized.subdivision)
        assertEquals(ClickSound.COWBELL, sanitized.clickSound)
        assertEquals(0f, sanitized.accentVolume, 0.0001f)
        assertEquals(1f, sanitized.regularVolume, 0.0001f)
        assertEquals(false, sanitized.hapticOnAccent)
    }
}
