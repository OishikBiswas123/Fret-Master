package com.fretmaster.ui.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.audio.PitchResult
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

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

    /** Live microphone envelope used for the faint waveform in the readout. */
    private val _waveform = MutableStateFlow(FloatArray(0))
    val waveform: StateFlow<FloatArray> = _waveform.asStateFlow()
    private var lastEnvelope = FloatArray(0)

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
        lastEnvelope = FloatArray(0)
        _waveform.value = FloatArray(0)

        audioJob = viewModelScope.launch {
            try {
                recorder.startRecording()
                    .map { buffer ->
                        val instrument = _state.value.instrument
                        val minFrequency = if (instrument == TunerInstrument.BASS) BASS_MIN_FREQUENCY else GUITAR_MIN_FREQUENCY
                        AudioFrame(
                            pitch = detector.detect(buffer, minFrequency = minFrequency, maxWindow = TUNER_WINDOW),
                            envelope = envelopeOf(buffer),
                        )
                    }
                    .flowOn(Dispatchers.Default)
                    .collect { frame ->
                        _waveform.value = smoothEnvelope(frame.envelope)

                        val result = frame.pitch
                        if (result == null) {
                            // Drop a stale note after roughly a second of silence so the
                            // display does not freeze on the last pluck.
                            silentFrames++
                            if (silentFrames == SILENT_FRAMES_BEFORE_CLEAR) {
                                _state.update { it.copy(reading = null) }
                            }
                            return@collect
                        }

                        silentFrames = 0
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
                        val reading = computeTunerReading(
                            frequency = result.frequency,
                            targetString = targetString,
                            centsOverride = median(centsBuffer),
                            a4 = a4,
                            strings = strings,
                        )
                        _state.update { current ->
                            val tuned = if (reading.status == TunerStatus.IN_TUNE && reading.targetString != null) {
                                current.tunedStrings + reading.targetString.label
                            } else {
                                current.tunedStrings
                            }
                            current.copy(reading = reading, tunedStrings = tuned)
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
        lastEnvelope = FloatArray(0)
        _waveform.value = FloatArray(0)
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

    /**
     * Peak-per-slice envelope of the raw microphone buffer, scaled and
     * square-rooted so a quiet pluck still shows a visible waveform.
     */
    private fun envelopeOf(buffer: ShortArray): FloatArray {
        val bars = FloatArray(WAVEFORM_BARS)
        if (buffer.isEmpty()) return bars
        val slice = buffer.size.toFloat() / WAVEFORM_BARS
        for (index in 0 until WAVEFORM_BARS) {
            val start = (index * slice).toInt().coerceIn(0, buffer.size)
            val end = ((index + 1) * slice).toInt().coerceIn(start, buffer.size)
            var peak = 0
            for (sample in start until end) {
                val value = abs(buffer[sample].toInt())
                if (value > peak) peak = value
            }
            bars[index] = if (peak < WAVEFORM_NOISE_FLOOR) {
                0f
            } else {
                sqrt((peak / 32768f * WAVEFORM_GAIN).coerceIn(0f, 1f))
            }
        }
        return bars
    }

    /** Fast attack, soft decay, so the waveform follows the pluck smoothly. */
    private fun smoothEnvelope(raw: FloatArray): FloatArray {
        val previous = lastEnvelope
        val smoothed = FloatArray(raw.size) { index ->
            val decayed = if (index < previous.size) previous[index] * WAVEFORM_DECAY else 0f
            max(raw[index], decayed)
        }
        lastEnvelope = smoothed
        return smoothed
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

    private class AudioFrame(val pitch: PitchResult?, val envelope: FloatArray)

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

        const val WAVEFORM_BARS = 48
        const val WAVEFORM_GAIN = 4f
        const val WAVEFORM_NOISE_FLOOR = 180
        const val WAVEFORM_DECAY = 0.82f
    }
}
