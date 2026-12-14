package com.fretmaster.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.fretmaster.data.model.ChordShape
import com.fretmaster.data.model.GUITAR_STRINGS
import com.fretmaster.data.model.GuitarStringDef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Plays a short arpeggiated ("strummed") version of a chord.
 *
 * The active [AudioTrack] is kept in a field so the UI can stop playback early;
 * the track is always released, even when the calling coroutine is cancelled.
 */
class ChordPlayer {

    @Volatile
    private var activeTrack: AudioTrack? = null

    suspend fun play(chord: ChordShape, strings: List<GuitarStringDef> = GUITAR_STRINGS) = withContext(Dispatchers.IO) {
        stop()
        val sampleRate = 44100
        val durationSec = 1.6f
        val totalSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(totalSamples)

        for (s in chord.frets.indices) {
            val string = strings.getOrNull(s) ?: continue
            val fret = chord.frets[s]
            if (fret < 0) continue
            val midi = string.midi + fret
            val freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
            // Low strings ring slightly earlier, like a real downward strum.
            val startSample = (s * 0.045 * sampleRate).toInt()
            val amplitude = 0.28 / 3

            for (i in startSample until totalSamples) {
                val t = (i - startSample).toDouble() / sampleRate
                val decay = exp(-3.6 * t)
                val attack = if (t < 0.02) t / 0.02 else 1.0
                val sample = amplitude * attack * decay * (
                        sin(2.0 * PI * freq * t) +
                                0.30 * sin(2.0 * PI * freq * 2.0 * t) +
                                0.12 * sin(2.0 * PI * freq * 3.0 * t)
                        )
                buffer[i] = (buffer[i] + (sample * Short.MAX_VALUE).toInt())
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }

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
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(totalSamples * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeTrack = track
        try {
            track.play()
            var offset = 0
            while (offset < totalSamples) {
                val written = track.write(buffer, offset, totalSamples - offset)
                if (written <= 0) break
                offset += written
            }
            delay((durationSec * 1000).toLong() + 80L)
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

    /**
     * Plays an arbitrary set of MIDI notes as a short strummed chord. Used by
     * the Circle of Fifths, ear training and the reverse chord finder, where the
     * chord does not exist in the shape library.
     */
    suspend fun playMidis(
        midis: List<Int>,
        durationSec: Float = 1.8f,
        staggerMs: Float = 28f,
    ) = withContext(Dispatchers.IO) {
        if (midis.isEmpty()) return@withContext
        stop()
        val sampleRate = 44100
        val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)
        val amplitude = 0.30 / maxOf(3, midis.size)

        midis.forEachIndexed { index, midi ->
            val frequency = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
            val startSample = ((index * staggerMs / 1000f) * sampleRate).toInt()
            if (startSample >= totalSamples) return@forEachIndexed
            for (i in startSample until totalSamples) {
                val t = (i - startSample).toDouble() / sampleRate
                val decay = exp(-2.9 * t)
                val attack = if (t < 0.015) t / 0.015 else 1.0
                val sample = amplitude * attack * decay * (
                        sin(2.0 * PI * frequency * t) +
                                0.30 * sin(2.0 * PI * frequency * 2.0 * t) +
                                0.12 * sin(2.0 * PI * frequency * 3.0 * t)
                        )
                buffer[i] = (buffer[i] + (sample * Short.MAX_VALUE).toInt())
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }

        playBuffer(buffer, durationSec)
    }

    private suspend fun playBuffer(buffer: ShortArray, durationSec: Float) {
        val sampleRate = 44100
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
                    .setSampleRate(sampleRate)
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
            delay((durationSec * 1000).toLong() + 100L)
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
}
