package com.fretmaster.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri

/**
 * Plays local audio at a reduced tempo while keeping the pitch intact, which is
 * what makes a slow-downer useful for learning a part by ear.
 *
 * MediaPlayer handles the time-stretching. Every speed change is applied as
 * playback parameters with pitch fixed at 1.0, so notes keep their original
 * tuning no matter how far the tempo drops.
 */
class SlowDownPlayer {

    private var player: MediaPlayer? = null
    private var prepared = false
    private var speed = 0.75f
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
            applySpeed(current)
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

    fun setSpeed(value: Float) {
        speed = value
        val current = player
        // Some devices start playback when playback params change, so the speed
        // is only pushed to a player that is already running.
        if (prepared && current != null && runCatching { current.isPlaying }.getOrDefault(false)) {
            runCatching { applySpeed(current) }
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

    private fun applySpeed(mediaPlayer: MediaPlayer) {
        mediaPlayer.playbackParams = PlaybackParams()
            .setSpeed(speed)
            .setPitch(1f)
    }
}
