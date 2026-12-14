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
 * Plays a single tuned reference note for a guitar string.
 *
 * The pitch is generated from the string's exact frequency (already scaled by
 * the user's A4 calibration), so tapping "D3" gives a true D3 that can be
 * compared against the string by ear.
 */
class ReferenceTonePlayer {

    @Volatile
    private var activeTrack: AudioTrack? = null

    suspend fun play(frequency: Float, durationSec: Float = 2.2f) = withContext(Dispatchers.IO) {
        stop()

        val sampleRate = 44100
        val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)
        val frequencyHz = frequency.toDouble()

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val attack = (t / 0.010).coerceAtMost(1.0)
            val decay = exp(-1.15 * t)
            val releaseWindow = 0.18
            val releaseStart = durationSec - releaseWindow
            val release = if (t >= releaseStart) {
                ((durationSec - t) / releaseWindow).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            val envelope = attack * decay * release
            val sample = 0.24 * envelope * (
                    sin(2.0 * PI * frequencyHz * t) +
                            0.26 * sin(2.0 * PI * frequencyHz * 2.0 * t) +
                            0.10 * sin(2.0 * PI * frequencyHz * 3.0 * t) +
                            0.05 * sin(2.0 * PI * frequencyHz * 4.0 * t)
                    )
            buffer[i] = (sample * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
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
            // Start the stream before writing so write() can never block on a
            // full, unplayed buffer.
            track.play()
            var offset = 0
            while (offset < totalSamples) {
                val written = track.write(buffer, offset, totalSamples - offset)
                if (written <= 0) break
                offset += written
            }
            delay((durationSec * 1000).toLong() + 120L)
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
