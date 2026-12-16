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

    // ---------------------------------------------------------------------
    // Take processing. Recorder files always use the 44-byte header above,
    // so the sample area starts at a fixed offset.
    // ---------------------------------------------------------------------

    /** Number of PCM bytes stored after the header. */
    fun dataBytesOf(file: File): Long =
        (file.length() - HEADER_BYTES).coerceAtLeast(0L)

    /** Reads up to [maxSamples] mono samples for analysis. */
    fun readSamples(file: File, maxSamples: Int = Int.MAX_VALUE): ShortArray {
        val available = (dataBytesOf(file) / 2).coerceAtMost(maxSamples.toLong()).toInt()
        if (available <= 0) return ShortArray(0)
        val samples = ShortArray(available)
        runCatching {
            RandomAccessFile(file, "r").use { raf ->
                raf.seek(HEADER_BYTES.toLong())
                val bytes = ByteArray(available * 2)
                raf.readFully(bytes)
                val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                for (index in 0 until available) {
                    samples[index] = buffer.short
                }
            }
        }
        return samples
    }

    /**
     * Removes silence from both ends of a take, keeping a short pad so the
     * attack is never clipped. Returns true when the file changed.
     */
    fun trimSilence(
        file: File,
        thresholdDb: Float = -42f,
        paddingMs: Int = 80,
    ): Boolean {
        val totalSamples = (dataBytesOf(file) / 2).toInt()
        if (totalSamples <= 0) return false

        val threshold = (32768.0 * Math.pow(10.0, thresholdDb / 20.0)).toInt()
        val chunk = ShortArray(16_384)
        var first = -1
        var last = -1

        runCatching {
            RandomAccessFile(file, "r").use { raf ->
                raf.seek(HEADER_BYTES.toLong())
                val bytes = ByteArray(chunk.size * 2)
                var sampleIndex = 0
                while (sampleIndex < totalSamples) {
                    val toRead = minOf(chunk.size, totalSamples - sampleIndex)
                    raf.readFully(bytes, 0, toRead * 2)
                    val buffer = ByteBuffer.wrap(bytes, 0, toRead * 2)
                        .order(ByteOrder.LITTLE_ENDIAN)
                    for (index in 0 until toRead) {
                        val value = buffer.short.toInt()
                        if (value > threshold || value < -threshold) {
                            if (first < 0) first = sampleIndex + index
                            last = sampleIndex + index
                        }
                    }
                    sampleIndex += toRead
                }
            }
        }.getOrElse { return false }

        if (first < 0 || last < 0) return false

        val pad = (SAMPLE_RATE * paddingMs / 1000)
        val start = (first - pad).coerceAtLeast(0)
        val end = (last + pad).coerceAtMost(totalSamples - 1)
        if (start == 0 && end == totalSamples - 1) return false

        val keep = end - start + 1
        val temp = File(file.parentFile, file.name + ".trim")
        val copied = runCatching {
            RandomAccessFile(file, "r").use { source ->
                RandomAccessFile(temp, "rw").use { target ->
                    target.setLength(0)
                    target.write(header(keep.toLong() * 2))
                    source.seek(HEADER_BYTES + start.toLong() * 2)
                    val buffer = ByteArray(32_768)
                    var remaining = keep.toLong() * 2
                    while (remaining > 0) {
                        val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                        source.readFully(buffer, 0, toRead)
                        target.write(buffer, 0, toRead)
                        remaining -= toRead
                    }
                }
            }
            true
        }.getOrDefault(false)

        if (!copied) {
            temp.delete()
            return false
        }
        return file.delete() && temp.renameTo(file)
    }

    /**
     * Adds a rendered drum track to a take. [offsetSamples] shifts the overlay
     * to line up with the recording start; [gain] keeps the groove under the
     * guitar. Samples are clamped so the mix never wraps around.
     */
    fun mixIn(
        file: File,
        overlay: ShortArray,
        offsetSamples: Int,
        gain: Float,
    ): Boolean {
        if (overlay.isEmpty()) return false
        val totalSamples = (dataBytesOf(file) / 2).toInt()
        if (totalSamples <= 0) return false

        return runCatching {
            RandomAccessFile(file, "rw").use { raf ->
                raf.seek(HEADER_BYTES.toLong())
                val chunk = ByteArray(32_768)
                var index = 0
                var mixedAny = false
                while (index < totalSamples) {
                    val toRead = minOf(chunk.size / 2, totalSamples - index)
                    raf.seek(HEADER_BYTES + index.toLong() * 2)
                    raf.readFully(chunk, 0, toRead * 2)
                    val buffer = ByteBuffer.wrap(chunk, 0, toRead * 2)
                        .order(ByteOrder.LITTLE_ENDIAN)
                    for (i in 0 until toRead) {
                        val outputIndex = index + i
                        val overlayIndex = outputIndex - offsetSamples
                        if (overlayIndex < 0 || overlayIndex >= overlay.size) continue
                        val mixed = buffer.getShort(i * 2).toInt() +
                            (overlay[overlayIndex] * gain).toInt()
                        buffer.putShort(
                            i * 2,
                            mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                .toShort(),
                        )
                    }
                    raf.seek(HEADER_BYTES + index.toLong() * 2)
                    raf.write(chunk, 0, toRead * 2)
                    if (!mixedAny) mixedAny = true
                    index += toRead
                }
                mixedAny
            }
        }.getOrDefault(false)
    }
}
