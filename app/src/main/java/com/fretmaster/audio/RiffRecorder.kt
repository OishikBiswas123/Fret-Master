package com.fretmaster.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.sqrt

/**
 * Records 16-bit mono WAV takes from the microphone.
 *
 * The audio file is written on an IO coroutine so the UI only has to show the
 * level meter and the elapsed time. [stopAndWait] returns the number of PCM
 * bytes captured, which lets the caller discard accidental taps.
 */
class RiffRecorder {

    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level.asStateFlow()

    private var recordingJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var dataBytes = 0L

    @Volatile
    private var stopRequested = false

    val isRecording: Boolean
        get() = recordingJob != null

    fun start(file: File, scope: CoroutineScope): Boolean {
        if (recordingJob != null) return false

        val minBuffer = AudioRecord.getMinBufferSize(
            WavCodec.SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer <= 0) return false

        val record = try {
            AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(WavCodec.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuffer, FRAME_SAMPLES * 2 * 2))
                .build()
        } catch (_: Exception) {
            return false
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return false
        }

        val output = try {
            file.parentFile?.mkdirs()
            RandomAccessFile(file, "rw").apply {
                setLength(0)
                write(WavCodec.header(0))
            }
        } catch (_: Exception) {
            record.release()
            return false
        }

        audioRecord = record
        stopRequested = false
        dataBytes = 0L

        val job = scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
            val buffer = ShortArray(FRAME_SAMPLES)
            val bytes = ByteArray(FRAME_SAMPLES * 2)
            try {
                record.startRecording()
                while (!stopRequested && isActive) {
                    val read = record.read(buffer, 0, buffer.size)
                    if (read <= 0) {
                        if (read == AudioRecord.ERROR_INVALID_OPERATION || read == AudioRecord.ERROR_BAD_VALUE) {
                            break
                        }
                        continue
                    }

                    var offset = 0
                    var sumSquares = 0.0
                    for (index in 0 until read) {
                        val sample = buffer[index].toInt()
                        bytes[offset++] = (sample and 0xFF).toByte()
                        bytes[offset++] = ((sample shr 8) and 0xFF).toByte()
                        val normalized = sample / 32768.0
                        sumSquares += normalized * normalized
                    }
                    output.write(bytes, 0, read * 2)
                    dataBytes += read * 2L

                    val rms = sqrt(sumSquares / read)
                    val target = (rms * METER_GAIN).coerceIn(0.0, 1.0).toFloat()
                    val previous = _level.value
                    _level.value = if (target > previous) target else previous * 0.72f + target * 0.28f
                }
            } catch (_: Exception) {
            } finally {
                runCatching { record.stop() }
                runCatching { record.release() }
                audioRecord = null
                runCatching {
                    output.seek(0)
                    output.setLength(WavCodec.HEADER_BYTES + dataBytes)
                    output.write(WavCodec.header(dataBytes))
                }
                runCatching { output.close() }
                _level.value = 0f
                recordingJob = null
            }
        }
        recordingJob = job
        job.start()
        return true
    }

    /** Requests a stop and waits for the header to be patched. */
    suspend fun stopAndWait(): Long {
        stopRequested = true
        recordingJob?.join()
        return dataBytes
    }

    fun release() {
        stopRequested = true
        runCatching { audioRecord?.stop() }
        recordingJob?.cancel()
        recordingJob = null
        _level.value = 0f
    }

    private companion object {
        const val FRAME_SAMPLES = 1024
        const val METER_GAIN = 9.0
    }
}
