package com.fretmaster.music

import com.fretmaster.data.repository.PracticeSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class PracticeStatsTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private val now: Instant = Instant.parse("2026-03-15T12:00:00Z")
    private val today: LocalDate = LocalDate.of(2026, 3, 15)

    private fun at(daysAgo: Long, hours: Int = 10): Long =
        today.minusDays(daysAgo)
            .atTime(hours, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    @Test
    fun `no sessions produces empty but complete stats`() {
        val stats = computePracticeStats(emptyList(), now, zone)
        assertFalse(stats.hasPractice)
        assertEquals(0, stats.streakDays)
        assertEquals(7, stats.days.size)
        assertEquals(today, stats.days.last().date)
        assertTrue(stats.tools.isEmpty())
    }

    @Test
    fun `short sessions are counted by whole minutes`() {
        val stats = computePracticeStats(
            listOf(
                PracticeSession("Tuner", at(0), 90_000),
                PracticeSession("Tuner", at(0), 30_000),
                PracticeSession("Scale Finder", at(0), 59_000),
            ),
            now,
            zone,
        )
        assertEquals(2, stats.totalMinutes)
        assertEquals(2, stats.weekMinutes)
        assertEquals(listOf(ToolPractice("Tuner", 2)), stats.tools)
    }

    @Test
    fun `a streak counts consecutive days including today`() {
        val stats = computePracticeStats(
            listOf(
                PracticeSession("Tuner", at(0), 120_000),
                PracticeSession("Tuner", at(1), 120_000),
                PracticeSession("Tuner", at(2), 120_000),
            ),
            now,
            zone,
        )
        assertEquals(3, stats.streakDays)
        assertEquals(6, stats.weekMinutes)
    }

    @Test
    fun `a streak survives a day that has not been practised yet`() {
        val stats = computePracticeStats(
            listOf(
                PracticeSession("Tuner", at(1), 60_000),
                PracticeSession("Tuner", at(2), 60_000),
            ),
            now,
            zone,
        )
        assertEquals(2, stats.streakDays)
    }

    @Test
    fun `a missed day breaks the streak before it`() {
        val stats = computePracticeStats(
            listOf(
                PracticeSession("Tuner", at(0), 60_000),
                PracticeSession("Tuner", at(2), 60_000),
            ),
            now,
            zone,
        )
        assertEquals(1, stats.streakDays)
    }

    @Test
    fun `tools are ranked by time spent`() {
        val stats = computePracticeStats(
            listOf(
                PracticeSession("Metronome", at(0), 60_000),
                PracticeSession("Riff Recorder", at(0), 300_000),
                PracticeSession("Metronome", at(1), 120_000),
            ),
            now,
            zone,
        )
        assertEquals(
            listOf(
                ToolPractice("Riff Recorder", 5),
                ToolPractice("Metronome", 3),
            ),
            stats.tools,
        )
    }

    @Test
    fun `the week window only includes the last seven days`() {
        val stats = computePracticeStats(
            listOf(
                PracticeSession("Tuner", at(0), 60_000),
                PracticeSession("Tuner", at(6), 60_000),
                PracticeSession("Tuner", at(7), 600_000),
            ),
            now,
            zone,
        )
        assertEquals(2, stats.weekMinutes)
        assertEquals(12, stats.totalMinutes)
    }
}
