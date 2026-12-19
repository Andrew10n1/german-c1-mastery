package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import kotlin.math.roundToInt

data class ProsodyMetrics(
    val wordsPerMinute: Int = 0,
    val fillerWordCount: Int = 0,
    val detectedFillers: List<String> = emptyList(),
    val durationSeconds: Float? = null,
    val estimatedDurationSeconds: Float? = null,
    val flowScorePercent: Int? = null,
    val durationSource: SpeechDurationSource = SpeechDurationSource.UNAVAILABLE,
    val summaryFeedbackDe: String = ""
)

enum class SpeechDurationSource {
    MEASURED_SPEECH_BOUNDARIES,
    PROVIDED_DURATION_OVERRIDE,
    ESTIMATED_FROM_TRANSCRIPT,
    UNAVAILABLE
}

/**
 * Controller for on-device German Speech Recognition with live microphone RMS amplitude
 * and verbal prosody / fluency analysis (WPM, German filler detection, speech flow).
 */
@Stable
class GermanSpeechRecognizerController(private val context: Context, private val onDeviceOnly: Boolean) {
    constructor(context: Context) : this(context, false)

    var awaitingResult by mutableStateOf(false)
        private set

    var isListening by mutableStateOf(false)
        private set

    var isAvailable by mutableStateOf(runCatching {
        if (onDeviceOnly) Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        else SpeechRecognizer.isRecognitionAvailable(context)
    }.getOrDefault(false))
        private set

    var rmsLevel by mutableFloatStateOf(0f)
        private set

    var liveTranscription by mutableStateOf("")
        private set

    var finalTranscription by mutableStateOf("")
        private set

    var prosodyMetrics by mutableStateOf<ProsodyMetrics?>(null)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    /**
     * Loudness trace of the last take (12 Dec 2026): (elapsed ms, rms dB) as the recogniser reported it, for the on-device
     * rhythm measure (SpeechRhythm). Set when the take ends; empty before the first take.
     */
    var lastLoudnessTrace by mutableStateOf<List<com.example.domain.engine.SpeechRhythm.LoudnessSample>>(emptyList())
        private set
    private val loudness = ArrayList<com.example.domain.engine.SpeechRhythm.LoudnessSample>()

    private var speechRecognizer: SpeechRecognizer? = null
    private var recognitionGeneration = 0
    private var speechStartElapsedMs: Long? = null
    private var speechEndElapsedMs: Long? = null

    private val hesitationFillers = setOf("ähm", "äh", "öhm", "öh")
    private val restartableFunctionWords = setOf(
        "also", "aber", "das", "der", "die", "den", "dem", "ein", "eine", "ich", "und", "so"
    )

    fun initialize() {
        if (!isAvailable) {
            errorMessage = "Spracherkennung ist auf diesem Gerät nicht verfügbar."
            return
        }
        if (speechRecognizer == null) {
            runCatching {
                val recognizer = if (onDeviceOnly && Build.VERSION.SDK_INT >= 31) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else if (!onDeviceOnly) {
                    SpeechRecognizer.createSpeechRecognizer(context)
                } else return
                speechRecognizer = recognizer.apply { setRecognitionListener(createListener(++recognitionGeneration)) }
            }.onFailure {
                isAvailable = false
                errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
            }
        }
    }

    private fun createListener(generation: Int): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (generation != recognitionGeneration) return
            isListening = true
            errorMessage = null
            speechStartElapsedMs = null
            speechEndElapsedMs = null
            loudness.clear()
        }

        override fun onBeginningOfSpeech() {
            if (generation != recognitionGeneration) return
            isListening = true
            speechStartElapsedMs = SystemClock.elapsedRealtime()
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (generation != recognitionGeneration) return
            // Normalize rmsdB (-2 to ~10 dB) to 0f..1f for visualizer
            rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
            if (loudness.size < MAX_LOUDNESS_SAMPLES) {
                loudness += com.example.domain.engine.SpeechRhythm.LoudnessSample(SystemClock.elapsedRealtime(), rmsdB)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            if (generation != recognitionGeneration) return
            awaitingResult = true
            isListening = false
            rmsLevel = 0f
            speechEndElapsedMs = SystemClock.elapsedRealtime()
            lastLoudnessTrace = loudness.toList()
        }

        override fun onError(error: Int) {
            if (generation != recognitionGeneration) return
            awaitingResult = false
            isListening = false
            rmsLevel = 0f
            errorMessage = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio-Aufnahmefehler."
                SpeechRecognizer.ERROR_CLIENT -> null // normal cancellation
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon-Berechtigung fehlt."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Netzwerkfehler bei Spracherkennung."
                SpeechRecognizer.ERROR_NO_MATCH -> "Keine Sprache erkannt. Bitte deutlicher sprechen."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Spracherkennung ist belegt."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Keine Spracheingabe empfangen."
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Deutsch steht für die Spracherkennung auf diesem Gerät nicht zur Verfügung."
                else -> "Spracherkennungsfehler ($error)."
            }
        }

        override fun onResults(results: Bundle?) {
            if (generation != recognitionGeneration) return
            awaitingResult = false
            isListening = false
            rmsLevel = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val recognizedText = matches?.firstOrNull().orEmpty()
            if (loudness.isNotEmpty()) lastLoudnessTrace = loudness.toList()
            if (recognizedText.isNotBlank()) {
                finalTranscription = recognizedText
                liveTranscription = recognizedText
                analyzeProsody(recognizedText)
            } else {
                // 5 Dec 2026 audit: an empty result ended listening with no message, so
                // the learner saw a silent reset.
                errorMessage = "Keine Sprache erkannt. Bitte deutlicher sprechen."
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (generation != recognitionGeneration) return
            val partials = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            partials?.firstOrNull()?.let {
                liveTranscription = it
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun startListening() {
        lastLoudnessTrace = emptyList()
        loudness.clear()
        if (onDeviceOnly) release() // callbacks from an earlier take cannot populate the new take
        initialize()
        val recognizer = speechRecognizer ?: return
        awaitingResult = false
        errorMessage = null
        finalTranscription = ""
        liveTranscription = ""
        prosodyMetrics = null
        speechStartElapsedMs = null
        speechEndElapsedMs = null
        rmsLevel = 0.1f

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.GERMANY.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Locale.GERMANY.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        runCatching {
            if (onDeviceOnly) intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            recognizer.startListening(intent)
            isListening = true
        }.onFailure {
            isListening = false
            errorMessage = "Konnte Aufnahme nicht starten: ${it.message}"
        }
    }

    fun stopListening() {
        awaitingResult = isListening
        runCatching {
            speechRecognizer?.stopListening()
        }
        isListening = false
        rmsLevel = 0f
    }

    fun cancelListening() {
        if (onDeviceOnly) { release(); return }
        awaitingResult = false
        runCatching {
            speechRecognizer?.cancel()
        }
        isListening = false
        rmsLevel = 0f
    }

    fun analyzeProsody(text: String, customDurationSec: Float? = null) {
        val durationOverrideSec = customDurationSec?.takeIf { it > 0f }
        val durationSec = durationOverrideSec ?: run {
            val start = speechStartElapsedMs
            val end = speechEndElapsedMs
            if (start != null && end != null && end > start) (end - start) / 1000f else null
        }
        val tokens = text.lowercase(Locale.GERMANY)
            .split(Regex("[\\s,;.!?…-]+"))
            .filter { it.isNotBlank() }

        val wordCount = tokens.size
        val wpm = durationSec?.let { ((wordCount / it) * 60f).roundToInt().coerceIn(0, 240) } ?: 0
        val estimatedDurationSec = if (durationSec == null && wordCount > 0) {
            wordCount * 60f / ESTIMATED_WORDS_PER_MINUTE
        } else {
            null
        }

        val foundFillers = detectContextualFillers(text)
        val fillerCount = foundFillers.size

        // C1 German Conversational Benchmarks: Ideal speed ~110-145 WPM, <2 fillers per 30 words
        val tempoScore = when {
            durationSec == null -> null
            wpm in 105..150 -> 100
            wpm in 85..104 -> 85
            wpm in 151..175 -> 88
            wpm in 60..84 -> 68
            else -> 55
        }

        val fillerPenalty = (fillerCount * 12).coerceAtMost(35)
        val flowScore = tempoScore?.let { (it - fillerPenalty).coerceIn(40, 100) }

        val feedback = when {
            durationSec == null && estimatedDurationSec != null ->
                "Geschätzte Sprechdauer: %.1f s; Tempo nicht bewertet, da keine Sprachgrenzen erfasst wurden."
                    .format(Locale.GERMANY, estimatedDurationSec)
            durationSec == null -> "Sprechdauer nicht messbar; Tempo-Bewertung ausgelassen."
            wpm in 105..150 && fillerCount == 0 -> "Exzellenter C1-Sprechfluss: Natürlich, flüssig und ohne Zögern."
            wpm in 105..150 -> "Gutes C1-Tempo ($wpm WPM), mit $fillerCount erkannten Zögerungen oder Wiederholungen."
            wpm < 85 -> "Leicht stockend ($wpm WPM). Versuche Gedanken im Satzrahmen flüssiger zu verbinden."
            else -> "Sehr schnelles Sprechtempo ($wpm WPM). Achte auf präzise Artikulation im Nominalstil."
        }

        prosodyMetrics = ProsodyMetrics(
            wordsPerMinute = wpm,
            fillerWordCount = fillerCount,
            detectedFillers = foundFillers,
            durationSeconds = durationSec,
            estimatedDurationSeconds = estimatedDurationSec,
            flowScorePercent = flowScore,
            durationSource = when {
                durationOverrideSec != null -> SpeechDurationSource.PROVIDED_DURATION_OVERRIDE
                speechStartElapsedMs != null && speechEndElapsedMs != null && durationSec != null ->
                    SpeechDurationSource.MEASURED_SPEECH_BOUNDARIES
                estimatedDurationSec != null -> SpeechDurationSource.ESTIMATED_FROM_TRANSCRIPT
                else -> SpeechDurationSource.UNAVAILABLE
            },
            summaryFeedbackDe = feedback
        )
    }

    private fun detectContextualFillers(text: String): List<String> {
        val matches = Regex("[\\p{L}\\p{M}]+", RegexOption.IGNORE_CASE)
            .findAll(text.lowercase(Locale.GERMANY))
            .toList()
        return matches.mapIndexedNotNull { index, match ->
            val token = match.value
            val previous = matches.getOrNull(index - 1)
            val restartAfterComma = previous != null &&
                previous.value == token &&
                token in restartableFunctionWords &&
                text.substring(previous.range.last + 1, match.range.first).contains(',')
            when {
                token in hesitationFillers -> token
                restartAfterComma -> token
                else -> null
            }
        }
    }

    fun release() {
        recognitionGeneration += 1
        runCatching {
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        isListening = false
        awaitingResult = false
        rmsLevel = 0f
    }

    private companion object {
        const val ESTIMATED_WORDS_PER_MINUTE = 125f
        const val MAX_LOUDNESS_SAMPLES = 4000
    }
}

@Composable
fun rememberGermanSpeechRecognizerController(): GermanSpeechRecognizerController = rememberGermanSpeechRecognizerController(onDeviceOnly = false)

@Composable
fun rememberGermanSpeechRecognizerController(onDeviceOnly: Boolean): GermanSpeechRecognizerController {
    val context = LocalContext.current
    val controller = remember(context, onDeviceOnly) { GermanSpeechRecognizerController(context, onDeviceOnly) }

    DisposableEffect(controller) {
        onDispose {
            controller.release()
        }
    }
    return controller
}
