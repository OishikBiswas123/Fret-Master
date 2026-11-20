package com.fretmaster.ui.scale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.audio.PitchResult
import com.fretmaster.data.model.VoiceType
import com.fretmaster.data.model.classifyVoiceType
import com.fretmaster.music.midiToNoteName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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

    private data class Sample(val midi: Double, val timeMs: Long)

    private val samples = mutableListOf<Sample>()
    private var phaseStartMs = 0L

    fun startScan() {
        scanJob?.cancel()
        samples.clear()
        _state.value = ScaleFinderState(step = ScanStep.SCANNING_LOW)
        phaseStartMs = System.currentTimeMillis()

        scanJob = viewModelScope.launch {
            try {
                recorder.startRecording()
                    .map { buffer -> detector.detect(buffer) }
                    .flowOn(Dispatchers.Default)
                    .collect { result -> onPitch(result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(error = "Microphone error: ${e.message}", step = ScanStep.IDLE)
                }
            }
        }
    }

    private fun onPitch(result: PitchResult?) {
        val current = _state.value
        if (current.step != ScanStep.SCANNING_LOW && current.step != ScanStep.SCANNING_HIGH) return

        val now = System.currentTimeMillis()
        val elapsed = (now - phaseStartMs).toInt()

        if (result != null) {
            if (samples.size >= MAX_SAMPLES) samples.removeAt(0)
            samples.add(Sample(result.midi, now))
            _state.update {
                it.copy(
                    currentNote = result.noteName,
                    currentFrequency = result.frequency,
                    elapsedMs = elapsed,
                    error = "",
                )
            }
            val stable = stableMidi()
            if (stable != null && elapsed >= MIN_PHASE_MS) {
                completePhase(stable)
                return
            }
        } else {
            _state.update { it.copy(elapsedMs = elapsed) }
        }

        if (elapsed >= MAX_PHASE_MS) {
            val midi = stableMidi(relaxed = true)
            if (midi != null) {
                completePhase(midi)
            } else {
                val phase = if (current.step == ScanStep.SCANNING_LOW) "lowest" else "highest"
                cancelScan()
                _state.update {
                    it.copy(
                        step = ScanStep.IDLE,
                        error = "Could not hear a steady $phase note. Try again and hold the note longer.",
                    )
                }
            }
        }
    }

    /** Called by the "next step" button to accept the note currently being held. */
    fun finishPhase() {
        val current = _state.value
        if (current.step != ScanStep.SCANNING_LOW && current.step != ScanStep.SCANNING_HIGH) return
        val midi = stableMidi(relaxed = true)
        if (midi == null) {
            _state.update { it.copy(error = "Hold a steady note for a moment, then tap again.") }
            return
        }
        completePhase(midi)
    }

    private fun completePhase(midi: Double) {
        val rounded = midi.roundToInt().coerceIn(24, 96)
        when (_state.value.step) {
            ScanStep.SCANNING_LOW -> {
                _state.update {
                    it.copy(
                        lowNote = midiToNoteName(rounded),
                        lowMidi = rounded,
                        step = ScanStep.SCANNING_HIGH,
                        currentNote = "",
                        currentFrequency = 0f,
                        elapsedMs = 0,
                        error = "",
                    )
                }
                resetPhase()
            }
            ScanStep.SCANNING_HIGH -> {
                val low = _state.value.lowMidi
                val high = maxOf(rounded, low)
                val voice = classifyVoiceType(low, high)
                _state.update {
                    it.copy(
                        highNote = midiToNoteName(high),
                        highMidi = high,
                        step = ScanStep.COMPLETE,
                        voiceType = voice,
                        currentNote = "",
                        currentFrequency = 0f,
                        error = "",
                    )
                }
                stopListening()
            }
            else -> Unit
        }
    }

    private fun resetPhase() {
        samples.clear()
        phaseStartMs = System.currentTimeMillis()
    }

    private fun stableMidi(relaxed: Boolean = false): Double? {
        val now = System.currentTimeMillis()
        val recent = samples.filter { now - it.timeMs <= STABILITY_WINDOW_MS }
        val required = if (relaxed) 3 else 6
        if (recent.size < required) return null
        val values = recent.map { it.midi }.sorted()
        val spread = values.last() - values.first()
        val maxSpread = if (relaxed) 3.0 else 1.2
        if (spread > maxSpread) return null
        return values[values.size / 2]
    }

    fun cancelScan() {
        stopListening()
        _state.update {
            if (it.step == ScanStep.SCANNING_LOW || it.step == ScanStep.SCANNING_HIGH) {
                it.copy(
                    step = ScanStep.IDLE,
                    currentNote = "",
                    currentFrequency = 0f,
                    elapsedMs = 0,
                    error = "",
                )
            } else {
                it
            }
        }
    }

    fun reset() {
        stopListening()
        _state.value = ScaleFinderState()
    }

    private fun stopListening() {
        scanJob?.cancel()
        scanJob = null
        samples.clear()
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
    }

    private companion object {
        const val MIN_PHASE_MS = 1200
        const val MAX_PHASE_MS = 9000
        const val STABILITY_WINDOW_MS = 1400L
        const val MAX_SAMPLES = 120
    }
}
