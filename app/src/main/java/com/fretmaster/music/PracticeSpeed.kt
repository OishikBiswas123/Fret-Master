package com.fretmaster.music

const val MIN_PRACTICE_SPEED = 0.5f
const val MAX_PRACTICE_SPEED = 1.0f

/** Snaps an arbitrary slider value into the supported slow-down range. */
fun sanitizePracticeSpeed(value: Float): Float =
    value.coerceIn(MIN_PRACTICE_SPEED, MAX_PRACTICE_SPEED)

/**
 * Formats a playback speed the way players usually show it: 0.75×, 0.9×, 1×.
 * The speed is clamped first, so malformed input can never render nonsense.
 */
fun formatPracticeSpeed(value: Float): String {
    val clamped = sanitizePracticeSpeed(value)
    val hundredths = Math.round(clamped * 100.0).toInt()
    if (hundredths == 100) return "1×"
    val text = if (hundredths % 10 == 0) {
        String.format(java.util.Locale.US, "%.1f", hundredths / 100.0)
    } else {
        String.format(java.util.Locale.US, "%.2f", hundredths / 100.0)
    }
    return "$text×"
}
