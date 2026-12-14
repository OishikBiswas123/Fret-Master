package com.fretmaster.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Plays clean, short synthetic notes for scales, interval quizzes and chord
 * quality quizzes. The active track is kept in a field so the UI can stop it.
 */
class NotePlayer {

    @Volatile
    private var activeTrack: AudioTrack? = null

    suspend fun playNote(midi: Int, durationMs: Long = 700) =
        playSequence(listOf(midi), noteMs = durationMs, gapMs = 0)

    suspend fun playSequence(
        midis: List<Int>,
        noteMs: Long = 280,
        gapMs: Long = 40,
        amplitude: Float = 0.32f,
    ) = withContext(Dispatchers.IO) {
        if (midis.isEmpty()) return@withContext
        stop()
        val sampleRate = SAMPLE_RATE
        val noteSamples = (sampleRate * noteMs / 1000L).toInt().coerceAtLeast(1)
        val gapSamples = (sampleRate * gapMs / 1000L).toInt().coerceAtLeast(0)
        val tail = (sampleRate * 0.08f).toInt()
        val totalSamples = midis.size * (noteSamples + gapSamples) + tail
        val buffer = ShortArray(totalSamples)

        midis.forEachIndexed { index, midi ->
            val start = index * (noteSamples + gapSamples)
            val frequency = midiToFrequency(midi)
            val releaseSamples = (sampleRate * 0.045f).toInt().coerceAtMost(noteSamples / 3)
            for (i in 0 until noteSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.012).coerceAtMost(1.0)
                val decay = exp(-2.6 * t)
                val release = if (releaseSamples > 0 && i >= noteSamples - releaseSamples) {
                    (noteSamples - i).toDouble() / releaseSamples
                } else {
                    1.0
                }
                val sample = amplitude * attack * decay * release * (
                        sin(2.0 * PI * frequency * t) +
                                0.30 * sin(4.0 * PI * frequency * t) +
                                0.10 * sin(6.0 * PI * frequency * t)
                        )
                addSample(buffer, start + i, sample)
            }
        }

        playBuffer(buffer)
    }

    suspend fun playChord(
        midis: List<Int>,
        durationSec: Float = 1.6f,
        amplitude: Float = 0.30f,
    ) = withContext(Dispatchers.IO) {
        if (midis.isEmpty()) return@withContext
        stop()
        val sampleRate = SAMPLE_RATE
        val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)
        val voices = midis.distinct()
        val perVoice = amplitude / maxOf(3, voices.size)

        voices.forEach { midi ->
            val frequency = midiToFrequency(midi)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.014).coerceAtMost(1.0)
                val decay = exp(-2.2 * t)
                val sample = perVoice * attack * decay * (
                        sin(2.0 * PI * frequency * t) +
                                0.28 * sin(4.0 * PI * frequency * t) +
                                0.10 * sin(6.0 * PI * frequency * t)
                        )
                addSample(buffer, i, sample)
            }
        }

        playBuffer(buffer)
    }

    private suspend fun playBuffer(buffer: ShortArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeTrack = track
        try {
            track.play()
            var offset = 0
            while (offset < buffer.size) {
                val written = track.write(buffer, offset, buffer.size - offset)
                if (written <= 0) break
                offset += written
            }
            delay((buffer.size * 1000L / SAMPLE_RATE) + 60L)
        } finally {
            if (activeTrack === track) activeTrack = null
            try {
                track.stop()
            } catch (_: Exception) {
            }
            try {
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun stop() {
        val track = activeTrack ?: return
        activeTrack = null
        try {
            track.pause()
            track.flush()
            track.stop()
        } catch (_: Exception) {
        }
        try {
            track.release()
        } catch (_: Exception) {
        }
    }

    private fun addSample(buffer: ShortArray, index: Int, sample: Double) {
        if (index !in buffer.indices) return
        val value = (buffer[index] + (sample * Short.MAX_VALUE).toInt())
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        buffer[index] = value.toShort()
    }

    private fun midiToFrequency(midi: Int): Double =
        440.0 * Math.pow(2.0, (midi - 69) / 12.0)

    private companion object {
        const val SAMPLE_RATE = 44100
    }
}
