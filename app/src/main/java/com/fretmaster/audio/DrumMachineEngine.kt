package com.fretmaster.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.fretmaster.music.DRUM_MAX_BPM
import com.fretmaster.music.DRUM_MIN_BPM
import com.fretmaster.music.DRUM_STEPS
import com.fretmaster.music.DrumPattern
import com.fretmaster.music.DrumVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A tiny synthesized drum kit and a 16-step sequencer.
 *
 * The kit is generated once into short PCM buffers, so the app ships no audio
 * assets and never decodes anything while a pattern is running. Like the
 * metronome, it drives itself from a daemon thread and exposes the current step
 * as a [StateFlow] for the playhead.
 */
class DrumMachineEngine {

    private val sampleRate = 44100

    private var timingThread: Thread? = null

    @Volatile private var running = false
    @Volatile private var released = false
    @Volatile private var bpm = 110
    @Volatile private var pattern: DrumPattern = DrumPattern.empty()
    @Volatile private var volume = 0.9f

    private val _currentStep = MutableStateFlow(-1)
    val currentStep: StateFlow<Int> = _currentStep.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    /** One cached AudioTrack per voice, so playback never allocates mid-bar. */
    private val tracks = mutableMapOf<DrumVoice, AudioTrack>()

    private val samples: Map<DrumVoice, ShortArray> by lazy {
        DrumKitSynth.samples(sampleRate)
    }

    fun start(bpm: Int, pattern: DrumPattern, volume: Float) {
        if (released) return
        update(bpm, pattern, volume)
        if (running) return

        running = true
        _isPlaying.value = true
        _currentStep.value = -1

        timingThread = Thread {
            runLoop()
        }.apply {
            name = "drum-machine"
            isDaemon = true
            start()
        }
    }

    /** Applies live edits without restarting the bar. */
    fun update(bpm: Int, pattern: DrumPattern, volume: Float) {
        this.bpm = bpm.coerceIn(DRUM_MIN_BPM, DRUM_MAX_BPM)
        this.pattern = pattern
        this.volume = volume.coerceIn(0f, 1f)
    }

    /** Plays one drum hit immediately, for auditioning a voice. */
    fun preview(voice: DrumVoice) {
        if (released) return
        playVoice(voice, volume.coerceAtLeast(PREVIEW_MIN_VOLUME))
    }

    fun stop() {
        running = false
        timingThread?.interrupt()
        timingThread = null
        _currentStep.value = -1
        _isPlaying.value = false
    }

    fun release() {
        released = true
        val thread = timingThread
        stop()
        if (thread != null && thread !== Thread.currentThread()) {
            try {
                thread.join(RELEASE_JOIN_MS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        synchronized(this) {
            tracks.values.forEach { track ->
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
            tracks.clear()
        }
    }

    private fun runLoop() {
        var step = 0
        var nextStepTime = System.nanoTime()

        while (running && !Thread.currentThread().isInterrupted) {
            // A 16-step bar is four beats, so one step is a sixteenth note.
            val intervalNs = 60_000_000_000L / (bpm.toLong() * 4L)
            val now = System.nanoTime()

            if (now >= nextStepTime) {
                // If the scheduler fell far behind (GC, screen freeze), skip the
                // missed steps instead of firing a burst of them.
                if (now - nextStepTime > intervalNs * 2) {
                    nextStepTime = now
                }
                val snapshot = pattern
                for (voice in DrumVoice.entries) {
                    if (snapshot.isOn(voice, step)) {
                        playVoice(voice, volume)
                    }
                }
                _currentStep.value = step
                step = (step + 1) % DRUM_STEPS
                nextStepTime += intervalNs
            } else {
                val sleepNs = nextStepTime - now
                if (sleepNs > 1_000_000) {
                    try {
                        Thread.sleep(sleepNs / 1_000_000, (sleepNs % 1_000_000).toInt())
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            }
        }
        _currentStep.value = -1
        _isPlaying.value = false
    }

    private fun playVoice(voice: DrumVoice, level: Float) {
        if (released || level <= 0.001f) return
        val track = trackFor(voice) ?: return
        try {
            track.stop()
            track.setVolume(level)
            track.reloadStaticData()
            track.play()
        } catch (_: Exception) {
        }
    }

    @Synchronized
    private fun trackFor(voice: DrumVoice): AudioTrack? {
        if (released) return null
        tracks[voice]?.let { return it }
        return try {
            val buffer = samples[voice] ?: return null
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            tracks[voice] = track
            track
        } catch (_: Exception) {
            null
        }
    }

    // ---------------------------------------------------------------------
    // Synthesis lives in DrumKitSynth so the offline renderer can share it.
    // ---------------------------------------------------------------------

    private companion object {
        const val PREVIEW_MIN_VOLUME = 0.55f
        const val RELEASE_JOIN_MS = 300L
    }
}
