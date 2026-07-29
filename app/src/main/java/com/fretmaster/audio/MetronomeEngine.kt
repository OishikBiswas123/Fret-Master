package com.fretmaster.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.TimeSignature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class MetronomeEngine {

    private val sampleRate = 44100
    private var audioTrack: AudioTrack? = null
    private var timingThread: Thread? = null
    private var running = false

    private val _currentBeat = MutableStateFlow(BeatState(0, 0, 0, false))
    val currentBeat: StateFlow<BeatState> = _currentBeat.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    data class BeatState(val measure: Int, val beat: Int, val totalBeats: Int, val isAccent: Boolean)

    private var clickBuffers = mutableMapOf<ClickSound, ShortArray>()
    private var accentBuffers = mutableMapOf<ClickSound, ShortArray>()

    init {
        ClickSound.entries.forEach { sound ->
            clickBuffers[sound] = generateClick(sound, isAccent = false)
            accentBuffers[sound] = generateClick(sound, isAccent = true)
        }
    }

    fun start(
        bpm: Int,
        timeSignature: TimeSignature,
        clickSound: ClickSound,
        accentVolume: Float,
        regularVolume: Float,
    ) {
        stop()
        running = true
        _isPlaying.value = true

        val intervalNs = 60_000_000_000L / bpm
        val beatsPerMeasure = timeSignature.beats

        timingThread = Thread {
            var measure = 1
            var beatInMeasure = 0
            var nextBeatTime = System.nanoTime()

            while (running && !Thread.currentThread().isInterrupted) {
                val now = System.nanoTime()
                if (now >= nextBeatTime) {
                    val isAccent = beatInMeasure == 0
                    val buffer = if (isAccent) accentBuffers[clickSound] else clickBuffers[clickSound]
                    val volume = if (isAccent) accentVolume else regularVolume

                    buffer?.let { playBuffer(it, volume) }

                    _currentBeat.value = BeatState(measure, beatInMeasure + 1, beatsPerMeasure, isAccent)

                    beatInMeasure++
                    if (beatInMeasure >= beatsPerMeasure) {
                        beatInMeasure = 0
                        measure++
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
            cleanupAudio()
            _isPlaying.value = false
            running = false
        }.apply {
            name = "metronome-timing"
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        timingThread?.interrupt()
        timingThread = null
        cleanupAudio()
        _currentBeat.value = BeatState(0, 0, 0, false)
        _isPlaying.value = false
    }

    private fun playBuffer(buffer: ShortArray, volume: Float) {
        try {
            cleanupAudio()
            val adjusted = if (volume < 1f) {
                buffer.map { (it.toFloat() * volume).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort() }.toShortArray()
            } else buffer

            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build())
                .setAudioFormat(AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build())
                .setBufferSizeInBytes(adjusted.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            audioTrack = track
            track.write(adjusted, 0, adjusted.size)
            track.play()
        } catch (_: Exception) { }
    }

    private fun cleanupAudio() {
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) { }
        audioTrack = null
    }

    private fun generateClick(sound: ClickSound, isAccent: Boolean): ShortArray {
        val durationMs = if (isAccent) 40 else 25
        val numSamples = sampleRate * durationMs / 1000
        val buffer = ShortArray(numSamples)
        val gain = (if (isAccent) 1.0f else 0.7f) * 0.8f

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
}
