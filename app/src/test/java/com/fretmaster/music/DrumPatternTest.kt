package com.fretmaster.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrumPatternTest {

    @Test
    fun `every preset is a complete sixteen step bar`() {
        DRUM_PRESETS.forEach { preset ->
            DrumVoice.entries.forEach { voice ->
                assertEquals(
                    "Preset ${preset.name} voice ${voice.name}",
                    DRUM_STEPS,
                    preset.pattern.steps(voice).size,
                )
            }
            assertFalse("Preset ${preset.name} is silent", preset.pattern.isEmpty())
        }
    }

    @Test
    fun `preset names are unique and tempos stay in range`() {
        val names = DRUM_PRESETS.map { it.name.lowercase() }
        assertEquals(names.size, names.distinct().size)
        DRUM_PRESETS.forEach { preset ->
            assertTrue(preset.name, preset.bpm in DRUM_MIN_BPM..DRUM_MAX_BPM)
            assertTrue(preset.name, preset.feel.isNotBlank())
        }
    }

    @Test
    fun `toggling a step flips only that cell`() {
        val pattern = DrumPattern.empty()
        val withKick = pattern.toggle(DrumVoice.KICK, 0)

        assertTrue(withKick.isOn(DrumVoice.KICK, 0))
        assertFalse(withKick.isOn(DrumVoice.KICK, 1))
        assertEquals(1, withKick.totalHits())
        assertEquals(1, withKick.count(DrumVoice.KICK))

        val cleared = withKick.toggle(DrumVoice.KICK, 0)
        assertFalse(cleared.isOn(DrumVoice.KICK, 0))
        assertTrue(cleared.isEmpty())
    }

    @Test
    fun `toggling out of range is ignored`() {
        val pattern = DrumPattern.empty()
        assertTrue(pattern.toggle(DrumVoice.SNARE, -1).isEmpty())
        assertTrue(pattern.toggle(DrumVoice.SNARE, DRUM_STEPS).isEmpty())
    }

    @Test
    fun `bit masks round trip every voice`() {
        val original = DRUM_PRESETS.first().pattern
        val masks = DrumVoice.entries.associateWith { original.encode(it) }
        val restored = DrumPattern.fromMasks(masks)

        DrumVoice.entries.forEach { voice ->
            assertEquals(original.steps(voice), restored.steps(voice))
        }
    }

    @Test
    fun `rock kick sits on one three and the and of three`() {
        val rock = DRUM_PRESETS.first { it.name == "Rock" }.pattern
        val kick = rock.steps(DrumVoice.KICK)

        assertTrue(kick[0])
        assertTrue(kick[8])
        assertTrue(kick[10])
        assertFalse(kick[4])
    }

    @Test
    fun `clearing a preset removes every hit`() {
        val cleared = DRUM_PRESETS.first().pattern.clear()
        assertEquals(0, cleared.totalHits())
        assertTrue(cleared.isEmpty())
    }
}
