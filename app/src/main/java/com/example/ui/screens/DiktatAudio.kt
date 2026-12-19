package com.example.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.domain.engine.ListeningTime

internal data class DiktatAudioCue(val path: String, val startMs: Long = 0, val endMs: Long? = null)
internal enum class DiktatAudioState { Idle, Loading, Playing, Heard, Failed }

internal interface DiktatAudio {
    fun play(cue: DiktatAudioCue, onState: (DiktatAudioState) -> Unit)
    fun stop()
}

/** One local recording, no substitute voice or microphone. Start only after the seek completes. */
internal class LocalDiktatAudio(private val context: Context) : DiktatAudio {
    private val handler = Handler(Looper.getMainLooper())
    private var active: MediaPlayer? = null
    private var pending: Runnable? = null

    init { runCatching { ListeningTime.attach(context.applicationContext.filesDir) } }

    override fun play(cue: DiktatAudioCue, onState: (DiktatAudioState) -> Unit) {
        stop()
        onState(DiktatAudioState.Loading)
        val player = runCatching { MediaPlayer() }.getOrElse { onState(DiktatAudioState.Failed); return }
        active = player
        var endMs = 0L
        var inside = false
        var started = false
        var firstPosition = -1L
        var position = -1L
        var lastMove = 0L
        fun finish(state: DiktatAudioState) {
            if (active !== player) return
            stop()
            onState(state)
        }
        fun arm(block: Runnable, delayMs: Long) {
            pending?.let(handler::removeCallbacks)
            pending = block
            handler.postDelayed(block, delayMs)
        }
        val deadline = Runnable { finish(DiktatAudioState.Failed) }
        val ticker = object : Runnable {
            override fun run() {
                if (active !== player) return
                val cursor = runCatching { player.currentPosition.toLong() }.getOrElse {
                    finish(DiktatAudioState.Failed); return
                }
                val now = SystemClock.elapsedRealtime()
                val inCue = cursor in (cue.startMs - 100).coerceAtLeast(0L)..endMs
                if (firstPosition < 0) {
                    if (cursor > cue.startMs + 160) { finish(DiktatAudioState.Failed); return }
                    if (inCue) firstPosition = cursor
                }
                if (inCue && firstPosition >= 0 && cursor - firstPosition >= minOf(250L, (endMs - cue.startMs) / 2)) inside = true
                if (cursor > position) { lastMove = now; position = cursor }
                when {
                    cursor >= endMs -> finish(if (inside) DiktatAudioState.Heard else DiktatAudioState.Failed)
                    now - lastMove > 1_800 -> finish(DiktatAudioState.Failed)
                    else -> arm(this, 40)
                }
            }
        }
        fun start() {
            if (active !== player || started) return
            if (runCatching { player.start() }.isFailure) { finish(DiktatAudioState.Failed); return }
            started = true
            lastMove = SystemClock.elapsedRealtime()
            ListeningTime.setPlaying(SOURCE, true)
            onState(DiktatAudioState.Playing)
            if (active === player) arm(ticker, 0)
        }
        runCatching {
            player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            context.assets.openFd(cue.path).use { fd -> player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length) }
            player.setOnErrorListener { _, _, _ -> finish(DiktatAudioState.Failed); true }
            player.setOnCompletionListener {
                val last = runCatching { player.currentPosition.toLong() }.getOrDefault(position)
                finish(if (inside && maxOf(last, position) >= endMs - 120) DiktatAudioState.Heard else DiktatAudioState.Failed)
            }
            player.setOnSeekCompleteListener { start() }
            player.setOnPreparedListener {
                if (active !== player) return@setOnPreparedListener
                runCatching {
                    val duration = player.duration.toLong()
                    val requestedEnd = cue.endMs ?: duration
                    endMs = minOf(requestedEnd, duration)
                    require(cue.startMs >= 0 && endMs - cue.startMs >= 350 && requestedEnd <= duration + 150)
                    if (cue.startMs == 0L) start()
                    else if (Build.VERSION.SDK_INT >= 26) player.seekTo(cue.startMs, MediaPlayer.SEEK_CLOSEST)
                    else @Suppress("DEPRECATION") player.seekTo(cue.startMs.toInt())
                }.onFailure { finish(DiktatAudioState.Failed) }
            }
            arm(deadline, 8_000)
            player.prepareAsync()
        }.onFailure { finish(DiktatAudioState.Failed) }
    }

    override fun stop() {
        pending?.let(handler::removeCallbacks)
        pending = null
        val old = active ?: return
        active = null
        runCatching { old.release() }
        ListeningTime.setPlaying(SOURCE, false)
    }

    private companion object { const val SOURCE = "diktat-recording" }
}

internal class DiktatTransport(private val audio: DiktatAudio, private val cue: DiktatAudioCue?) {
    var state by mutableStateOf(DiktatAudioState.Idle)
        private set
    var heard by mutableStateOf(false)
        private set
    private var generation = 0L

    fun toggle() {
        val selected = cue ?: return
        if (state == DiktatAudioState.Playing || state == DiktatAudioState.Loading) { stop(); return }
        val token = ++generation
        audio.play(selected) { next ->
            if (generation == token) {
                state = next
                if (next == DiktatAudioState.Heard) heard = true
            }
        }
    }

    fun stop(reset: Boolean = false) {
        ++generation
        audio.stop()
        if (reset) heard = false
        state = if (heard) DiktatAudioState.Heard else DiktatAudioState.Idle
    }
}

@Composable
internal fun rememberDiktatTransport(cue: DiktatAudioCue?, override: DiktatAudio? = null): DiktatTransport {
    val context = LocalContext.current
    // Each cue owns its player, so disposing an outgoing cue cannot silence a newly mounted player.
    val transport = remember(context, cue, override) {
        DiktatTransport(override ?: LocalDiktatAudio(context), cue)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { transport.stop() }
    DisposableEffect(transport) { onDispose { transport.stop(reset = true) } }
    return transport
}
