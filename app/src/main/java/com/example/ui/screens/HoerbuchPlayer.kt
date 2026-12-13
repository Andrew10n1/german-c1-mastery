package com.example.ui.screens

import android.content.Context
import android.media.MediaPlayer
import android.widget.Toast

/**
 * Small wrapper around one MediaPlayer for the Hörbuch clips (7 Dec 2026). Plays a bundled asset,
 * pauses, seeks, repeats one sentence ([playSegment]) and changes speed. Every call is guarded: a
 * broken clip or a player in the wrong state never crashes the screen, it reports through [onError]
 * once and the screen shows the failed state. Speed is applied only while playing, because on
 * API 23-25 setting playback params on a stopped player starts playback.
 */
internal class HoerbuchPlayer(
    private val context: Context,
    private val onCompleted: () -> Unit = {},
    private val onError: () -> Unit = {}
) {
    private var mp: MediaPlayer? = null

    init {
        // 8 Dec 2026 (Verlauf): playback time feeds the weekly listening minutes. Counts only while the clip really runs.
        runCatching { com.example.domain.engine.ListeningTime.attach(context.applicationContext.filesDir) }
    }

    private fun counting(playing: Boolean) = com.example.domain.engine.ListeningTime.setPlaying("hoerbuch", playing)

    var speed: Float = 1f
        private set

    /** End of the sentence being repeated, in ms, or -1 while the whole clip plays. */
    var segmentEndMs: Long = -1L
        private set

    val loaded: Boolean get() = mp != null

    fun load(assetPath: String): Boolean {
        release()
        var created: MediaPlayer? = null
        return try {
            context.assets.openFd(assetPath).use { fd ->
                created = MediaPlayer().apply {
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    setOnCompletionListener { segmentEndMs = -1L; counting(false); onCompleted() }
                    setOnErrorListener { player, _, _ ->
                        runCatching { player.release() }
                        if (mp === player) mp = null
                        counting(false)
                        onError()
                        true
                    }
                    prepare()
                }
            }
            mp = created
            true
        } catch (_: Throwable) {
            runCatching { created?.release() }
            runCatching { Toast.makeText(context, "Die Aufnahme lässt sich gerade nicht abspielen.", Toast.LENGTH_SHORT).show() }
            false
        }
    }

    /**
     * Streams a remote recording (12 Dec 2026, fast-speech dictation from podcasts). Prepared asynchronously so the main
     * thread never waits for the network; [onReady] runs once it can play, [onError] if it cannot.
     */
    fun loadUrl(url: String, onReady: () -> Unit) {
        release()
        try {
            val created = MediaPlayer()
            mp = created
            created.setOnCompletionListener { segmentEndMs = -1L; counting(false); onCompleted() }
            created.setOnErrorListener { player, _, _ ->
                runCatching { player.release() }
                if (mp === player) mp = null
                counting(false)
                onError()
                true
            }
            created.setOnPreparedListener { if (mp === created) onReady() }
            created.setDataSource(url)
            created.prepareAsync()
        } catch (_: Throwable) {
            release()
            onError()
        }
    }

    fun durationMs(): Long = runCatching { mp?.duration?.toLong() ?: 0L }.getOrDefault(0L).coerceAtLeast(0L)

    fun positionMs(): Long = runCatching { mp?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L).coerceAtLeast(0L)

    fun isPlaying(): Boolean = runCatching { mp?.isPlaying == true }.getOrDefault(false)

    fun play(): Boolean {
        val p = mp ?: return false
        return runCatching { p.start(); applySpeed(); counting(true); true }.getOrDefault(false)
    }

    fun pause() {
        runCatching { mp?.takeIf { it.isPlaying }?.pause() }
        counting(false)
    }

    fun seekTo(ms: Long) {
        val d = durationMs()
        runCatching { mp?.seekTo(ms.coerceIn(0L, if (d > 0) d else ms).toInt()) }
    }

    /** Play only [startMs]..[endMs]; the screen stops it when [segmentEndMs] is reached. */
    fun playSegment(startMs: Long, endMs: Long): Boolean {
        segmentEndMs = endMs
        seekTo(startMs)
        return play()
    }

    /** Call every ~60 ms while a sentence repeats: pauses at the sentence end. True when it stopped. */
    fun tickSegment(): Boolean {
        val end = segmentEndMs
        if (end > 0 && isPlaying() && positionMs() >= end) {
            pause()
            segmentEndMs = -1L
            return true
        }
        return false
    }

    /**
     * Speed/battery pass (12 Dec 2026): how long the screen's ticker may sleep before the next [tickSegment].
     * 60 ms only while a sentence is actually playing towards its end; otherwise the loop idles at 250 ms
     * instead of waking the CPU 16 times a second for the whole time the screen is open.
     */
    fun tickDelayMs(): Long = if (segmentEndMs > 0 && isPlaying()) 60L else 250L

    fun clearSegment() {
        segmentEndMs = -1L
    }

    fun setSpeed(value: Float) {
        speed = value
        applySpeed()
    }

    private fun applySpeed() {
        val p = mp ?: return
        runCatching { if (p.isPlaying) p.playbackParams = p.playbackParams.setSpeed(speed) }
    }

    fun release() {
        counting(false)
        runCatching { mp?.release() }
        mp = null
        segmentEndMs = -1L
    }
}

/** mm:ss for the progress line. */
internal fun formatClock(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
