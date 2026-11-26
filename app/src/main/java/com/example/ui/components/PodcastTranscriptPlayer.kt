package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PodcastRssClient
import com.example.audio.PublishedTranscript
import com.example.audio.WhisperRecognizer
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediaQuizQuestion
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private sealed interface TranscriptUi {
    data object Loading : TranscriptUi
    data class Ready(val transcript: PublishedTranscript) : TranscriptUi
    data class Unavailable(val messageDe: String) : TranscriptUi
}

private fun formatMs(ms: Int): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

/**
 * Podcast player with a cue-synced, tappable transcript (the owner's core loop).
 * Contract with the content backend:
 * - Transcript comes publisher-first, then the durable AI cache; when neither
 *   exists, an installed Whisper model creates a local transcript automatically.
 * - Downloading the large model still requires explicit confirmation.
 * - noticeDe is always rendered (mandatory for AI_GENERATED).
 * - Seek is only offered on real cue timestamps; local transcription runs in
 *   bounded chunks and can be cancelled.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun PodcastPlayerCard(
    mission: MediaImmersionMission,
    audioController: HybridC1AudioController,
    onWordTapped: (String, String, String, String?) -> Unit,
    modifier: Modifier = Modifier,
    showTranscript: Boolean = true,
    segmentStartSec: Int = -1,
    segmentEndSec: Int = -1,
    highlightedWords: List<String> = emptyList(),
    episodeOverride: PodcastEpisodeItem? = null,
    workflowQuestions: List<MediaQuizQuestion> = emptyList(),
    onWorkflowQuizResult: (Map<Int, Boolean>) -> Unit = {},
    showWorkflowControls: Boolean = episodeOverride != null
) {
    val palette = LocalVibePalette.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val asr = remember { PodcastLocalAsrRepository(context) }

    var episodes by remember(mission.id) { mutableStateOf<List<PodcastEpisodeItem>>(emptyList()) }
    var feedLoading by remember(mission.id) { mutableStateOf(false) }
    var feedError by remember(mission.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(mission.podcastFeedId, episodeOverride?.audioUrl) {
        if (episodeOverride != null) {
            episodes = emptyList()
            feedLoading = false
            feedError = null
        } else if (mission.podcastFeedId.isNotBlank()) {
            feedLoading = true
            feedError = null
            PodcastRssClient.fetchEpisodes(context, mission.podcastFeedId).fold(
                onSuccess = { episodes = it },
                onFailure = { feedError = it.localizedMessage ?: "RSS-Feed nicht erreichbar." }
            )
            feedLoading = false
        }
    }

    val episode = episodeOverride ?: episodes.firstOrNull()
    val podKey = episode?.let { "pod_${it.audioUrl.hashCode()}" }
    val isActive = audioController.activeKey == podKey && podKey != null
    val isPlaying = isActive && audioController.isPlaying
    val positionMs = if (isActive) audioController.positionMs else 0
    val durationMs = if (isActive) audioController.durationMs else 0
    var seekPositionMs by remember(episode?.audioUrl) { mutableFloatStateOf(0f) }
    var isSeeking by remember(episode?.audioUrl) { mutableStateOf(false) }
    var segmentLoopEndMs by remember(episode?.audioUrl) { mutableIntStateOf(-1) }
    var workflowMode by remember(episode?.audioUrl) { mutableIntStateOf(0) }
    var mainIdeaDraft by remember(episode?.audioUrl) { mutableStateOf("") }
    var summaryDraft by remember(episode?.audioUrl) { mutableStateOf("") }
    var argumentDraft by remember(episode?.audioUrl) { mutableStateOf("") }
    var evidenceDraft by remember(episode?.audioUrl) { mutableStateOf("") }
    var counterDraft by remember(episode?.audioUrl) { mutableStateOf("") }
    var responseDraft by remember(episode?.audioUrl) { mutableStateOf("") }
    val selectedAnswers = remember(episode?.audioUrl) { mutableStateMapOf<Int, Int>() }
    val firstAnswers = remember(episode?.audioUrl) { mutableStateMapOf<Int, Int>() }
    var workflowQuizReported by remember(episode?.audioUrl) { mutableStateOf(false) }

    LaunchedEffect(positionMs, isSeeking) {
        if (!isSeeking) seekPositionMs = positionMs.toFloat()
    }
    LaunchedEffect(isActive, isPlaying, positionMs, segmentLoopEndMs) {
        if (segmentLoopEndMs > 0 && isActive && positionMs >= segmentLoopEndMs) {
            segmentLoopEndMs = -1
            audioController.pause()
        }
    }

    var transcriptState by remember(episode?.audioUrl) { mutableStateOf<TranscriptUi>(TranscriptUi.Loading) }
    var reloadTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(episode?.audioUrl, reloadTick, showTranscript) {
        if (!showTranscript) return@LaunchedEffect
        val ep = episode ?: return@LaunchedEffect
        transcriptState = TranscriptUi.Loading
        transcriptState = asr.loadAvailable(ep).fold(
            onSuccess = { TranscriptUi.Ready(it) },
            onFailure = {
                TranscriptUi.Unavailable(
                    it.localizedMessage
                        ?: "Für diese Folge ist kein Transkript verfügbar."
                )
            }
        )
    }

    val asrStatus by asr.status.collectAsState()
    var modelReady by remember { mutableStateOf(asr.modelReady) }
    LaunchedEffect(asrStatus.phase) {
        modelReady = asr.modelReady
        if (asrStatus.phase == "READY" && asrStatus.audioUrl == episode?.audioUrl) reloadTick++
    }

    var showModelDownloadConfirm by remember { mutableStateOf(false) }
    var createErrorDe by remember(episode?.audioUrl) { mutableStateOf<String?>(null) }
    var autoTranscriptionStarted by remember(episode?.audioUrl) { mutableStateOf(false) }
    var transcriptionRetryTick by remember { mutableIntStateOf(0) }
    var asrJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(
        episode?.audioUrl,
        showTranscript,
        transcriptState,
        modelReady,
        asrStatus.phase,
        transcriptionRetryTick
    ) {
        val ep = episode ?: return@LaunchedEffect
        val canStart = asrStatus.phase in setOf("IDLE", "READY", "FAILED", "CANCELLED")
        if (
            !showTranscript ||
            transcriptState !is TranscriptUi.Unavailable ||
            !modelReady ||
            !WhisperRecognizer.isNativeAvailable ||
            !canStart ||
            autoTranscriptionStarted
        ) return@LaunchedEffect

        autoTranscriptionStarted = true
        createErrorDe = null
        asrJob = scope.launch {
            try {
                asr.createLocalTranscript(ep).fold(
                    onSuccess = { transcriptState = TranscriptUi.Ready(it) },
                    onFailure = {
                        createErrorDe = it.localizedMessage
                            ?: "Transkript konnte nicht erstellt werden."
                    }
                )
            } finally {
                asrJob = null
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        // Player
        DsCard {
            DsSectionHeader(
                title = episode?.title ?: mission.title,
                trailing = {
                    if (isPlaying) {
                        DsPill(text = "Läuft", mood = DsMood.PRIMARY)
                    }
                }
            )
            Text(
                text = "${episode?.sourceName ?: mission.sourceName} · ${episode?.durationLabel ?: ""}".trimEnd(' ', '·'),
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
            // Feed-level access terms (e.g. BR no-archive) + official companion link
            val feedSpec = remember(episode?.feedId) {
                episode?.let { PodcastRssClient.feedForId(it.feedId) }
            }
            feedSpec?.accessNoteDe?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            feedSpec?.companionUrl?.let { url ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { uriHandler.openUri(url) }
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = "Offizielles Archiv / Manuskripte ↗",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                }
            }
            when {
                feedLoading -> Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    SkeletonBar(0.55f, 18.dp)
                    SkeletonBar(1f, 6.dp)
                    SkeletonBar(1f, 44.dp, 22.dp)
                    Text(
                        text = "Folge wird geladen …",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                feedError != null -> Text(
                    text = feedError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentFor(DsMood.DANGER)
                )
                episode != null -> {
                    DsLinearProgress(
                        progress = if (durationMs > 0) (positionMs / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                        mood = DsMood.PRIMARY
                    )
                    Slider(
                        value = seekPositionMs.coerceIn(0f, durationMs.coerceAtLeast(0).toFloat()),
                        onValueChange = {
                            isSeeking = true
                            segmentLoopEndMs = -1
                            seekPositionMs = it
                        },
                        onValueChangeFinished = {
                            audioController.seekToMs(seekPositionMs.toInt())
                            isSeeking = false
                        },
                        valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                        enabled = isActive && durationMs > 0
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatMs(positionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.textSecondary
                        )
                        Text(
                            text = if (durationMs > 0) formatMs(durationMs) else "–:––",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.textSecondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                segmentLoopEndMs = -1
                                audioController.seekByMs(-10_000)
                            },
                            enabled = isActive && durationMs > 0
                        ) { Text("−10 s") }
                        TextButton(
                            onClick = {
                                segmentLoopEndMs = -1
                                audioController.seekByMs(10_000)
                            },
                            enabled = isActive && durationMs > 0
                        ) { Text("+10 s") }
                        val speeds = listOf(0.75f, 1f, 1.25f, 1.45f)
                        TextButton(
                            onClick = {
                                val currentIndex = speeds.indexOfFirst {
                                    kotlin.math.abs(it - audioController.playbackSpeed) < 0.01f
                                }.coerceAtLeast(0)
                                audioController.updateSpeed(speeds[(currentIndex + 1) % speeds.size])
                            }
                        ) {
                            Text("Tempo ${"%.2f".format(audioController.playbackSpeed)}×")
                        }
                    }
                    DsGlowButton(
                        text = when {
                            isPlaying -> "Pause"
                            isActive -> "Weiter hören"
                            else -> "Abspielen"
                        },
                        onClick = { audioController.togglePodcastStream(episode) },
                        mood = DsMood.PRIMARY
                    )
                    if (segmentStartSec >= 0 && segmentEndSec > segmentStartSec) {
                        DsGlowButton(
                            text = "Ausschnitt abspielen ($segmentStartSec–$segmentEndSec s)",
                            onClick = {
                                segmentLoopEndMs = segmentEndSec * 1000
                                audioController.playPodcastFrom(episode, segmentStartSec * 1000)
                            },
                            mood = DsMood.SECONDARY
                        )
                        Text(
                            text = "Hör den definierten Ausschnitt so oft du brauchst — Wiederholen ist Strategie, kein Fehler.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    if (isActive && audioController.errorMessage != null) {
                        Text(
                            text = audioController.errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentFor(DsMood.DANGER)
                        )
                    }
                }
            }
        }

        if (showWorkflowControls) {
            DsCard {
                DsSectionHeader(title = "Hörweg – frei wählbar")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                ) {
                    listOf("Hören", "Fragen", "Transkript", "Zusammenfassen", "Argumente", "Reagieren")
                        .forEachIndexed { index, label ->
                            TextButton(onClick = { workflowMode = index }) {
                                Text(
                                    text = label,
                                    color = if (workflowMode == index) {
                                        palette.accentFor(DsMood.PRIMARY)
                                    } else {
                                        palette.textSecondary
                                    }
                                )
                            }
                        }
                }
                when (workflowMode) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        Text(
                            "Höre zuerst ohne Transkript. Du kannst direkt springen, pausieren oder schwierige Ausschnitte wiederholen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        OutlinedTextField(
                            value = mainIdeaDraft,
                            onValueChange = { mainIdeaDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Hauptaussage nach dem ersten Hören") },
                            supportingText = { Text("Optional; wird nicht automatisch bewertet.") },
                            minLines = 2
                        )
                    }
                    1 -> {
                        if (workflowQuestions.isEmpty()) {
                            Text(
                                "Für diese Folge liegt keine redaktionell geprüfte Frage vor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        } else {
                            workflowQuestions.forEachIndexed { questionIndex, question ->
                                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                                    Text(
                                        question.question,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary
                                    )
                                    question.options.forEachIndexed { optionIndex, option ->
                                        val chosen = selectedAnswers[questionIndex] == optionIndex
                                        val correct = optionIndex == question.correctIndex
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                selectedAnswers[questionIndex] == null -> palette.elevatedSurface
                                                correct -> palette.tertiaryAccent.copy(alpha = 0.18f)
                                                chosen -> palette.warningRed.copy(alpha = 0.14f)
                                                else -> palette.elevatedSurface
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    selectedAnswers[questionIndex] == null -> palette.borderStroke
                                                    correct -> palette.tertiaryAccent
                                                    chosen -> palette.warningRed
                                                    else -> palette.borderStroke
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .testTag("pilot_media_quiz_${questionIndex}_${optionIndex}")
                                                .clickable {
                                                    if (selectedAnswers[questionIndex] == null) {
                                                        selectedAnswers[questionIndex] = optionIndex
                                                        firstAnswers[questionIndex] = optionIndex
                                                        if (
                                                            !workflowQuizReported &&
                                                            firstAnswers.size == workflowQuestions.size
                                                        ) {
                                                            onWorkflowQuizResult(
                                                                firstAnswers.mapValues { (index, answer) ->
                                                                    answer == workflowQuestions[index].correctIndex
                                                                }
                                                            )
                                                            workflowQuizReported = true
                                                        }
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = option,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                    if (selectedAnswers[questionIndex] != null) {
                                        Text(
                                            question.explanation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        OutlinedTextField(
                            value = summaryDraft,
                            onValueChange = { summaryDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Kernaussage in eigenen Worten") },
                            supportingText = {
                                Text("Deine Zusammenfassung wird nicht automatisch bewertet.")
                            },
                            minLines = 3
                        )
                    }
                    4 -> Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        Text(
                            "Halte die Position, einen hörbaren Beleg und eine Gegenposition fest.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        OutlinedTextField(
                            value = argumentDraft,
                            onValueChange = { argumentDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Position oder Argument") },
                            minLines = 2
                        )
                        OutlinedTextField(
                            value = evidenceDraft,
                            onValueChange = { evidenceDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Beleg aus dem Gehörten") },
                            minLines = 2
                        )
                        OutlinedTextField(
                            value = counterDraft,
                            onValueChange = { counterDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Einwand oder Gegenposition") },
                            minLines = 2
                        )
                    }
                    5 -> {
                        OutlinedTextField(
                            value = responseDraft,
                            onValueChange = { responseDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Haltung erschließen und selbst antworten") },
                            supportingText = {
                                Text("Formuliere, woran du die Haltung erkennst und wie du darauf reagierst.")
                            },
                            minLines = 3
                        )
                    }
                }
            }
        }

        // Immersion self-check: shown only when the mission carries a real
        // question with options; the sample reaction is revealed on demand.
        if (mission.checkQuestionDe.isNotBlank() && mission.checkOptions.size >= 2) {
            var selected by remember(mission.id) { mutableIntStateOf(-1) }
            var showSample by remember(mission.id) { mutableStateOf(false) }
            DsCard {
                DsSectionHeader(title = "Hör-Check")
                Text(
                    text = mission.checkQuestionDe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                mission.checkOptions.forEachIndexed { index, option ->
                    val chosen = selected == index
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            selected < 0 -> palette.elevatedSurface
                            index == mission.correctOptionIndex -> palette.tertiaryAccent.copy(alpha = 0.18f)
                            chosen -> palette.warningRed.copy(alpha = 0.14f)
                            else -> palette.elevatedSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                selected < 0 -> palette.borderStroke
                                index == mission.correctOptionIndex -> palette.tertiaryAccent
                                chosen -> palette.warningRed
                                else -> palette.borderStroke
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selected = index }
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                if (selected >= 0) {
                    if (mission.checkExplanationDe.isNotBlank()) {
                        Text(
                            text = mission.checkExplanationDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    if (mission.activeReactionPromptDe.isNotBlank()) {
                        Text(
                            text = mission.activeReactionPromptDe,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                    if (mission.sampleSovereignReactionDe.isNotBlank()) {
                        if (!showSample) {
                            Text(
                                text = "Eigenes Beispiel vorschlagen",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentFor(DsMood.PRIMARY),
                                modifier = Modifier.clickable { showSample = true }
                            )
                        } else {
                            Text(
                                text = mission.sampleSovereignReactionDe,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        if (!showTranscript || (showWorkflowControls && workflowMode != 2)) return@Column

        // Transcript
        DsCard {
            val ready = transcriptState as? TranscriptUi.Ready
            DsSectionHeader(
                title = "Transkript",
                trailing = {
                    when {
                        ready?.transcript?.provenance == "AI_GENERATED" ->
                            DsPill(text = "KI-generiert", mood = DsMood.GOLD)
                        ready != null -> DsPill(text = "Verlag", mood = DsMood.NEUTRAL)
                        else -> Unit
                    }
                }
            )
            when (val state = transcriptState) {
                TranscriptUi.Loading -> Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    SkeletonBar(1f, 12.dp)
                    SkeletonBar(0.92f, 12.dp)
                    SkeletonBar(0.7f, 12.dp)
                    Text(
                        text = "Transkript wird gesucht …",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                is TranscriptUi.Ready -> {
                    val transcript = state.transcript
                    // Provenance notice: mandatory for AI, shown for publisher too
                    Text(
                        text = transcript.noticeDe,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    // Auto-follow (§13.4): while audio plays, the transcript scrolls
                    // the active cue into view. User-toggleable; manual scrolling in
                    // the list pauses following until re-enabled or replay.
                    val transcriptListState = androidx.compose.foundation.lazy.rememberLazyListState()
                    var autoFollow by remember(mission.id) { mutableStateOf(true) }
                    val isDraggingTranscript by transcriptListState.interactionSource
                        .collectIsDraggedAsState()
                    LaunchedEffect(isDraggingTranscript) {
                        if (isDraggingTranscript) autoFollow = false
                    }
                    val activeCueIndex = transcript.cues.indexOfFirst { cue ->
                        cue.startMs != null && cue.endMs != null &&
                            isActive && positionMs >= cue.startMs && positionMs < cue.endMs
                    }
                    LaunchedEffect(activeCueIndex, autoFollow) {
                        if (autoFollow && isActive && activeCueIndex >= 0) {
                            transcriptListState.animateScrollToItem(activeCueIndex)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(Modifier.clickable { autoFollow = !autoFollow }) {
                            DsPill(
                                text = if (autoFollow) "Mitfolgen: an" else "Mitfolgen: aus",
                                mood = if (autoFollow) DsMood.PRIMARY else DsMood.NEUTRAL
                            )
                        }
                    }
                    LazyColumn(
                        state = transcriptListState,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
                    ) {
                    items(
                        items = transcript.cues,
                        // Stable keys keep scroll position and skip recomposition
                        // of off-screen cues when the active cue changes.
                        key = { cue -> "${cue.startMs}-${cue.text.hashCode()}" },
                        contentType = { "transcript-cue" }
                    ) { cue ->
                        val start = cue.startMs
                        val end = cue.endMs
                        val isActiveCue = isActive && start != null && end != null &&
                            positionMs >= start && positionMs < end
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isActiveCue) palette.elevatedSurface
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .padding(horizontal = DsSpace.sm, vertical = DsSpace.xs),
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            if (start != null) {
                                Box(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            segmentLoopEndMs = -1
                                            episode?.let { audioController.playPodcastFrom(it, start.toInt()) }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = formatMs(start.toInt()),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (isActiveCue) {
                                            palette.accentFor(DsMood.PRIMARY)
                                        } else {
                                            palette.textSecondary
                                        }
                                    )
                                }
                            }
                            TappableGermanText(
                                text = cue.text,
                                onWordTapped = { word, sentence ->
                                    onWordTapped(
                                        word,
                                        sentence,
                                        episode?.title ?: mission.title,
                                        episode?.sourceUrl ?: episode?.audioUrl
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                highlightedWords = highlightedWords
                            )
                        }
                    }
                    }
                }
                is TranscriptUi.Unavailable -> {
                    Text(
                        text = state.messageDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    // ASR progress / failure for THIS episode
                    val forThisEpisode = asrStatus.audioUrl == null || asrStatus.audioUrl == episode?.audioUrl
                    if (forThisEpisode) {
                        when (asrStatus.phase) {
                            "MODEL_DOWNLOAD", "PUBLISHER_CHECK", "AUDIO_DOWNLOAD", "DECODING", "TRANSCRIBING" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                    ) {
                                        Text(
                                            text = when (asrStatus.phase) {
                                                "MODEL_DOWNLOAD" -> "Sprachmodell wird geladen …"
                                                "PUBLISHER_CHECK" -> "Verlagstranskript wird geprüft …"
                                                "AUDIO_DOWNLOAD" -> "Audio wird geladen …"
                                                "DECODING" -> "Audio wird vorbereitet …"
                                                else -> "Transkript wird in kurzen Abschnitten erstellt …"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (asrJob?.isActive == true) {
                                            TextButton(onClick = { asrJob?.cancel() }) {
                                                Text("Abbrechen")
                                            }
                                        }
                                    }
                                    asrStatus.progress?.let {
                                        DsLinearProgress(progress = it, mood = DsMood.PRIMARY)
                                    }
                                }
                            }
                            "FAILED" -> Text(
                                text = asrStatus.errorDe ?: "Transkript konnte nicht erstellt werden.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentFor(DsMood.DANGER)
                            )
                            "CANCELLED" -> Text(
                                text = "Transkription abgebrochen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            else -> Unit
                        }
                    }
                    createErrorDe?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentFor(DsMood.DANGER)
                        )
                    }

                    // Model downloads require consent; an installed model handles missing transcripts locally.
                    if (episode != null) {
                        if (!WhisperRecognizer.isNativeAvailable) {
                            Text(
                                text = "Lokale Transkription ist in diesem App-Build nicht enthalten.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        } else if (!modelReady) {
                            DsGlowButton(
                                text = "Whisper-Modell herunterladen",
                                onClick = { showModelDownloadConfirm = true },
                                mood = DsMood.PRIMARY
                            )
                            Text(
                                text = PodcastLocalAsrRepository.MODEL_LABEL_DE +
                                    ". Einmalig, bleibt auf diesem Gerät.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        } else {
                            Text(
                                text = when {
                                    asrStatus.phase == "FAILED" && forThisEpisode ->
                                        "Whisper-Transkription fehlgeschlagen."
                                    asrStatus.phase == "CANCELLED" && forThisEpisode ->
                                        "Transkription abgebrochen; du kannst sie erneut starten."
                                    else ->
                                        "Kein Anbieter-Transkript verfügbar. Whisper erstellt ein lokales Transkript in kurzen Abschnitten."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            if (asrStatus.phase in setOf("FAILED", "CANCELLED") && forThisEpisode) {
                                DsGlowButton(
                                    text = "Erneut versuchen",
                                    onClick = {
                                        autoTranscriptionStarted = false
                                        transcriptionRetryTick++
                                    },
                                    mood = DsMood.PRIMARY
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showModelDownloadConfirm) {
        AlertDialog(
            onDismissRequest = { showModelDownloadConfirm = false },
            title = { Text("Sprachmodell herunterladen?") },
            text = {
                Text(
                    "${PodcastLocalAsrRepository.MODEL_LABEL_DE}. Einmaliger Download, WLAN empfohlen. " +
                        "Nach dem Download erstellt Whisper automatisch ein lokales Transkript, wenn kein Anbieter-Transkript verfügbar ist."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showModelDownloadConfirm = false
                        asrJob = scope.launch {
                            try {
                                asr.downloadModelExplicitly()
                            } finally {
                                asrJob = null
                            }
                        }
                    }
                ) { Text("Herunterladen") }
            },
            dismissButton = {
                TextButton(onClick = { showModelDownloadConfirm = false }) { Text("Abbrechen") }
            }
        )
    }
}

/** Static placeholder bar (no infinite animation, so tests and low-end devices stay idle). */
@Composable
private fun SkeletonBar(fraction: Float, height: androidx.compose.ui.unit.Dp, radius: androidx.compose.ui.unit.Dp = 6.dp) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(palette.elevatedSurface)
    ) {}
}
