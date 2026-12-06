package com.fretmaster.audio

import com.fretmaster.music.NOTE_NAMES
import kotlin.math.abs
import kotlin.math.sqrt

data class PitchResult(
    val frequency: Float,
    val midi: Double,
    val noteName: String,
    val clarity: Float,
)

/**
 * Pitch detector using the normalised square difference function (NSDF).
 *
 * Normalising by signal energy makes the result independent of how loudly the
 * string is played, which is what a real guitar needs — a quiet pluck and a hard
 * strum must report the same note.
 */
class PitchDetector(
    private val sampleRate: Int = 44100,
    private val a4: Float = 440f,
) {

    fun detect(
        audioBuffer: ShortArray,
        minFrequency: Float = MIN_FREQUENCY,
        maxWindow: Int = MAX_WINDOW,
    ): PitchResult? {
        if (audioBuffer.size < 512) return null

        val windowSize = minOf(audioBuffer.size, maxWindow)
        val samples = FloatArray(windowSize)
        var energy = 0f
        for (i in 0 until windowSize) {
            val value = audioBuffer[i] / 32768f
            samples[i] = value
            energy += value * value
        }
        val rms = sqrt(energy / windowSize)
        if (rms < MIN_RMS) return null

        // Remove DC offset so the autocorrelation is not biased.
        var mean = 0f
        for (i in 0 until windowSize) mean += samples[i]
        mean /= windowSize
        for (i in 0 until windowSize) samples[i] -= mean

        val minLag = (sampleRate / MAX_FREQUENCY).toInt().coerceAtLeast(2)
        val maxLag = (sampleRate / minFrequency).toInt().coerceAtMost(windowSize / 2)
        if (maxLag <= minLag) return null

        val nsdf = FloatArray(maxLag + 2)
        for (lag in 0..maxLag) {
            var correlation = 0f
            var norm = 0f
            val limit = windowSize - lag
            for (i in 0 until limit) {
                val a = samples[i]
                val b = samples[i + lag]
                correlation += a * b
                norm += a * a + b * b
            }
            nsdf[lag] = if (norm > 1e-9f) 2f * correlation / norm else 0f
        }

        // Collect positive local maxima and keep the first that is close to the
        // strongest peak. Choosing the lowest qualifying lag avoids the common
        // "one octave too high" error on harmonically rich guitar tones.
        var globalMax = 0f
        for (lag in minLag..maxLag) {
            if (nsdf[lag] > globalMax) globalMax = nsdf[lag]
        }
        if (globalMax < CLARITY_THRESHOLD) return null

        var bestLag = -1
        for (lag in minLag + 1 until maxLag) {
            if (nsdf[lag] > nsdf[lag - 1] && nsdf[lag] >= nsdf[lag + 1] && nsdf[lag] >= globalMax * 0.90f) {
                bestLag = lag
                break
            }
        }
        if (bestLag < 0) return null

        val refinedLag = parabolicInterpolation(nsdf, bestLag) ?: bestLag.toFloat()
        val frequency = sampleRate / refinedLag
        if (frequency < minFrequency || frequency > MAX_FREQUENCY) return null

        val midi = 12.0 * Math.log((frequency / a4).toDouble()) / Math.log(2.0) + 69.0
        val midiRounded = Math.round(midi).toInt()
        val octave = (midiRounded / 12) - 1
        val noteName = "${NOTE_NAMES[((midiRounded % 12) + 12) % 12]}$octave"

        return PitchResult(
            frequency = frequency,
            midi = midi,
            noteName = noteName,
            clarity = nsdf[bestLag],
        )
    }

    private fun parabolicInterpolation(array: FloatArray, index: Int): Float? {
        if (index <= 0 || index >= array.size - 1) return null
        val a = array[index - 1]
        val b = array[index]
        val c = array[index + 1]
        val denom = a - 2 * b + c
        if (abs(denom) < 1e-9f) return null
        return index + (a - c) / (2 * denom)
    }

    companion object {
        private const val MIN_FREQUENCY = 60f
        private const val MAX_FREQUENCY = 1500f
        private const val MIN_RMS = 0.005f
        private const val CLARITY_THRESHOLD = 0.65f
        private const val MAX_WINDOW = 4096

        fun centsOff(frequency: Float, targetMidi: Int, a4: Float = 440f): Float {
            val targetFreq = a4 * Math.pow(2.0, (targetMidi - 69) / 12.0)
            return (1200.0 * Math.log(frequency.toDouble() / targetFreq) / Math.log(2.0)).toFloat()
        }
    }
}
