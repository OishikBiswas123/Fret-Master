package com.fretmaster.audio

import com.fretmaster.music.DRUM_STEPS
import com.fretmaster.music.DrumPattern
import com.fretmaster.music.DrumVoice

/**
 * Renders a groove to PCM without playing it. The riff recorder uses this to
 * mix the same drums the user jammed along to into the saved take.
 */
object DrumPatternRenderer {

    const val SAMPLE_RATE = 44100

    /** Samples per 16th-note step for a tempo. */
    fun samplesPerStep(bpm: Int, sampleRate: Int = SAMPLE_RATE): Double =
        60.0 * sampleRate / (bpm.coerceAtLeast(1) * 4.0)

    fun render(
        pattern: DrumPattern,
        bpm: Int,
        durationMs: Long,
        gain: Float = 1f,
        sampleRate: Int = SAMPLE_RATE,
        kit: Map<DrumVoice, ShortArray> = DrumKitSynth.samples(sampleRate),
    ): ShortArray {
        val totalSamples = (sampleRate * durationMs / 1000.0).toInt().coerceAtLeast(0)
        val output = ShortArray(totalSamples)
        if (totalSamples == 0) return output

        val stepSamples = samplesPerStep(bpm, sampleRate)
        var step = 0
        var start = 0.0

        while (start < totalSamples) {
            val offset = start.toInt()
            for (voice in DrumVoice.entries) {
                if (!pattern.isOn(voice, step)) continue
                add(output, kit[voice] ?: continue, offset, gain)
            }
            step = (step + 1) % DRUM_STEPS
            start += stepSamples
        }
        return output
    }

    private fun add(target: ShortArray, source: ShortArray, offset: Int, gain: Float) {
        val count = minOf(source.size, target.size - offset).coerceAtLeast(0)
        for (index in 0 until count) {
            val mixed = target[offset + index] + (source[index] * gain).toInt()
            target[offset + index] = mixed
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
