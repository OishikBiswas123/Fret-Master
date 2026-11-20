package com.fretmaster.ui.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.audio.TunerReading
import com.fretmaster.audio.computeTunerReading
import com.fretmaster.audio.resolveNearestString
import com.fretmaster.audio.resolveStringByName
import com.fretmaster.data.model.GuitarStringDef
import com.fretmaster.data.repository.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TunerMode { AUTO, MANUAL }

data class TunerUiState(
    val mode: TunerMode = TunerMode.AUTO,
    val reading: TunerReading? = null,
    val selectedString: GuitarStringDef? = null,
    val isListening: Boolean = false,
    val a4: Float = 440f,
    val error: String = "",
)

class TunerViewModel(private val settingsStore: SettingsStore) : ViewModel() {

    private val _state = MutableStateFlow(TunerUiState(a4 = settingsStore.settings.value.a4))
    val state: StateFlow<TunerUiState> = _state.asStateFlow()

    private val detector = PitchDetector()
    private val recorder = AudioRecorder()
    private var audioJob: Job? = null

    // Median of the last N cents values keeps the needle from jittering.
    private val centsBuffer = ArrayDeque<Float>(MEDIAN_WINDOW)

    init {
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                centsBuffer.clear()
                _state.update { it.copy(a4 = settings.a4) }
            }
        }
    }

    fun startTuner() {
        if (_state.value.isListening) return
        _state.update { it.copy(isListening = true, error = "") }
        centsBuffer.clear()

        audioJob = viewModelScope.launch {
            try {
                recorder.startRecording()
                    .map { buffer -> detector.detect(buffer) }
                    .map { result ->
                        if (result == null) return@map null
                        val stateVal = _state.value
                        val a4 = stateVal.a4
                        val targetString = when (stateVal.mode) {
                            TunerMode.AUTO -> resolveNearestString(result.frequency, a4)
                            TunerMode.MANUAL -> stateVal.selectedString ?: resolveNearestString(result.frequency, a4)
                        }
                        val rawCents = PitchDetector.centsOff(result.frequency, targetString.midi, a4)
                        centsBuffer.addLast(rawCents)
                        if (centsBuffer.size > MEDIAN_WINDOW) centsBuffer.removeFirst()
                        val smoothed = median(centsBuffer)
                        computeTunerReading(
                            frequency = result.frequency,
                            targetString = targetString,
                            centsOverride = smoothed,
                            a4 = a4,
                        )
                    }
                    .flowOn(Dispatchers.Default)
                    .collect { reading ->
                        if (reading != null) {
                            _state.update { it.copy(reading = reading) }
                        }
                    }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = "Could not read the microphone: ${e.message}", isListening = false) }
            } finally {
                centsBuffer.clear()
            }
        }
    }

    fun stopTuner() {
        audioJob?.cancel()
        audioJob = null
        _state.update { it.copy(isListening = false, reading = null) }
    }

    fun setMode(mode: TunerMode) {
        centsBuffer.clear()
        _state.update { it.copy(mode = mode, reading = null) }
    }

    fun selectString(name: String) {
        resolveStringByName(name)?.let { s ->
            centsBuffer.clear()
            _state.update { it.copy(selectedString = s, reading = null) }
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

    override fun onCleared() {
        super.onCleared()
        audioJob?.cancel()
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TunerViewModel(app.settingsStore) as T
        }
    }

    private companion object {
        const val MEDIAN_WINDOW = 7
    }
}
