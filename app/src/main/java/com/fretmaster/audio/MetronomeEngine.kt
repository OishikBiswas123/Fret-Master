package com.fretmaster.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class MetronomeEngine {

    private val sampleRate = 44100
    private var timingThread: Thread? = null

    @Volatile private var running = false
    @Volatile private var bpm = 120
    @Volatile private var timeSignature = TimeSignature.FOUR_FOUR
    @Volatile private var subdivision = Subdivision.QUARTER
    @Volatile private var clickSound = ClickSound.WOOD_BLOCK
    @Volatile private var accentVolume = 1.0f
    @Volatile private var regularVolume = 0.7f

    private val _currentBeat = MutableStateFlow(BeatState(0, 0, 0, false))
    val currentBeat: StateFlow<BeatState> = _currentBeat.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    data class BeatState(val measure: Int, val beat: Int, val totalBeats: Int, val isAccent: Boolean)

    /** One cached AudioTrack per click variant, so clicks never allocate during playback. */
    private val tracks = mutableMapOf<Pair<ClickSound, Boolean>, AudioTrack>()

    fun start(
        bpm: Int,
        timeSignature: TimeSignature,
        subdivision: Subdivision,
        clickSound: ClickSound,
        accentVolume: Float,
        regularVolume: Float,
    ) {
        update(bpm, timeSignature, subdivision, clickSound, accentVolume, regularVolume)
        if (running) return

        running = true
        _isPlaying.value = true

        timingThread = Thread {
            runLoop()
        }.apply {
            name = "metronome-timing"
            isDaemon = true
            start()
        }
    }

    /** Applies live changes without restarting the measure. */
    fun update(
        bpm: Int,
        timeSignature: TimeSignature,
        subdivision: Subdivision,
        clickSound: ClickSound,
        accentVolume: Float,
        regularVolume: Float,
    ) {
        this.bpm = bpm.coerceIn(20, 300)
        this.timeSignature = timeSignature
        this.subdivision = subdivision
        this.clickSound = clickSound
        this.accentVolume = accentVolume.coerceIn(0f, 1f)
        this.regularVolume = regularVolume.coerceIn(0f, 1f)
    }

    fun stop() {
        running = false
        timingThread?.interrupt()
        timingThread = null
        _currentBeat.value = BeatState(0, 0, 0, false)
        _isPlaying.value = false
    }

    fun release() {
        stop()
        tracks.values.forEach { track ->
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
        tracks.clear()
    }

    private fun runLoop() {
        var measure = 1
        var beat = 0
        var sub = 0
        var nextBeatTime = System.nanoTime()

        while (running && !Thread.currentThread().isInterrupted) {
            val division = subdivision.beatDivision.coerceAtLeast(1)
            val intervalNs = 60_000_000_000L / (bpm.toLong() * division)
            val now = System.nanoTime()

            if (now >= nextBeatTime) {
                // If the scheduler fell far behind (screen freeze, GC), skip the
                // missed clicks instead of firing a burst of them.
                if (now - nextBeatTime > intervalNs * 2) {
                    nextBeatTime = now
                }
                val isAccent = beat == 0 && sub == 0
                val volume = when {
                    isAccent -> accentVolume
                    sub == 0 -> regularVolume
                    else -> regularVolume * SUBDIVISION_VOLUME
                }
                playClick(clickSound, isAccent, volume)

                if (sub == 0) {
                    _currentBeat.value = BeatState(
                        measure = measure,
                        beat = beat + 1,
                        totalBeats = timeSignature.beats,
                        isAccent = isAccent,
                    )
                }

                sub++
                if (sub >= division) {
                    sub = 0
                    beat++
                    if (beat >= timeSignature.beats) {
                        beat = 0
                        measure++
                    }
                }
                nextBeatTime += intervalNs
            } else {
                val sleepNs = nextBeatTime - now
                if (sleepNs > 1_000_000) {
                    try {
                        Thread.sleep(sleepNs / 1_000_000, (sleepNs % 1_000_000).toInt())
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            }
        }
        _isPlaying.value = false
    }

    private fun playClick(sound: ClickSound, accent: Boolean, volume: Float) {
        if (volume <= 0.001f) return
        val track = trackFor(sound, accent) ?: return
        try {
            track.setVolume(volume)
            track.stop()
            track.reloadStaticData()
            track.play()
        } catch (_: Exception) {
        }
    }

    @Synchronized
    private fun trackFor(sound: ClickSound, accent: Boolean): AudioTrack? {
        val key = sound to accent
        tracks[key]?.let { return it }
        return try {
            val buffer = generateClick(sound, accent)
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
            tracks[key] = track
            track
        } catch (_: Exception) {
            null
        }
    }

    private fun generateClick(sound: ClickSound, isAccent: Boolean): ShortArray {
        val durationMs = if (isAccent) 40 else 25
        val numSamples = sampleRate * durationMs / 1000
        val buffer = ShortArray(numSamples)
        val gain = (if (isAccent) 1.0f else 0.72f) * 0.8f

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val envelope = exp(-15.0 * t)

            val sample = when (sound) {
                ClickSound.WOOD_BLOCK -> {
                    val noise = (Math.random() * 2 - 1)
                    val freq = 600.0 + Math.random() * 400.0
                    (noise * sin(2.0 * PI * freq * t)).toFloat() * envelope.toFloat()
                }
                ClickSound.COWBELL -> {
                    val freq = if (isAccent) 1200.0 else 800.0
                    (sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 2.0 * t)).toFloat() * envelope.toFloat()
                }
                ClickSound.STICK_CLICK -> {
                    if (t < 0.003) (1.0 - t / 0.003).toFloat() else 0f
                }
                ClickSound.ELECTRONIC -> {
                    val freq = if (isAccent) 1500.0 else 1000.0
                    (if (sin(2.0 * PI * freq * t) > 0) 1f else -1f) * envelope.toFloat() * 0.5f
                }
                ClickSound.HI_HAT -> {
                    val noise = (Math.random() * 2 - 1).toFloat()
                    noise * exp(-25.0 * t).toFloat()
                }
                ClickSound.SNARE -> {
                    val noise = (Math.random() * 2 - 1).toFloat() * 0.7f
                    val tone = sin(2.0 * PI * 200.0 * t).toFloat() * 0.3f
                    (noise + tone) * exp(-18.0 * t).toFloat()
                }
            }

            buffer[i] = (sample * gain * Short.MAX_VALUE.toFloat()).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private companion object {
        const val SUBDIVISION_VOLUME = 0.55f
    }
}
