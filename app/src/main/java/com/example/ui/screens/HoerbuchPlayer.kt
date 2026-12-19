package com.example.ui.screens

import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import kotlin.math.abs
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
    private val onError: () -> Unit = {},
    private val listeningKey: String = "hoerbuch"
) {
    private var mp: MediaPlayer? = null
    private var seekGeneration = 0

    init {
        // 8 Dec 2026 (Verlauf): playback time feeds the weekly listening minutes. Counts only while the clip really runs.
        runCatching { com.example.domain.engine.ListeningTime.attach(context.applicationContext.filesDir) }
    }

    private fun counting(playing: Boolean) = com.example.domain.engine.ListeningTime.setPlaying(listeningKey, playing)

    var speed: Float = 1f
        private set

    /** End of the sentence being repeated, in ms, or -1 while the whole clip plays. */
    var segmentEndMs: Long = -1L
        private set

    val loaded: Boolean get() = mp != null

    fun load(assetPath: String): Boolean = load(assetPath, toastOnFailure = true)

    fun load(assetPath: String, toastOnFailure: Boolean): Boolean {
        release()
        var created: MediaPlayer? = null
        return try {
            context.assets.openFd(assetPath).use { fd ->
                val player = MediaPlayer()
                created = player
                player.apply {
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    setOnCompletionListener(::onPlayerCompleted)
                    setOnErrorListener { player, _, _ -> onPlayerError(player) }
                    prepare()
                }
            }
            mp = created
            true
        } catch (_: Throwable) {
            runCatching { created?.release() }
            if (toastOnFailure) runCatching {
                Toast.makeText(context, "Die Aufnahme lässt sich gerade nicht abspielen.", Toast.LENGTH_SHORT).show()
            }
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
            created.setOnCompletionListener(::onPlayerCompleted)
            created.setOnErrorListener { player, _, _ -> onPlayerError(player) }
            created.setOnPreparedListener { if (mp === created) onReady() }
            created.setDataSource(url)
            created.prepareAsync()
        } catch (_: Throwable) {
            release()
            onError()
        }
    }

    private fun onPlayerCompleted(player: MediaPlayer) {
        if (mp !== player) return
        segmentEndMs = -1L
        counting(false)
        onCompleted()
    }

    private fun onPlayerError(player: MediaPlayer): Boolean {
        if (mp === player) {
            release()
            onError()
        }
        return true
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

    /** Consumption player only: report the decoder's settled position before it plays or moves its clock. */
    fun seekForPlayback(ms: Long, onSettled: (Long?) -> Unit) {
        val player = mp
        val duration = durationMs()
        if (player == null || duration <= 0L) { onSettled(null); return }
        val target = ms.coerceIn(0L, duration)
        clearSegment()
        val generation = seekGeneration
        val current = positionMs()
        if (abs(current - target) <= 25L && target != 0L && target != duration) {
            onSettled(current)
            return
        }
        runCatching {
            player.setOnSeekCompleteListener {
                if (mp === player && seekGeneration == generation) {
                    val settled = positionMs()
                    // Older seek completions can arrive before the latest request. The caller bounds the wait.
                    if (abs(settled - target) <= 260L) {
                        runCatching { player.setOnSeekCompleteListener(null) }
                        onSettled(settled)
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= 26) player.seekTo(target, MediaPlayer.SEEK_CLOSEST)
            else @Suppress("DEPRECATION") player.seekTo(target.toInt())
        }.onFailure {
            clearSegment()
            onSettled(null)
        }
    }

    /** Play only [startMs]..[endMs]; the screen stops it when [segmentEndMs] is reached. */
    fun playSegment(startMs: Long, endMs: Long): Boolean {
        segmentEndMs = endMs
        seekTo(startMs)
        return play()
    }

    /** Queue a precise seek and start only once the active decoder reaches the requested cue. */
    fun playSegmentAfterSeek(startMs: Long, endMs: Long, onStarted: (Boolean) -> Unit) {
        val player = mp
        if (player == null || startMs < 0 || endMs <= startMs || endMs > durationMs()) { onStarted(false); return }
        val generation = ++seekGeneration
        fun start() {
            if (mp !== player || seekGeneration != generation) return
            runCatching { player.setOnSeekCompleteListener(null) }
            if (abs(positionMs() - startMs) > 260L) { onStarted(false); return }
            segmentEndMs = endMs
            val started = play()
            if (!started) segmentEndMs = -1L
            onStarted(started)
        }
        if (abs(positionMs() - startMs) <= 25L) { start(); return }
        runCatching {
            player.setOnSeekCompleteListener { start() }
            if (Build.VERSION.SDK_INT >= 26) player.seekTo(startMs, MediaPlayer.SEEK_CLOSEST)
            else @Suppress("DEPRECATION") player.seekTo(startMs.toInt())
        }.onFailure {
            clearSegment()
            onStarted(false)
        }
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

    fun setSegmentEnd(endMs: Long) {
        segmentEndMs = endMs
    }

    fun clearSegment() {
        ++seekGeneration
        segmentEndMs = -1L
        runCatching { mp?.setOnSeekCompleteListener(null) }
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
        val player = mp
        mp = null
        clearSegment()
        runCatching { player?.release() }
    }
}

/** mm:ss for the progress line. */
internal fun formatClock(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
