package com.fretmaster.ui.scale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.data.model.VoiceType
import com.fretmaster.data.model.classifyVoiceType
import com.fretmaster.music.midiToNoteName
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ScanStep { IDLE, SCANNING_LOW, SCANNING_HIGH, COMPLETE }

data class ScaleFinderState(
    val step: ScanStep = ScanStep.IDLE,
    val currentNote: String = "",
    val currentFrequency: Float = 0f,
    val lowNote: String = "",
    val lowMidi: Int = 0,
    val highNote: String = "",
    val highMidi: Int = 0,
    val voiceType: VoiceType? = null,
    val elapsedMs: Int = 0,
    val error: String = "",
)

class ScaleFinderViewModel : ViewModel() {

    private val _state = MutableStateFlow(ScaleFinderState())
    val state: StateFlow<ScaleFinderState> = _state.asStateFlow()

    private val detector = PitchDetector()
    private val recorder = AudioRecorder()
    private var scanJob: Job? = null
    private val pitchBuffer = mutableListOf<Pair<Double, Float>>()

    fun startScan() {
        _state.update { ScaleFinderState(step = ScanStep.SCANNING_LOW) }
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            var elapsed = 0
            val maxDuration = 7000L
            pitchBuffer.clear()

            try {
                recorder.startRecording().collect { buffer ->
                    if (elapsed >= maxDuration.toInt()) return@collect
                    val result = detector.detect(buffer)
                    if (result != null && result.clarity > 0.8f) {
                        pitchBuffer.add(result.midi to result.clarity)

                        _state.update {
                            it.copy(
                                currentNote = result.noteName,
                                currentFrequency = result.frequency,
                                elapsedMs = elapsed,
                            )
                        }
                    }
                    delay(50)
                    elapsed += 50
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = "Microphone access failed: ${e.message}") }
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null

        val currentStep = _state.value.step
        val avgMidi = computeAverageMidi()

        if (avgMidi != null) {
            when (currentStep) {
                ScanStep.SCANNING_LOW -> {
                    _state.update {
                        it.copy(
                            lowNote = midiToNoteName(avgMidi.toInt()),
                            lowMidi = avgMidi.toInt(),
                            step = ScanStep.SCANNING_HIGH,
                            currentNote = "",
                            elapsedMs = 0,
                        )
                    }
                    pitchBuffer.clear()
                }
                ScanStep.SCANNING_HIGH -> {
                    val low = _state.value.lowMidi
                    val voiceType = classifyVoiceType(low, avgMidi.toInt())
                    _state.update {
                        it.copy(
                            highNote = midiToNoteName(avgMidi.toInt()),
                            highMidi = avgMidi.toInt(),
                            step = ScanStep.COMPLETE,
                            voiceType = voiceType,
                        )
                    }
                }
                else -> {}
            }
        } else {
            _state.update { it.copy(error = "Could not detect a clear note. Try again.") }
        }
    }

    fun reset() {
        scanJob?.cancel()
        _state.update { ScaleFinderState() }
    }

    private fun computeAverageMidi(): Double? {
        if (pitchBuffer.size < 3) return null
        val sorted = pitchBuffer.map { it.first }.sorted()
        val trimCount = (sorted.size * 0.2).toInt().coerceAtLeast(1)
        val trimmed = sorted.drop(trimCount).dropLast(trimCount)
        if (trimmed.isEmpty()) return null
        return trimmed.average()
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
    }
}
