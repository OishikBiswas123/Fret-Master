package com.fretmaster.ui.riffs

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.RiffPlayer
import com.fretmaster.audio.RiffRecorder
import com.fretmaster.data.repository.RiffRepository
import com.fretmaster.data.repository.RiffTake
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
    val isFinalizing: Boolean = false,
    val elapsedMs: Long = 0L,
    val level: Float = 0f,
    val takes: List<RiffTake> = emptyList(),
    val playingId: String? = null,
    val error: String? = null,
)

/**
 * Owns the microphone recording session, take list and one-at-a-time playback.
 * Recording is capped at five minutes so a forgotten session cannot fill the
 * phone.
 */
class RiffRecorderViewModel(
    private val repository: RiffRepository,
    private val recorder: RiffRecorder,
    private val player: RiffPlayer,
) : ViewModel() {

    private val _state = MutableStateFlow(RiffRecorderState())
    val state: StateFlow<RiffRecorderState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var recordingStartedAt = 0L
    private var currentFile: java.io.File? = null

    init {
        viewModelScope.launch { refreshTakes() }
    }

    fun startRecording() {
        val current = _state.value
        if (current.isRecording || current.isFinalizing) return

        stopPlayback()
        val file = repository.newTakeFile()
        if (!recorder.start(file, viewModelScope)) {
            _state.update {
                it.copy(error = "Could not start the microphone. Check the permission and try again.")
            }
            return
        }

        recordingStartedAt = SystemClock.elapsedRealtime()
        currentFile = file
        _state.update { it.copy(isRecording = true, elapsedMs = 0L, level = 0f, error = null) }
        startTicker()
    }

    fun stopRecording() {
        if (!_state.value.isRecording) return
        tickerJob?.cancel()
        tickerJob = null
        _state.update { it.copy(isRecording = false, isFinalizing = true, level = 0f) }

        val file = currentFile
        currentFile = null
        viewModelScope.launch {
            val bytes = recorder.stopAndWait()
            if (file != null && bytes < MIN_KEEP_BYTES) {
                withContext(Dispatchers.IO) { repository.deleteFile(file) }
                _state.update {
                    it.copy(error = "That take was too short to keep. Hold record a little longer.")
                }
            }
            refreshTakes()
            _state.update { it.copy(isFinalizing = false, elapsedMs = 0L, level = 0f) }
        }
    }

    fun playTake(take: RiffTake) {
        if (_state.value.isRecording || _state.value.isFinalizing) return
        if (_state.value.playingId == take.id) {
            stopPlayback()
            return
        }
        val started = player.play(take.file) {
            _state.update { it.copy(playingId = null) }
        }
        if (started) {
            _state.update { it.copy(playingId = take.id, error = null) }
        } else {
            _state.update { it.copy(error = "That take could not be played.") }
        }
    }

    fun stopPlayback() {
        player.stop()
        _state.update { it.copy(playingId = null) }
    }

    fun deleteTake(take: RiffTake) {
        if (_state.value.playingId == take.id) stopPlayback()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.delete(take) }
            refreshTakes()
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun stopAll() {
        stopPlayback()
        if (_state.value.isRecording) stopRecording()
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

    private suspend fun refreshTakes() {
        val takes = withContext(Dispatchers.IO) { repository.list() }
        _state.update { it.copy(takes = takes) }
    }

    override fun onCleared() {
        tickerJob?.cancel()
        player.stop()
        recorder.release()
        super.onCleared()
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RiffRecorderViewModel(
                repository = RiffRepository(app),
                recorder = RiffRecorder(),
                player = RiffPlayer(),
            ) as T
        }
    }

    private companion object {
        const val MAX_RECORD_MS = 5 * 60 * 1000L
        const val TICK_MS = 80L

        /** 44.1 kHz mono 16-bit: anything under a third of a second is a mis-tap. */
        const val MIN_KEEP_BYTES = 44_100L / 3 * 2
    }
}
