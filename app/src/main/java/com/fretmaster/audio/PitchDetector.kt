package com.fretmaster.audio

import com.fretmaster.music.NOTE_NAMES
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PitchResult(
    val frequency: Float,
    val midi: Double,
    val noteName: String,
    val clarity: Float,
)

/**
 * Pitch detector using the YIN fundamental estimator.
 *
 * YIN's cumulative-mean-normalised difference function is far less prone to
 * octave errors than a raw autocorrelation peak. That matters on a guitar,
 * where the fundamental of a low string is often quieter than its second
 * harmonic and a naive peak picker reports the octave above.
 */
class PitchDetector(
    private val sampleRate: Int = 44100,
    private val a4: Float = 440f,
) {

    fun detect(
        audioBuffer: ShortArray,
        minFrequency: Float = MIN_FREQUENCY,
        maxWindow: Int = MAX_WINDOW,
        maxFrequency: Float = MAX_FREQUENCY,
    ): PitchResult? {
        if (audioBuffer.size < MIN_SAMPLES) return null

        val windowSize = minOf(audioBuffer.size, maxWindow)
        val samples = FloatArray(windowSize)
        var energy = 0.0
        for (i in 0 until windowSize) {
            val value = audioBuffer[i] / 32768f
            samples[i] = value
            energy += (value * value).toDouble()
        }
        val rms = sqrt(energy / windowSize).toFloat()
        if (rms < MIN_RMS) return null

        // Remove DC offset so the difference function is not biased.
        var mean = 0f
        for (i in 0 until windowSize) mean += samples[i]
        mean /= windowSize
        for (i in 0 until windowSize) samples[i] -= mean

        val minLag = (sampleRate / maxFrequency).toInt().coerceAtLeast(2)
        val maxLag = (sampleRate / minFrequency).toInt().coerceAtMost(windowSize - 2)
        if (maxLag <= minLag + 2) return null

        // 1. Squared difference function.
        val difference = FloatArray(maxLag + 1)
        for (lag in 1..maxLag) {
            var sum = 0f
            val limit = windowSize - lag
            var i = 0
            while (i < limit) {
                val delta = samples[i] - samples[i + lag]
                sum += delta * delta
                i++
            }
            difference[lag] = sum
        }

        // 2. Cumulative mean normalised difference function.
        val cumulative = FloatArray(maxLag + 1)
        cumulative[0] = 1f
        var runningSum = 0f
        for (lag in 1..maxLag) {
            runningSum += difference[lag]
            cumulative[lag] = if (runningSum <= 1e-9f) 1f else difference[lag] * lag / runningSum
        }

        // 3. First dip below the absolute threshold; this is the fundamental.
        var bestLag = -1
        var lag = minLag
        while (lag < maxLag) {
            if (cumulative[lag] < YIN_THRESHOLD) {
                while (lag + 1 <= maxLag && cumulative[lag + 1] < cumulative[lag]) lag++
                bestLag = lag
                break
            }
            lag++
        }

        // 4. If no dip clears the threshold, accept an unambiguous global minimum.
        if (bestLag < 0) {
            var bestValue = Float.MAX_VALUE
            for (candidate in minLag..maxLag) {
                if (cumulative[candidate] < bestValue) {
                    bestValue = cumulative[candidate]
                    bestLag = candidate
                }
            }
            if (bestLag < 0 || bestValue > YIN_FALLBACK_THRESHOLD) return null
        }

        val refinedLag = parabolicInterpolation(cumulative, bestLag) ?: bestLag.toFloat()
        if (refinedLag <= 0f) return null

        val frequency = sampleRate / refinedLag
        if (frequency < minFrequency * 0.98f || frequency > maxFrequency * 1.02f) return null

        val clarity = (1f - cumulative[bestLag]).coerceIn(0f, 1f)
        if (clarity < MIN_CLARITY) return null

        val midi = 12.0 * log2((frequency / a4).toDouble()) + 69.0
        val midiRounded = midi.roundToInt()
        val octave = (midiRounded / 12) - 1
        val noteName = "${NOTE_NAMES[((midiRounded % 12) + 12) % 12]}$octave"

        return PitchResult(
            frequency = frequency,
            midi = midi,
            noteName = noteName,
            clarity = clarity,
        )
    }

    private fun parabolicInterpolation(array: FloatArray, index: Int): Float? {
        if (index <= 0 || index >= array.size - 1) return null
        val a = array[index - 1]
        val b = array[index]
        val c = array[index + 1]
        val denominator = a - 2f * b + c
        if (abs(denominator) < 1e-12f) return null
        return index + (a - c) / (2f * denominator)
    }

    companion object {
        private const val MIN_FREQUENCY = 60f
        private const val MAX_FREQUENCY = 1500f
        private const val MIN_RMS = 0.004f
        private const val MIN_SAMPLES = 512
        private const val YIN_THRESHOLD = 0.12f
        private const val YIN_FALLBACK_THRESHOLD = 0.30f
        private const val MIN_CLARITY = 0.70f
        private const val MAX_WINDOW = 4096

        fun centsOff(frequency: Float, targetMidi: Int, a4: Float = 440f): Float {
            val targetFreq = a4 * Math.pow(2.0, (targetMidi - 69) / 12.0)
            return (1200.0 * log2(frequency.toDouble() / targetFreq)).toFloat()
        }
    }
}
