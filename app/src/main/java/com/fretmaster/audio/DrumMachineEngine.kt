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
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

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
        DrumVoice.entries.associateWith { synthesize(it) }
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
    // Synthesis
    // ---------------------------------------------------------------------

    private fun synthesize(voice: DrumVoice): ShortArray {
        val seconds = when (voice) {
            DrumVoice.KICK -> 0.50
            DrumVoice.SNARE -> 0.32
            DrumVoice.CLOSED_HAT -> 0.11
            DrumVoice.OPEN_HAT -> 0.45
            DrumVoice.CLAP -> 0.36
            DrumVoice.LOW_TOM -> 0.42
        }
        val totalSamples = (sampleRate * seconds).toInt().coerceAtLeast(1)
        val random = Random(voice.ordinal * 7919L + 17L)
        val buffer = ShortArray(totalSamples)

        var phase = 0.0
        var previousNoise = 0.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val noise = random.nextDouble() * 2.0 - 1.0
            // First difference: a cheap high-pass that makes hats and claps
            // bright without needing a filter design.
            val highPassed = (noise - previousNoise) * 0.5
            previousNoise = noise

            val sample = when (voice) {
                DrumVoice.KICK -> {
                    val frequency = 44.0 + 112.0 * exp(-t * 38.0)
                    phase += 2.0 * PI * frequency / sampleRate
                    val body = sin(phase) * exp(-t * 8.5)
                    val click = noise * exp(-t * 900.0) * 0.30
                    body * 0.92 + click
                }

                DrumVoice.SNARE -> {
                    val tone = sin(2.0 * PI * 185.0 * t) * exp(-t * 26.0) * 0.28
                    val rattle = highPassed * exp(-t * 15.0) * 0.78
                    tone + rattle
                }

                DrumVoice.CLOSED_HAT ->
                    highPassed * exp(-t * 85.0) * 0.62

                DrumVoice.OPEN_HAT ->
                    highPassed * exp(-t * 8.5) * 0.48

                DrumVoice.CLAP -> {
                    val first = exp(-t * 95.0)
                    val second = if (t > 0.010) exp(-(t - 0.010) * 95.0) * 0.75 else 0.0
                    val third = if (t > 0.020) exp(-(t - 0.020) * 70.0) * 0.9 else 0.0
                    val tail = exp(-t * 9.0) * 0.18
                    highPassed * (first + second + third) + noise * tail
                }

                DrumVoice.LOW_TOM -> {
                    val frequency = 92.0 + 118.0 * exp(-t * 22.0)
                    phase += 2.0 * PI * frequency / sampleRate
                    val body = sin(phase) * exp(-t * 7.5) * 0.88
                    body + noise * exp(-t * 320.0) * 0.14
                }
            }

            // Soft saturation keeps a busy pattern from clipping the mix.
            val shaped = tanh(sample * 1.15) * 0.92
            buffer[i] = (shaped * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buffer
    }

    private companion object {
        const val PREVIEW_MIN_VOLUME = 0.55f
        const val RELEASE_JOIN_MS = 300L
    }
}
