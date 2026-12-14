package com.example.ui.components

import androidx.compose.ui.unit.dp
import com.example.domain.model.userFacingGerman
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import com.example.ui.ds.DialogText
import com.example.ui.ds.ImmersiveDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PodcastRssClient
import com.example.audio.StreamingAsrClient
import com.example.audio.WhisperRecognizer
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.audio.rememberHybridC1AudioController
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.ShadowingCoverageScorer
import com.example.domain.engine.ShadowingCue
import com.example.domain.engine.ShadowingCueAttempt
import com.example.domain.engine.ShadowingCueResult
import com.example.domain.engine.ShadowingSessionEngine
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Native podcast listen → record → compare (feature review #2).
 *
 * The reference is the REAL episode's published (or explicitly local) transcript cue
 * and its native MP3 — not Gemini TTS. The comparison is honest text coverage via
 * [ShadowingCoverageScorer]; it explicitly is NOT a pronunciation/acoustic score.
 * No fake waveform similarity is claimed.
 *
 * Track H2 (6 Dec 2026, Instinct): when the local whisper build emits word-level
 * alignment, an additional, clearly labelled model-estimated pronunciation check
 * (GermanPhonemeAnalyzer.analyzeWithAlignedAudio) appears below the coverage block.
 * It is an On-Device model estimate, never a human judgement, and absent when no
 * alignment exists.
 */
@Composable
fun NativeShadowingCard(
    feedId: String,
    titleDe: String,
    onCoverageResult: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val context = LocalContext.current
    val audio = rememberHybridC1AudioController()
    val speech = rememberGermanSpeechRecognizerController()
    val asr = remember(context) { PodcastLocalAsrRepository(context.applicationContext) }
    val localAsr = remember(context) { StreamingAsrClient(context.applicationContext) }
    val localAsrState by localAsr.state.collectAsState()
    val scope = rememberCoroutineScope()

    var consent by remember { mutableStateOf(false) }
    var pendingLocalStart by remember { mutableStateOf(false) }
    var localModelReady by remember { mutableStateOf(asr.modelReady) }
    var modelDownloading by remember { mutableStateOf(false) }
    var modelDownloadError by remember { mutableStateOf<String?>(null) }
    var showModelDownloadConfirmation by remember { mutableStateOf(false) }
    var hasPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPerm = granted
        if (granted) {
            if (pendingLocalStart) {
                pendingLocalStart = false
                asr.installedModelFileOrNull()?.let(localAsr::start)
            } else {
                localAsr.clearTranscript()
                speech.startListening()
            }
        } else {
            pendingLocalStart = false
        }
    }
    DisposableEffect(localAsr) {
        onDispose { localAsr.close() }
    }
    LaunchedEffect(Unit) {
        consent = context.applicationContext.contentDataStore.data
            .first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
    }

    var episode by remember { mutableStateOf<com.example.audio.PodcastEpisodeItem?>(null) }
    var cueIndex by remember { mutableIntStateOf(0) }
    var transcript by remember { mutableStateOf<NativeTranscript?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    // Staged shadowing flow (spec 25 Nov 2026, priority 2): hear the native segment
    // WITHOUT the transcript first, then reveal, then record and compare.
    var transcriptRevealed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    // Track H3 UI (6 Dec 2026, Instinct): the card runs as a guided multi-cue SESSION.
    // Every scored attempt lands in cueResults (keyed by cue index); the engine's
    // verdict, progress and end-of-session summary come from ShadowingSessionEngine.
    var cueResults by remember { mutableStateOf(mapOf<Int, ShadowingCueResult>()) }

    LaunchedEffect(feedId) {
        PodcastRssClient.fetchEpisodes(context.applicationContext, feedId).fold(
            onSuccess = { list ->
                val ep = list.firstOrNull()
                episode = ep
                if (ep != null) {
                    asr.loadAvailable(ep).fold(
                        onSuccess = { published ->
                            transcript = NativeTranscript(
                                cues = published.cues.map { NativeCue(it.text, it.startMs, it.endMs) },
                                provenanceDe = published.noticeDe
                            )
                        },
                        onFailure = { loadError = "Für diese Folge liegt kein Transkript vor." }
                    )
                }
            },
            onFailure = { loadError = it.userFacingGerman("Feed nicht erreichbar.") }
        )
    }

    val cues = transcript?.cues.orEmpty()
    val cue = cues.getOrNull(cueIndex.coerceIn(0, (cues.size - 1).coerceAtLeast(0)))
    // The one expression this cue is about: the longest content word (>= 6 letters),
    // so the listener has a concrete rhythm/pronunciation anchor after the blind listen.
    val focusExpression = remember(cue) {
        cue?.text
            ?.split(Regex("[^\\p{L}\\p{Nd}-]+"))
            ?.filter { it.length >= 6 && it[0].isUpperCase() }
            ?.maxByOrNull { it.length }
    }
    val coverage = remember(speech.finalTranscription, localAsrState.transcript, localAsrState.hasAttempted, cue?.text, attempt) {
        val spoken = if (localAsrState.hasAttempted) localAsrState.transcript else speech.finalTranscription
        if (cue != null && spoken.isNotBlank()) ShadowingCoverageScorer.score(cue.text, spoken) else null
    }
    LaunchedEffect(coverage) {
        coverage?.let { onCoverageResult(it.coveragePercent) }
    }
    val cueResult = remember(speech.finalTranscription, localAsrState.transcript, localAsrState.hasAttempted, localAsrState.alignedWords, cueIndex, attempt) {
        val c = cues.getOrNull(cueIndex.coerceIn(0, (cues.size - 1).coerceAtLeast(0)))
        val spoken = if (localAsrState.hasAttempted) localAsrState.transcript else speech.finalTranscription
        if (c != null && spoken.isNotBlank()) {
            val feedback = if (localAsrState.alignedWords.isNotEmpty()) {
                com.example.audio.GermanPhonemeAnalyzer.analyzeWithAlignedAudio(
                    transcript = localAsrState.transcript,
                    alignedWords = localAsrState.alignedWords,
                    targetReference = c.text
                ).wordBreakdown
            } else emptyList()
            ShadowingSessionEngine.scoreCue(
                ShadowingCue(
                    id = "cue-$cueIndex",
                    referenceText = c.text,
                    audioRef = episode?.audioUrl ?: "",
                    sourceLabel = episode?.sourceName ?: "Feed"
                ),
                ShadowingCueAttempt(cueId = "cue-$cueIndex", hypothesis = spoken, wordFeedback = feedback)
            )
        } else null
    }
    LaunchedEffect(cueResult) {
        cueResult?.let { cueResults = cueResults + (cueIndex to it) }
    }

    DsCard(modifier = modifier.testTag("native_shadowing_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsSectionHeader(title = titleDe)
            DsPill(
                text = "ECHTES AUDIO · ${episode?.sourceName ?: "Feed"}",
                mood = DsMood.PRIMARY,
                icon = com.example.ui.icons.AppIcon.LISTENING
            )
            if (loadError != null) {
                Text(loadError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            if (cue != null && !transcriptRevealed) {
                // Stage 1 — blind listen: no transcript, only the native audio and a
                // focused second pass. The cue is hidden so the ear does the work.
                Text(
                    text = "Hör den Ausschnitt einmal an. Versuche zu verstehen, ohne zu lesen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "Dann noch einmal: Achte diesmal auf Rhythmus und Betonung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    DsGlowButton(
                        text = "Anhören",
                        icon = com.example.ui.icons.AppIcon.PLAY,
                        onClick = {
                            val startSec = (cue.startMs ?: 0L) / 1000
                            episode?.let { audio.playPodcastFrom(it, startSec.toInt()) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        text = "Transkript zeigen",
                        leading = { com.example.ui.components.ThemeIcon(icon = com.example.ui.icons.AppIcon.LISTENING, size = 18.dp) },
                        style = AppButtonStyle.Secondary,
                        onClick = { transcriptRevealed = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else if (cue != null) {
                Text(
                    text = cue.text,
                    style = com.example.ui.theme.DsReadingBody,
                    color = palette.textPrimary
                )
                transcript?.provenanceDe?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                // Stage 2 — one identified pattern: an expression to own before recording.
                if (focusExpression != null) {
                    DsPill(
                        text = "ACHTE AUF: $focusExpression — Aussprache, Rhythmus, Betonung",
                        mood = DsMood.SECONDARY,
                        icon = com.example.ui.icons.AppIcon.VOCABULARY
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    DsGlowButton(
                        text = "Original abspielen",
                        icon = com.example.ui.icons.AppIcon.PLAY,
                        onClick = {
                            val startSec = (cue.startMs ?: 0L) / 1000
                            episode?.let { audio.playPodcastFrom(it, startSec.toInt()) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        text = if (speech.isListening) "Aufnahme stoppen" else "Selbst sprechen",
                        leading = { com.example.ui.components.ThemeIcon(icon = com.example.ui.icons.AppIcon.SPEAK, size = 18.dp) },
                        style = AppButtonStyle.Secondary,
                        onClick = {
                            when {
                                speech.isListening -> speech.stopListening()
                                hasPerm -> {
                                    localAsr.stop()
                                    localAsr.clearTranscript()
                                    speech.startListening()
                                }
                                consent -> permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                else -> loadError = "Bitte zuerst in Profil → Datenschutz der Sprachaufnahme zustimmen."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!WhisperRecognizer.isNativeAvailable) {
                    Text(
                        text = "Lokale Whisper-Spracherkennung ist in diesem App-Build nicht enthalten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                } else if (!localModelReady) {
                    DsGhostAction(
                        text = if (modelDownloading) "Sprachmodell wird heruntergeladen …"
                        else "Lokales Whisper-Modell einrichten (ca. 190 MB)",
                        onClick = { if (!modelDownloading) showModelDownloadConfirmation = true }
                    )
                } else {
                    AppButton(
                        text = if (localAsrState.isRecording) "Lokale Aufnahme stoppen" else "Lokal sprechen",
                        leading = { com.example.ui.components.ThemeIcon(icon = com.example.ui.icons.AppIcon.SPEAK, size = 18.dp) },
                        style = AppButtonStyle.Secondary,
                        onClick = {
                            when {
                                localAsrState.isRecording -> localAsr.stop()
                                !consent -> loadError = "Bitte zuerst in Profil → Datenschutz der Sprachaufnahme zustimmen."
                                hasPerm -> {
                                    speech.cancelListening()
                                    asr.installedModelFileOrNull()?.let(localAsr::start)
                                }
                                else -> {
                                    pendingLocalStart = true
                                    permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                    )
                    Text(
                        text = "Lokale Transkription aktualisiert sich in etwa 5-Sekunden-Fenstern.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                modelDownloadError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                localAsrState.error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                if (localAsrState.transcript.isNotBlank()) {
                    Text(
                        text = localAsrState.transcript,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
                if (cues.size > 1) {
                    DsGhostAction(text = "Nächste Textstelle (${cueIndex + 1}/${cues.size})", onClick = {
                        audio.stop()
                        localAsr.stop()
                        speech.stopListening()
                        cueIndex = (cueIndex + 1) % cues.size
                        transcriptRevealed = false
                    })
                }
                coverage?.let { report ->
                    Text(
                        text = "Textabdeckung: ${report.coveragePercent}% · ${report.matchedTokenCount}/${report.referenceTokenCount} Wörter erkannt",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    cueResult?.let {
                        Text(
                            text = it.verdictDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                    if (cues.size > 1) {
                        Text(
                            text = "Abschnitt ${cueIndex + 1} von ${cues.size} · ${cueResults.size} bewertet",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    if (report.missedWords.isNotEmpty()) {
                        Text("Ausgelassen: ${report.missedWords.take(6).joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Text(report.noteDe, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    // Honest comparison guidance: the app scores text coverage only.
                    // Pronunciation/timing/rhythm are judged by the learner's own ears
                    // against the native speaker — no acoustic similarity is claimed.
                    DsGhostAction(text = "Nochmal hören & vergleichen", onClick = {
                        attempt += 1
                        val startSec = (cue.startMs ?: 0L) / 1000
                        episode?.let { audio.playPodcastFrom(it, startSec.toInt()) }
                    })
                    Text(
                        text = "Vergleiche selbst: Tempo, Betonung, Pausen. Vergiss nicht, den Ausdruck in einem eigenen Satz zu verwenden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                // Track H2: labelled, model-estimated pronunciation check from the
                // local whisper word alignment. Only shown when alignment exists;
                // never presented as a human or acoustic-truth judgement.
                val phonemeReport = remember(localAsrState.transcript, localAsrState.alignedWords, cue?.text, attempt) {
                    if (localAsrState.alignedWords.isNotEmpty() && localAsrState.transcript.isNotBlank()) {
                        com.example.audio.GermanPhonemeAnalyzer.analyzeWithAlignedAudio(
                            transcript = localAsrState.transcript,
                            alignedWords = localAsrState.alignedWords,
                            targetReference = cue?.text
                        )
                    } else null
                }
                phonemeReport?.takeIf { report ->
                    report.wordBreakdown.any { it.status != com.example.audio.PhonemeStatus.UNASSESSED }
                }?.let { report ->
                    Text(
                        text = "Aussprache-Check (On-Device, modellgeschätzt)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    report.overallAccuracyPercent?.let { overall ->
                        Text(
                            text = "Ziellaute insgesamt: ca. $overall % wirken klar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                    report.wordBreakdown
                        .filter { it.status == com.example.audio.PhonemeStatus.FOCUS || it.status == com.example.audio.PhonemeStatus.BORDERLINE }
                        .take(4)
                        .forEach { wordFeedback ->
                            Text(
                                text = "• ${wordFeedback.word}: ${wordFeedback.tipDe}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    Text(
                        text = "Modellschätzung aus der lokalen Spracherkennung — kein menschliches Urteil.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                if (cues.isNotEmpty() && cueResults.size == cues.size) {
                    val summary = ShadowingSessionEngine.summarize(
                        cueResults.entries.sortedBy { it.key }.map { it.value }, cues.size
                    )
                    Text(
                        text = "Session: ${summary.completedCues}/${summary.totalCues} Abschnitte · mittlere Abdeckung ${summary.overallCoveragePercent}%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    if (summary.topFocusWords.isNotEmpty()) {
                        Text(
                            text = "Übungsfokus: " + summary.topFocusWords.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        text = summary.noteDe,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            } else if (loadError == null) {
                Text("Original und Transkript werden geladen …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }
    }

    if (showModelDownloadConfirmation) {
        ImmersiveDialog(
            title = "Lokales Whisper-Modell herunterladen?",
            onDismiss = { showModelDownloadConfirmation = false },
            tag = "shadowing_model_download_dialog",
            confirmText = "Herunterladen",
            onConfirm = {
                showModelDownloadConfirmation = false
                scope.launch {
                    modelDownloading = true
                    modelDownloadError = null
                    val result = asr.downloadModelExplicitly()
                    localModelReady = asr.modelReady
                    modelDownloadError = result.exceptionOrNull()?.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                    modelDownloading = false
                }
            },
            dismissText = "Abbrechen"
        ) {
            DialogText(
                "${PodcastLocalAsrRepository.MODEL_LABEL_DE}. Der Download startet nur im WLAN nach deiner Bestätigung " +
                    "und bleibt auf diesem Gerät."
            )
        }
    }
}

private data class NativeCue(val text: String, val startMs: Long?, val endMs: Long?)
private data class NativeTranscript(val cues: List<NativeCue>, val provenanceDe: String)
