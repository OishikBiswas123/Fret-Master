package com.fretmaster.music

import com.fretmaster.data.repository.PracticeSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class PracticeDay(
    val date: LocalDate,
    val minutes: Int,
)

data class ToolPractice(
    val tool: String,
    val minutes: Int,
)

data class PracticeStats(
    val streakDays: Int = 0,
    val weekMinutes: Int = 0,
    val totalMinutes: Int = 0,
    val days: List<PracticeDay> = emptyList(),
    val tools: List<ToolPractice> = emptyList(),
) {
    val hasPractice: Boolean get() = totalMinutes > 0
}

/**
 * Aggregates the practice log into the numbers shown on the home card and the
 * Progress screen. Pure Kotlin so the streak rules can be unit tested.
 */
fun computePracticeStats(
    sessions: List<PracticeSession>,
    now: Instant = Instant.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): PracticeStats {
    if (sessions.isEmpty()) {
        return PracticeStats(days = emptyDays(now, zone))
    }

    val byDay = HashMap<LocalDate, Long>()
    val byTool = HashMap<String, Long>()
    var total = 0L

    sessions.forEach { session ->
        if (session.durationMs <= 0L) return@forEach
        val day = Instant.ofEpochMilli(session.startedAt).atZone(zone).toLocalDate()
        byDay[day] = (byDay[day] ?: 0L) + session.durationMs
        byTool[session.tool] = (byTool[session.tool] ?: 0L) + session.durationMs
        total += session.durationMs
    }

    val today = now.atZone(zone).toLocalDate()
    val days = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        PracticeDay(date = date, minutes = minutesOf(byDay[date] ?: 0L))
    }

    // A streak survives a missed today until the day ends, so start counting
    // from today when it has practice, otherwise from yesterday.
    var cursor = if (byDay.containsKey(today)) today else today.minusDays(1)
    var streak = 0
    while (byDay.containsKey(cursor)) {
        streak++
        cursor = cursor.minusDays(1)
    }

    val tools = byTool.entries
        .map { ToolPractice(it.key, minutesOf(it.value)) }
        .filter { it.minutes > 0 }
        .sortedWith(compareByDescending<ToolPractice> { it.minutes }.thenBy { it.tool })

    return PracticeStats(
        streakDays = streak,
        weekMinutes = days.sumOf { it.minutes },
        totalMinutes = minutesOf(total),
        days = days,
        tools = tools,
    )
}

private fun minutesOf(milliseconds: Long): Int =
    (milliseconds / 60_000L).toInt()

private fun emptyDays(now: Instant, zone: ZoneId): List<PracticeDay> {
    val today = now.atZone(zone).toLocalDate()
    return (6 downTo 0).map { offset ->
        PracticeDay(today.minusDays(offset.toLong()), 0)
    }
}
