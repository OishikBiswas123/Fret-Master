package com.fretmaster.audio

data class PitchResult(
    val frequency: Float,
    val midi: Double,
    val noteName: String,
    val clarity: Float,
)

class PitchDetector(private val sampleRate: Int = 44100) {

    fun detect(audioBuffer: ShortArray): PitchResult? {
        val floats = audioBuffer.map { it.toFloat() / Short.MAX_VALUE }.toFloatArray()

        val autocorrelation = FloatArray(floats.size) { 0f }
        for (lag in 1 until floats.size) {
            var sum = 0f
            for (i in 0 until floats.size - lag) {
                sum += floats[i] * floats[i + lag]
            }
            autocorrelation[lag] = sum / (floats.size - lag)
        }

        val minFreq = 50f
        val maxFreq = 2000f
        val minLag = (sampleRate / maxFreq).toInt().coerceAtLeast(1)
        val maxLag = (sampleRate / minFreq).toInt().coerceAtMost(autocorrelation.size - 1)

        var bestLag = -1
        var bestClarity = 0f

        for (lag in minLag..maxLag) {
            if (autocorrelation[lag] > bestClarity) {
                bestClarity = autocorrelation[lag]
                bestLag = lag
            }
        }

        if (bestLag < 0 || bestClarity < 0.3f) return null

        val refinedLag = parabolicInterpolation(autocorrelation, bestLag) ?: bestLag.toFloat()
        val frequency = sampleRate / refinedLag
        val midi = 12.0 * Math.log((frequency / 440.0).toDouble()) / Math.log(2.0) + 69.0

        val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        val midiRounded = (midi + 0.5).toInt()
        val octave = (midiRounded / 12) - 1
        val noteName = "${noteNames[midiRounded % 12]}$octave"

        return PitchResult(
            frequency = frequency,
            midi = midi,
            noteName = noteName,
            clarity = bestClarity,
        )
    }

    private fun parabolicInterpolation(array: FloatArray, index: Int): Float? {
        if (index <= 0 || index >= array.size - 1) return null
        val a = array[index - 1]
        val b = array[index]
        val c = array[index + 1]
        val denom = a - 2 * b + c
        if (denom == 0f) return null
        return index + (a - c) / (2 * denom)
    }

    companion object {
        fun centsOff(frequency: Float, targetMidi: Int): Float {
            val targetFreq = 440.0 * Math.pow(2.0, (targetMidi - 69) / 12.0)
            return (1200.0 * Math.log(frequency.toDouble() / targetFreq) / Math.log(2.0)).toFloat()
        }
    }
}
