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
    /**
     * Tuners want the raw microphone. Processed sources (AGC, noise
     * suppression, echo cancellation) flatten the sustain and make the needle
     * freeze. If UNPROCESSED is unavailable we fall back to the usual sources.
     */
    private val preferredSource: Int = MediaRecorder.AudioSource.MIC,
) {
    private val minBufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
    )

    private val sourceCandidates = intArrayOf(
        preferredSource,
        MediaRecorder.AudioSource.VOICE_RECOGNITION,
        MediaRecorder.AudioSource.MIC,
    ).distinct()

    fun startRecording(): Flow<ShortArray> = flow {
        if (minBufferSize <= 0) {
            throw IllegalStateException("Audio input is not available on this device")
        }
        val bufferSize = minBufferSize * 2

        val record = openRecorder(bufferSize)
            ?: throw IllegalStateException("Microphone is busy or unavailable")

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

    private fun openRecorder(bufferSize: Int): AudioRecord? {
        for (source in sourceCandidates) {
            val record = try {
                AudioRecord(
                    source,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                )
            } catch (_: Exception) {
                null
            }
            if (record != null) {
                if (record.state == AudioRecord.STATE_INITIALIZED) return record
                record.release()
            }
        }
        return null
    }
}
