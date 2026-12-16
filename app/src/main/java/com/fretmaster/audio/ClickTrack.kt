package com.fretmaster.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Count-in clicks for the riff recorder. Short beeps only, played before the
 * microphone starts so they never end up in the take.
 */
object ClickTrack {

    fun click(context: Context, accent: Boolean) {
        val tone = runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 70)
        }.getOrNull() ?: return
        val type = if (accent) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_ACK
        runCatching { tone.startTone(type, if (accent) 130 else 80) }
        val release = Thread {
            Thread.sleep(240)
            runCatching { tone.release() }
        }
        release.isDaemon = true
        release.start()
    }
}
