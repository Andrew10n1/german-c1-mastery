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
    private var legacyListener: AudioManager.OnAudioFocusChangeListener? = null
    private var focusEpoch = 0L
    private var generation = 0L
    private var reportError: () -> Unit = {}

    override fun prepare(url: String, ready: () -> Unit, error: () -> Unit) {
        val ticket = ++generation
        reportError = error
        source.prepare(url, { if (ticket == generation) ready() }, { if (ticket == generation) error() })
    }

    override fun playCue(start: Long, end: Long, speed: Float, started: (Boolean) -> Unit) {
        if (!claimFocus()) { started(false); return }
        val ticket = generation
        source.playCue(start, end, speed) { ok ->
            if (ticket == generation) {
                if (!ok) releaseFocus()
                started(ok)
            }
        }
    }

    override fun sample() = source.sample()

    override fun stopCue() {
        ++generation
        releaseFocus()
        source.stopCue()
    }

    override fun release() {
        ++generation
        reportError = {}
        releaseFocus()
        source.release()
    }

    private fun claimFocus(): Boolean {
        val audio = manager ?: return false
        releaseFocus()
        val focusTicket = focusEpoch
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            if (change < 0 && focusTicket == focusEpoch && (request != null || legacyListener != null)) {
                val interrupted = reportError
                stopCue()
                interrupted()
            }
        }
        if (Build.VERSION.SDK_INT >= 26) {
            val next = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setOnAudioFocusChangeListener(listener, Handler(Looper.getMainLooper()))
                .build()
            if (audio.requestAudioFocus(next) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
            request = next
        } else {
            @Suppress("DEPRECATION")
            val result = audio.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            if (result != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
            legacyListener = listener
        }
        return true
    }

    @Suppress("DEPRECATION")
    private fun releaseFocus() {
        val old = request
        val legacy = legacyListener
        request = null
        legacyListener = null
        ++focusEpoch
        if (Build.VERSION.SDK_INT >= 26 && old != null) manager?.abandonAudioFocusRequest(old)
        if (legacy != null) manager?.abandonAudioFocus(legacy)
    }
}
