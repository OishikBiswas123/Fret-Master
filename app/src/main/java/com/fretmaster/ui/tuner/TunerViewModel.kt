package com.fretmaster.ui.tuner

import android.media.MediaRecorder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.audio.ReferenceTonePlayer
import com.fretmaster.audio.TunerReading
import com.fretmaster.audio.TunerTracker
import com.fretmaster.audio.resolveStringByName
import com.fretmaster.data.model.GuitarStringDef
import com.fretmaster.data.model.TunerInstrument
import com.fretmaster.data.repository.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val referencePlaying: String? = null,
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
    @Volatile
    private var lastEnvelope = FloatArray(0)

    private val detector = PitchDetector()
    private val tracker = TunerTracker()
    private val referencePlayer = ReferenceTonePlayer()
    private val recorder = AudioRecorder(
        frameSize = CAPTURE_HOP,
        preferredSource = MediaRecorder.AudioSource.UNPROCESSED,
    )

    private var audioJob: Job? = null
    private var runToken = 0
    private var referenceJob: Job? = null
    private var referenceToken = 0

    init {
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                tracker.reset()
                _state.update { it.copy(a4 = settings.a4) }
            }
        }
    }

    fun startTuner() {
        if (_state.value.isListening) return
        _state.update { it.copy(isListening = true, error = "", reading = null) }
        tracker.reset()
        lastEnvelope = FloatArray(0)
        _waveform.value = FloatArray(0)

        val token = ++runToken
        audioJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                // One rolling window, analysed every hop. Overlapping analysis
                // keeps the needle alive while a string rings.
                val ring = ShortArray(MAX_ANALYSIS_WINDOW)
                var writeIndex = 0
                var filled = 0
                var sinceAnalysis = 0
                var referenceWasPlaying = false

                recorder.startRecording().collect { block ->
                    _waveform.value = smoothEnvelope(envelopeOf(block))

                    val stateVal = _state.value
                    if (stateVal.referencePlaying != null) {
                        // Do not let the phone's own reference tone be "heard"
                        // as a tuned string. Drop the buffer and restart clean.
                        referenceWasPlaying = true
                        filled = 0
                        writeIndex = 0
                        sinceAnalysis = 0
                        return@collect
                    }
                    if (referenceWasPlaying) {
                        referenceWasPlaying = false
                        filled = 0
                        writeIndex = 0
                        sinceAnalysis = 0
                    }

                    for (sample in block) {
                        ring[writeIndex] = sample
                        writeIndex = (writeIndex + 1) % ring.size
                        if (filled < ring.size) filled++
                    }
                    sinceAnalysis += block.size

                    val isBass = stateVal.instrument == TunerInstrument.BASS
                    val windowSize = if (isBass) BASS_ANALYSIS_WINDOW else TUNER_ANALYSIS_WINDOW
                    val hop = if (isBass) BASS_HOP else TUNER_HOP
                    if (filled < windowSize || sinceAnalysis < hop) return@collect
                    sinceAnalysis = 0

                    val window = readWindow(ring, writeIndex, windowSize)
                    val (minFrequency, maxFrequency) = frequencyRange(stateVal.instrument)
                    val pitch = detector.detect(
                        audioBuffer = window,
                        minFrequency = minFrequency,
                        maxWindow = windowSize,
                        maxFrequency = maxFrequency,
                    )
                    if (pitch == null) {
                        if (tracker.onSilence()) {
                            _state.update { it.copy(reading = null) }
                        }
                        return@collect
                    }

                    val manualTarget = if (stateVal.mode == TunerMode.MANUAL) stateVal.selectedString else null
                    val reading = tracker.onPitch(
                        frequency = pitch.frequency,
                        strings = stateVal.strings,
                        a4 = stateVal.a4,
                        manualTarget = manualTarget,
                    )
                    if (reading == null) {
                        if (tracker.onSilence()) {
                            _state.update { it.copy(reading = null) }
                        }
                        return@collect
                    }

                    _state.update { current ->
                        if (current.referencePlaying != null) {
                            current
                        } else {
                            current.copy(
                                reading = reading,
                                tunedStrings = tracker.tunedStrings(),
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(error = "Could not read the microphone: ${e.message}", isListening = false)
                }
            } finally {
                if (token == runToken) tracker.reset()
            }
        }
    }

    fun stopTuner() {
        runToken++
        audioJob?.cancel()
        audioJob = null
        stopReference()
        lastEnvelope = FloatArray(0)
        _waveform.value = FloatArray(0)
        _state.update { it.copy(isListening = false, reading = null) }
    }

    fun setMode(mode: TunerMode) {
        if (_state.value.mode == mode) return
        stopReference()
        tracker.reset()
        _state.update { it.copy(mode = mode, reading = null) }
    }

    fun setInstrument(instrument: TunerInstrument) {
        if (_state.value.instrument == instrument) return
        stopReference()
        tracker.reset()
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
        tracker.reset()
        _state.update { it.copy(body = body, reading = null) }
    }

    fun selectString(label: String) {
        val strings = _state.value.strings
        resolveStringByName(label, strings)?.let { string ->
            tracker.reset()
            _state.update { it.copy(selectedString = string, reading = null) }
        }
    }

    /**
     * Selects a string and plays its tuned reference note so the user can hear
     * whether the guitar is sharp or flat.
     */
    fun playReference(label: String) {
        val string = resolveStringByName(label, _state.value.strings) ?: return
        val token = ++referenceToken
        referenceJob?.cancel()
        referencePlayer.stop()
        tracker.reset()

        _state.update {
            it.copy(
                mode = TunerMode.MANUAL,
                selectedString = string,
                reading = null,
                referencePlaying = string.label,
            )
        }

        referenceJob = viewModelScope.launch {
            try {
                val frequency = string.frequency * (_state.value.a4 / 440f)
                referencePlayer.play(frequency)
            } finally {
                if (token == referenceToken) {
                    _state.update { it.copy(referencePlaying = null) }
                }
            }
        }
    }

    fun stopReference() {
        referenceToken++
        referenceJob?.cancel()
        referenceJob = null
        referencePlayer.stop()
        if (_state.value.referencePlaying != null) {
            _state.update { it.copy(referencePlaying = null) }
        }
    }

    fun resetTunedStrings() {
        tracker.resetTuned()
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

    /**
     * Copies the most recent [size] samples out of the circular buffer in
     * chronological order.
     */
    private fun readWindow(ring: ShortArray, writeIndex: Int, size: Int): ShortArray {
        val window = ShortArray(size)
        val start = ((writeIndex - size) % ring.size + ring.size) % ring.size
        for (index in 0 until size) {
            window[index] = ring[(start + index) % ring.size]
        }
        return window
    }

    private fun frequencyRange(instrument: TunerInstrument): Pair<Float, Float> = when (instrument) {
        TunerInstrument.GUITAR -> 58f to 400f
        TunerInstrument.BASS -> 32f to 118f
        TunerInstrument.UKULELE -> 200f to 520f
    }

    override fun onCleared() {
        super.onCleared()
        audioJob?.cancel()
        stopReference()
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TunerViewModel(app.settingsStore) as T
        }
    }

    private companion object {
        const val CAPTURE_HOP = 2048
        const val TUNER_ANALYSIS_WINDOW = 4096
        const val TUNER_HOP = 2048
        const val BASS_ANALYSIS_WINDOW = 8192
        const val BASS_HOP = 4096
        const val MAX_ANALYSIS_WINDOW = 8192

        const val WAVEFORM_BARS = 48
        const val WAVEFORM_GAIN = 4f
        const val WAVEFORM_NOISE_FLOOR = 180
        const val WAVEFORM_DECAY = 0.82f
    }
}
