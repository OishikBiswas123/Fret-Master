package com.fretmaster.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WavCodecTest {

    @Test
    fun `header describes a sixteen bit mono pcm file`() {
        val dataBytes = 123_456
        val header = WavCodec.header(dataBytes.toLong())
        val buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)

        assertEquals(WavCodec.HEADER_BYTES, header.size)
        assertEquals("RIFF", String(header, 0, 4, Charsets.US_ASCII))
        assertEquals(36 + dataBytes, buffer.getInt(4))
        assertEquals("WAVE", String(header, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(header, 12, 4, Charsets.US_ASCII))
        assertEquals(1, buffer.getShort(20).toInt()) // PCM
        assertEquals(1, buffer.getShort(22).toInt()) // mono
        assertEquals(WavCodec.SAMPLE_RATE, buffer.getInt(24))
        assertEquals(WavCodec.SAMPLE_RATE * 2, buffer.getInt(28))
        assertEquals(2, buffer.getShort(32).toInt())
        assertEquals(16, buffer.getShort(34).toInt())
        assertEquals("data", String(header, 36, 4, Charsets.US_ASCII))
        assertEquals(dataBytes, buffer.getInt(40))
    }

    @Test
    fun `duration is read from a full second of audio`() {
        val dataBytes = WavCodec.SAMPLE_RATE * 2
        val file = File.createTempFile("fretmaster-riff", ".wav").apply { deleteOnExit() }
        file.writeBytes(WavCodec.header(dataBytes.toLong()) + ByteArray(dataBytes))

        assertEquals(1000L, WavCodec.durationMsOf(file))
    }

    @Test
    fun `a missing or malformed file reports zero duration`() {
        val file = File.createTempFile("fretmaster-broken", ".wav").apply { deleteOnExit() }
        file.writeBytes(ByteArray(20))

        assertEquals(0L, WavCodec.durationMsOf(file))
        assertTrue(WavCodec.durationMsOf(File(file.parentFile, "does-not-exist.wav")) == 0L)
    }

    @Test
    fun `durations format as minutes and seconds`() {
        assertEquals("0:00", WavCodec.formatDuration(0))
        assertEquals("0:09", WavCodec.formatDuration(9_400))
        assertEquals("1:05", WavCodec.formatDuration(65_000))
        assertEquals("5:00", WavCodec.formatDuration(300_000))
    }
}
