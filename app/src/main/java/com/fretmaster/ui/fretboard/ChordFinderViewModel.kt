package com.fretmaster.ui.fretboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fretmaster.audio.ChordPlayer
import com.fretmaster.music.ChordMatch
import com.fretmaster.music.FretPosition
import com.fretmaster.music.STANDARD_GUITAR
import com.fretmaster.music.frettedNoteAt
import com.fretmaster.music.identifyChord
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChordFinderState(
    val selected: List<FretPosition> = emptyList(),
    val matches: List<ChordMatch> = emptyList(),
    val isPlaying: Boolean = false,
) {
    val bestMatch: ChordMatch? get() = matches.firstOrNull()
    val noteCount: Int get() = selected.size
    val alternatives: List<ChordMatch> get() = matches.drop(1).take(4)
}

/**
 * Turns the frets tapped on the neck into a chord name. A string only ever holds
 * one fret at a time; tapping the same fret again clears the string.
 */
class ChordFinderViewModel(
    private val player: ChordPlayer,
) : ViewModel() {

    constructor() : this(ChordPlayer())

    private val _state = MutableStateFlow(ChordFinderState())
    val state: StateFlow<ChordFinderState> = _state.asStateFlow()

    private var playbackJob: Job? = null
    private var playbackToken = 0

    fun toggleFret(string: Int, fret: Int) {
        stop()
        val current = _state.value.selected
        val existing = current.firstOrNull { it.string == string }
        val next = current
            .filterNot { it.string == string }
            .toMutableList()
            .apply {
                if (existing?.fret != fret) add(FretPosition(string, fret))
            }
            .sortedBy { it.string }

        val notes = next.map { frettedNoteAt(STANDARD_GUITAR, it.string, it.fret) }
        _state.update {
            it.copy(selected = next, matches = identifyChord(notes))
        }
    }

    fun clear() {
        stop()
        _state.update { ChordFinderState() }
    }

    fun playChord() {
        val notes = _state.value.selected
            .map { frettedNoteAt(STANDARD_GUITAR, it.string, it.fret) }
            .sortedBy { it.midi }
        if (notes.isEmpty()) return
        playbackToken++
        val token = playbackToken
        playbackJob?.cancel()
        player.stop()
        playbackJob = viewModelScope.launch {
            _state.update { it.copy(isPlaying = true) }
            try {
                player.playMidis(notes.map { it.midi }, durationSec = 1.8f)
            } finally {
                if (token == playbackToken) {
                    _state.update { it.copy(isPlaying = false) }
                }
            }
        }
    }

    fun stop() {
        playbackToken++
        playbackJob?.cancel()
        playbackJob = null
        player.stop()
        _state.update { it.copy(isPlaying = false) }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        player.stop()
    }
}
