package com.fretmaster.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal 16-bit mono WAV support for the riff recorder. The recorder writes a
 * placeholder header, streams PCM, then patches the two size fields at the end.
 */
object WavCodec {

    const val SAMPLE_RATE = 44100
    const val CHANNELS = 1
    const val BITS_PER_SAMPLE = 16
    const val HEADER_BYTES = 44

    fun header(dataBytes: Long): ByteArray {
        val dataSize = dataBytes.coerceIn(0L, Int.MAX_VALUE.toLong() - HEADER_BYTES).toInt()
        val buffer = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1) // PCM
        buffer.putShort(CHANNELS.toShort())
        buffer.putInt(SAMPLE_RATE)
        buffer.putInt(SAMPLE_RATE * CHANNELS * BITS_PER_SAMPLE / 8)
        buffer.putShort((CHANNELS * BITS_PER_SAMPLE / 8).toShort())
        buffer.putShort(BITS_PER_SAMPLE.toShort())
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        return buffer.array()
    }

    /** Reads the duration from a recorded WAV without loading its audio. */
    fun durationMsOf(file: File): Long = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val length = raf.length()
            if (length < HEADER_BYTES) return@use 0L

            val riff = ByteArray(12)
            raf.readFully(riff)
            if (String(riff, 0, 4, Charsets.US_ASCII) != "RIFF") return@use 0L
            if (String(riff, 8, 4, Charsets.US_ASCII) != "WAVE") return@use 0L

            var position = 12L
            var byteRate = SAMPLE_RATE * CHANNELS * BITS_PER_SAMPLE / 8
            val chunk = ByteArray(8)

            while (position + 8 <= length) {
                raf.seek(position)
                raf.readFully(chunk)
                val id = String(chunk, 0, 4, Charsets.US_ASCII)
                val size = ByteBuffer.wrap(chunk, 4, 4)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .int
                if (size < 0) return@use 0L

                if (id == "fmt " && size >= 16) {
                    val fmt = ByteArray(16)
                    raf.readFully(fmt)
                    val parsed = ByteBuffer.wrap(fmt)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .getInt(8)
                    if (parsed > 0) byteRate = parsed
                } else if (id == "data") {
                    val dataBytes = size.toLong().coerceAtMost(length - position - 8)
                    return@use if (byteRate > 0) dataBytes * 1000L / byteRate else 0L
                }

                position += 8L + size + (size and 1)
            }
            0L
        }
    }.getOrDefault(0L)

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
    }
}
