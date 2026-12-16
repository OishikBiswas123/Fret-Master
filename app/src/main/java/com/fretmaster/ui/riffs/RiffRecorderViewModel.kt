package com.fretmaster.ui.riffs

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioFocusGuard
import com.fretmaster.audio.ClickTrack
import com.fretmaster.audio.DrumMachineEngine
import com.fretmaster.audio.DrumPatternRenderer
import com.fretmaster.audio.RiffPlayer
import com.fretmaster.audio.RiffRecorder
import com.fretmaster.audio.WavCodec
import com.fretmaster.data.repository.DrumPatternStore
import com.fretmaster.data.repository.RiffRepository
import com.fretmaster.data.repository.RiffTake
import com.fretmaster.music.DRUM_MAX_BPM
import com.fretmaster.music.DRUM_MIN_BPM
import com.fretmaster.music.DRUM_PRESETS
import com.fretmaster.music.DrumPattern
import com.fretmaster.music.RiffAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RiffRecorderState(
    val isRecording: Boolean = false,
    val isCountingIn: Boolean = false,
    val countInBeat: Int = 0,
    val isFinalizing: Boolean = false,
    val elapsedMs: Long = 0L,
    val level: Float = 0f,
    val takes: List<RiffTake> = emptyList(),
    val playingId: String? = null,
    val analyzingId: String? = null,
    val countInEnabled: Boolean = true,
    val jamEnabled: Boolean = false,
    val jamMix: Boolean = true,
    val jamLabel: String = "Rock",
    val jamBpm: Int = 110,
    val error: String? = null,
)

/**
 * Owns the microphone session, the jam groove, take analysis and one-at-a-time
 * playback. Recording is capped at five minutes so a forgotten session cannot
 * fill the phone.
 */
class RiffRecorderViewModel(
    private val repository: RiffRepository,
    private val recorder: RiffRecorder,
    private val player: RiffPlayer,
    private val drumEngine: DrumMachineEngine,
    drumStore: DrumPatternStore,
    private val focus: AudioFocusGuard,
    private val appContext: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(RiffRecorderState())
    val state: StateFlow<RiffRecorderState> = _state.asStateFlow()

    private val savedGroove = drumStore.load()?.takeUnless { it.pattern.isEmpty() }
    private val jamPattern: DrumPattern = savedGroove?.pattern ?: DRUM_PRESETS.first().pattern

    private var tickerJob: Job? = null
    private var startJob: Job? = null
    private var recordingStartedAt = 0L
    private var currentFile: java.io.File? = null
    private var jamOffsetSamples = 0
    private var jamBpmUsed = 110
    private var jamUsed = false
    private var jamMixUsed = false

    init {
        focus.onFocusLost = {
            stopPlayback()
            if (_state.value.isRecording) stopRecording()
            cancelCountIn()
        }
        focus.onBecomingNoisy = { stopPlayback() }

        val groove = savedGroove
        if (groove != null) {
            _state.update { it.copy(jamLabel = groove.presetName, jamBpm = groove.bpm) }
        } else {
            val fallback = DRUM_PRESETS.first()
            _state.update { it.copy(jamLabel = fallback.name, jamBpm = fallback.bpm) }
        }
        viewModelScope.launch { refreshTakes() }
    }

    // ---------------------------------------------------------------------
    // Recording
    // ---------------------------------------------------------------------

    fun startRecording() {
        val current = _state.value
        if (current.isRecording || current.isCountingIn || current.isFinalizing) return

        stopPlayback()
        cancelCountIn()
        val file = repository.newTakeFile()
        currentFile = file
        jamUsed = current.jamEnabled
        jamMixUsed = current.jamMix
        jamBpmUsed = current.jamBpm
        jamOffsetSamples = 0

        _state.update {
            it.copy(
                error = null,
                elapsedMs = 0L,
                level = 0f,
                isCountingIn = current.countInEnabled,
                countInBeat = if (current.countInEnabled) COUNT_IN_BEATS else 0,
            )
        }

        startJob = viewModelScope.launch {
            if (current.countInEnabled) {
                val beatMs = 60_000L / current.jamBpm.coerceAtLeast(1)
                for (beat in COUNT_IN_BEATS downTo 1) {
                    if (!isActive) return@launch
                    _state.update { it.copy(countInBeat = beat) }
                    ClickTrack.click(appContext, accent = beat == COUNT_IN_BEATS)
                    delay(beatMs)
                }
            }
            if (!isActive) return@launch

            _state.update { it.copy(isCountingIn = false, countInBeat = 0) }

            if (!focus.acquire(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)) {
                repository.deleteFile(file)
                _state.update {
                    it.copy(error = "Another app is using the audio. Close it and try again.")
                }
                return@launch
            }

            if (!recorder.start(file, viewModelScope)) {
                focus.release()
                repository.deleteFile(file)
                _state.update {
                    it.copy(error = "Could not start the microphone. Check the permission and try again.")
                }
                return@launch
            }

            recordingStartedAt = SystemClock.elapsedRealtime()
            _state.update { it.copy(isRecording = true, elapsedMs = 0L, level = 0f) }

            if (jamUsed) {
                drumEngine.start(
                    bpm = jamBpmUsed,
                    pattern = jamPattern,
                    volume = JAM_VOLUME,
                )
                val drumStartedAt = SystemClock.elapsedRealtime()
                jamOffsetSamples = (((drumStartedAt - recordingStartedAt) *
                    WavCodec.SAMPLE_RATE) / 1000L)
                    .toInt()
                    .coerceIn(0, WavCodec.SAMPLE_RATE / 4)
            }

            startTicker()
        }
    }

    fun stopRecording() {
        cancelCountIn()
        if (!_state.value.isRecording) return
        tickerJob?.cancel()
        tickerJob = null
        _state.update { it.copy(isRecording = false, isFinalizing = true, level = 0f) }
        drumEngine.stop()

        val file = currentFile
        currentFile = null
        val shouldMix = jamUsed && jamMixUsed
        val offset = jamOffsetSamples
        jamUsed = false
        jamMixUsed = false

        viewModelScope.launch {
            val bytes = recorder.stopAndWait()
            focus.release()

            if (file == null || bytes < MIN_KEEP_BYTES) {
                if (file != null) withContext(Dispatchers.IO) { repository.deleteFile(file) }
                _state.update {
                    it.copy(
                        isFinalizing = false,
                        elapsedMs = 0L,
                        level = 0f,
                        error = "That take was too short to keep. Hold record a little longer.",
                    )
                }
                return@launch
            }

            val analysis = withContext(Dispatchers.IO) {
                if (shouldMix) bakeDrums(file, offset)
                WavCodec.trimSilence(file)

                val samples = WavCodec.readSamples(
                    file,
                    WavCodec.SAMPLE_RATE * ANALYSIS_MAX_SECONDS,
                )
                withContext(Dispatchers.Default) { RiffAnalyzer.analyze(samples) }
            }
            withContext(Dispatchers.IO) { repository.saveAnalysis(file, analysis) }

            refreshTakes()
            _state.update { it.copy(isFinalizing = false, elapsedMs = 0L, level = 0f) }
        }
    }

    fun analyzeTake(take: RiffTake) {
        if (_state.value.analyzingId != null) return
        _state.update { it.copy(analyzingId = take.id) }
        viewModelScope.launch {
            val analysis = withContext(Dispatchers.IO) {
                val samples = WavCodec.readSamples(
                    take.file,
                    WavCodec.SAMPLE_RATE * ANALYSIS_MAX_SECONDS,
                )
                withContext(Dispatchers.Default) { RiffAnalyzer.analyze(samples) }
            }
            withContext(Dispatchers.IO) { repository.saveAnalysis(take.file, analysis) }
            refreshTakes()
            _state.update { it.copy(analyzingId = null) }
        }
    }

    // ---------------------------------------------------------------------
    // Playback
    // ---------------------------------------------------------------------

    fun playTake(take: RiffTake) {
        if (_state.value.isRecording || _state.value.isCountingIn || _state.value.isFinalizing) return
        if (_state.value.playingId == take.id) {
            stopPlayback()
            return
        }
        if (!focus.acquire()) {
            _state.update { it.copy(error = "Another app is using the audio. Close it and try again.") }
            return
        }
        val started = player.play(take.file) {
            focus.release()
            _state.update { it.copy(playingId = null) }
        }
        if (started) {
            _state.update { it.copy(playingId = take.id, error = null) }
        } else {
            focus.release()
            _state.update { it.copy(error = "That take could not be played.") }
        }
    }

    fun stopPlayback() {
        player.stop()
        if (_state.value.playingId != null) focus.release()
        _state.update { it.copy(playingId = null) }
    }

    fun deleteTake(take: RiffTake) {
        if (_state.value.playingId == take.id) stopPlayback()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.delete(take) }
            refreshTakes()
        }
    }

    // ---------------------------------------------------------------------
    // Options
    // ---------------------------------------------------------------------

    fun setCountIn(enabled: Boolean) {
        _state.update { it.copy(countInEnabled = enabled) }
    }

    fun setJamEnabled(enabled: Boolean) {
        _state.update { it.copy(jamEnabled = enabled) }
    }

    fun setJamMix(enabled: Boolean) {
        _state.update { it.copy(jamMix = enabled) }
    }

    fun setJamBpm(value: Int) {
        _state.update { it.copy(jamBpm = value.coerceIn(DRUM_MIN_BPM, DRUM_MAX_BPM)) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun stopAll() {
        stopPlayback()
        cancelCountIn()
        if (_state.value.isRecording) stopRecording()
        drumEngine.stop()
        if (!_state.value.isRecording && !_state.value.isFinalizing) focus.release()
    }

    // ---------------------------------------------------------------------
    // Internals
    // ---------------------------------------------------------------------

    private fun cancelCountIn() {
        startJob?.cancel()
        startJob = null
        if (_state.value.isCountingIn) {
            _state.update { it.copy(isCountingIn = false, countInBeat = 0) }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                val elapsed = SystemClock.elapsedRealtime() - recordingStartedAt
                _state.update { it.copy(elapsedMs = elapsed, level = recorder.level.value) }
                if (elapsed >= MAX_RECORD_MS) {
                    stopRecording()
                    break
                }
                delay(TICK_MS)
            }
        }
    }

    private fun bakeDrums(file: java.io.File, offsetSamples: Int) {
        val durationMs = WavCodec.durationMsOf(file) + TRAIL_MS
        if (durationMs <= 0) return
        val overlay = DrumPatternRenderer.render(
            pattern = jamPattern,
            bpm = jamBpmUsed,
            durationMs = durationMs,
            gain = 1f,
        )
        WavCodec.mixIn(file, overlay, offsetSamples, JAM_MIX_GAIN)
    }

    private suspend fun refreshTakes() {
        val takes = withContext(Dispatchers.IO) { repository.list() }
        _state.update { it.copy(takes = takes) }
    }

    override fun onCleared() {
        startJob?.cancel()
        tickerJob?.cancel()
        player.stop()
        drumEngine.release()
        recorder.release()
        focus.release()
        super.onCleared()
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RiffRecorderViewModel(
                repository = RiffRepository(app),
                recorder = RiffRecorder(),
                player = RiffPlayer(),
                drumEngine = DrumMachineEngine(),
                drumStore = DrumPatternStore(app),
                focus = AudioFocusGuard(app),
                appContext = app.applicationContext,
            ) as T
        }
    }

    private companion object {
        const val MAX_RECORD_MS = 5 * 60 * 1000L
        const val TICK_MS = 80L
        const val COUNT_IN_BEATS = 4
        const val JAM_VOLUME = 0.55f
        const val JAM_MIX_GAIN = 0.42f
        const val TRAIL_MS = 400L
        const val ANALYSIS_MAX_SECONDS = 45

        /** 44.1 kHz mono 16-bit: anything under a third of a second is a mis-tap. */
        const val MIN_KEEP_BYTES = 44_100L / 3 * 2
    }
}
