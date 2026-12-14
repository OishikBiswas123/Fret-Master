package com.fretmaster.ui.circle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.ChordPlayer
import com.fretmaster.data.repository.SettingsStore
import com.fretmaster.music.KeyChord
import com.fretmaster.music.KeyMode
import com.fretmaster.music.Progression
import com.fretmaster.music.diatonicChords
import com.fretmaster.music.useFlatsForKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CircleOfFifthsState(
    val pitch: Int = 0,
    val mode: KeyMode = KeyMode.MAJOR,
    val activeDegree: Int? = null,
    val isPlaying: Boolean = false,
    val playingProgression: String? = null,
    val vocalLowMidi: Int? = null,
    val vocalHighMidi: Int? = null,
) {
    /** Flat-spelled keys (F, Bb, Eb...) keep their spelling everywhere in this screen. */
    val useFlats: Boolean get() = useFlatsForKey(pitch, mode)
}

/**
 * Owns the Circle of Fifths selection and all chord playback. Playback is kept
 * on the ViewModel so rotating the phone or opening a sheet does not stop it.
 */
class CircleOfFifthsViewModel(
    private val settingsStore: SettingsStore,
    private val player: ChordPlayer = ChordPlayer(),
) : ViewModel() {

    private val _state = MutableStateFlow(CircleOfFifthsState())
    val state: StateFlow<CircleOfFifthsState> = _state.asStateFlow()

    private var playbackJob: Job? = null
    private var playbackToken = 0

    init {
        viewModelScope.launch {
            settingsStore.settings.collect { saved ->
                _state.update {
                    it.copy(
                        vocalLowMidi = saved.vocalLowMidi,
                        vocalHighMidi = saved.vocalHighMidi,
                    )
                }
            }
        }
    }

    fun selectKey(pitch: Int, mode: KeyMode) {
        stop()
        _state.update { it.copy(pitch = pitch.mod(12), mode = mode, activeDegree = null) }
    }

    fun setMode(mode: KeyMode) {
        stop()
        _state.update { it.copy(mode = mode, activeDegree = null) }
    }

    fun toggleMode() {
        setMode(if (_state.value.mode == KeyMode.MAJOR) KeyMode.MINOR else KeyMode.MAJOR)
    }

    fun chords(): List<KeyChord> {
        val s = _state.value
        return diatonicChords(s.pitch, s.mode, s.useFlats)
    }

    fun playChord(chord: KeyChord) {
        val chords = chords()
        val degree = chords.indexOfFirst { it.rootPitch == chord.rootPitch && it.intervals == chord.intervals }
        startPlayback(progressionName = null) {
            _state.update { it.copy(activeDegree = degree.takeIf { it >= 0 }) }
            player.playMidis(chordMidis(chord), durationSec = 1.5f)
        }
    }

    fun playProgression(progression: Progression) {
        val alreadyPlaying = playbackJob?.isActive == true &&
            _state.value.playingProgression == progression.name
        if (alreadyPlaying) {
            stop()
            return
        }
        val chords = chords()
        startPlayback(progressionName = progression.name) {
            for ((index, degree) in progression.degrees.withIndex()) {
                val chord = chords.getOrNull(degree) ?: continue
                _state.update { it.copy(activeDegree = degree) }
                player.playMidis(chordMidis(chord), durationSec = 1.1f)
                if (index < progression.degrees.lastIndex) delay(110)
            }
        }
    }

    fun stop() {
        playbackToken++
        playbackJob?.cancel()
        playbackJob = null
        player.stop()
        _state.update { it.copy(isPlaying = false, activeDegree = null, playingProgression = null) }
    }

    private fun startPlayback(progressionName: String?, block: suspend () -> Unit) {
        playbackToken++
        val token = playbackToken
        playbackJob?.cancel()
        player.stop()
        playbackJob = viewModelScope.launch {
            try {
                _state.update { it.copy(isPlaying = true, playingProgression = progressionName, activeDegree = null) }
                block()
            } finally {
                // A newer playback owns the state now; don't reset it underneath.
                if (playbackToken == token) {
                    _state.update {
                        it.copy(isPlaying = false, activeDegree = null, playingProgression = null)
                    }
                }
            }
        }
    }

    private fun chordMidis(chord: KeyChord): List<Int> {
        // Keep every voicing in the guitar-friendly C3..B4 area.
        val root = 48 + chord.rootPitch
        return chord.intervals.map { root + it }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        player.stop()
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CircleOfFifthsViewModel(
                settingsStore = app.settingsStore,
            ) as T
        }
    }
}
