package com.fretmaster.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri

/**
 * Plays local audio while letting tempo and pitch change independently.
 * MediaPlayer handles both through PlaybackParams, so a riff can be slowed
 * down for practice, sped up, or shifted in semitones without affecting the
 * other control.
 */
class SlowDownPlayer {

    private var player: MediaPlayer? = null
    private var prepared = false
    private var speed = 0.75f
    private var pitch = 1f
    private var looping = true
    private var onFinished: (() -> Unit)? = null

    val isPlaying: Boolean
        get() = prepared && player?.isPlaying == true

    val durationMs: Long
        get() = if (prepared) player?.duration?.toLong() ?: 0L else 0L

    val positionMs: Long
        get() = if (prepared) player?.currentPosition?.toLong() ?: 0L else 0L

    fun load(
        context: Context,
        uri: Uri,
        onReady: () -> Unit,
        onFinished: () -> Unit,
        onError: (String) -> Unit,
    ): Boolean {
        release()
        return try {
            val created = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setOnPreparedListener { mediaPlayer ->
                    prepared = true
                    mediaPlayer.isLooping = looping
                    onReady()
                }
                setOnCompletionListener { finished(it) }
                setOnErrorListener { _, what, extra ->
                    prepared = false
                    onError("This file could not be played (error $what/$extra).")
                    true
                }
                setDataSource(context, uri)
                prepareAsync()
            }
            this.onFinished = onFinished
            player = created
            true
        } catch (_: Exception) {
            release()
            onError("That audio file could not be opened.")
            false
        }
    }

    fun play(): Boolean {
        val current = player ?: return false
        if (!prepared) return false
        return try {
            applyParams(current, speed, pitch)
            current.start()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun pause() {
        if (!prepared) return
        runCatching { player?.pause() }
    }

    /**
     * Updates the tempo factor. Returns false if the device rejects the new
     * playback parameters, leaving the previous tempo in place.
     */
    fun setSpeed(value: Float): Boolean = updateParams(value, pitch)

    /**
     * Updates the pitch factor. Returns false if the device rejects the new
     * playback parameters, leaving the previous pitch in place.
     */
    fun setPitch(value: Float): Boolean = updateParams(speed, value)

    private fun updateParams(newSpeed: Float, newPitch: Float): Boolean {
        val current = player
        if (!prepared || current == null || !runCatching { current.isPlaying }.getOrDefault(false)) {
            speed = newSpeed
            pitch = newPitch
            return true
        }
        return try {
            applyParams(current, newSpeed, newPitch)
            speed = newSpeed
            pitch = newPitch
            true
        } catch (_: Exception) {
            false
        }
    }

    fun setLooping(enabled: Boolean) {
        looping = enabled
        if (prepared) player?.isLooping = enabled
    }

    fun seekTo(positionMs: Long) {
        if (!prepared) return
        runCatching { player?.seekTo(positionMs.coerceAtLeast(0L).toInt()) }
    }

    fun release() {
        val current = player
        player = null
        prepared = false
        onFinished = null
        if (current != null) {
            runCatching { current.stop() }
            runCatching { current.release() }
        }
    }

    private fun finished(mediaPlayer: MediaPlayer) {
        if (player !== mediaPlayer) return
        onFinished?.invoke()
    }

    private fun applyParams(mediaPlayer: MediaPlayer, speed: Float, pitch: Float) {
        mediaPlayer.playbackParams = PlaybackParams()
            .setSpeed(speed)
            .setPitch(pitch)
    }
}
