package com.fretmaster.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WavCodecProcessingTest {

    private fun writeTake(samples: ShortArray): File {
        val file = File.createTempFile("fretmaster-take", ".wav").apply { deleteOnExit() }
        val bytes = ByteArray(samples.size * 2)
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { buffer.putShort(it) }
        file.writeBytes(WavCodec.header(bytes.size.toLong()) + bytes)
        return file
    }

    @Test
    fun `samples round trip through the data area`() {
        val samples = shortArrayOf(0, 1, -1, 12_000, -12_000, Short.MAX_VALUE)
        val file = writeTake(samples)

        assertArrayEquals(samples, WavCodec.readSamples(file))
        assertEquals(samples.size * 2L, WavCodec.dataBytesOf(file))
    }

    @Test
    fun `reading a slice stops at the maximum sample count`() {
        val samples = ShortArray(1_000) { (it % 100).toShort() }
        val file = writeTake(samples)

        val read = WavCodec.readSamples(file, maxSamples = 250)
        assertEquals(250, read.size)
        assertArrayEquals(samples.copyOfRange(0, 250), read)
    }

    @Test
    fun `trim removes leading and trailing silence with pad`() {
        val quiet = ShortArray(WavCodec.SAMPLE_RATE) { 0 }
        val loud = ShortArray(4_410) { 12_000 }
        val file = writeTake(quiet + loud + quiet)

        val before = WavCodec.durationMsOf(file)
        assertTrue(WavCodec.trimSilence(file, paddingMs = 80))
        val after = WavCodec.durationMsOf(file)

        assertTrue(after < before / 2)
        // 100 ms of audio plus 80 ms of pad at each end.
        assertTrue("unexpected length $after", after in 240..280)
        val samples = WavCodec.readSamples(file)
        assertTrue(samples.any { it.toInt() != 0 })
    }

    @Test
    fun `trim leaves a take with no silence untouched`() {
        val file = writeTake(ShortArray(2_000) { 6_000 })
        assertFalse(WavCodec.trimSilence(file))
        assertEquals(2_000, WavCodec.readSamples(file).size)
    }

    @Test
    fun `mix adds the overlay at the requested offset`() {
        val base = ShortArray(1_000) { 3_000 }
        val overlay = ShortArray(500) { 1_000 }
        val file = writeTake(base)

        assertTrue(WavCodec.mixIn(file, overlay, offsetSamples = 200, gain = 1f))
        val mixed = WavCodec.readSamples(file)

        assertArrayEquals(ShortArray(200) { 3_000 }, mixed.copyOfRange(0, 200))
        assertArrayEquals(ShortArray(500) { 4_000 }, mixed.copyOfRange(200, 700))
        assertArrayEquals(ShortArray(300) { 3_000 }, mixed.copyOfRange(700, 1_000))
    }

    @Test
    fun `mix clamps instead of wrapping around`() {
        val base = ShortArray(100) { 32_000 }
        val overlay = ShortArray(100) { 32_000 }
        val file = writeTake(base)

        assertTrue(WavCodec.mixIn(file, overlay, offsetSamples = 0, gain = 1f))
        val mixed = WavCodec.readSamples(file)
        assertTrue(mixed.all { it == Short.MAX_VALUE })
    }

    @Test
    fun `an empty overlay is a no-op`() {
        val file = writeTake(ShortArray(100) { 1_000 })
        assertFalse(WavCodec.mixIn(file, ShortArray(0), offsetSamples = 0, gain = 1f))
    }
}
