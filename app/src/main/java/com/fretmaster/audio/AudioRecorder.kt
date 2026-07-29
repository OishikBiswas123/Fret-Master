package com.fretmaster.audio

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext

class AudioRecorder(
    private val sampleRate: Int = 44100,
) {
    private val bufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
    )

    fun isPermissionGranted(): Boolean {
        return true
    }

    fun startRecording(): Flow<ShortArray> = flow {
        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize,
        )

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            return@flow
        }

        record.startRecording()
        val buffer = ShortArray(bufferSize / 2)

        try {
            while (coroutineContext.isActive) {
                val read = record.read(buffer, 0, buffer.size)
                if (read > 0) {
                    val data = if (read < buffer.size) buffer.copyOf(read) else buffer
                    emit(data)
                }
            }
        } finally {
            record.stop()
            record.release()
        }
    }.flowOn(Dispatchers.IO)
}
