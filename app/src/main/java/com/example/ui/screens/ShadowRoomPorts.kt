package com.example.ui.screens

import android.content.Context
import com.example.audio.GermanSpeechRecognizerController
import com.example.data.curriculum.HoerbuchLoader
import com.example.domain.engine.SpeechRhythm

internal interface ShadowRoomMic {
    val available: Boolean
    val listening: Boolean
    val waiting: Boolean
    val level: Float
    val transcript: String
    val error: String?
    val trace: List<SpeechRhythm.LoudnessSample>
    fun start(): Boolean
    fun stop()
    fun cancel()
}

internal class ShadowSystemMic(private val controller: GermanSpeechRecognizerController) : ShadowRoomMic {
    override val available get() = controller.isAvailable
    override val listening get() = controller.isListening
    override val waiting get() = controller.awaitingResult
    override val level get() = controller.rmsLevel
    override val transcript get() = controller.finalTranscription
    override val error get() = controller.errorMessage
    override val trace get() = controller.lastLoudnessTrace
    override fun start(): Boolean { controller.startListening(); return controller.isListening || controller.awaitingResult }
    override fun stop() = controller.stopListening()
    override fun cancel() = controller.cancelListening()
}

internal enum class ShadowPlayback { STARTED, ENDED, FAILED }

internal interface ShadowRoomAudio {
    fun play(item: HoerbuchDiktatItem, speed: Float, events: (ShadowPlayback) -> Unit)
    fun stop()
    fun setSpeed(speed: Float)
    fun tick()
    fun close()
}

/** Uses the real bundled audio. Cue completion is separate from a successful seek or start. */
internal class ShadowBundledAudio(context: Context) : ShadowRoomAudio {
    private var emit: ((ShadowPlayback) -> Unit)? = null
    private var playing = false
    private var loadedFile: String? = null
    private val player = HoerbuchPlayer(context, onCompleted = { if (playing) finish(ShadowPlayback.ENDED) },
        onError = { finish(ShadowPlayback.FAILED) })

    override fun play(item: HoerbuchDiktatItem, speed: Float, events: (ShadowPlayback) -> Unit) {
        stop()
        val asset = item.clip.audioFile
        if (loadedFile != asset || !player.loaded) {
            if (!player.load("${HoerbuchLoader.DIR}/$asset")) {
                events(ShadowPlayback.FAILED)
                return
            }
            loadedFile = asset
        }
        emit = events
        player.setSpeed(speed)
        player.playSegmentAfterSeek(item.sentence.startMs, item.sentence.endMs) { started ->
            if (emit !== events) return@playSegmentAfterSeek
            if (started) {
                playing = true
                events(ShadowPlayback.STARTED)
            } else finish(ShadowPlayback.FAILED)
        }
    }

    override fun setSpeed(speed: Float) { player.setSpeed(speed) }
    override fun tick() { if (playing && player.tickSegment()) finish(ShadowPlayback.ENDED) }
    override fun stop() { emit = null; playing = false; player.pause(); player.clearSegment() }
    override fun close() { stop(); player.release(); loadedFile = null }
    private fun finish(event: ShadowPlayback) {
        val callback = emit
        stop()
        callback?.invoke(event)
    }
}
