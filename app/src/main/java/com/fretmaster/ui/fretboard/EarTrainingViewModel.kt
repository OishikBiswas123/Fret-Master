package com.fretmaster.ui.fretboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fretmaster.audio.ChordPlayer
import com.fretmaster.audio.NotePlayer
import com.fretmaster.music.EAR_CHORD_QUALITIES
import com.fretmaster.music.EAR_INTERVALS
import com.fretmaster.music.EarChordQuality
import com.fretmaster.music.EarInterval
import com.fretmaster.music.FretPosition
import com.fretmaster.music.NOTE_NAMES
import com.fretmaster.music.STANDARD_GUITAR
import com.fretmaster.music.chordRootMidi
import com.fretmaster.music.intervalRootMidi
import com.fretmaster.music.midiAtPosition
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.random.Random

enum class EarMode(val title: String) {
    NOTE("Find the note"),
    INTERVAL("Intervals"),
    CHORD("Chord quality"),
}

enum class EarPhase { ASK, ANSWERED, FINISHED }

data class EarQuestion(
    val targetPitch: Int = 0,
    val rootMidi: Int = 48,
    val interval: EarInterval? = null,
    val chord: EarChordQuality? = null,
) {
    val answerLabel: String
        get() = when {
            interval != null -> interval.label
            chord != null -> chord.label
            else -> NOTE_NAMES[targetPitch.mod(12)]
        }
}

data class EarTrainingState(
    val mode: EarMode = EarMode.NOTE,
    val phase: EarPhase = EarPhase.ASK,
    val questionNumber: Int = 1,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val question: EarQuestion = EarQuestion(),
    val lastCorrect: Boolean? = null,
    val chosen: String? = null,
    val tapped: List<FretPosition> = emptyList(),
    val isPlaying: Boolean = false,
) {
    val targetNoteName: String get() = NOTE_NAMES[question.targetPitch.mod(12)]
}

/**
 * Runs a ten-question ear-training round. Playback lives in the ViewModel so
 * changing orientation never strands an AudioTrack; every new question starts
 * with its sound so the quiz is usable without pressing play first.
 */
class EarTrainingViewModel(
    private val notePlayer: NotePlayer,
    private val chordPlayer: ChordPlayer,
    private val random: Random,
) : ViewModel() {

    constructor() : this(NotePlayer(), ChordPlayer(), Random.Default)

    private val _state = MutableStateFlow(EarTrainingState())
    val state: StateFlow<EarTrainingState> = _state.asStateFlow()

    private var playbackJob: Job? = null
    private var playbackToken = 0

    init {
        newQuestion(EarMode.NOTE, previousKey = null)
    }

    fun setMode(mode: EarMode) {
        if (mode == _state.value.mode) return
        stopPlayback()
        _state.update {
            it.copy(
                mode = mode,
                phase = EarPhase.ASK,
                questionNumber = 1,
                correctCount = 0,
                streak = 0,
                bestStreak = 0,
                lastCorrect = null,
                chosen = null,
                tapped = emptyList(),
            )
        }
        newQuestion(mode, previousKey = null)
    }

    fun replay() {
        playQuestion()
    }

    fun submitChoice(label: String) {
        val current = _state.value
        if (current.phase != EarPhase.ASK || current.mode == EarMode.NOTE) return
        finishAnswer(current, correct = label == current.question.answerLabel, chosen = label)
    }

    fun submitNoteTap(string: Int, fret: Int) {
        val current = _state.value
        if (current.phase != EarPhase.ASK || current.mode != EarMode.NOTE) return
        if (string !in 0 until STANDARD_GUITAR.stringCount) return
        val pitch = midiAtPosition(STANDARD_GUITAR, string, fret).mod(12)
        finishAnswer(
            current,
            correct = pitch == current.question.targetPitch.mod(12),
            chosen = null,
            tap = FretPosition(string, fret),
        )
    }

    fun nextQuestion() {
        val current = _state.value
        if (current.phase != EarPhase.ANSWERED) return
        stopPlayback()
        if (current.questionNumber >= ROUND_SIZE) {
            _state.update { it.copy(phase = EarPhase.FINISHED, isPlaying = false) }
            return
        }
        _state.update {
            it.copy(
                questionNumber = it.questionNumber + 1,
                phase = EarPhase.ASK,
                lastCorrect = null,
                chosen = null,
                tapped = emptyList(),
            )
        }
        newQuestion(current.mode, previousKey = current.question.answerLabel)
    }

    fun restart() {
        stopPlayback()
        _state.update {
            it.copy(
                phase = EarPhase.ASK,
                questionNumber = 1,
                correctCount = 0,
                streak = 0,
                bestStreak = 0,
                lastCorrect = null,
                chosen = null,
                tapped = emptyList(),
            )
        }
        newQuestion(_state.value.mode, previousKey = null)
    }

    fun stopPlayback() {
        playbackToken++
        playbackJob?.cancel()
        playbackJob = null
        notePlayer.stop()
        chordPlayer.stop()
        _state.update { it.copy(isPlaying = false) }
    }

    private fun finishAnswer(
        current: EarTrainingState,
        correct: Boolean,
        chosen: String?,
        tap: FretPosition? = null,
    ) {
        val streak = if (correct) current.streak + 1 else 0
        _state.update {
            it.copy(
                phase = EarPhase.ANSWERED,
                lastCorrect = correct,
                chosen = chosen,
                correctCount = it.correctCount + if (correct) 1 else 0,
                streak = streak,
                bestStreak = max(it.bestStreak, streak),
                tapped = if (tap == null || tap in it.tapped) it.tapped else it.tapped + tap,
            )
        }
    }

    private fun newQuestion(mode: EarMode, previousKey: String?) {
        val question = createQuestion(mode, previousKey)
        _state.update {
            it.copy(
                question = question,
                phase = EarPhase.ASK,
                lastCorrect = null,
                chosen = null,
                tapped = emptyList(),
            )
        }
        playQuestion()
    }

    private fun createQuestion(mode: EarMode, previousKey: String?): EarQuestion = when (mode) {
        EarMode.NOTE -> {
            var pitch = random.nextInt(12)
            repeat(5) {
                if (previousKey == null || NOTE_NAMES[pitch] != previousKey) return@repeat
                pitch = random.nextInt(12)
            }
            EarQuestion(targetPitch = pitch)
        }
        EarMode.INTERVAL -> {
            val interval = EAR_INTERVALS.random(random)
            EarQuestion(
                rootMidi = intervalRootMidi(random.nextInt(12)),
                interval = interval,
            )
        }
        EarMode.CHORD -> {
            val chord = EAR_CHORD_QUALITIES.random(random)
            EarQuestion(
                rootMidi = chordRootMidi(random.nextInt(12)),
                chord = chord,
            )
        }
    }

    private fun playQuestion() {
        val snapshot = _state.value
        playbackToken++
        val token = playbackToken
        playbackJob?.cancel()
        notePlayer.stop()
        chordPlayer.stop()
        playbackJob = viewModelScope.launch {
            _state.update { it.copy(isPlaying = true) }
            try {
                when (snapshot.mode) {
                    EarMode.NOTE -> notePlayer.playNote(48 + snapshot.question.targetPitch, durationMs = 850)
                    EarMode.INTERVAL -> {
                        val root = snapshot.question.rootMidi
                        val semitones = snapshot.question.interval?.semitones ?: 0
                        notePlayer.playSequence(
                            midis = listOf(root, root + semitones),
                            noteMs = 520,
                            gapMs = 100,
                        )
                    }
                    EarMode.CHORD -> chordPlayer.playMidis(
                        midis = snapshot.question.chord?.midis(snapshot.question.rootMidi).orEmpty(),
                        durationSec = 1.6f,
                        staggerMs = 18f,
                    )
                }
            } finally {
                if (token == playbackToken) {
                    _state.update { it.copy(isPlaying = false) }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        notePlayer.stop()
        chordPlayer.stop()
    }

    companion object {
        const val ROUND_SIZE = 10
    }
}
