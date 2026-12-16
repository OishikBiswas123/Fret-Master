package com.fretmaster.music

import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Offline musical summary of a recorded take.
 *
 * The analysis is deliberately conservative: a spoken memo or noisy room
 * returns nulls instead of invented keys and tempos. It works on mono PCM and
 * has no Android dependencies, so it can be unit tested with synthetic tones.
 */
data class RiffAnalysis(
    val keyPitch: Int? = null,
    val isMinor: Boolean = false,
    val bpm: Int? = null,
    val centsOffset: Float? = null,
    val confidence: Float = 0f,
) {
    val hasKey: Boolean get() = keyPitch != null

    val keyLabel: String?
        get() {
            val pitch = keyPitch ?: return null
            val useFlats = useFlatsForKey(pitch, if (isMinor) KeyMode.MINOR else KeyMode.MAJOR)
            val names = if (useFlats) FLAT_NAMES else NOTE_NAMES
            return "${names[pitch]} ${if (isMinor) "minor" else "major"}"
        }

    val bpmLabel: String? get() = bpm?.let { "~$it BPM" }

    val tuningLabel: String?
        get() {
            val cents = centsOffset ?: return null
            val rounded = cents.roundToInt()
            return when {
                abs(rounded) <= 3 -> "in tune"
                rounded > 0 -> "+$rounded¢ sharp"
                else -> "$rounded¢ flat"
            }
        }

    val isEmpty: Boolean
        get() = keyPitch == null && bpm == null && centsOffset == null
}

object RiffAnalyzer {

    private const val TARGET_RATE = 8820
    private const val WINDOW = 720
    private const val HOP = 720
    private const val MAX_SECONDS = 45.0
    private const val MIN_FREQ = 70.0
    private const val MAX_FREQ = 1100.0
    private const val MIN_RMS = 0.006
    private const val YIN_THRESHOLD = 0.16
    private const val MAX_YIN_DIP = 0.42
    private const val MIN_SAMPLES = 2048

    // Krumhansl-Kessler key profiles.
    private val MAJOR_PROFILE = doubleArrayOf(
        6.35, 2.23, 3.48, 2.33, 4.38, 4.09,
        2.52, 5.19, 2.39, 3.66, 2.29, 2.88,
    )
    private val MINOR_PROFILE = doubleArrayOf(
        6.33, 2.68, 3.52, 5.38, 2.60, 3.53,
        2.54, 4.75, 3.98, 2.69, 3.34, 3.17,
    )

    fun analyze(samples: ShortArray, sampleRate: Int = 44100): RiffAnalysis {
        if (samples.size < MIN_SAMPLES) return RiffAnalysis()
        val factor = (sampleRate / TARGET_RATE).coerceAtLeast(1)
        val limit = (MAX_SECONDS * sampleRate).toInt().coerceAtMost(samples.size)
        val signal = downsample(samples, limit, factor)
        if (signal.size < MIN_SAMPLES / factor) return RiffAnalysis()

        val chroma = DoubleArray(12)
        val cents = ArrayList<Double>(256)
        var voicedFrames = 0

        val maxLag = (TARGET_RATE / MIN_FREQ).toInt()
        val minLag = (TARGET_RATE / MAX_FREQ).toInt().coerceAtLeast(2)

        var offset = 0
        while (offset + WINDOW + maxLag <= signal.size) {
            var rms = 0.0
            for (index in 0 until WINDOW) {
                val value = signal[offset + index]
                rms += value * value
            }
            rms = sqrt(rms / WINDOW)
            if (rms >= MIN_RMS) {
                val pitch = detectPitch(signal, offset, maxLag, minLag)
                if (pitch != null) {
                    val frequency = TARGET_RATE / pitch.lag
                    val midi = 69.0 + 12.0 * log2(frequency / 440.0)
                    val nearest = midi.roundToInt()
                    if (nearest in 36..96) {
                        chroma[Math.floorMod(nearest, 12)] += pitch.clarity
                        cents.add((midi - nearest) * 100.0)
                        voicedFrames++
                    }
                }
            }
            offset += HOP
        }

        if (voicedFrames < 6) return RiffAnalysis()

        val (keyPitch, isMinor, confidence) = detectKey(chroma)
        val bpm = detectTempo(signal)
        val averageCents = median(cents)

        return RiffAnalysis(
            keyPitch = keyPitch,
            isMinor = isMinor,
            bpm = bpm,
            centsOffset = averageCents?.toFloat()?.coerceIn(-50f, 50f),
            confidence = confidence,
        )
    }

    private class Pitch(val lag: Double, val clarity: Double)

    /** YIN: cumulative-mean-normalised difference with an absolute threshold. */
    private fun detectPitch(
        signal: DoubleArray,
        offset: Int,
        maxLag: Int,
        minLag: Int,
    ): Pitch? {
        val difference = DoubleArray(maxLag + 1)
        for (lag in 1..maxLag) {
            var sum = 0.0
            for (index in 0 until WINDOW) {
                val delta = signal[offset + index] - signal[offset + index + lag]
                sum += delta * delta
            }
            difference[lag] = sum
        }

        val normalized = DoubleArray(maxLag + 1)
        var running = 0.0
        for (lag in 1..maxLag) {
            running += difference[lag]
            normalized[lag] = if (running > 0.0) difference[lag] * lag / running else 1.0
        }

        var bestLag = -1
        for (lag in minLag..maxLag) {
            if (normalized[lag] < YIN_THRESHOLD) {
                bestLag = lag
                break
            }
        }
        if (bestLag < 0) {
            var lowest = Double.MAX_VALUE
            var lagAtMin = -1
            for (lag in minLag..maxLag) {
                if (normalized[lag] < lowest) {
                    lowest = normalized[lag]
                    lagAtMin = lag
                }
            }
            if (lowest > MAX_YIN_DIP || lagAtMin < 0) return null
            bestLag = lagAtMin
        }

        // Refine to the local minimum around the chosen lag.
        var refined = bestLag.toDouble()
        var lowestValue = normalized[bestLag]
        val from = (bestLag - 2).coerceAtLeast(minLag)
        val to = (bestLag + 2).coerceAtMost(maxLag)
        for (lag in from..to) {
            if (normalized[lag] < lowestValue) {
                lowestValue = normalized[lag]
                refined = lag.toDouble()
            }
        }

        val clarity = (1.0 - lowestValue).coerceIn(0.0, 1.0)
        if (clarity < 0.55) return null

        // Parabolic interpolation around the dip for sub-sample accuracy.
        val centre = refined.roundToInt()
        if (centre in 1 until maxLag) {
            val left = normalized[centre - 1]
            val mid = normalized[centre]
            val right = normalized[centre + 1]
            val denominator = left - 2.0 * mid + right
            if (abs(denominator) > 1e-9) {
                refined += 0.5 * (left - right) / denominator
            }
        }
        if (refined <= 0.0) return null
        return Pitch(refined, clarity)
    }

    private fun detectKey(chroma: DoubleArray): Triple<Int?, Boolean, Float> {
        val total = chroma.sum()
        if (total <= 0.0) return Triple(null, false, 0f)
        val normalized = chroma.map { it / total }.toDoubleArray()

        var bestScore = -Double.MAX_VALUE
        var secondScore = -Double.MAX_VALUE
        var bestPitch = 0
        var bestMinor = false

        for (root in 0 until 12) {
            for (minor in listOf(false, true)) {
                val profile = if (minor) MINOR_PROFILE else MAJOR_PROFILE
                val score = correlation(normalized, root, profile)
                if (score > bestScore) {
                    secondScore = bestScore
                    bestScore = score
                    bestPitch = root
                    bestMinor = minor
                } else if (score > secondScore) {
                    secondScore = score
                }
            }
        }

        // A weak winner means the take is probably speech, noise, or a single
        // note repeated with no harmonic context.
        val margin = bestScore - secondScore
        val confident = bestScore > 0.45 && margin > 0.03
        return if (confident) {
            Triple(bestPitch, bestMinor, (bestScore).toFloat())
        } else {
            Triple(null, false, bestScore.toFloat())
        }
    }

    private fun correlation(chroma: DoubleArray, root: Int, profile: DoubleArray): Double {
        val count = 12.0
        var meanA = 0.0
        var meanB = 0.0
        for (index in 0 until 12) {
            meanA += chroma[(root + index) % 12]
            meanB += profile[index]
        }
        meanA /= count
        meanB /= count

        var numerator = 0.0
        var denomA = 0.0
        var denomB = 0.0
        for (index in 0 until 12) {
            val a = chroma[(root + index) % 12] - meanA
            val b = profile[index] - meanB
            numerator += a * b
            denomA += a * a
            denomB += b * b
        }
        if (denomA <= 0.0 || denomB <= 0.0) return -Double.MAX_VALUE
        return numerator / sqrt(denomA * denomB)
    }

    private fun detectTempo(signal: DoubleArray): Int? {
        val block = 50 // ~5.7 ms per block at 8.8 kHz
        val blocks = signal.size / block
        if (blocks < 40) return null

        val energy = DoubleArray(blocks)
        for (index in 0 until blocks) {
            var sum = 0.0
            val start = index * block
            for (offset in 0 until block) {
                sum += abs(signal[start + offset])
            }
            energy[index] = sum / block
        }

        val onset = DoubleArray(blocks)
        for (index in 1 until blocks) {
            onset[index] = (energy[index] - energy[index - 1]).coerceAtLeast(0.0)
        }
        val onsetMean = onset.average()
        if (onsetMean <= 1e-7) return null

        val blockRate = TARGET_RATE.toDouble() / block
        val minLag = (blockRate * 60.0 / 200.0).toInt().coerceAtLeast(2)
        val maxLag = (blockRate * 60.0 / 50.0).toInt().coerceAtMost(blocks / 2)
        if (maxLag <= minLag) return null

        var bestLag = -1
        var bestScore = 0.0
        for (lag in minLag..maxLag) {
            var sum = 0.0
            var norm = 0.0
            for (index in lag until blocks) {
                sum += onset[index] * onset[index - lag]
                norm += onset[index] * onset[index]
            }
            if (norm <= 1e-9) continue
            val score = sum / norm
            if (score > bestScore) {
                bestScore = score
                bestLag = lag
            }
        }
        if (bestLag < 0 || bestScore < 0.22) return null

        var bpm = (60.0 * blockRate / bestLag).roundToInt()
        // Fold tempos into the range players actually tap: 70-180.
        while (bpm < 70 && bpm * 2 <= 180) bpm *= 2
        while (bpm > 180 && bpm / 2 >= 70) bpm /= 2
        return bpm.coerceIn(50, 220)
    }

    private fun downsample(samples: ShortArray, limit: Int, factor: Int): DoubleArray {
        val count = limit / factor
        val output = DoubleArray(count)
        for (index in 0 until count) {
            var sum = 0.0
            val start = index * factor
            for (offset in 0 until factor) {
                sum += samples[start + offset] / 32768.0
            }
            output[index] = sum / factor
        }
        return output
    }

    private fun median(values: MutableList<Double>): Double? {
        if (values.isEmpty()) return null
        values.sort()
        val middle = values.size / 2
        return if (values.size % 2 == 0) {
            (values[middle - 1] + values[middle]) / 2.0
        } else {
            values[middle]
        }
    }
}
