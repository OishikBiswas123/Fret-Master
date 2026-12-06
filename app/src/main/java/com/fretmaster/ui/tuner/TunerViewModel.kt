package com.fretmaster.ui.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.audio.TunerReading
import com.fretmaster.audio.TunerStatus
import com.fretmaster.audio.computeTunerReading
import com.fretmaster.audio.resolveNearestString
import com.fretmaster.audio.resolveStringByName
import com.fretmaster.data.model.GuitarStringDef
import com.fretmaster.data.model.TunerInstrument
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

enum class GuitarBody { ACOUSTIC, ELECTRIC }

data class TunerUiState(
    val mode: TunerMode = TunerMode.AUTO,
    val reading: TunerReading? = null,
    val selectedString: GuitarStringDef? = null,
    val isListening: Boolean = false,
    val a4: Float = 440f,
    val error: String = "",
    val instrument: TunerInstrument = TunerInstrument.GUITAR,
    val body: GuitarBody = GuitarBody.ACOUSTIC,
    val tunedStrings: Set<String> = emptySet(),
) {
    val strings: List<GuitarStringDef> get() = instrument.strings
    val activeString: GuitarStringDef?
        get() = when (mode) {
            TunerMode.AUTO -> reading?.targetString
            TunerMode.MANUAL -> selectedString ?: reading?.targetString
        }
    val allTuned: Boolean get() = tunedStrings.containsAll(strings.map { it.label })
}

class TunerViewModel(private val settingsStore: SettingsStore) : ViewModel() {

    private val _state = MutableStateFlow(TunerUiState(a4 = settingsStore.settings.value.a4))
    val state: StateFlow<TunerUiState> = _state.asStateFlow()

    private val detector = PitchDetector()
    private val recorder = AudioRecorder(frameSize = TUNER_WINDOW)
    private var audioJob: Job? = null
    private var silentFrames = 0
    private var lastTargetLabel: String? = null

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
        silentFrames = 0
        lastTargetLabel = null

        audioJob = viewModelScope.launch {
            try {
                recorder.startRecording()
                    .map { buffer ->
                        val instrument = _state.value.instrument
                        val minFrequency = if (instrument == TunerInstrument.BASS) BASS_MIN_FREQUENCY else GUITAR_MIN_FREQUENCY
                        detector.detect(buffer, minFrequency = minFrequency, maxWindow = TUNER_WINDOW)
                    }
                    .map { result ->
                        if (result == null) return@map null
                        val stateVal = _state.value
                        val a4 = stateVal.a4
                        val strings = stateVal.strings
                        val targetString = when (stateVal.mode) {
                            TunerMode.AUTO -> resolveNearestString(result.frequency, strings, a4)
                            TunerMode.MANUAL ->
                                (stateVal.selectedString ?: resolveNearestString(result.frequency, strings, a4))
                                    .takeIf { it in strings }
                                    ?: resolveNearestString(result.frequency, strings, a4)
                        }
                        val rawCents = PitchDetector.centsOff(result.frequency, targetString.midi, a4)
                        if (lastTargetLabel != targetString.label) {
                            centsBuffer.clear()
                            lastTargetLabel = targetString.label
                        }
                        centsBuffer.addLast(rawCents)
                        if (centsBuffer.size > MEDIAN_WINDOW) centsBuffer.removeFirst()
                        val smoothed = median(centsBuffer)
                        computeTunerReading(
                            frequency = result.frequency,
                            targetString = targetString,
                            centsOverride = smoothed,
                            a4 = a4,
                            strings = strings,
                        )
                    }
                    .flowOn(Dispatchers.Default)
                    .collect { reading ->
                        if (reading != null) {
                            silentFrames = 0
                            _state.update { current ->
                                val tuned = if (reading.status == TunerStatus.IN_TUNE && reading.targetString != null) {
                                    current.tunedStrings + reading.targetString.label
                                } else {
                                    current.tunedStrings
                                }
                                current.copy(reading = reading, tunedStrings = tuned)
                            }
                        } else {
                            // Drop a stale note after roughly a second of silence so the
                            // display does not freeze on the last pluck.
                            silentFrames++
                            if (silentFrames == SILENT_FRAMES_BEFORE_CLEAR) {
                                _state.update { it.copy(reading = null) }
                            }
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

    fun setInstrument(instrument: TunerInstrument) {
        if (_state.value.instrument == instrument) return
        centsBuffer.clear()
        _state.update {
            it.copy(
                instrument = instrument,
                reading = null,
                selectedString = null,
                tunedStrings = emptySet(),
            )
        }
    }

    fun setBody(body: GuitarBody) {
        if (_state.value.body == body) return
        centsBuffer.clear()
        _state.update { it.copy(body = body, reading = null) }
    }

    fun selectString(label: String) {
        val strings = _state.value.strings
        resolveStringByName(label, strings)?.let { s ->
            centsBuffer.clear()
            _state.update { it.copy(selectedString = s, reading = null) }
        }
    }

    fun resetTunedStrings() {
        _state.update { it.copy(tunedStrings = emptySet()) }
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
        const val TUNER_WINDOW = 4096
        const val BASS_MIN_FREQUENCY = 35f
        const val GUITAR_MIN_FREQUENCY = 60f
        const val SILENT_FRAMES_BEFORE_CLEAR = 10
    }
}
