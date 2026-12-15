package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Strictly on-device German speech recognition for the scored placement (15 Dec 2026, integrator
 * requirement). The placement's Sprechen items promise that the recording never leaves the device,
 * so this controller deliberately does NOT use the regular recognition service
 * ([SpeechRecognizer.createSpeechRecognizer], which may process audio off-device, and which the
 * shared [GermanSpeechRecognizerController] uses). It uses the on-device recognizer only
 * ([SpeechRecognizer.createOnDeviceSpeechRecognizer], API 31+), plus EXTRA_PREFER_OFFLINE.
 *
 * The same capability check ([isOnDeviceGermanRecognitionAvailable]) gates the placement bank
 * (MainViewModel), the question flow (PlacementScreen) and this controller. On a device without
 * strict on-device recognition Sprechen is simply not measured — honestly "Nicht bewertet" — with
 * NO fallback to the regular service.
 */
fun isOnDeviceGermanRecognitionAvailable(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)

@Stable
class PlacementSpeakingRecognizer(private val context: Context) {

    var isListening by mutableStateOf(false)
        private set

    var isAvailable by mutableStateOf(isOnDeviceGermanRecognitionAvailable(context))
        private set

    var liveTranscription by mutableStateOf("")
        private set

    var finalTranscription by mutableStateOf("")
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    private var speechRecognizer: SpeechRecognizer? = null

    fun initialize() {
        // Version guard repeated at the call site so lint can verify it (NewApi):
        // isAvailable already encodes it via isOnDeviceGermanRecognitionAvailable,
        // whose SDK_INT >= S check lint cannot trace through the state property.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !isAvailable) {
            errorMessage = "Spracherkennung auf dem Gerät ist nicht verfügbar."
            return
        }
        if (speechRecognizer == null) {
            runCatching {
                // Strictly on-device (API 31+); never the regular service here.
                speechRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
            }.onFailure {
                isAvailable = false
                errorMessage = "Die Erkennung auf dem Gerät hat gerade nicht geklappt."
            }
        }
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            isListening = true
            errorMessage = null
        }

        override fun onBeginningOfSpeech() {
            isListening = true
        }

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            isListening = false
        }

        override fun onError(error: Int) {
            isListening = false
            errorMessage = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio-Aufnahmefehler."
                SpeechRecognizer.ERROR_CLIENT -> null // normal cancellation
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon-Berechtigung fehlt."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Netzwerkfehler. Die Erkennung läuft auf dem Gerät; bitte erneut versuchen."
                SpeechRecognizer.ERROR_NO_MATCH -> "Keine Sprache erkannt. Bitte deutlicher sprechen."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Spracherkennung ist belegt."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Keine Spracheingabe empfangen."
                else -> "Spracherkennungsfehler ($error)."
            }
        }

        override fun onResults(results: Bundle?) {
            isListening = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val recognizedText = matches?.firstOrNull().orEmpty()
            if (recognizedText.isNotBlank()) {
                finalTranscription = recognizedText
                liveTranscription = recognizedText
            } else {
                errorMessage = "Keine Sprache erkannt. Bitte deutlicher sprechen."
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partials = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            partials?.firstOrNull()?.let { liveTranscription = it }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun startListening() {
        initialize()
        val recognizer = speechRecognizer ?: return
        errorMessage = null
        finalTranscription = ""
        liveTranscription = ""
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.GERMANY.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Locale.GERMANY.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // Belt and braces: inside the on-device recognizer, prefer the offline model explicitly.
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        runCatching {
            recognizer.startListening(intent)
            isListening = true
        }.onFailure {
            isListening = false
            errorMessage = "Konnte Aufnahme nicht starten: ${it.message}"
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        isListening = false
    }

    fun cancelListening() {
        runCatching { speechRecognizer?.cancel() }
        isListening = false
    }

    fun release() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }
}

@Composable
fun rememberPlacementSpeakingRecognizer(): PlacementSpeakingRecognizer {
    val context = LocalContext.current
    val controller = remember(context) { PlacementSpeakingRecognizer(context.applicationContext) }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    return controller
}
