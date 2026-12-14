package com.fretmaster.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

/** Plays back one recorded take at a time. */
class RiffPlayer {

    private var player: MediaPlayer? = null
    private var onFinished: (() -> Unit)? = null

    fun play(file: File, onFinished: () -> Unit): Boolean {
        stop()
        return try {
            val mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setOnCompletionListener { finished(it) }
                setOnErrorListener { mp, _, _ ->
                    finished(mp)
                    true
                }
                setDataSource(file.absolutePath)
            }
            this.onFinished = onFinished
            player = mediaPlayer
            mediaPlayer.prepare()
            mediaPlayer.start()
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    private fun finished(mediaPlayer: MediaPlayer) {
        if (player !== mediaPlayer) return
        player = null
        val callback = onFinished
        onFinished = null
        runCatching { mediaPlayer.stop() }
        runCatching { mediaPlayer.release() }
        callback?.invoke()
    }

    fun stop() {
        val mediaPlayer = player ?: return
        player = null
        onFinished = null
        runCatching { mediaPlayer.stop() }
        runCatching { mediaPlayer.release() }
    }
}
