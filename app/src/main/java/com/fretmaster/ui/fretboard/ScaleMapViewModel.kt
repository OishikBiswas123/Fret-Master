package com.fretmaster.ui.fretboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fretmaster.audio.NotePlayer
import com.fretmaster.music.SCALE_LIBRARY
import com.fretmaster.music.lowestRootMidiOnGuitar
import com.fretmaster.music.scaleMidiNotes
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScaleMapState(
    val rootPitch: Int = 0,
    val scaleIndex: Int = 0,
    val isPlaying: Boolean = false,
    val activeMidi: Int? = null,
) {
    val scale get() = SCALE_LIBRARY[scaleIndex]
}

/**
 * Owns the scale-map selection and the ascending/descending scale playback.
 * Playback lives here so it survives recomposition and can be stopped from the
 * top bar.
 */
class ScaleMapViewModel(
    private val player: NotePlayer,
) : ViewModel() {

    constructor() : this(NotePlayer())

    private val _state = MutableStateFlow(ScaleMapState())
    val state: StateFlow<ScaleMapState> = _state.asStateFlow()

    private var playbackJob: Job? = null
    private var playbackToken = 0

    fun selectRoot(pitch: Int) {
        stop()
        _state.update { it.copy(rootPitch = pitch.mod(12)) }
    }

    fun selectScale(index: Int) {
        stop()
        _state.update { it.copy(scaleIndex = index.coerceIn(0, SCALE_LIBRARY.lastIndex)) }
    }

    fun playScale() {
        val current = _state.value
        val rootMidi = lowestRootMidiOnGuitar(current.rootPitch)
        val ascending = scaleMidiNotes(rootMidi, current.scale)
        val descending = ascending.dropLast(1).reversed()
        startPlayback {
            for ((index, midi) in (ascending + descending).withIndex()) {
                _state.update { it.copy(activeMidi = midi) }
                player.playNote(midi, durationMs = 290)
                if (index < ascending.size + descending.size - 1) delay(20)
            }
        }
    }

    fun playNote(midi: Int) {
        startPlayback {
            _state.update { it.copy(activeMidi = midi) }
            player.playNote(midi, durationMs = 700)
        }
    }

    fun stop() {
        playbackToken++
        playbackJob?.cancel()
        playbackJob = null
        player.stop()
        _state.update { it.copy(isPlaying = false, activeMidi = null) }
    }

    private fun startPlayback(block: suspend () -> Unit) {
        playbackToken++
        val token = playbackToken
        playbackJob?.cancel()
        player.stop()
        playbackJob = viewModelScope.launch {
            try {
                _state.update { it.copy(isPlaying = true) }
                block()
            } finally {
                if (playbackToken == token) {
                    _state.update { it.copy(isPlaying = false, activeMidi = null) }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        player.stop()
    }
}
