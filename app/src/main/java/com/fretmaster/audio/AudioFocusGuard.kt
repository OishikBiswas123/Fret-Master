package com.fretmaster.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.core.content.ContextCompat

/**
 * Owns one audio focus request for a single playback or recording session.
 *
 * Audio focus is what stops the metronome from clicking over a phone call and
 * what pauses a practice loop when another app takes over the speakers. Each
 * screen's ViewModel keeps its own guard: Android hands focus to the newest
 * requester, so the previous holder is notified and pauses itself.
 */
class AudioFocusGuard(
    context: Context,
    private val usage: Int = AudioAttributes.USAGE_MEDIA,
    private val contentType: Int = AudioAttributes.CONTENT_TYPE_MUSIC,
) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(usage)
        .setContentType(contentType)
        .build()

    /** Fired when another app or a call takes audio away. */
    var onFocusLost: (() -> Unit)? = null

    /** Fired when headphones are unplugged, so playback can pause. */
    var onBecomingNoisy: (() -> Unit)? = null

    private var request: AudioFocusRequest? = null
    private var noisyRegistered = false

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> onFocusLost?.invoke()
            AudioManager.AUDIOFOCUS_GAIN -> Unit
        }
    }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onBecomingNoisy?.invoke()
            }
        }
    }

    /**
     * Requests focus for the supplied gain type. Returns false when another app
     * refused to let go; callers should not start playback in that case.
     */
    fun acquire(gain: Int = AudioManager.AUDIOFOCUS_GAIN): Boolean {
        val built = AudioFocusRequest.Builder(gain)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener(focusListener)
            .build()
        request = built
        val granted = audioManager.requestAudioFocus(built) ==
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (granted) registerNoisyReceiver()
        return granted
    }

    fun release() {
        request?.let { audioManager.abandonAudioFocusRequest(it) }
        request = null
        unregisterNoisyReceiver()
    }

    private fun registerNoisyReceiver() {
        if (noisyRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            noisyRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyRegistered) return
        runCatching { appContext.unregisterReceiver(noisyReceiver) }
        noisyRegistered = false
    }
}
