package com.fretmaster.ui.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.audio.TunerReading
import com.fretmaster.audio.computeTunerReading
import com.fretmaster.audio.resolveNearestString
import com.fretmaster.audio.resolveStringByName
import com.fretmaster.data.model.GuitarStringDef
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TunerMode { AUTO, MANUAL }

data class TunerUiState(
    val mode: TunerMode = TunerMode.AUTO,
    val reading: TunerReading? = null,
    val selectedString: GuitarStringDef? = null,
    val isListening: Boolean = false,
    val error: String = "",
)

class TunerViewModel : ViewModel() {

    private val _state = MutableStateFlow(TunerUiState())
    val state: StateFlow<TunerUiState> = _state.asStateFlow()

    private val detector = PitchDetector()
    private val recorder = AudioRecorder()
    private var audioJob: Job? = null

    // Smoothing: median of last N cents values
    private val centsBuffer = ArrayDeque<Float>(5)

    fun startTuner() {
        if (_state.value.isListening) return
        _state.update { it.copy(isListening = true, error = "") }
        centsBuffer.clear()

        audioJob = viewModelScope.launch {
            try {
                recorder.startRecording().collect { buffer ->
                    val result = detector.detect(buffer)
                    if (result != null && result.clarity > 0.8f) {
                        val stateVal = _state.value
                        val targetString = when (stateVal.mode) {
                            TunerMode.AUTO -> resolveNearestString(result.frequency)
                            TunerMode.MANUAL -> stateVal.selectedString
                                ?: resolveNearestString(result.frequency)
                        }

                        centsBuffer.addLast(
                            PitchDetector.centsOff(result.frequency, targetString.midi)
                        )
                        if (centsBuffer.size > 5) centsBuffer.removeFirst()

                        val smoothedCents = centsBuffer.sorted().let {
                            if (it.size % 2 == 0) (it[it.size / 2] + it[it.size / 2 - 1]) / 2f
                            else it[it.size / 2]
                        }

                        val reading = computeTunerReading(
                            frequency = result.frequency,
                            targetString = targetString,
                        )

                        _state.update { it.copy(reading = reading) }
                    }
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = "Tuner error: ${e.message}", isListening = false) }
            }
        }
    }

    fun stopTuner() {
        audioJob?.cancel()
        _state.update { it.copy(isListening = false, reading = null) }
    }

    fun setMode(mode: TunerMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun selectString(name: String) {
        resolveStringByName(name)?.let { s ->
            _state.update { it.copy(selectedString = s) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioJob?.cancel()
    }
}
