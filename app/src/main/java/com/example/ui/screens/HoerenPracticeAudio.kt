package com.example.ui.screens

import android.content.Context
import android.media.MediaPlayer

internal enum class HoerenPracticeAudioState { Idle, Preparing, Playing, Ended, Failed }

/** One bundled passage. Only natural completion of the active decoder establishes playback. */
internal class HoerenPracticeAudio(
    private val context: Context,
    private val onState: (HoerenPracticeAudioState) -> Unit
) {
    private var active: MediaPlayer? = null

    fun start(assetPath: String) {
        release()
        onState(HoerenPracticeAudioState.Preparing)
        try {
            val media = MediaPlayer()
            active = media
            context.assets.openFd(assetPath).use { fd -> media.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length) }
            media.setOnErrorListener { current, _, _ ->
                if (active === current) fail()
                true
            }
            media.setOnCompletionListener { current ->
                if (active === current) {
                    val atEnd = runCatching {
                        val duration = current.duration
                        duration > 0 && current.currentPosition >= duration - minOf(duration / 10, 350)
                    }.getOrDefault(false)
                    release()
                    onState(if (atEnd) HoerenPracticeAudioState.Ended else HoerenPracticeAudioState.Idle)
                }
            }
            media.setOnPreparedListener { current ->
                if (active === current) runCatching {
                    current.start()
                    onState(HoerenPracticeAudioState.Playing)
                }.onFailure { fail() }
            }
            media.prepareAsync()
        } catch (_: Exception) {
            fail()
        }
    }

    fun fail() { release(); onState(HoerenPracticeAudioState.Failed) }
    fun stop() { release(); onState(HoerenPracticeAudioState.Idle) }

    fun release() {
        val media = active
        active = null
        runCatching { media?.release() }
    }
}
