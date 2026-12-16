package com.fretmaster.ui.drums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioFocusGuard
import com.fretmaster.audio.DrumMachineEngine
import com.fretmaster.data.repository.DrumPatternStore
import com.fretmaster.data.repository.DrumSnapshot
import com.fretmaster.music.DRUM_MAX_BPM
import com.fretmaster.music.DRUM_MIN_BPM
import com.fretmaster.music.DRUM_PRESETS
import com.fretmaster.music.DrumPattern
import com.fretmaster.music.DrumPreset
import com.fretmaster.music.DrumVoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DrumMachineState(
    val bpm: Int = 110,
    val pattern: DrumPattern = DrumPattern.empty(),
    val presetName: String = "My groove",
    val volume: Float = 0.9f,
    val isPlaying: Boolean = false,
    val currentStep: Int = -1,
) {
    val displayStep: Int get() = if (currentStep >= 0) currentStep + 1 else 0
}

/**
 * Owns the 16-step pattern, the transport and persistence. The sound engine
 * keeps running across recomposition and is stopped whenever the screen leaves
 * the foreground.
 */
class DrumMachineViewModel(
    private val store: DrumPatternStore,
    private val engine: DrumMachineEngine,
    private val focus: AudioFocusGuard,
) : ViewModel() {

    private val saved: DrumSnapshot? = store.load()
    private val defaultPreset = DRUM_PRESETS.first()

    private val _state = MutableStateFlow(
        DrumMachineState(
            bpm = saved?.bpm ?: defaultPreset.bpm,
            pattern = saved?.pattern ?: defaultPreset.pattern,
            presetName = saved?.presetName ?: defaultPreset.name,
            volume = saved?.volume ?: 0.9f,
        )
    )
    val state: StateFlow<DrumMachineState> = _state.asStateFlow()

    private var tapTimes = mutableListOf<Long>()
    private var persistJob: Job? = null

    init {
        focus.onFocusLost = { stop() }
        focus.onBecomingNoisy = { stop() }

        viewModelScope.launch {
            combine(engine.currentStep, engine.isPlaying) { step, playing -> step to playing }
                .collect { (step, playing) ->
                    _state.update { it.copy(currentStep = step, isPlaying = playing) }
                }
        }
    }

    fun togglePlay() {
        val current = _state.value
        if (current.isPlaying) {
            stop()
        } else {
            if (!focus.acquire()) return
            engine.start(current.bpm, current.pattern, current.volume)
        }
    }

    fun stop() {
        engine.stop()
        focus.release()
    }

    fun setBpm(value: Int) {
        val bpm = value.coerceIn(DRUM_MIN_BPM, DRUM_MAX_BPM)
        _state.update { it.copy(bpm = bpm) }
        pushToEngine()
        schedulePersist()
    }

    fun incrementBpm() = setBpm(_state.value.bpm + 1)

    fun decrementBpm() = setBpm(_state.value.bpm - 1)

    fun setVolume(value: Float) {
        _state.update { it.copy(volume = value.coerceIn(0f, 1f)) }
        pushToEngine()
        schedulePersist()
    }

    fun toggleStep(voice: DrumVoice, step: Int) {
        val before = _state.value
        val pattern = before.pattern.toggle(voice, step)
        _state.update { it.copy(pattern = pattern, presetName = CUSTOM_NAME) }
        pushToEngine()
        schedulePersist()
        if (!before.isPlaying && pattern.isOn(voice, step)) {
            engine.preview(voice)
        }
    }

    fun previewVoice(voice: DrumVoice) {
        engine.preview(voice)
    }

    fun loadPreset(preset: DrumPreset) {
        _state.update {
            it.copy(
                pattern = preset.pattern,
                bpm = preset.bpm,
                presetName = preset.name,
            )
        }
        pushToEngine()
        schedulePersist()
    }

    fun clearPattern() {
        _state.update { it.copy(pattern = DrumPattern.empty(), presetName = CUSTOM_NAME) }
        pushToEngine()
        schedulePersist()
    }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        // Taps older than two seconds start a fresh tapping session.
        tapTimes = tapTimes.filter { now - it <= TAP_TIMEOUT_MS }.toMutableList()
        tapTimes.add(now)
        if (tapTimes.size > 5) tapTimes.removeAt(0)
        if (tapTimes.size >= 3) {
            val intervals = tapTimes.zipWithNext { a, b -> b - a }
            if (intervals.all { it in 150..2000 }) {
                setBpm((60_000.0 / intervals.average()).toInt())
            }
        }
    }

    private fun pushToEngine() {
        val current = _state.value
        engine.update(current.bpm, current.pattern, current.volume)
    }

    private fun schedulePersist() {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(PERSIST_DEBOUNCE_MS)
            persist()
        }
    }

    private fun persist() {
        val current = _state.value
        store.save(
            DrumSnapshot(
                bpm = current.bpm,
                volume = current.volume,
                presetName = current.presetName,
                pattern = current.pattern,
            )
        )
    }

    override fun onCleared() {
        persistJob?.cancel()
        persist()
        super.onCleared()
        focus.release()
        engine.release()
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DrumMachineViewModel(
                store = DrumPatternStore(app),
                engine = DrumMachineEngine(),
                focus = AudioFocusGuard(app),
            ) as T
        }
    }

    private companion object {
        const val CUSTOM_NAME = "My groove"
        const val TAP_TIMEOUT_MS = 2000L
        const val PERSIST_DEBOUNCE_MS = 250L
    }
}
