package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Local German TextToSpeech playback for unit dialogues. Free and offline:
 * uses the on-device TTS engine (no Gemini streaming cost), always labelled
 * "Synthetische Stimme" in the UI. Supports replay and three speed steps.
 */
class DialogueTtsController(context: Context) {

    var isEngineReady by mutableStateOf(false)
        private set
    var isSpeaking by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var speed by mutableFloatStateOf(DialogueSpeed.Normal.rate)
        private set

    var lastSpokenText: String? = null
        private set

    private var engine: TextToSpeech? = null
    private var engineReady = false

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            engineReady = status == TextToSpeech.SUCCESS
            if (engineReady) {
                val result = engine?.setLanguage(Locale.GERMANY)
                val supported = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
                if (!supported) {
                    engineReady = false
                    errorMessage = "Keine deutsche TTS-Stimme auf diesem Gerät installiert."
                } else {
                    engine?.setSpeechRate(speed)
                    engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            isSpeaking = true
                        }

                        override fun onDone(utteranceId: String?) {
                            isSpeaking = false
                        }

                        @Deprecated("Deprecated in API 21")
                        override fun onError(utteranceId: String?) {
                            isSpeaking = false
                            errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                        }
                    })
                    isEngineReady = true
                }
            } else {
                errorMessage = "Sprachausgabe ist auf diesem Gerät nicht verfügbar."
            }
        }
    }

    /** Speaks the given dialogue text, replacing anything currently playing. */
    fun speak(text: String) {
        if (text.isBlank()) return
        lastSpokenText = text
        if (!engineReady) {
            if (errorMessage == null) {
                errorMessage = "Sprachausgabe ist auf diesem Gerät nicht verfügbar."
            }
            return
        }
        engine?.setSpeechRate(speed)
        val started = engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID) ==
            TextToSpeech.SUCCESS
        if (!started) {
            isSpeaking = false
            errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
        }
    }

    /** Replays the last dialogue; no-op when nothing was played yet. */
    fun replay() {
        lastSpokenText?.let { speak(it) }
    }

    fun stop() {
        engine?.stop()
        isSpeaking = false
    }

    /** Cycles 1,0x -> 1,25x -> 0,75x -> 1,0x and applies the new rate live. */
    fun cycleSpeed(): Float {
        speed = DialogueSpeed.next(speed).rate
        if (engineReady) {
            engine?.setSpeechRate(speed)
            lastSpokenText?.let { speak(it) }
        }
        return speed
    }

    fun release() {
        runCatching {
            engine?.stop()
            engine?.shutdown()
        }
        engine = null
        engineReady = false
        isEngineReady = false
        isSpeaking = false
    }

    private companion object {
        const val UTTERANCE_ID = "unit-dialogue"
    }
}

enum class DialogueSpeed(val rate: Float, val label: String) {
    Slow(0.75f, "0,75×"),
    Normal(1.0f, "1,0×"),
    Fast(1.25f, "1,25×");

    companion object {
        fun next(current: Float): DialogueSpeed {
            return entries.firstOrNull { it.rate > current + 0.01f } ?: Slow
        }
    }
}

fun speedLabel(rate: Float): String =
    DialogueSpeed.entries.firstOrNull { kotlin.math.abs(it.rate - rate) < 0.01f }?.label
        ?: String.format(java.util.Locale.GERMANY, "%.2f×", rate)
