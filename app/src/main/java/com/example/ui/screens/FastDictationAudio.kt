package com.example.ui.screens

import android.content.Context

/** Narrow decoder port: a request to play or a successful seek isn't listening evidence. */
internal interface FastDictationAudio {
    fun prepare(url: String, ready: () -> Unit, error: () -> Unit)
    fun playCue(start: Long, end: Long, speed: Float, started: (Boolean) -> Unit)
    fun sample(): FastDictationSample
    fun stopCue()
    fun release()
}

internal data class FastDictationSample(val positionMs: Long, val playing: Boolean, val naturalEndMs: Long? = null)

internal class AndroidFastDictationAudio(context: Context, listeningKey: String = "hoerbuch") : FastDictationAudio {
    private var reportError: () -> Unit = {}
    private var naturalEndMs: Long? = null
    private val player = HoerbuchPlayer(context, onError = { reportError() }, onCompleted = { naturalEndMs = finishedAtMs() }, listeningKey = listeningKey)

    private fun finishedAtMs(): Long? = player.durationMs().takeIf { it > 0L }

    override fun prepare(url: String, ready: () -> Unit, error: () -> Unit) {
        reportError = error
        naturalEndMs = null
        player.loadUrl(url, ready)
    }

    override fun playCue(start: Long, end: Long, speed: Float, started: (Boolean) -> Unit) {
        stopCue()
        player.setSpeed(speed)
        player.playSegmentAfterSeek(start, end, started)
    }

    override fun sample() = FastDictationSample(player.positionMs(), player.isPlaying(), naturalEndMs)

    override fun stopCue() {
        naturalEndMs = null
        player.pause()
        player.clearSegment()
    }

    override fun release() {
        naturalEndMs = null
        reportError = {}
        player.release()
    }
}
