package com.fretmaster.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.fretmaster.data.model.ChordShape
import com.fretmaster.data.model.GUITAR_STRINGS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class ChordPlayer {

    suspend fun play(chord: ChordShape) = withContext(Dispatchers.IO) {
        val sampleRate = 44100
        val durationSec = 1.5
        val totalSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(totalSamples)

        val stringMidis = GUITAR_STRINGS.map { it.midi }

        for (s in 0 until 6) {
            val fret = chord.frets.getOrElse(s) { -1 }
            if (fret < 0) continue
            val midi = stringMidis[s] + fret
            val freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
            val startSample = (s * 0.05 * sampleRate).toInt()
            val amplitude = 0.25 / 6

            for (i in startSample until totalSamples) {
                val t = (i - startSample).toDouble() / sampleRate
                val decay = exp(-3.8 * t)
                val attack = if (t < 0.02) t / 0.02 else 1.0
                val sample = amplitude * attack * decay * (
                        sin(2.0 * PI * freq * t) +
                                0.28 * sin(2.0 * PI * freq * 2.0 * t) +
                                0.14 * sin(2.0 * PI * freq * 3.0 * t)
                        )
                buffer[i] = (buffer[i] + (sample * Short.MAX_VALUE).toInt())
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build())
            .setAudioFormat(AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build())
            .setBufferSizeInBytes(totalSamples * 2)
            .build()

        track.write(buffer, 0, totalSamples)
        track.play()
        Thread.sleep((durationSec * 1000).toLong())
        track.stop()
        track.release()
    }
}
