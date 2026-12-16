package com.fretmaster.audio

import com.fretmaster.music.DrumVoice
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * The synthesized drum kit in one place, shared by live playback and the
 * offline renderer used to bake a groove into a riff take.
 *
 * Every voice is deterministic: the noise source is seeded per voice, so an
 * offline render is bit-identical to what the user heard while recording.
 */
object DrumKitSynth {

    fun samples(sampleRate: Int): Map<DrumVoice, ShortArray> =
        DrumVoice.entries.associateWith { synthesize(it, sampleRate) }

    fun synthesize(voice: DrumVoice, sampleRate: Int): ShortArray {
        val seconds = when (voice) {
            DrumVoice.KICK -> 0.50
            DrumVoice.SNARE -> 0.32
            DrumVoice.CLOSED_HAT -> 0.11
            DrumVoice.OPEN_HAT -> 0.45
            DrumVoice.CLAP -> 0.36
            DrumVoice.LOW_TOM -> 0.42
        }
        val totalSamples = (sampleRate * seconds).toInt().coerceAtLeast(1)
        val random = Random(voice.ordinal * 7919L + 17L)
        val buffer = ShortArray(totalSamples)

        var phase = 0.0
        var previousNoise = 0.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val noise = random.nextDouble() * 2.0 - 1.0
            // First difference: a cheap high-pass that makes hats and claps
            // bright without needing a filter design.
            val highPassed = (noise - previousNoise) * 0.5
            previousNoise = noise

            val sample = when (voice) {
                DrumVoice.KICK -> {
                    val frequency = 44.0 + 112.0 * exp(-t * 38.0)
                    phase += 2.0 * PI * frequency / sampleRate
                    val body = sin(phase) * exp(-t * 8.5)
                    val click = noise * exp(-t * 900.0) * 0.30
                    body * 0.92 + click
                }

                DrumVoice.SNARE -> {
                    val tone = sin(2.0 * PI * 185.0 * t) * exp(-t * 26.0) * 0.28
                    val rattle = highPassed * exp(-t * 15.0) * 0.78
                    tone + rattle
                }

                DrumVoice.CLOSED_HAT ->
                    highPassed * exp(-t * 85.0) * 0.62

                DrumVoice.OPEN_HAT ->
                    highPassed * exp(-t * 8.5) * 0.48

                DrumVoice.CLAP -> {
                    val first = exp(-t * 95.0)
                    val second = if (t > 0.010) exp(-(t - 0.010) * 95.0) * 0.75 else 0.0
                    val third = if (t > 0.020) exp(-(t - 0.020) * 70.0) * 0.9 else 0.0
                    val tail = exp(-t * 9.0) * 0.18
                    highPassed * (first + second + third) + noise * tail
                }

                DrumVoice.LOW_TOM -> {
                    val frequency = 92.0 + 118.0 * exp(-t * 22.0)
                    phase += 2.0 * PI * frequency / sampleRate
                    val body = sin(phase) * exp(-t * 7.5) * 0.88
                    body + noise * exp(-t * 320.0) * 0.14
                }
            }

            // Soft saturation keeps a busy pattern from clipping the mix.
            val shaped = tanh(sample * 1.15) * 0.92
            buffer[i] = (shaped * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buffer
    }
}
