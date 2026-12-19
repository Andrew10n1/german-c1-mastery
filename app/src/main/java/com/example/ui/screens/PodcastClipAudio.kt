package com.example.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper

/** A short practice clip never resumes itself after an interruption. */
internal class PodcastClipAudio(context: Context) : FastDictationAudio {
    private val source = AndroidFastDictationAudio(context, listeningKey = "podcast-practice-clip")
    private val manager = context.getSystemService(AudioManager::class.java)
    private var request: AudioFocusRequest? = null
    private var legacyHeld = false
    private var reportError: () -> Unit = {}
    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change < 0 && (request != null || legacyHeld)) {
            stopCue()
            reportError()
        }
    }

    override fun prepare(url: String, ready: () -> Unit, error: () -> Unit) {
        reportError = error
        source.prepare(url, ready, error)
    }

    override fun playCue(start: Long, end: Long, speed: Float, started: (Boolean) -> Unit) {
        if (!claimFocus()) { started(false); return }
        source.playCue(start, end, speed) { started(it) }
    }

    override fun sample() = source.sample()

    override fun stopCue() {
        source.stopCue()
        releaseFocus()
    }

    override fun release() {
        reportError = {}
        source.release()
        releaseFocus()
    }

    private fun claimFocus(): Boolean {
        val audio = manager ?: return false
        releaseFocus()
        if (Build.VERSION.SDK_INT >= 26) {
            val next = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setOnAudioFocusChangeListener(listener, Handler(Looper.getMainLooper()))
                .build()
            if (audio.requestAudioFocus(next) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
            request = next
            return true
        }
        @Suppress("DEPRECATION")
        val result = audio.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        legacyHeld = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return legacyHeld
    }

    @Suppress("DEPRECATION")
    private fun releaseFocus() {
        val old = request
        val wasLegacy = legacyHeld
        request = null
        legacyHeld = false
        if (Build.VERSION.SDK_INT >= 26 && old != null) manager?.abandonAudioFocusRequest(old)
        if (wasLegacy) manager?.abandonAudioFocus(listener)
    }
}
