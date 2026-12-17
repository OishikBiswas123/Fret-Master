package com.fretmaster.ui.slowdown

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fretmaster.FretMasterApp
import com.fretmaster.audio.AudioFocusGuard
import com.fretmaster.audio.SlowDownPlayer
import com.fretmaster.data.repository.RiffRepository
import com.fretmaster.data.repository.RiffTake
import com.fretmaster.music.MAX_PRACTICE_SPEED
import com.fretmaster.music.MIN_PRACTICE_SPEED
import com.fretmaster.music.pitchFactorForSemitones
import com.fretmaster.music.sanitizePitchSemitones
import com.fretmaster.music.sanitizePracticeSpeed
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

data class SlowDownState(
    val sourceName: String? = null,
    val sourceKey: String? = null,
    val isLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val speed: Float = 0.75f,
    val pitchSemitones: Int = 0,
    val loop: Boolean = true,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val takes: List<RiffTake> = emptyList(),
    val error: String? = null,
)

/**
 * Drives one slow-downer source at a time. Either an imported audio file or one
 * of the app's own riff takes can be loaded; tempo and pitch are independent.
 */
class SlowDownViewModel(
    private val repository: RiffRepository,
    private val player: SlowDownPlayer,
    private val appContext: Context,
    private val focus: AudioFocusGuard,
) : ViewModel() {

    private val _state = MutableStateFlow(SlowDownState())
    val state: StateFlow<SlowDownState> = _state.asStateFlow()

    private var tickerJob: Job? = null

    init {
        focus.onFocusLost = { stopPlayback() }
        focus.onBecomingNoisy = { stopPlayback() }

        viewModelScope.launch {
            val takes = withContext(Dispatchers.IO) { repository.list() }
            _state.update { it.copy(takes = takes) }
        }
    }

    fun loadTake(take: RiffTake) {
        load(
            uri = Uri.fromFile(take.file),
            name = take.displayName,
            key = "take:${take.id}",
        )
    }

    fun loadUri(context: Context, uri: Uri) {
        val name = runCatching { displayNameFor(context, uri) }.getOrNull()
            ?: uri.lastPathSegment
            ?: "Imported audio"
        load(uri = uri, name = name, key = "uri:$uri")
    }

    private fun load(uri: Uri, name: String, key: String) {
        stopTicker()
        _state.update {
            it.copy(
                sourceName = name,
                sourceKey = key,
                isLoaded = false,
                isLoading = true,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                error = null,
            )
        }

        player.release()
        focus.release()
        val snapshot = _state.value
        player.setSpeed(snapshot.speed)
        player.setPitch(pitchFactorForSemitones(snapshot.pitchSemitones))
        val started = player.load(
            context = appContext,
            uri = uri,
            onReady = {
                player.setLooping(_state.value.loop)
                val playing = focus.acquire() && player.play()
                _state.update {
                    it.copy(
                        isLoaded = true,
                        isLoading = false,
                        isPlaying = playing,
                        durationMs = player.durationMs,
                    )
                }
                if (playing) startTicker() else stopTicker()
            },
            onFinished = {
                focus.release()
                _state.update {
                    it.copy(isPlaying = false, positionMs = it.durationMs)
                }
                stopTicker()
            },
            onError = { message ->
                stopTicker()
                focus.release()
                _state.update {
                    it.copy(
                        isLoaded = false,
                        isLoading = false,
                        isPlaying = false,
                        error = message,
                    )
                }
            },
        )

        if (!started && _state.value.error == null) {
            _state.update {
                it.copy(isLoading = false, error = "That audio file could not be opened.")
            }
        }
    }

    fun togglePlayback() {
        val current = _state.value
        if (!current.isLoaded) return
        if (current.isPlaying) {
            player.pause()
            focus.release()
            stopTicker()
            _state.update {
                it.copy(isPlaying = false, positionMs = player.positionMs)
            }
        } else {
            if (!focus.acquire()) {
                _state.update { it.copy(error = "Another app is using the audio.") }
                return
            }
            val playing = player.play()
            val error = if (playing) null else "This device could not apply those tempo and pitch settings."
            _state.update { it.copy(isPlaying = playing, error = error) }
            if (playing) startTicker() else focus.release()
        }
    }

    fun setSpeed(value: Float) {
        val speed = sanitizePracticeSpeed(value)
        if (player.setSpeed(speed)) {
            _state.update { it.copy(speed = speed) }
        } else {
            _state.update { it.copy(error = "This device could not apply that tempo.") }
        }
    }

    fun setPitch(semitones: Int) {
        val pitch = sanitizePitchSemitones(semitones)
        if (player.setPitch(pitchFactorForSemitones(pitch))) {
            _state.update { it.copy(pitchSemitones = pitch) }
        } else {
            _state.update { it.copy(error = "This device could not apply that pitch shift.") }
        }
    }

    fun nudgePitch(delta: Int) {
        setPitch(_state.value.pitchSemitones + delta)
    }

    fun resetTempoAndPitch() {
        setSpeed(1f)
        setPitch(0)
    }

    fun toggleLoop() {
        val loop = !_state.value.loop
        player.setLooping(loop)
        _state.update { it.copy(loop = loop) }
    }

    fun seekTo(positionMs: Long) {
        val duration = _state.value.durationMs
        val target = positionMs.coerceIn(0L, if (duration > 0) duration else Long.MAX_VALUE)
        player.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun stopPlayback() {
        if (!_state.value.isPlaying) return
        player.pause()
        focus.release()
        stopTicker()
        _state.update { it.copy(isPlaying = false, positionMs = player.positionMs) }
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                _state.update {
                    it.copy(
                        positionMs = player.positionMs,
                        durationMs = player.durationMs,
                    )
                }
                delay(TICK_MS)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    override fun onCleared() {
        stopTicker()
        player.release()
        focus.release()
        super.onCleared()
    }

    private fun displayNameFor(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }

    class Factory(private val app: FretMasterApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SlowDownViewModel(
                repository = RiffRepository(app),
                player = SlowDownPlayer(),
                appContext = app.applicationContext,
                focus = AudioFocusGuard(app),
            ) as T
        }
    }

    companion object {
        const val TICK_MS = 120L

        val SPEED_STEPS = listOf(
            MIN_PRACTICE_SPEED,
            0.75f,
            1.0f,
            1.25f,
            1.5f,
            MAX_PRACTICE_SPEED,
        )

        val PITCH_STEPS = listOf(
            -12,
            -5,
            -2,
            0,
            2,
            5,
            12,
        )
    }
}
