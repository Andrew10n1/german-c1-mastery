package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.AcceptedAuthenticSpeech
import com.example.domain.engine.AuthenticSpeechTake
import com.example.ui.ds.AppButton
import java.util.Locale
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Composable
internal fun AuthenticStageMic(stageId: String, busy: Boolean, onSubmit: (AcceptedAuthenticSpeech) -> Unit) {
    // A stage change disposes its recognizer. No Bundle or screen-state restores a prior take.
    key(stageId) {
        val app = LocalContext.current.applicationContext
        val owner = LocalLifecycleOwner.current
        val take = remember { AuthenticSpeechTake(stageId) }
        var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
        var attempt by remember { mutableStateOf<Long?>(null) }
        var status by remember { mutableStateOf(AuthenticSpeechTake.State.Idle) }
        var permissionDenied by remember { mutableStateOf(false) }
        val consentFlow = remember(app) {
            app.contentDataStore.data.map { it[ContentPrefs.VOICE_RECORDING_CONSENT] == true }
                .catch { emit(false) }
        }
        val consent by consentFlow.collectAsState(initial = false)
        val localAvailable = remember(app) {
            Build.VERSION.SDK_INT >= 31 && runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(app) }.getOrDefault(false)
        }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            permissionDenied = !granted
        }
        fun reset() {
            take.invalidate()
            attempt = null
            status = take.state
            recognizer?.disposeTake()
            recognizer = null
        }
        DisposableEffect(owner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) reset()
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer); reset() }
        }
        DisposableEffect(consent) {
            if (!consent) reset()
            onDispose { }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sprich frei auf Deutsch. Bewertet wird der Inhalt deines bestätigten Transkripts, nicht deine Aussprache.",
                style = MaterialTheme.typography.bodySmall)
            when {
                !consent -> Text("Die Aufnahme ist in deinen Einstellungen nicht freigegeben. Du kannst den Schritt ohne Sprechwertung überspringen.")
                !localAvailable -> Text("Auf diesem Gerät ist keine lokale Spracherkennung verfügbar. Du kannst ohne Sprechwertung weiterlernen.")
                status == AuthenticSpeechTake.State.Capturing || status == AuthenticSpeechTake.State.WaitingForFinal -> {
                    Text(if (status == AuthenticSpeechTake.State.Capturing) "Sonare hört zu …" else "Das lokale Transkript wird vorbereitet …")
                    AppButton("Aufnahme beenden", {
                        val id = attempt
                        if (id != null && take.awaitFinal(id)) {
                            status = take.state
                            runCatching { recognizer?.stopListening() }.onFailure { take.final(id, ""); status = take.state }
                        }
                    }, enabled = status == AuthenticSpeechTake.State.Capturing && !busy, tag = "authentic_mic_stop")
                    AppButton("Aufnahme verwerfen", { reset() }, enabled = !busy, tag = "authentic_mic_cancel")
                }
                status == AuthenticSpeechTake.State.Review -> {
                    Text(take.finalizedText)
                    Text("Zur Bewertung wird nur dieses Transkript an den eingerichteten Coach gesendet.", style = MaterialTheme.typography.bodySmall)
                    AppButton("Transkript bestätigen und bewerten", {
                        val id = attempt
                        if (id != null) take.accept(id, stageId)?.let { proof ->
                            status = take.state
                            recognizer?.disposeTake()
                            recognizer = null
                            onSubmit(proof)
                        }
                    }, enabled = !busy, tag = "authentic_mic_accept")
                    AppButton("Aufnahme verwerfen", { reset() }, enabled = !busy, tag = "authentic_mic_cancel")
                }
                else -> {
                    if (permissionDenied) Text("Ohne Mikrofon-Zugriff zählt keine Sprechwertung.")
                    if (status == AuthenticSpeechTake.State.Unavailable) Text("Kein fertiges Transkript. Versuche es erneut oder überspringe ohne Wertung.")
                    AppButton("Sprechaufnahme starten", {
                        if (ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            permission.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (Build.VERSION.SDK_INT >= 31) {
                            permissionDenied = false
                            reset()
                            val id = take.begin(allowed = consent && localAvailable)
                            if (id != null) {
                                attempt = id
                                status = take.state
                                runCatching {
                                    recognizer = newLocalRecognizer(app) { text ->
                                        take.final(id, text)
                                        status = take.state
                                    }
                                    recognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.GERMAN.toLanguageTag())
                                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                                    })
                                }.onFailure { take.final(id, ""); status = take.state }
                            }
                        }
                    }, enabled = !busy, tag = "authentic_mic_start")
                }
            }
        }
    }
}

private fun SpeechRecognizer.disposeTake() {
    runCatching { cancel() }
    runCatching { destroy() }
}

@RequiresApi(31)
private fun newLocalRecognizer(context: Context, terminal: (String) -> Unit): SpeechRecognizer =
    SpeechRecognizer.createOnDeviceSpeechRecognizer(context).apply {
        setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) = terminal(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
            override fun onError(error: Int) = terminal("")
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
    }
