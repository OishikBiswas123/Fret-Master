package com.fretmaster.data.repository

import android.os.SystemClock

/** Maps a navigation route to a practice-log label. Null means "not tracked". */
fun practiceToolForRoute(route: String?): String? = when (route?.substringBefore("?")) {
    "transposer" -> "Transposer"
    "songbook" -> "Songbook"
    "tuner" -> "Tuner"
    "scale_finder" -> "Scale Finder"
    "metronome" -> "Metronome"
    "drum_machine" -> "Drum Machine"
    "riff_recorder" -> "Riff Recorder"
    "slow_downer" -> "Slow Downer"
    "fretboard_map" -> "Fretboard Map"
    "chord_finder" -> "Chord Finder"
    "ear_training" -> "Ear Training"
    "learner" -> "Chord Lessons"
    "circle_of_fifths" -> "Circle of Fifths"
    else -> null
}

/**
 * Turns screen visits into practice sessions. A visit only counts once it
 * passes [MIN_SESSION_MS], so opening a tool and immediately backing out does
 * not pad the log.
 */
class PracticeTracker(private val store: PracticeLogStore) {

    private var tool: String? = null
    private var startedAt = 0L

    fun enter(route: String?) {
        commit()
        val label = practiceToolForRoute(route) ?: return
        tool = label
        startedAt = SystemClock.elapsedRealtime()
    }

    fun commit() {
        val label = tool ?: return
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        tool = null
        startedAt = 0L
        if (elapsed < MIN_SESSION_MS) return
        store.append(
            PracticeSession(
                tool = label,
                startedAt = System.currentTimeMillis() - elapsed,
                durationMs = elapsed,
            )
        )
    }

    private companion object {
        const val MIN_SESSION_MS = 30_000L
    }
}
