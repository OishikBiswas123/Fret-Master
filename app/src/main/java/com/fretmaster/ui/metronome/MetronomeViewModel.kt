package com.fretmaster.ui.metronome

import androidx.lifecycle.ViewModel
import com.fretmaster.audio.MetronomeEngine
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.MetronomePreset
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MetronomeUiState(
    val bpm: Int = 120,
    val isPlaying: Boolean = false,
    val timeSignature: TimeSignature = TimeSignature.FOUR_FOUR,
    val subdivision: Subdivision = Subdivision.QUARTER,
    val clickSound: ClickSound = ClickSound.WOOD_BLOCK,
    val accentVolume: Float = 1.0f,
    val regularVolume: Float = 0.7f,
    val currentMeasure: Int = 0,
    val currentBeat: Int = 0,
    val totalBeats: Int = 4,
    val isAccent: Boolean = false,
    val tapTempoBuffer: List<Long> = emptyList(),
    val presetName: String = "",
    val showTimeSignaturePicker: Boolean = false,
    val showSubdivisionPicker: Boolean = false,
    val showSoundPicker: Boolean = false,
)

class MetronomeViewModel : ViewModel() {

    private val engine = MetronomeEngine()

    private val _state = MutableStateFlow(MetronomeUiState())
    val state: StateFlow<MetronomeUiState> = _state.asStateFlow()

    init {
        observeEngine()
    }

    private fun observeEngine() {
        // Observe engine state in a coroutine-like way
        Thread {
            while (true) {
                val beat = engine.currentBeat.value
                val playing = engine.isPlaying.value
                _state.update {
                    it.copy(
                        currentMeasure = beat.measure,
                        currentBeat = beat.beat,
                        totalBeats = beat.totalBeats,
                        isAccent = beat.isAccent,
                        isPlaying = playing,
                    )
                }
                Thread.sleep(30)
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun togglePlay() {
        val s = _state.value
        if (s.isPlaying) {
            engine.stop()
        } else {
            engine.start(s.bpm, s.timeSignature, s.clickSound, s.accentVolume, s.regularVolume)
        }
    }

    fun stop() {
        engine.stop()
    }

    fun setBpm(bpm: Int) {
        val clamped = bpm.coerceIn(20, 300)
        _state.update { it.copy(bpm = clamped) }
        restartIfPlaying()
    }

    fun incrementBpm() = setBpm(_state.value.bpm + 1)

    fun decrementBpm() = setBpm(_state.value.bpm - 1)

    fun setTimeSignature(ts: TimeSignature) {
        _state.update { it.copy(timeSignature = ts, showTimeSignaturePicker = false) }
        restartIfPlaying()
    }

    fun setSubdivision(sd: Subdivision) {
        _state.update { it.copy(subdivision = sd, showSubdivisionPicker = false) }
    }

    fun setClickSound(sound: ClickSound) {
        _state.update { it.copy(clickSound = sound, showSoundPicker = false) }
        restartIfPlaying()
    }

    fun setAccentVolume(v: Float) {
        _state.update { it.copy(accentVolume = v) }
        restartIfPlaying()
    }

    fun setRegularVolume(v: Float) {
        _state.update { it.copy(regularVolume = v) }
        restartIfPlaying()
    }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        _state.update { it.copy(tapTempoBuffer = (it.tapTempoBuffer + now).takeLast(5)) }
        val buffer = _state.value.tapTempoBuffer
        if (buffer.size >= 4) {
            val intervals = buffer.zipWithNext { a, b -> b - a }
            if (intervals.all { it > 100 }) {
                val avgInterval = intervals.average()
                val bpm = (60_000.0 / avgInterval).toInt().coerceIn(20, 300)
                setBpm(bpm)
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
            )
        }
        restartIfPlaying()
    }

    fun currentPreset(): MetronomePreset {
        val s = _state.value
        return MetronomePreset(
            name = s.presetName.ifEmpty { "Custom" },
            bpm = s.bpm,
            timeSignature = s.timeSignature,
            subdivision = s.subdivision,
            clickSound = s.clickSound,
            accentVolume = s.accentVolume,
            regularVolume = s.regularVolume,
        )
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

    private fun restartIfPlaying() {
        if (_state.value.isPlaying) {
            val s = _state.value
            engine.stop()
            engine.start(s.bpm, s.timeSignature, s.clickSound, s.accentVolume, s.regularVolume)
        }
    }

    override fun onCleared() {
        super.onCleared()
        engine.stop()
    }
}
