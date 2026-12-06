package com.fretmaster.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext

class AudioRecorder(
    private val sampleRate: Int = 44100,
    private val frameSize: Int = 2048,
) {
    private val minBufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
    )

    fun startRecording(): Flow<ShortArray> = flow {
        if (minBufferSize <= 0) {
            throw IllegalStateException("Audio input is not available on this device")
        }
        val bufferSize = minBufferSize * 2

        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize,
        )

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            throw IllegalStateException("Microphone is busy or unavailable")
        }

        // 4096 samples (≈93 ms) is enough to resolve a low bass E at 41 Hz while
        // still feeling responsive. Scale Finder keeps its shorter window.
        val buffer = ShortArray(frameSize)

        try {
            record.startRecording()
            while (coroutineContext.isActive) {
                val read = record.read(buffer, 0, buffer.size)
                when {
                    read > 0 -> {
                        val data = if (read < buffer.size) buffer.copyOf(read) else buffer.copyOf()
                        emit(data)
                    }
                    read == AudioRecord.ERROR_DEAD_OBJECT ->
                        throw IllegalStateException("Microphone stopped unexpectedly")
                    read < 0 -> delay(20)
                }
            }
        } finally {
            try {
                record.stop()
            } catch (_: Exception) {
            }
            record.release()
        }
    }.flowOn(Dispatchers.IO)
}
