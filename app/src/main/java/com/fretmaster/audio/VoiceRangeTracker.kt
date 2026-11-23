package com.fretmaster.audio

import kotlin.math.roundToInt

/**
 * Collects the pitch frames of a voice scan and reports the lowest and highest
 * notes that were actually heard, plus the comfortable range where the singer
 * spent most of their time.
 *
 * A voice scan does not need a perfectly held note: humming a melody is enough.
 * Every frame is counted, notes must be held for a few frames to count (which
 * rejects one-off octave glitches), and the scan ends when the singer stops,
 * when the listening cap is reached, or when the player taps Finish.
 */
class VoiceRangeTracker(
    private val minListenMs: Long = 900L,
    private val silenceFinishMs: Long = 2200L,
    private val maxListenMs: Long = 20_000L,
    private val minFramesPerNote: Int = 3,
    private val warmupMs: Long = 120L,
    private val comfortTrim: Float = 0.10f,
) {

    sealed interface Finish {
        data class Range(
            val lowMidi: Int,
            val highMidi: Int,
            val comfortableLowMidi: Int,
            val comfortableHighMidi: Int,
            /** Time between the first and the last heard pitch frame. */
            val voicedMs: Long,
        ) : Finish
        data object NoVoice : Finish
    }

    data class Snapshot(
        val currentMidi: Int?,
        val lowMidi: Int?,
        val highMidi: Int?,
        val elapsedMs: Long,
        val sampleCount: Int,
    ) {
        val hasVoice: Boolean get() = sampleCount > 0
    }

    private val framesByNote = HashMap<Int, Int>()
    private var sampleCount = 0
    private var startMs = 0L
    private var firstVoiceMs = 0L
    private var lastVoiceMs = 0L
    private var currentMidi: Int? = null

    fun start(nowMs: Long) {
        framesByNote.clear()
        sampleCount = 0
        startMs = nowMs
        firstVoiceMs = 0L
        lastVoiceMs = nowMs
        currentMidi = null
    }

    /** Records one detected pitch frame. */
    fun onPitch(midi: Double, nowMs: Long) {
        if (nowMs - startMs < warmupMs) return
        val rounded = midi.roundToInt().coerceIn(MIN_MIDI, MAX_MIDI)
        framesByNote[rounded] = (framesByNote[rounded] ?: 0) + 1
        if (sampleCount == 0) firstVoiceMs = nowMs
        sampleCount++
        lastVoiceMs = nowMs
        currentMidi = rounded
    }

    /**
     * Call on every audio frame (even silent ones). Returns a finish result once
     * the scan should stop, or null while it should keep listening.
     */
    fun tick(nowMs: Long): Finish? {
        val elapsed = nowMs - startMs
        if (sampleCount == 0) {
            return if (elapsed >= maxListenMs) Finish.NoVoice else null
        }
        val range = finishRange() ?: return null
        if (elapsed >= maxListenMs) return range
        if (elapsed >= minListenMs && nowMs - lastVoiceMs >= silenceFinishMs) return range
        return null
    }

    /** The player tapped Finish; use whatever was heard, even a short blip. */
    fun finish(): Finish = finishRange() ?: Finish.NoVoice

    fun snapshot(nowMs: Long): Snapshot {
        val live = countedRange(minFramesPerNote)
        return Snapshot(
            currentMidi = currentMidi,
            lowMidi = live?.first,
            highMidi = live?.second,
            elapsedMs = (nowMs - startMs).coerceAtLeast(0L),
            sampleCount = sampleCount,
        )
    }

    /**
     * The notes in the middle of the sung time: [comfortTrim] of the frames is
     * trimmed from each end of the pitch distribution, so a strained edge note
     * or a brief glitch does not define the comfortable range.
     */
    fun comfortableRange(): Pair<Int, Int>? {
        if (sampleCount == 0 || framesByNote.isEmpty()) return null
        // Ignore one-frame notes as well, so a stray glitch cannot widen the
        // comfortable range when the whole sample is short.
        val stable = framesByNote.filterValues { it >= minFramesPerNote }
        val notes = (if (stable.isEmpty()) framesByNote else stable).entries.sortedBy { it.key }
        val trim = (notes.sumOf { it.value } * comfortTrim).toInt()

        var acc = 0
        var low = notes.first().key
        for ((midi, frames) in notes) {
            acc += frames
            if (acc > trim) {
                low = midi
                break
            }
        }

        acc = 0
        var high = notes.last().key
        for (index in notes.indices.reversed()) {
            acc += notes[index].value
            if (acc > trim) {
                high = notes[index].key
                break
            }
        }
        return low to high
    }

    /** Notes below [minFrames] are treated as detector glitches for the finish. */
    private fun finishRange(): Finish.Range? {
        val full = countedRange(minFramesPerNote) ?: countedRange(1) ?: return null
        val comfortable = comfortableRange() ?: full
        return Finish.Range(
            lowMidi = full.first,
            highMidi = full.second,
            comfortableLowMidi = comfortable.first,
            comfortableHighMidi = comfortable.second,
            voicedMs = (lastVoiceMs - firstVoiceMs).coerceAtLeast(0L),
        )
    }

    private fun countedRange(minFrames: Int): Pair<Int, Int>? {
        var low: Int? = null
        var high: Int? = null
        for ((midi, frames) in framesByNote) {
            if (frames < minFrames) continue
            if (low == null || midi < low) low = midi
            if (high == null || midi > high) high = midi
        }
        return if (low != null && high != null) low to high else null
    }

    private companion object {
        const val MIN_MIDI = 24
        const val MAX_MIDI = 96
    }
}
