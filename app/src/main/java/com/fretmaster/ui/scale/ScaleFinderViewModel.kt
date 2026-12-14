package com.fretmaster.ui.scale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.audio.PitchResult
import com.fretmaster.audio.VoiceRangeTracker
import com.fretmaster.data.model.VoiceType
import com.fretmaster.data.model.classifyVoiceType
import com.fretmaster.data.repository.SettingsStore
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

enum class ScanStep { IDLE, LISTENING, COMPLETE }

data class ScaleFinderState(
    val step: ScanStep = ScanStep.IDLE,
    val currentNote: String = "",
    val currentFrequency: Float = 0f,
    val liveLowNote: String = "",
    val liveLowMidi: Int = 0,
    val liveHighNote: String = "",
    val liveHighMidi: Int = 0,
    val lowNote: String = "",
    val lowMidi: Int = 0,
    val highNote: String = "",
    val highMidi: Int = 0,
    val comfortableLowNote: String = "",
    val comfortableLowMidi: Int = 0,
    val comfortableHighNote: String = "",
    val comfortableHighMidi: Int = 0,
    val shortSample: Boolean = false,
    val voiceType: VoiceType? = null,
    val elapsedMs: Int = 0,
    val error: String = "",
)

class ScaleFinderViewModel(
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _state = MutableStateFlow(ScaleFinderState())
    val state: StateFlow<ScaleFinderState> = _state.asStateFlow()

    /** Live microphone envelope for the scanning waveform. */
    private val _waveform = MutableStateFlow(FloatArray(0))
    val waveform: StateFlow<FloatArray> = _waveform.asStateFlow()

    private val detector = PitchDetector()
    private val recorder = AudioRecorder()
    private val tracker = VoiceRangeTracker()
    private var scanJob: Job? = null
    private var lastEnvelope = FloatArray(0)

    fun startScan() {
        scanJob?.cancel()
        tracker.start(System.currentTimeMillis())
        lastEnvelope = FloatArray(0)
        _waveform.value = FloatArray(0)
        _state.value = ScaleFinderState(step = ScanStep.LISTENING)

        scanJob = viewModelScope.launch {
            try {
                recorder.startRecording()
                    .map { buffer -> AudioFrame(detector.detect(buffer), envelopeOf(buffer)) }
                    .flowOn(Dispatchers.Default)
                    .collect { frame -> onFrame(frame) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                stopListening()
                clearWaveform()
                _state.update {
                    it.copy(step = ScanStep.IDLE, error = "Microphone error: ${e.message}")
                }
            }
        }
    }

    private fun onFrame(frame: AudioFrame) {
        if (_state.value.step != ScanStep.LISTENING) return
        val now = System.currentTimeMillis()
        _waveform.value = smoothEnvelope(frame.envelope)
        frame.pitch?.let { tracker.onPitch(it.midi, now) }

        when (val finish = tracker.tick(now)) {
            is VoiceRangeTracker.Finish.Range -> completeScan(finish)
            VoiceRangeTracker.Finish.NoVoice -> {
                stopListening()
                clearWaveform()
                _state.update {
                    it.copy(
                        step = ScanStep.IDLE,
                        currentNote = "",
                        currentFrequency = 0f,
                        elapsedMs = 0,
                        error = "Couldn't hear anything. Move closer to the mic and sing or hum a little louder.",
                    )
                }
            }
            null -> publishProgress(frame.pitch, now)
        }
    }

    private fun publishProgress(result: PitchResult?, now: Long) {
        val snapshot = tracker.snapshot(now)
        _state.update {
            it.copy(
                currentNote = result?.noteName ?: it.currentNote,
                currentFrequency = result?.frequency ?: it.currentFrequency,
                liveLowNote = snapshot.lowMidi?.let(::midiToNoteName).orEmpty(),
                liveLowMidi = snapshot.lowMidi ?: 0,
                liveHighNote = snapshot.highMidi?.let(::midiToNoteName).orEmpty(),
                liveHighMidi = snapshot.highMidi ?: 0,
                elapsedMs = snapshot.elapsedMs.toInt(),
                error = "",
            )
        }
    }

    /** The "Finish scan" button: keep whatever range was heard so far. */
    fun finishScan() {
        if (_state.value.step != ScanStep.LISTENING) return
        when (val finish = tracker.finish()) {
            is VoiceRangeTracker.Finish.Range -> completeScan(finish)
            VoiceRangeTracker.Finish.NoVoice ->
                _state.update { it.copy(error = "Sing or hum a note first, then tap Finish.") }
        }
    }

    private fun completeScan(finish: VoiceRangeTracker.Finish.Range) {
        stopListening()
        clearWaveform()

        val low = finish.lowMidi.coerceIn(MIN_MIDI, MAX_MIDI)
        val high = maxOf(finish.highMidi.coerceIn(MIN_MIDI, MAX_MIDI), low)
        val comfortableLow = finish.comfortableLowMidi.coerceIn(low, high)
        val comfortableHigh = finish.comfortableHighMidi.coerceIn(comfortableLow, high)

        _state.update {
            it.copy(
                step = ScanStep.COMPLETE,
                lowNote = midiToNoteName(low),
                lowMidi = low,
                highNote = midiToNoteName(high),
                highMidi = high,
                comfortableLowNote = midiToNoteName(comfortableLow),
                comfortableLowMidi = comfortableLow,
                comfortableHighNote = midiToNoteName(comfortableHigh),
                comfortableHighMidi = comfortableHigh,
                shortSample = finish.voicedMs < SHORT_SAMPLE_MS,
                // A voice type only makes sense when the comfortable range is
                // wide enough to say something honest about the voice.
                voiceType = if (comfortableHigh - comfortableLow >= MIN_VOICE_TYPE_SPAN) {
                    classifyVoiceType(comfortableLow, comfortableHigh)
                } else {
                    null
                },
                currentNote = "",
                currentFrequency = 0f,
                liveLowNote = "",
                liveLowMidi = 0,
                liveHighNote = "",
                liveHighMidi = 0,
                elapsedMs = 0,
                error = "",
            )
        }
        // The Circle of Fifths uses this range to suggest capo/key combinations.
        if (comfortableHigh > comfortableLow) {
            settingsStore.setVocalRange(comfortableLow, comfortableHigh)
        }
    }

    fun cancelScan() {
        stopListening()
        clearWaveform()
        _state.update {
            if (it.step == ScanStep.LISTENING) {
                it.copy(
                    step = ScanStep.IDLE,
                    currentNote = "",
                    currentFrequency = 0f,
                    liveLowNote = "",
                    liveLowMidi = 0,
                    liveHighNote = "",
                    liveHighMidi = 0,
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
        clearWaveform()
        _state.value = ScaleFinderState()
    }

    private fun stopListening() {
        scanJob?.cancel()
        scanJob = null
    }

    private fun clearWaveform() {
        lastEnvelope = FloatArray(0)
        _waveform.value = FloatArray(0)
    }

    /**
     * Peak-per-slice envelope of the raw microphone buffer, scaled and
     * square-rooted so quiet humming is visible without noise filling the box.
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

    /** Fast attack, soft decay, so the waveform follows the voice smoothly. */
    private fun smoothEnvelope(raw: FloatArray): FloatArray {
        val previous = lastEnvelope
        val smoothed = FloatArray(raw.size) { index ->
            val decayed = if (index < previous.size) previous[index] * WAVEFORM_DECAY else 0f
            max(raw[index], decayed)
        }
        lastEnvelope = smoothed
        return smoothed
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
    }

    private class AudioFrame(val pitch: PitchResult?, val envelope: FloatArray)

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScaleFinderViewModel(settingsStore = app.settingsStore) as T
        }
    }

    private companion object {
        const val MIN_MIDI = 24
        const val MAX_MIDI = 96
        const val MIN_VOICE_TYPE_SPAN = 5
        const val SHORT_SAMPLE_MS = 2_000L

        const val WAVEFORM_BARS = 56
        const val WAVEFORM_GAIN = 4f
        const val WAVEFORM_NOISE_FLOOR = 180
        const val WAVEFORM_DECAY = 0.82f
    }
}
