package com.fretmaster.ui.metronome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioFocusGuard
import com.fretmaster.audio.MetronomeEngine
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.MetronomePreset
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import com.fretmaster.data.repository.MetronomeSettings
import com.fretmaster.data.repository.PresetStore
import com.fretmaster.data.repository.SettingsStore
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MetronomeUiState(
    val bpm: Int = 120,
    val isPlaying: Boolean = false,
    val timeSignature: TimeSignature = TimeSignature.FOUR_FOUR,
    val subdivision: Subdivision = Subdivision.QUARTER,
    val clickSound: ClickSound = ClickSound.WOOD_BLOCK,
    val accentVolume: Float = 1.0f,
    val regularVolume: Float = 0.7f,
    val hapticOnAccent: Boolean = true,
    val currentMeasure: Int = 0,
    val currentBeat: Int = 0,
    val totalBeats: Int = 4,
    val isAccent: Boolean = false,
    val tapTempoBuffer: List<Long> = emptyList(),
    val presetName: String = "",
    val presets: List<MetronomePreset> = emptyList(),
    val showPresets: Boolean = false,
    val showTimeSignaturePicker: Boolean = false,
    val showSubdivisionPicker: Boolean = false,
    val showSoundPicker: Boolean = false,
)

@OptIn(FlowPreview::class)
class MetronomeViewModel(
    private val presetStore: PresetStore,
    private val settingsStore: SettingsStore,
    private val engine: MetronomeEngine,
    private val focus: AudioFocusGuard,
) : ViewModel() {

    private val saved = settingsStore.settings.value.metronome

    private val _state = MutableStateFlow(
        MetronomeUiState(
            bpm = saved.bpm,
            timeSignature = saved.timeSignature,
            subdivision = saved.subdivision,
            clickSound = saved.clickSound,
            accentVolume = saved.accentVolume,
            regularVolume = saved.regularVolume,
            hapticOnAccent = saved.hapticOnAccent,
            presets = presetStore.load(),
        )
    )
    val state: StateFlow<MetronomeUiState> = _state.asStateFlow()

    init {
        focus.onFocusLost = { stop() }
        focus.onBecomingNoisy = { stop() }

        viewModelScope.launch {
            combine(engine.currentBeat, engine.isPlaying) { beat, playing -> beat to playing }
                .collect { (beat, playing) ->
                    _state.update {
                        it.copy(
                            currentMeasure = beat.measure,
                            currentBeat = beat.beat,
                            totalBeats = if (beat.totalBeats > 0) beat.totalBeats else it.timeSignature.beats,
                            isAccent = beat.isAccent,
                            isPlaying = playing,
                        )
                    }
                }
        }

        // Persist the practice settings, but only after the user stops dragging.
        viewModelScope.launch {
            _state
                .map { it.toSettings() }
                .distinctUntilChanged()
                .debounce(PERSIST_DEBOUNCE_MS)
                .collect { settingsStore.setMetronome(it) }
        }
    }

    fun togglePlay() {
        val s = _state.value
        if (s.isPlaying) {
            stop()
        } else {
            if (!focus.acquire()) return
            engine.start(
                bpm = s.bpm,
                timeSignature = s.timeSignature,
                subdivision = s.subdivision,
                clickSound = s.clickSound,
                accentVolume = s.accentVolume,
                regularVolume = s.regularVolume,
            )
        }
    }

    fun stop() {
        engine.stop()
        focus.release()
    }

    fun setBpm(bpm: Int) {
        val clamped = bpm.coerceIn(20, 300)
        _state.update { it.copy(bpm = clamped) }
        pushToEngine()
    }

    fun incrementBpm() = setBpm(_state.value.bpm + 1)

    fun decrementBpm() = setBpm(_state.value.bpm - 1)

    fun setTimeSignature(ts: TimeSignature) {
        _state.update { it.copy(timeSignature = ts, showTimeSignaturePicker = false) }
        pushToEngine()
    }

    fun setSubdivision(sd: Subdivision) {
        _state.update { it.copy(subdivision = sd, showSubdivisionPicker = false) }
        pushToEngine()
    }

    fun setClickSound(sound: ClickSound) {
        _state.update { it.copy(clickSound = sound, showSoundPicker = false) }
        pushToEngine()
        engine.preview(sound, _state.value.regularVolume)
    }

    fun setAccentVolume(v: Float) {
        _state.update { it.copy(accentVolume = v.coerceIn(0f, 1f)) }
        pushToEngine()
    }

    fun setRegularVolume(v: Float) {
        _state.update { it.copy(regularVolume = v.coerceIn(0f, 1f)) }
        pushToEngine()
    }

    fun setHaptic(enabled: Boolean) {
        _state.update { it.copy(hapticOnAccent = enabled) }
    }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        _state.update {
            // Taps older than two seconds are ignored so a new tapping session starts clean.
            val recent = it.tapTempoBuffer.filter { time -> now - time <= TAP_TIMEOUT_MS }
            it.copy(tapTempoBuffer = (recent + now).takeLast(5))
        }
        val buffer = _state.value.tapTempoBuffer
        if (buffer.size >= 4) {
            val intervals = buffer.zipWithNext { a, b -> b - a }
            if (intervals.all { it in 150..2000 }) {
                val avgInterval = intervals.average()
                setBpm((60_000.0 / avgInterval).toInt().coerceIn(20, 300))
            }
        }
    }

    fun loadPreset(preset: MetronomePreset) {
        _state.update {
            it.copy(
                bpm = preset.bpm,
                timeSignature = preset.timeSignature,
                subdivision = preset.subdivision,
                clickSound = preset.clickSound,
                accentVolume = preset.accentVolume,
                regularVolume = preset.regularVolume,
                hapticOnAccent = preset.hapticOnAccent,
                presetName = preset.name,
                showPresets = false,
            )
        }
        pushToEngine()
    }

    fun savePreset(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val preset = MetronomePreset(
            name = trimmed,
            bpm = _state.value.bpm,
            timeSignature = _state.value.timeSignature,
            subdivision = _state.value.subdivision,
            clickSound = _state.value.clickSound,
            accentVolume = _state.value.accentVolume,
            regularVolume = _state.value.regularVolume,
            hapticOnAccent = _state.value.hapticOnAccent,
        )
        val updated = (_state.value.presets.filterNot { it.name.equals(trimmed, ignoreCase = true) } + preset)
            .sortedBy { it.name.lowercase() }
        presetStore.save(updated)
        _state.update { it.copy(presets = updated, presetName = trimmed) }
    }

    fun deletePreset(name: String) {
        val updated = _state.value.presets.filterNot { it.name == name }
        presetStore.save(updated)
        _state.update { it.copy(presets = updated) }
    }

    fun showPresets() {
        _state.update { it.copy(showPresets = true) }
    }

    fun hidePresets() {
        _state.update { it.copy(showPresets = false) }
    }

    fun toggleTimeSignaturePicker() {
        _state.update { it.copy(showTimeSignaturePicker = !it.showTimeSignaturePicker) }
    }

    fun toggleSubdivisionPicker() {
        _state.update { it.copy(showSubdivisionPicker = !it.showSubdivisionPicker) }
    }

    fun toggleSoundPicker() {
        _state.update { it.copy(showSoundPicker = !it.showSoundPicker) }
    }

    private fun pushToEngine() {
        val s = _state.value
        if (s.isPlaying) {
            engine.update(
                bpm = s.bpm,
                timeSignature = s.timeSignature,
                subdivision = s.subdivision,
                clickSound = s.clickSound,
                accentVolume = s.accentVolume,
                regularVolume = s.regularVolume,
            )
        }
    }

    override fun onCleared() {
        settingsStore.setMetronome(_state.value.toSettings())
        super.onCleared()
        focus.release()
        engine.release()
    }

    private fun MetronomeUiState.toSettings() = MetronomeSettings(
        bpm = bpm,
        timeSignature = timeSignature,
        subdivision = subdivision,
        clickSound = clickSound,
        accentVolume = accentVolume,
        regularVolume = regularVolume,
        hapticOnAccent = hapticOnAccent,
    )

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MetronomeViewModel(
                presetStore = PresetStore(app),
                settingsStore = app.settingsStore,
                engine = MetronomeEngine(app),
                focus = AudioFocusGuard(app),
            ) as T
        }
    }

    private companion object {
        const val TAP_TIMEOUT_MS = 2000L
        const val PERSIST_DEBOUNCE_MS = 250L
    }
}
