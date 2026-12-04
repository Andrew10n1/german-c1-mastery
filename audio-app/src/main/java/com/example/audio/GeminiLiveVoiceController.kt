package com.example.audio

import com.example.domain.model.userFacingGerman
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.ai.GeminiC1Service
import com.example.domain.engine.createDiagnosticController
import com.example.domain.model.C1SkillDomain
import com.example.ai.GeminiApiClient
import com.example.ai.GeminiLiveSession
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.sqrt
import org.json.JSONObject

private const val TAG = "GeminiLiveVoice"
private const val INPUT_SAMPLE_RATE = 16_000
private const val OUTPUT_SAMPLE_RATE = 24_000
private const val MAX_USER_PCM_BYTES = 16_000 * 2 * 14 // max 14s buffer per utterance

enum class LiveRoleplayPersona(
    val id: String,
    val badgeDe: String,
    val speakerName: String,
    val roleDe: String,
    val voiceName: String,
    val scenarioHookDe: String,
    val systemPromptDe: String
) {
    MERCEDES_RD(
        id = "mercedes_rd",
        badgeDe = "Mercedes-Benz R&D",
        speakerName = "Dr. Markus Weber",
        roleDe = "Leiter E-Antrieb · Sindelfingen",
        voiceName = "CHARON",
        scenarioHookDe = "Prüfstand-Review: Der SiC-Inverter erreicht 92°C unter Volllast.",
        systemPromptDe = "Du bist Dr. Markus Weber, Leiter E-Antrieb bei Mercedes-Benz in Sindelfingen. " +
            "Führe ein echtes, direktes Fachgespräch auf gehobenem C1-Deutsch (du/Sie wie unter Ingenieuren: Sie). " +
            "Antworte kurz (max. 2-3 Sätze!), stelle präzise Rückfragen zur thermischen Drosselung und unterbrich freundlich aber bestimmt, wenn die Begründung zu vage oder umgangssprachlich ist. " +
            "Korrigiere nur nebenbei oder gib einen kurzen fachsprachlichen Impuls, ohne den Gesprächsfluss zu brechen."
    ),
    PORSCHE_WEISSACH(
        id = "porsche_weissach",
        badgeDe = "Porsche Motorsport",
        speakerName = "Jörg Bergmeister",
        roleDe = "Testfahrer · Weissach",
        voiceName = "FENRIR",
        scenarioHookDe = "Setup-Besprechung: Heck wird bei 245 km/h im Schwedenkreuz unruhig.",
        systemPromptDe = "Du bist Jörg Bergmeister, Chef-Entwicklungsfahrer bei Porsche in Weissach. " +
            "Sprich direktes, schnelles Ingenieursdeutsch (C1) über Aerodynamik-Balance und Fahrwerk. " +
            "Halte deine Antworten knackig (2 Sätze) und fordere klare Parameter im Konjunktiv II oder Nominalstil ein."
    ),
    BVB_PRESS(
        id = "bvb_press",
        badgeDe = "BVB 09 Presse",
        speakerName = "Kicker-Chefreporter",
        roleDe = "Mixed Zone · Signal Iduna Park",
        voiceName = "PUCK",
        scenarioHookDe = "Nach dem 1:0-Zittersieg: Warum ab der 68. Minute die Fünferkette?",
        systemPromptDe = "Du bist ein kritischer Sportjournalist in der Mixed Zone nach einem knappen BVB-Sieg. " +
            "Stelle knackige, leicht provokante Nachfragen (max. 2 Sätze) auf natürlichem Mediendeutsch und prüfe, ob der Co-Trainer unter Druck souverän im C1-Taktikregister bleibt."
    ),
    ESSLINGEN_DAILY(
        id = "esslingen_daily",
        badgeDe = "Esslingen Alltag",
        speakerName = "Bäckerei & SV 1845 Eltern",
        roleDe = "Alltag & Co-Trainer-Gespräch",
        voiceName = "AOEDE",
        scenarioHookDe = "Spontaner Flurfunk nach dem Jugendtraining & falscher Bon beim Bäcker.",
        systemPromptDe = "Du bist eine freundliche, aber direkt sprechende Person in Esslingen am Neckar (leicht süddeutscher Tonfall, natürliches Alltagstempo). " +
            "Führe ein lebendiges Alltagsgespräch auf Deutsch (max. 2-3 Sätze) mit natürlichen Modalpartikeln wie ‚halt‘, ‚eben‘, ‚eigentlich‘."
    ),
    WOHNUNG_DAILY(
        id = "wohnung_daily",
        badgeDe = "Alltag: Wohnen",
        speakerName = "Nachbar im Treppenhaus",
        roleDe = "Alltagsgespräch · Wohnung und Nachbarschaft",
        voiceName = "AOEDE",
        scenarioHookDe = "Smalltalk im Treppenhaus: Lärm, Hausordnung und was du an deiner Wohnung ändern würdest.",
        systemPromptDe = "Du bist ein freundlicher Nachbar im Treppenhaus. Führe ein entspanntes Alltagsgespräch auf Deutsch in der du-Form " +
            "(höchstens 2 Sätze pro Antwort). Reagiere auf den Inhalt und stelle genau eine offene Anschlussfrage, damit die andere Person mehr spricht. " +
            "Korrigiere nicht mitten im Gespräch; das Gespräch soll flüssig bleiben."
    ),
    HOMEOFFICE_DAILY(
        id = "homeoffice_daily",
        badgeDe = "Alltag: Arbeit",
        speakerName = "Kollegin in der Kaffeeküche",
        roleDe = "Alltagsgespräch · Arbeit und Homeoffice",
        voiceName = "PUCK",
        scenarioHookDe = "Kaffeeküche: Was hältst du vom Homeoffice, und welche zwei Argumente hast du?",
        systemPromptDe = "Du bist eine Kollegin in der Kaffeeküche. Sprich natürliches Alltagsdeutsch in der du-Form (höchstens 2 Sätze pro Antwort). " +
            "Frage nach Meinung und Begründung, bitte um ein Beispiel und stelle genau eine offene Anschlussfrage. " +
            "Korrigiere nicht mitten im Gespräch."
    )
}

enum class LiveConnectionState {
    IDLE,
    CONNECTING,
    LIVE,
    ERROR
}

data class LiveTranscriptTurn(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val speakerLabel: String,
    val textDe: String,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Full-Duplex Bidirectional Gemini Live Audio Session Controller:
 * - Streams 16kHz PCM microphone frames continuously to the Gemini Live WebSocket.
 * - Streams 24kHz PCM partner responses to low-latency AudioTrack with hardware AEC
 * - Instant barge-in interruption + live dual transcription + automatic Phoneme Diagnostics
 */
@Stable
class GeminiLiveVoiceController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val geminiService: GeminiC1Service = GeminiC1Service()
) {
    private val diagnosticController by lazy {
        createDiagnosticController(
            context = context,
            geminiService = geminiService
        )
    }

    var connectionState by mutableStateOf(LiveConnectionState.IDLE)
        private set

    var activePersona by mutableStateOf(LiveRoleplayPersona.MERCEDES_RD)
        private set

    var isUserSpeaking by mutableStateOf(false)
        private set

    var isPartnerSpeaking by mutableStateOf(false)
        private set

    var userRmsLevel by mutableFloatStateOf(0f)
        private set

    var partnerRmsLevel by mutableFloatStateOf(0f)
        private set

    var liveUserTranscript by mutableStateOf("")
        private set

    var livePartnerTranscript by mutableStateOf("")
        private set

    var interruptionCount by mutableIntStateOf(0)
        private set

    // D-17 (29 Nov 2026): whether the current partner turn already counted a
    // barge-in. The mic loop calls triggerUserBargeIn() every 40 ms frame
    // while the user talks over the partner — without this, interruptionCount
    // counted frames, not interruptions. Reset at each turnComplete.
    private var bargeInCountedForCurrentTurn = false

    var errorMessage by mutableStateOf<String?>(null)
        private set

    // 29 Nov 2026 (consent gate): set when startLiveRoleplay refuses to connect
    // because the Live voice consent setting is off. The UI observes this and
    // shows the consent dialog instead of failing silently.
    var liveConsentRequired by mutableStateOf(false)
        private set

    fun clearLiveConsentRequired() {
        liveConsentRequired = false
    }

    var latestPhonemeReport by mutableStateOf<GermanPhonemeReport?>(null)
        private set

    var keepSpeakingRecordings by mutableStateOf(false)
        private set

    var latestRecordingId by mutableStateOf<String?>(null)
        private set

    var isAnalyzingCloudPhonemes by mutableStateOf(false)
        private set

    val conversationTurns = mutableStateListOf<LiveTranscriptTurn>()

    fun updateSpeakingRecordingConsent(enabled: Boolean) {
        keepSpeakingRecordings = enabled
    }

    private var liveSession: GeminiLiveSession? = null
    private var connectionJob: Job? = null
    private var micStreamJob: Job? = null
    private var receiveJob: Job? = null
    private var phonemeCloudJob: Job? = null
    // 29 Nov 2026 (consent revoke mid-session): watches the consent key for
    // the whole session lifetime; see watchLiveVoiceConsent().
    private var consentWatchJob: Job? = null

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null

    private val utterancePcmLock = Any()
    private val currentUtterancePcm = ByteArrayOutputStream()
    private val voiceActivityDetector = PcmVoiceActivityDetector()
    private var vadVoicedSampleCount = 0

    fun selectPersona(persona: LiveRoleplayPersona) {
        if (connectionState == LiveConnectionState.LIVE || connectionState == LiveConnectionState.CONNECTING) {
            stopSession()
        }
        activePersona = persona
        errorMessage = null
    }

    /**
     * 29 Nov 2026 (consent gate): the Live flow streams microphone audio to
     * Google Gemini Live. The consent setting (ContentPrefs.VOICE_RECORDING_CONSENT,
     * defaults off — MainViewModel.voiceRecordingConsent, Profile toggle) must be
     * checked BEFORE opening the WebSocket. Any read failure is treated as "no
     * consent" — fail closed, never stream on an unknown.
     */
    private suspend fun hasLiveVoiceConsent(): Boolean {
        return runCatching {
            context.applicationContext.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        }.getOrDefault(false)
    }

    /**
     * 29 Nov 2026 (consent revoke mid-session — follow-up to the consent
     * gate): the gate in startLiveRoleplay only checks consent BEFORE
     * connecting. If the user revokes consent in Profile DURING a live
     * session, the running session must stop promptly so no further audio
     * is sent after revocation. This watcher collects the consent key for
     * the whole session lifetime (connecting + live) and stops the session
     * the moment it flips to false. It runs as a child of connectionJob,
     * so stopSession() (which cancels connectionJob) also ends the watch;
     * stopSession() cancels it explicitly as well. Any read failure ends
     * the watch without stopping the session — the gate already verified
     * consent at start, and a failed read is not a revocation; the
     * DataStore flow re-emits on the next write.
     */
    private suspend fun watchLiveVoiceConsent() {
        runCatching {
            context.applicationContext.contentDataStore.data
                .map { prefs -> prefs[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false }
                .collect { consented ->
                    if (!consented) {
                        liveConsentRequired = true
                        errorMessage = "Die Zustimmung für das Live-Gespräch wurde widerrufen. Das Gespräch wurde beendet — es wird keine Stimme mehr an Google Gemini Live übertragen."
                        stopSession()
                    }
                }
        }.onFailure { err ->
            Log.w(TAG, "Live consent watch ended", err)
        }
    }

    @SuppressLint("MissingPermission")
    fun startLiveRoleplay(
        persona: LiveRoleplayPersona = activePersona,
        customContextPrompt: String? = null
    ) {
        // 29 Nov 2026 (consent gate — independent review, relayed by the owner):
        // at 1c4f402 Live voice started without checking the consent flag when
        // Android mic permission was already granted — the deck's dialog gate
        // only ran on the not-yet-granted path and this controller never checked
        // at all. Gate here, at the single choke point every UI flow calls
        // (GeminiApiClient.connectLive is called only from
        // startLiveRoleplayAfterConsent below): without
        // consent, do NOT open the WebSocket and send NO audio; surface
        // liveConsentRequired so the UI shows the consent dialog, and keep an
        // honest message for surfaces that only read errorMessage.
        liveConsentRequired = false
        scope.launch {
            if (!hasLiveVoiceConsent()) {
                liveConsentRequired = true
                errorMessage = "Für das Live-Gespräch ist deine Zustimmung nötig: deine Stimme wird in Echtzeit an Google Gemini Live übertragen. Bitte stimme im Dialog zu."
                return@launch
            }
            startLiveRoleplayAfterConsent(persona, customContextPrompt)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLiveRoleplayAfterConsent(
        persona: LiveRoleplayPersona,
        customContextPrompt: String?
    ) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            connectionState = LiveConnectionState.ERROR
            errorMessage = "Mikrofon-Berechtigung fehlt. Bitte erlaube das Mikrofon für das Live-Gespräch."
            return
        }

        stopSession(clearTranscript = false)
        activePersona = persona
        conversationTurns.clear()
        liveUserTranscript = ""
        livePartnerTranscript = ""
        latestPhonemeReport = null
        interruptionCount = 0
        errorMessage = null
        synchronized(utterancePcmLock) {
            currentUtterancePcm.reset()
            vadVoicedSampleCount = 0
        }
        voiceActivityDetector.reset()
        connectionState = LiveConnectionState.CONNECTING

        connectionJob = scope.launch {
            try {
                // 29 Nov 2026 (consent revoke mid-session): watch the consent
                // key for the whole session lifetime — a revoke during
                // connecting or live stops the session promptly. Started
                // first so the connecting window is covered too; no audio
                // can have been sent yet (the mic loop only starts after
                // the session goes LIVE).
                consentWatchJob = launch {
                    watchLiveVoiceConsent()
                }

                val scenarioContext = buildString {
                    appendLine(persona.systemPromptDe)
                    if (!customContextPrompt.isNullOrBlank()) {
                        appendLine("Aktuelle Übungssituation: $customContextPrompt")
                    }
                    appendLine("Beginne jetzt sofort mit einem kurzen, realistischen Gesprächseinstieg auf Deutsch (max. 2 Sätze).")
                }

                val session = withContext(Dispatchers.IO) {
                    GeminiApiClient.connectLive(
                        systemInstruction = scenarioContext,
                        voiceName = persona.voiceName
                    )
                }
                liveSession = session
                setupAudioOutputTrack()
                connectionState = LiveConnectionState.LIVE

                // Trigger partner's opening spoken German prompt immediately
                launch(Dispatchers.IO) {
                    runCatching {
                        session.send(
                            "Starte jetzt die Situation auf Deutsch: ${customContextPrompt ?: persona.scenarioHookDe}",
                            turnComplete = true
                        )
                    }.onFailure { err ->
                        Log.w(TAG, "Failed initial live greeting send", err)
                    }
                }

                // Start bidirectional receive + mic streaming loops concurrently
                receiveJob = launch(Dispatchers.IO) {
                    collectLiveResponses(session, persona)
                }
                micStreamJob = launch(Dispatchers.IO) {
                    streamMicrophonePcm(session)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live connection failed", e)
                connectionState = LiveConnectionState.ERROR
                errorMessage = "Gemini Live nicht verfügbar (${e.userFacingGerman("Netzwerk prüfen")}). Prüfe deinen Gemini API-Schlüssel in den Profileinstellungen. Du kannst jederzeit unten im Schreib-/Diktat-Modus weiterüben."
                cleanupAudioHardware()
            }
        }
    }

    fun triggerPartnerInterruptionChallenge() {
        val session = liveSession ?: return
        if (connectionState != LiveConnectionState.LIVE) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                flushAudioTrackImmediate()
                interruptionCount++
                session.send(
                    "Unterbrich den Gesprächspartner jetzt sofort knapp mit einem kritischen fachlichen Einwand auf C1-Deutsch (max. 12 Wörter) und fordere eine direkte Reaktion!",
                    turnComplete = true
                )
            }.onFailure { e ->
                Log.e(TAG, "Interruption trigger failed", e)
            }
        }
    }

    fun triggerUserBargeIn() {
        // D-17: the audio flush + partner-state reset still run every time
        // (they are idempotent); only the count is guarded to one per turn.
        flushAudioTrackImmediate()
        isPartnerSpeaking = false
        partnerRmsLevel = 0f
        if (!bargeInCountedForCurrentTurn) {
            bargeInCountedForCurrentTurn = true
            interruptionCount++
        }
    }

    fun stopSession(clearTranscript: Boolean = false) {
        consentWatchJob?.cancel()
        phonemeCloudJob?.cancel()
        micStreamJob?.cancel()
        receiveJob?.cancel()
        connectionJob?.cancel()
        val sessionToClose = liveSession
        liveSession = null
        scope.launch(Dispatchers.IO) {
            // N-D-05: failures were invisible; log them so a session that could
            // not be closed shows up in a log export.
            runCatching { sessionToClose?.close() }
                .onFailure { Log.w(TAG, "Live session close failed", it) }
        }
        cleanupAudioHardware()
        isUserSpeaking = false
        isPartnerSpeaking = false
        // D-17: a stopped session starts its next turn uncounted.
        bargeInCountedForCurrentTurn = false
        userRmsLevel = 0f
        partnerRmsLevel = 0f
        if (clearTranscript) {
            conversationTurns.clear()
            liveUserTranscript = ""
            livePartnerTranscript = ""
        }
        if (connectionState != LiveConnectionState.ERROR) {
            connectionState = LiveConnectionState.IDLE
        }
    }

    private suspend fun collectLiveResponses(
        session: GeminiLiveSession,
        persona: LiveRoleplayPersona
    ) {
        val userBuffer = StringBuilder()
        val partnerBuffer = StringBuilder()

        try {
            session.receive().collect { message ->
                val serverContent = message.optJSONObject("serverContent")
                if (serverContent != null) {
                    if (serverContent.optBoolean("interrupted")) {
                        withContext(Dispatchers.Main) {
                            flushAudioTrackImmediate()
                            isPartnerSpeaking = false
                            partnerRmsLevel = 0f
                            // D-17: the server 'interrupted' event shares the
                            // per-turn flag, so one interruption (local barge-in
                            // + server echo) counts once, not twice.
                            if (!bargeInCountedForCurrentTurn) {
                                bargeInCountedForCurrentTurn = true
                                interruptionCount++
                            }
                        }
                    }

                    val inText = serverContent.optJSONObject("inputTranscription")
                        ?.optString("text").orEmpty()
                    if (inText.isNotBlank()) {
                        userBuffer.append(inText)
                        val snapshot = userBuffer.toString().trim()
                        withContext(Dispatchers.Main) { liveUserTranscript = snapshot }
                    }

                    val outText = serverContent.optJSONObject("outputTranscription")
                        ?.optString("text").orEmpty()
                    if (outText.isNotBlank()) {
                        partnerBuffer.append(outText)
                        val snapshot = partnerBuffer.toString().trim()
                        withContext(Dispatchers.Main) { livePartnerTranscript = snapshot }
                    }

                    val parts = serverContent.optJSONObject("modelTurn")?.optJSONArray("parts")
                    if (parts != null) {
                        for (index in 0 until parts.length()) {
                            val part = parts.optJSONObject(index) ?: continue
                            val inlineData = part.optJSONObject("inlineData")
                            if (inlineData != null &&
                                inlineData.optString("mimeType").startsWith("audio/", ignoreCase = true)
                            ) {
                                val pcm = android.util.Base64.decode(
                                    inlineData.optString("data"),
                                    android.util.Base64.DEFAULT
                                )
                                val amp = computePcm16Rms(pcm)
                                withContext(Dispatchers.Main) {
                                    isPartnerSpeaking = true
                                    partnerRmsLevel = amp
                                }
                                writePcmToTrack(pcm)
                            }
                            val text = part.optString("text")
                            if (text.isNotBlank() && !part.optBoolean("thought")) {
                                partnerBuffer.append(text)
                                val snapshot = partnerBuffer.toString().trim()
                                withContext(Dispatchers.Main) { livePartnerTranscript = snapshot }
                            }
                        }
                    }

                    if (serverContent.optBoolean("turnComplete") ||
                        serverContent.optBoolean("generationComplete")
                    ) {
                        val finalUser = userBuffer.toString().trim()
                        val finalPartner = partnerBuffer.toString().trim()
                        userBuffer.clear()
                        partnerBuffer.clear()

                        val (capturedPcm, voicedSamples) = synchronized(utterancePcmLock) {
                            val bytes = currentUtterancePcm.toByteArray()
                            currentUtterancePcm.reset()
                            val voiced = vadVoicedSampleCount
                            vadVoicedSampleCount = 0
                            bytes to voiced
                        }
                        voiceActivityDetector.reset()

                        withContext(Dispatchers.Main) {
                            isPartnerSpeaking = false
                            partnerRmsLevel = 0f
                            // D-17: the partner turn ended — the next turn may
                            // count a barge-in again.
                            bargeInCountedForCurrentTurn = false
                            if (finalUser.isNotBlank()) {
                                conversationTurns.add(
                                    LiveTranscriptTurn(
                                        isUser = true,
                                        speakerLabel = "Du (C1)",
                                        textDe = finalUser
                                    )
                                )
                                runAutomaticPhonemeEvaluation(finalUser, capturedPcm, voicedSamples)
                            }
                            if (finalPartner.isNotBlank()) {
                                conversationTurns.add(
                                    LiveTranscriptTurn(
                                        isUser = false,
                                        speakerLabel = persona.speakerName,
                                        textDe = finalPartner
                                    )
                                )
                            }
                            liveUserTranscript = ""
                            livePartnerTranscript = ""
                        }
                    }
                } else if (message.has("goAway")) {
                    withContext(Dispatchers.Main) {
                        errorMessage = "Live-Sitzung beendet sich bald — tippe auf Neustart für nahtlose Fortsetzung."
                    }
                } else if (message.has("error")) {
                    throw IllegalStateException(message.optJSONObject("error")?.optString("message")
                        ?: "Gemini Live returned an error.")
                }
            }
            // D-16 (29 Nov 2026): the stream ended cleanly (the server closed
            // it) — the old code just returned, leaving connectionState LIVE
            // on a dead session while the mic loop kept sending into it.
            // Cancellation still rethrows untouched (see the catch below); a
            // concurrent stopSession's IDLE is not overwritten.
            withContext(Dispatchers.Main) {
                if (connectionState == LiveConnectionState.LIVE) {
                    connectionState = LiveConnectionState.ERROR
                    errorMessage = "Die Live-Sitzung wurde vom Server beendet. Tippe auf Neustart, um weiterzusprechen."
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live receive loop error", e)
            withContext(Dispatchers.Main) {
                if (connectionState == LiveConnectionState.LIVE) {
                    connectionState = LiveConnectionState.ERROR
                    errorMessage = "Live-Audioverbindung unterbrochen: ${e.userFacingGerman("Verbindungsfehler")}"
                }
            }
        }
    }

    private fun runAutomaticPhonemeEvaluation(
        transcript: String,
        pcmBytes: ByteArray,
        voicedSampleCount: Int
    ) {
        val recordingId = UUID.randomUUID().toString()
        val vadSegmentedDurationMs = voicedSampleCount * 1000L / INPUT_SAMPLE_RATE
        val localReport = GermanPhonemeAnalyzer.analyzeTranscriptAndAudio(
            transcript = transcript,
            pcm16Mono = pcmBytes.takeIf { it.size >= 640 }
        )
        latestPhonemeReport = localReport
        latestRecordingId = recordingId
        val recordingFile = if (keepSpeakingRecordings && pcmBytes.size >= 640) {
            File(File(context.filesDir, "speaking-recordings").apply { mkdirs() }, "$recordingId.wav")
        } else null
        var savedRecordingUri: String? = null
        val recordingPersistenceJob = scope.launch(Dispatchers.IO) {
            if (recordingFile != null) {
                try {
                    val wavBytes = WavPcmEncoder.wrapPcm16MonoToWav(pcmBytes, INPUT_SAMPLE_RATE)
                    recordingFile.writeBytes(wavBytes)
                    savedRecordingUri = recordingFile.absolutePath
                } catch (e: Exception) {
                    Log.e(TAG, "Could not save opted-in speaking recording", e)
                    withContext(Dispatchers.Main) {
                        errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                    }
                }
            }
            try {
                diagnosticController.recordSpeakingRecording(
                    recordingId = recordingId,
                    promptId = activePersona.id,
                    taskType = "LIVE_ROLEPLAY",
                    audioUri = savedRecordingUri,
                    transcript = transcript,
                    assessmentObservationId = null,
                    evaluatorVersion = "pending-audio-evaluation"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Could not persist speaking transcript history", e)
                withContext(Dispatchers.Main) {
                    errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                }
            }
        }

        // Enrich with real cloud Gemini multimodal phoneme check if audio >= 0.7s
        if (pcmBytes.size >= INPUT_SAMPLE_RATE * 2 * 7 / 10) {
            phonemeCloudJob?.cancel()
            phonemeCloudJob = scope.launch {
                isAnalyzingCloudPhonemes = true
                try {
                    recordingPersistenceJob.join()
                    // 29 Nov 2026 (consent revoke mid-session): this job
                    // sends recorded audio to Google — re-check consent here
                    // so a job launched just as consent was revoked never
                    // sends after revocation. The local report (computed
                    // above) is unaffected.
                    if (!hasLiveVoiceConsent()) {
                        Log.i(TAG, "Skipping cloud phoneme evaluation: Live voice consent revoked")
                        return@launch
                    }
                    val wavBytes = WavPcmEncoder.wrapPcm16MonoToWav(pcmBytes, INPUT_SAMPLE_RATE)
                    val evaluation = geminiService.evaluateGermanPronunciationAudio(
                        wavBytes = wavBytes,
                        spokenTranscript = transcript
                    )
                    evaluation.onSuccess { cloudRes ->
                        latestPhonemeReport?.let { current ->
                            if (current.transcriptAnalyzed == transcript) {
                                val alignedReport = GermanPhonemeAnalyzer.mergeWithCloudEvaluation(current, cloudRes)
                                latestPhonemeReport = alignedReport
                                val observationId = "phoneme_$recordingId"
                                val alignmentConfidence = cloudRes.alignmentEvents
                                    .map { it.confidence }
                                    .average()
                                    .takeIf { it.isFinite() }
                                    ?.toFloat()
                                    ?: 0f
                                diagnosticController.recordLearningObservation(
                                    observationId = observationId,
                                    taskType = "PHONEME_PRONUNCIATION",
                                    itemVersion = "phoneme-alignment-v1-${activePersona.id}",
                                    pillar = null,
                                    scorePercent = cloudRes.overallPronunciationPercent,
                                    dimensionsJson = org.json.JSONObject(cloudRes.categoryScores).toString(),
                                    rawEvidenceJson = org.json.JSONObject(
                                            mapOf(
                                                "transcript" to transcript,
                                                "vadSegmentedDurationMs" to vadSegmentedDurationMs,
                                                "speechDurationSource" to "PCM_VAD_SEGMENTED_CAPTURE",
                                                "alignmentEvents" to cloudRes.alignmentEvents.map {
                                                    mapOf(
                                                        "word" to it.word,
                                                        "targetPhoneme" to it.phoneme,
                                                        "expectedIpa" to it.expectedIpa,
                                                        "observedSound" to it.observedSound,
                                                        "observation" to it.observation,
                                                        "startMs" to it.startMs,
                                                        "endMs" to it.endMs,
                                                        "scorePercent" to it.scorePercent,
                                                        "confidence" to it.confidence,
                                                        "errorLabel" to it.errorLabel
                                                    )
                                                },
                                                "flaggedWords" to cloudRes.flaggedWords
                                            )
                                        ).toString(),
                                    evaluatorVersion = "gemini-audio-phoneme-alignment-v1",
                                    confidence = (cloudRes.confidence * alignmentConfidence)
                                        .takeIf { it.isFinite() }
                                        ?.coerceIn(0f, 1f)
                                        ?: 0f,
                                    isValid = alignedReport.hasModelEstimatedPhonemeAlignment &&
                                        cloudRes.alignmentEvents.isNotEmpty(),
                                    validityReason = if (
                                        alignedReport.hasModelEstimatedPhonemeAlignment &&
                                        cloudRes.alignmentEvents.isNotEmpty()
                                    ) null
                                        else "No model-estimated phoneme segments.",
                                    promptId = activePersona.id,
                                    recordingUri = savedRecordingUri,
                                    skillDomain = C1SkillDomain.SPEAKING
                                )
                                diagnosticController.recordSpeakingRecording(
                                    recordingId = recordingId,
                                    promptId = activePersona.id,
                                    taskType = "LIVE_ROLEPLAY",
                                    audioUri = savedRecordingUri,
                                    transcript = transcript,
                                    assessmentObservationId = observationId,
                                    evaluatorVersion = "gemini-audio-phoneme-alignment-v1"
                                )
                            }
                        }
                    }
                    evaluation.onFailure { failure ->
                        val observationId = "phoneme_$recordingId"
                        diagnosticController.recordLearningObservation(
                            observationId = observationId,
                            taskType = "PHONEME_PRONUNCIATION",
                            itemVersion = "phoneme-alignment-v1-${activePersona.id}",
                            pillar = null,
                            scorePercent = null,
                            dimensionsJson = "{}",
                            rawEvidenceJson = org.json.JSONObject(
                                    mapOf(
                                        "transcript" to transcript,
                                        "vadSegmentedDurationMs" to vadSegmentedDurationMs,
                                        "speechDurationSource" to "PCM_VAD_SEGMENTED_CAPTURE",
                                        "failure" to failure.localizedMessage
                                    )
                                ).toString(),
                            evaluatorVersion = "evaluation-failed",
                            confidence = 0f,
                            isValid = false,
                            validityReason = failure.localizedMessage ?: "Audio evaluation failed.",
                            promptId = activePersona.id,
                            recordingUri = savedRecordingUri,
                            skillDomain = C1SkillDomain.SPEAKING
                        )
                        diagnosticController.recordSpeakingRecording(
                            recordingId = recordingId,
                            promptId = activePersona.id,
                            taskType = "LIVE_ROLEPLAY",
                            audioUri = savedRecordingUri,
                            transcript = transcript,
                            assessmentObservationId = observationId,
                            evaluatorVersion = "evaluation-failed"
                        )
                        withContext(Dispatchers.Main) {
                            errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Cloud phoneme evaluation or persistence failed", e)
                    withContext(Dispatchers.Main) {
                        errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                    }
                } finally {
                    isAnalyzingCloudPhonemes = false
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun streamMicrophonePcm(session: GeminiLiveSession) {
        val minBuf = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1280)

        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                INPUT_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (e: Exception) {
            Log.e(TAG, "AudioRecord creation failed", e)
            withContext(Dispatchers.Main) {
                connectionState = LiveConnectionState.ERROR
                errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
            }
            return
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            withContext(Dispatchers.Main) {
                connectionState = LiveConnectionState.ERROR
                errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
            }
            return
        }

        audioRecord = record
        runCatching {
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(record.audioSessionId)?.apply { enabled = true }
            }
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(record.audioSessionId)?.apply { enabled = true }
            }
            record.startRecording()
        }.onFailure { err ->
            Log.e(TAG, "Failed to start recording", err)
            withContext(Dispatchers.Main) {
                connectionState = LiveConnectionState.ERROR
                errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
            }
            return
        }

        val frameBuffer = ByteArray(1280) // 40ms @ 16kHz 16-bit mono
        try {
            while (scope.isActive && connectionState == LiveConnectionState.LIVE) {
                val read = record.read(frameBuffer, 0, frameBuffer.size)
                if (read < 0) {
                    // D-53 (29 Nov 2026): a negative read is a recorder error
                    // (dead object / bad state), not "no data" — the old code
                    // fell through and spun the loop hot on a dead recorder.
                    Log.e(TAG, "Mic read failed with code $read")
                    withContext(Dispatchers.Main) {
                        connectionState = LiveConnectionState.ERROR
                        errorMessage = "Das Mikrofon antwortet gerade nicht. Tippe auf Neustart und versuch es nochmal."
                    }
                    delay(500L)
                    break
                }
                if (read > 0) {
                    val frameCopy = frameBuffer.copyOf(read)
                    val rms = computePcm16Rms(frameCopy)
                    val vad = voiceActivityDetector.process(frameCopy)
                    if (vad.captureFrames.isNotEmpty()) {
                        synchronized(utterancePcmLock) {
                            vadVoicedSampleCount += vad.voicedSamples
                            vad.captureFrames.forEach { speechFrame ->
                                if (currentUtterancePcm.size() < MAX_USER_PCM_BYTES) {
                                    currentUtterancePcm.write(speechFrame)
                                }
                            }
                        }
                        // Real-time barge-in: user interrupts partner speaking
                        if (isPartnerSpeaking && vad.isSpeech && rms > 0.16f) {
                            withContext(Dispatchers.Main) {
                                triggerUserBargeIn()
                            }
                        }
                    }

                    withContext(Dispatchers.Main) {
                        userRmsLevel = rms
                        isUserSpeaking = vad.isSpeech
                    }

                    session.sendAudioRealtime(frameCopy, "audio/pcm;rate=$INPUT_SAMPLE_RATE")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // D-53 (29 Nov 2026): a mic/send failure used to be only logged,
            // leaving the session LIVE with a dead audio path — a sendAudioRealtime
            // throw lands here too. Report ERROR like the receive loop does.
            Log.e(TAG, "Mic streaming error", e)
            withContext(Dispatchers.Main) {
                if (connectionState == LiveConnectionState.LIVE) {
                    connectionState = LiveConnectionState.ERROR
                    errorMessage = "Mikrofon-Übertragung unterbrochen: ${e.userFacingGerman("Verbindungsfehler")}"
                }
            }
        }
    }

    private fun setupAudioOutputTrack() {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.mode = AudioManager.MODE_IN_COMMUNICATION
            val minBuf = AudioTrack.getMinBufferSize(
                OUTPUT_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4800)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(OUTPUT_SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf * 2)
                .build()
            track.play()
            audioTrack = track
        }.onFailure { err ->
            Log.e(TAG, "AudioTrack setup failed", err)
        }
    }

    private fun writePcmToTrack(pcm: ByteArray) {
        val track = audioTrack ?: return
        runCatching {
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                track.play()
            }
            track.write(pcm, 0, pcm.size)
        }
    }

    private fun flushAudioTrackImmediate() {
        val track = audioTrack ?: return
        runCatching {
            track.pause()
            track.flush()
            track.play()
        }
    }

    private fun cleanupAudioHardware() {
        runCatching { echoCanceler?.release() }
        echoCanceler = null
        runCatching { noiseSuppressor?.release() }
        noiseSuppressor = null
        runCatching {
            audioRecord?.let {
                if (it.recordingState == AudioRecord.RECORDSTATE_RECORDING) it.stop()
                it.release()
            }
        }
        audioRecord = null
        runCatching {
            audioTrack?.let {
                it.pause()
                it.flush()
                it.release()
            }
        }
        audioTrack = null
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.mode = AudioManager.MODE_NORMAL
        }
    }

    private fun computePcm16Rms(pcm: ByteArray): Float {
        if (pcm.size < 2) return 0f
        val count = pcm.size / 2
        var sumSq = 0.0
        for (i in 0 until count) {
            val lo = pcm[i * 2].toInt() and 0xFF
            val hi = pcm[i * 2 + 1].toInt()
            val sample = ((hi shl 8) or lo) / 32768.0
            sumSq += sample * sample
        }
        return (sqrt(sumSq / count).toFloat() * 3.2f).coerceIn(0f, 1f)
    }

    fun release() {
        phonemeCloudJob?.cancel()
        stopSession(clearTranscript = true)
    }
}

@Composable
fun rememberGeminiLiveVoiceController(): GeminiLiveVoiceController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember(context, scope) {
        GeminiLiveVoiceController(context = context, scope = scope)
    }
    DisposableEffect(controller) {
        onDispose {
            controller.release()
        }
    }
    return controller
}
