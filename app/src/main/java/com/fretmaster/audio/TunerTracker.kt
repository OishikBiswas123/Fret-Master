package com.fretmaster.audio

import com.fretmaster.data.model.GUITAR_STRINGS
import com.fretmaster.data.model.GuitarStringDef
import kotlin.math.abs

/**
 * Turns a stream of raw pitch detections into the reading shown by the tuner.
 *
 * Keeping the locking, smoothing and tuned-string bookkeeping here (free of
 * Android and Compose) makes the interesting behaviour unit-testable without a
 * microphone.
 */
class TunerTracker {

    private var lockedString: GuitarStringDef? = null
    private var pendingString: GuitarStringDef? = null
    private var pendingVotes = 0
    private var switchString: GuitarStringDef? = null
    private var switchVotes = 0

    private val rawHistory = ArrayDeque<Float>(MEDIAN_WINDOW)
    private var smoothedCents: Float? = null
    private var historyLabel: String? = null

    private val tunedStrings = linkedSetOf<String>()
    private var inTuneVotes = 0
    private var silentFrames = 0

    @Synchronized
    fun reset() {
        lockedString = null
        pendingString = null
        pendingVotes = 0
        switchString = null
        switchVotes = 0
        rawHistory.clear()
        smoothedCents = null
        historyLabel = null
        inTuneVotes = 0
        silentFrames = 0
    }

    @Synchronized
    fun resetTuned() {
        tunedStrings.clear()
    }

    @Synchronized
    fun tunedStrings(): Set<String> = tunedStrings.toSet()

    /**
     * Advances the silence counter. Returns true once the reading is old enough
     * that the screen should stop showing it as live.
     */
    @Synchronized
    fun onSilence(): Boolean {
        silentFrames++
        if (silentFrames >= STALE_FRAMES) {
            smoothedCents = null
            rawHistory.clear()
            // Hold the lock through short gaps, release it after a real pause.
            if (silentFrames >= LOCK_EXPIRY_FRAMES) lockedString = null
            return true
        }
        return false
    }

    @Synchronized
    fun onPitch(
        frequency: Float,
        strings: List<GuitarStringDef> = GUITAR_STRINGS,
        a4: Float = 440f,
        manualTarget: GuitarStringDef? = null,
    ): TunerReading? {
        if (strings.isEmpty()) return null
        silentFrames = 0

        val fundamental = foldHarmonic(frequency, strings, a4)
        val target = resolveTarget(fundamental, strings, a4, manualTarget) ?: return null
        val rawCents = PitchDetector.centsOff(fundamental, target.midi, a4)

        if (historyLabel != target.label) {
            rawHistory.clear()
            smoothedCents = null
            historyLabel = target.label
            inTuneVotes = 0
        }

        rawHistory.addLast(rawCents)
        if (rawHistory.size > MEDIAN_WINDOW) rawHistory.removeFirst()
        val median = median(rawHistory)
        val previous = smoothedCents
        smoothedCents = if (previous == null) median else previous + SMOOTHING_ALPHA * (median - previous)

        val smoothed = smoothedCents!!
        val cents = smoothed.coerceIn(-50f, 50f)
        // Only let a reading change the checklist when it still plausibly is
        // this string. During a string hand-off the old target can be hundreds
        // of cents away, which must not un-tick it.
        if (abs(smoothed) <= UNTUNE_TRACK_LIMIT_CENTS) {
            updateTuned(target, cents)
        }

        return computeTunerReading(
            frequency = fundamental,
            targetString = target,
            centsOverride = cents,
            a4 = a4,
            strings = strings,
        )
    }

    private fun resolveTarget(
        frequency: Float,
        strings: List<GuitarStringDef>,
        a4: Float,
        manualTarget: GuitarStringDef?,
    ): GuitarStringDef? {
        if (manualTarget != null) {
            lockedString = manualTarget
            pendingString = null
            pendingVotes = 0
            return manualTarget
        }

        val nearest = resolveNearestString(frequency, strings, a4)
        val locked = lockedString
        if (locked == null) {
            if (pendingString?.label == nearest.label) {
                pendingVotes++
            } else {
                pendingString = nearest
                pendingVotes = 1
            }
            if (pendingVotes >= LOCK_VOTES) {
                lockedString = nearest
                pendingString = null
                pendingVotes = 0
            }
            return lockedString ?: nearest
        }

        val lockedCents = PitchDetector.centsOff(frequency, locked.midi, a4)
        if (abs(lockedCents) <= LOCK_RANGE_CENTS) {
            switchString = null
            switchVotes = 0
            return locked
        }

        if (nearest.label == locked.label) return locked

        if (switchString?.label == nearest.label) {
            switchVotes++
        } else {
            switchString = nearest
            switchVotes = 1
        }
        if (switchVotes >= SWITCH_VOTES) {
            lockedString = nearest
            switchString = null
            switchVotes = 0
            return nearest
        }
        return locked
    }

    /**
     * A plucked string's harmonics can be louder than its fundamental. If the
     * direct reading lands on no string but half or a third of it lands exactly
     * on one, the detector almost certainly caught an overtone.
     */
    private fun foldHarmonic(frequency: Float, strings: List<GuitarStringDef>, a4: Float): Float {
        val direct = nearestCents(frequency, strings, a4)
        if (abs(direct) <= HARMONIC_DIRECT_CENTS) return frequency
        for (harmonic in 2..4) {
            val candidate = frequency / harmonic
            val cents = nearestCents(candidate, strings, a4)
            if (abs(cents) < HARMONIC_FOLD_CENTS && abs(cents) + 20f < abs(direct)) {
                return candidate
            }
        }
        return frequency
    }

    private fun nearestCents(frequency: Float, strings: List<GuitarStringDef>, a4: Float): Float {
        var bestAbs = Float.MAX_VALUE
        var best = 0f
        for (string in strings) {
            val cents = PitchDetector.centsOff(frequency, string.midi, a4)
            val magnitude = abs(cents)
            if (magnitude < bestAbs) {
                bestAbs = magnitude
                best = cents
            }
        }
        return best
    }

    private fun updateTuned(target: GuitarStringDef, cents: Float) {
        val magnitude = abs(cents)
        when {
            magnitude <= IN_TUNE_CENTS -> {
                inTuneVotes++
                if (inTuneVotes >= IN_TUNE_VOTES) tunedStrings.add(target.label)
            }
            magnitude > UNTUNE_CENTS -> {
                inTuneVotes = 0
                tunedStrings.remove(target.label)
            }
            else -> inTuneVotes = 0
        }
    }

    private fun median(values: ArrayDeque<Float>): Float {
        val sorted = values.sorted()
        return if (sorted.size % 2 == 0) {
            (sorted[sorted.size / 2] + sorted[sorted.size / 2 - 1]) / 2f
        } else {
            sorted[sorted.size / 2]
        }
    }

    private companion object {
        const val MEDIAN_WINDOW = 3
        const val SMOOTHING_ALPHA = 0.55f
        const val IN_TUNE_CENTS = 3f
        const val IN_TUNE_VOTES = 2
        const val UNTUNE_CENTS = 8f
        const val LOCK_VOTES = 2
        const val SWITCH_VOTES = 3
        const val LOCK_RANGE_CENTS = 150f
        const val HARMONIC_DIRECT_CENTS = 35f
        const val HARMONIC_FOLD_CENTS = 20f
        const val UNTUNE_TRACK_LIMIT_CENTS = 150f
        const val STALE_FRAMES = 8
        const val LOCK_EXPIRY_FRAMES = 24
    }
}
