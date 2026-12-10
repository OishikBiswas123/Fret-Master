package com.fretmaster.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.fretmaster.R
import com.fretmaster.data.model.ClickSound
import com.fretmaster.data.model.Subdivision
import com.fretmaster.data.model.TimeSignature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

class MetronomeEngine(context: Context) {

    private val sampleRate = 44100
    private val appContext = context.applicationContext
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

    /** PCM decoded once from res/raw, so playback never touches the filesystem. */
    private val samples: Map<ClickSound, ShortArray> = ClickSound.entries.associateWith { sound ->
        runCatching { loadSample(sound, accent = false) }.getOrElse { fallbackClick() }
    }

    /** Accent clicks are a slightly higher, brighter strike of the same instrument. */
    private val accentSamples: Map<ClickSound, ShortArray> = ClickSound.entries.associateWith { sound ->
        runCatching { loadSample(sound, accent = true) }.getOrElse { samples[sound] ?: fallbackClick() }
    }

    /** Set once the view model is gone, so a late timing tick cannot revive audio. */
    @Volatile private var released = false

    /** One cached AudioTrack per click variant, so clicks never allocate during playback. */
    private val tracks = mutableMapOf<TrackKey, AudioTrack>()

    private data class TrackKey(val sound: ClickSound, val accent: Boolean, val preview: Boolean)

    fun start(
        bpm: Int,
        timeSignature: TimeSignature,
        subdivision: Subdivision,
        clickSound: ClickSound,
        accentVolume: Float,
        regularVolume: Float,
    ) {
        if (released) return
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

    /** Plays one click immediately, without starting the metronome. */
    fun preview(sound: ClickSound, volume: Float) {
        if (released) return
        playClick(
            sound = sound,
            accent = false,
            volume = volume.coerceIn(PREVIEW_MIN_VOLUME, 1f),
            preview = true,
        )
    }

    fun stop() {
        running = false
        timingThread?.interrupt()
        timingThread = null
        _currentBeat.value = BeatState(0, 0, 0, false)
        _isPlaying.value = false
    }

    fun release() {
        released = true
        // Capture the thread before stop() clears it, then let it finish before the
        // map is touched. Without this, a tick firing during Back could mutate
        // `tracks` while it is being iterated and crash the process.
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

    private fun playClick(
        sound: ClickSound,
        accent: Boolean,
        volume: Float,
        preview: Boolean = false,
    ) {
        if (released || volume <= 0.001f) return
        val track = trackFor(sound, accent, preview) ?: return
        try {
            track.setVolume(volume)
            track.stop()
            track.reloadStaticData()
            track.play()
        } catch (_: Exception) {
        }
    }

    @Synchronized
    private fun trackFor(sound: ClickSound, accent: Boolean, preview: Boolean): AudioTrack? {
        if (released) return null
        val key = TrackKey(sound, accent, preview)
        tracks[key]?.let { return it }
        return try {
            val buffer = (if (accent) accentSamples[sound] else samples[sound]) ?: return null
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

    private fun loadSample(sound: ClickSound, accent: Boolean): ShortArray {
        val resId = when (sound) {
            ClickSound.WOOD_BLOCK -> if (accent) R.raw.click_woodblock_accent else R.raw.click_woodblock
            ClickSound.COWBELL -> if (accent) R.raw.click_cowbell_accent else R.raw.click_cowbell
            ClickSound.STICK_CLICK -> if (accent) R.raw.click_stick_accent else R.raw.click_stick
            ClickSound.ELECTRONIC -> if (accent) R.raw.click_electronic_accent else R.raw.click_electronic
            ClickSound.HI_HAT -> if (accent) R.raw.click_hihat_accent else R.raw.click_hihat
            ClickSound.SNARE -> if (accent) R.raw.click_snare_accent else R.raw.click_snare
        }
        return appContext.resources.openRawResource(resId).use(::decodeWav)
    }

    /** Reads a canonical 16-bit mono WAV from our res/raw click assets. */
    private fun decodeWav(input: InputStream): ShortArray {
        val bytes = input.readBytes()
        require(bytes.size >= 12) { "Click sample is too short" }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        var dataOffset = -1
        var dataSize = 0
        var formatOk = false

        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = buffer.getInt(pos + 4)
            if (chunkSize < 0) return fallbackClick()
            when (chunkId) {
                "fmt " -> {
                    if (chunkSize >= 16) {
                        val channels = buffer.getShort(pos + 10).toInt()
                        val rate = buffer.getInt(pos + 12)
                        val bits = buffer.getShort(pos + 22).toInt()
                        formatOk = channels == 1 && rate == sampleRate && bits == 16
                    }
                }
                "data" -> {
                    dataOffset = pos + 8
                    dataSize = chunkSize.coerceAtMost(bytes.size - dataOffset)
                    break
                }
            }
            pos += 8 + chunkSize + (chunkSize and 1)
        }

        if (!formatOk || dataOffset < 0 || dataSize < 2) return fallbackClick()
        return ShortArray(dataSize / 2) { index ->
            buffer.getShort(dataOffset + index * 2)
        }
    }

    /** Last-resort soft sine click if an asset cannot be decoded. */
    private fun fallbackClick(): ShortArray {
        val numSamples = sampleRate * 60 / 1000
        return ShortArray(numSamples) { index ->
            val t = index.toDouble() / sampleRate
            val attack = min(1.0, t / 0.004)
            val envelope = attack * exp(-55.0 * t)
            (sin(2.0 * PI * 880.0 * t) * envelope * 0.6 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private companion object {
        const val SUBDIVISION_VOLUME = 0.55f
        const val PREVIEW_MIN_VOLUME = 0.35f
        const val RELEASE_JOIN_MS = 300L
    }
}
