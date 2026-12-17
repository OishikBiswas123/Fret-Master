package com.fretmaster.music

import kotlin.math.pow

const val MIN_PRACTICE_SPEED = 0.5f
const val MAX_PRACTICE_SPEED = 2.0f

const val MIN_PITCH_SEMITONES = -12
const val MAX_PITCH_SEMITONES = 12

/** Snaps an arbitrary slider value into the supported tempo range. */
fun sanitizePracticeSpeed(value: Float): Float =
    value.coerceIn(MIN_PRACTICE_SPEED, MAX_PRACTICE_SPEED)

/** Clamps a requested pitch shift to a full octave either way. */
fun sanitizePitchSemitones(value: Int): Int =
    value.coerceIn(MIN_PITCH_SEMITONES, MAX_PITCH_SEMITONES)

/**
 * Converts a semitone offset into the playback pitch factor MediaPlayer expects.
 * One octave up doubles the frequency, one octave down halves it.
 */
fun pitchFactorForSemitones(semitones: Int): Float {
    val clamped = sanitizePitchSemitones(semitones)
    return 2.0.pow(clamped / 12.0).toFloat()
}

/** Formats a pitch shift the way a musician reads it: 0 st, +3 st, -5 st. */
fun formatPitchSemitones(semitones: Int): String {
    val clamped = sanitizePitchSemitones(semitones)
    return when {
        clamped > 0 -> "+$clamped st"
        else -> "$clamped st"
    }
}

/** Compact label for the quick pitch chips: 0, +2, -5. */
fun formatPitchChip(semitones: Int): String {
    val clamped = sanitizePitchSemitones(semitones)
    return if (clamped > 0) "+$clamped" else "$clamped"
}

/**
 * Formats a playback speed the way players usually show it: 0.75×, 0.9×, 1×.
 * The speed is clamped first, so malformed input can never render nonsense.
 */
fun formatPracticeSpeed(value: Float): String {
    val clamped = sanitizePracticeSpeed(value)
    val hundredths = Math.round(clamped * 100.0).toInt()
    if (hundredths % 100 == 0) return "${hundredths / 100}×"
    val text = if (hundredths % 10 == 0) {
        String.format(java.util.Locale.US, "%.1f", hundredths / 100.0)
    } else {
        String.format(java.util.Locale.US, "%.2f", hundredths / 100.0)
    }
    return "$text×"
}
