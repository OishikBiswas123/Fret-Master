package com.fretmaster.ui.scale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fretmaster.audio.AudioRecorder
import com.fretmaster.audio.PitchDetector
import com.fretmaster.audio.PitchResult
import com.fretmaster.audio.VoiceRangeTracker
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

enum class ScanStep { IDLE, LISTENING, COMPLETE }

data class ScaleFinderState(
    val step: ScanStep = ScanStep.IDLE,
    val currentNote: String = "",
    val currentFrequency: Float = 0f,
    val liveLowNote: String = "",
    val liveHighNote: String = "",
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
    private val tracker = VoiceRangeTracker()
    private var scanJob: Job? = null

    fun startScan() {
        scanJob?.cancel()
        tracker.start(System.currentTimeMillis())
        _state.value = ScaleFinderState(step = ScanStep.LISTENING)

        scanJob = viewModelScope.launch {
            try {
                recorder.startRecording()
                    .map { buffer -> detector.detect(buffer) }
                    .flowOn(Dispatchers.Default)
                    .collect { result -> onFrame(result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                stopListening()
                _state.update {
                    it.copy(step = ScanStep.IDLE, error = "Microphone error: ${e.message}")
                }
            }
        }
    }

    private fun onFrame(result: PitchResult?) {
        if (_state.value.step != ScanStep.LISTENING) return
        val now = System.currentTimeMillis()
        if (result != null) tracker.onPitch(result.midi, now)

        when (val finish = tracker.tick(now)) {
            is VoiceRangeTracker.Finish.Range -> completeScan(finish.lowMidi, finish.highMidi)
            VoiceRangeTracker.Finish.NoVoice -> {
                stopListening()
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
            null -> publishProgress(result, now)
        }
    }

    private fun publishProgress(result: PitchResult?, now: Long) {
        val snapshot = tracker.snapshot(now)
        _state.update {
            it.copy(
                currentNote = result?.noteName ?: it.currentNote,
                currentFrequency = result?.frequency ?: it.currentFrequency,
                liveLowNote = snapshot.lowMidi?.let(::midiToNoteName).orEmpty(),
                liveHighNote = snapshot.highMidi?.let(::midiToNoteName).orEmpty(),
                elapsedMs = snapshot.elapsedMs.toInt(),
                error = "",
            )
        }
    }

    /** The "Finish scan" button: keep whatever range was heard so far. */
    fun finishScan() {
        if (_state.value.step != ScanStep.LISTENING) return
        when (val finish = tracker.finish()) {
            is VoiceRangeTracker.Finish.Range -> completeScan(finish.lowMidi, finish.highMidi)
            VoiceRangeTracker.Finish.NoVoice ->
                _state.update { it.copy(error = "Sing or hum a note first, then tap Finish.") }
        }
    }

    private fun completeScan(lowMidi: Int, highMidi: Int) {
        stopListening()
        val low = lowMidi.coerceIn(MIN_MIDI, MAX_MIDI)
        val high = maxOf(highMidi.coerceIn(MIN_MIDI, MAX_MIDI), low)
        _state.update {
            it.copy(
                step = ScanStep.COMPLETE,
                lowNote = midiToNoteName(low),
                lowMidi = low,
                highNote = midiToNoteName(high),
                highMidi = high,
                // A note or two is not enough to name a voice type honestly.
                voiceType = if (high - low >= MIN_VOICE_TYPE_SPAN) classifyVoiceType(low, high) else null,
                currentNote = "",
                currentFrequency = 0f,
                liveLowNote = "",
                liveHighNote = "",
                elapsedMs = 0,
                error = "",
            )
        }
    }

    fun cancelScan() {
        stopListening()
        _state.update {
            if (it.step == ScanStep.LISTENING) {
                it.copy(
                    step = ScanStep.IDLE,
                    currentNote = "",
                    currentFrequency = 0f,
                    liveLowNote = "",
                    liveHighNote = "",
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
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
    }

    private companion object {
        const val MIN_MIDI = 24
        const val MAX_MIDI = 96
        const val MIN_VOICE_TYPE_SPAN = 4
    }
}
