package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.rememberHybridC1AudioController
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.VisualSupportKind
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingPromptSpec
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.ds.DsBackAction
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * GAP-2 option C (29 Nov 2026, owner decision): dedicated Hören + Schreiben
 * routes. The Üben hub tiles promise "Szenen und Podcasts" / "Entwurf und
 * Korrektur"; both used to open the generic daily session. Each tile now opens
 * its own route instead.
 *
 * Both routes reuse the session's own beat renderers with a synthetic
 * [DailySessionBeat] that mirrors the session engine's own candidates
 * ([com.example.domain.engine.StintSequenceOptimizer]): same id scheme,
 * title, reason, minutes, pillar and ev/min. No new data and no invented
 * audio — missions and prompts come from [C1CurriculumRepository], and the
 * listening player is the existing [PodcastPlayerCard] via
 * [renderVisualMediaBeat]; the writing cycle is the existing
 * [renderVisualProductionBeat] (annotation engine, accept/reject/understand
 * in place) via the same evaluation callbacks the session uses.
 */
@Composable
fun ListeningRouteScreen(
    onBack: () -> Unit,
    onWordTapped: (String, String, String, String?) -> Unit,
    onRecordMediaMission: (String, Boolean) -> Unit,
    savedVocabularyWords: List<String> = emptyList()
) {
    val context = LocalContext.current
    val palette = LocalVibePalette.current
    val audioController = rememberHybridC1AudioController()
    // The session audio stops when the screen leaves composition.
    DisposableEffect(Unit) { onDispose { audioController.stop() } }

    val repository = remember(context) {
        C1CurriculumRepository.getInstance(context.applicationContext)
    }
    // N-A-02: the curriculum bundle parses JSON from assets on first access, so
    // the read runs off the composition thread; null means "still loading".
    val authenticMissions by produceState<List<AuthenticListeningMission>?>(null, repository) {
        value = withContext(Dispatchers.IO) { repository.getAuthenticListeningMissions() }
    }
    val mediaMissions by produceState<List<MediaImmersionMission>?>(null, repository) {
        value = withContext(Dispatchers.IO) { repository.getMediaImmersionMissions() }
    }
    // N-A-03: the mission models are not Parcelable, so the selection survives
    // configuration changes and process death as an id instead of an object.
    var selectedAuthenticId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMediaId by rememberSaveable { mutableStateOf<String?>(null) }
    val authenticMission = authenticMissions?.firstOrNull { it.id == selectedAuthenticId }
    val mediaMission = mediaMissions?.firstOrNull { it.id == selectedMediaId }

    // The player is removed from composition when a mission completes or the
    // learner returns to the picker, but the route itself remains mounted.
    // Stop playback at that transition, not only when the whole route exits.
    LaunchedEffect(selectedAuthenticId, selectedMediaId) {
        if (selectedAuthenticId == null && selectedMediaId == null) {
            audioController.stop()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        DsBackAction(
            text = "Zurück",
            onClick = {
                when {
                    selectedAuthenticId != null -> selectedAuthenticId = null
                    selectedMediaId != null -> selectedMediaId = null
                    else -> onBack()
                }
            },
            testTag = "listening_back_btn"
        )
        when {
            // N-A-15: resolve the selection once into a local val, so the null
            // check and the render read the same state.
            authenticMission != null -> {
                val mission = authenticMission
                // Same beat the session engine builds for an authentic
                // listening candidate (StintSequenceOptimizer, candidate H).
                val beat = remember(mission.id) {
                    DailySessionBeat(
                        id = "route_listening_${mission.id}",
                        sectorNumber = 0,
                        beatType = DailyBeatType.NATIVE_MEDIA_IMMERSION,
                        title = "Authentisches Hören: ${mission.title}",
                        controllerReason = "Mehrfachhören, Notizen und Transkriptkontrolle in schwierigerem Echtkontext",
                        estimatedMinutes = 8,
                        targetPillar = mission.mappedPillar,
                        evPerMinute = 21f,
                        authenticListeningMission = mission,
                        visualSupport = VisualSupportKind.LISTENING_FOCUS
                    )
                }
                renderVisualMediaBeat(
                    beat = beat,
                    pillarColor = palette.primaryAccent,
                    onRecordMission = onRecordMediaMission,
                    onWordTapped = onWordTapped,
                    audioController = audioController,
                    savedVocabularyWords = savedVocabularyWords,
                    onComplete = { selectedAuthenticId = null }
                )
            }
            // N-A-15: the same one-read rule as above for the media mission.
            mediaMission != null -> {
                val mission = mediaMission
                // Same beat the session engine builds for a native-media
                // candidate (StintSequenceOptimizer, media candidate).
                val beat = remember(mission.id) {
                    DailySessionBeat(
                        id = "route_media_${mission.id}",
                        sectorNumber = 0,
                        beatType = DailyBeatType.NATIVE_MEDIA_IMMERSION,
                        title = mission.title,
                        controllerReason = "Echt-Audio & ${mission.goetheExamPartTag}",
                        estimatedMinutes = 4,
                        targetPillar = mission.mappedPillar,
                        evPerMinute = 16.6f,
                        mediaMission = mission,
                        visualSupport = VisualSupportKind.LISTENING_FOCUS
                    )
                }
                renderVisualMediaBeat(
                    beat = beat,
                    pillarColor = palette.primaryAccent,
                    onRecordMission = onRecordMediaMission,
                    onWordTapped = onWordTapped,
                    audioController = audioController,
                    savedVocabularyWords = savedVocabularyWords,
                    onComplete = { selectedMediaId = null }
                )
            }
            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md)
                ) {
                    com.example.ui.ds.PhotoHeader(
                        photo = com.example.R.drawable.photo_listen_speicherstadt,
                        kicker = "HÖREN",
                        title = "Echtes Deutsch, Ohr zuerst."
                    )
                    Spacer(Modifier.height(DsSpace.lg))
                    val loadedAuthentic = authenticMissions
                    val loadedMedia = mediaMissions
                    if (loadedAuthentic == null || loadedMedia == null) {
                        Text(
                            "Hörmissionen werden geladen …",
                            modifier = Modifier.testTag("listening_loading"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    } else if (loadedAuthentic.isEmpty() && loadedMedia.isEmpty()) {
                        Text(
                            "Keine Hörmissionen verfügbar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    } else {
                        Column(modifier = Modifier.testTag("listening_mission_list")) {
                            loadedAuthentic.forEach { mission ->
                                SkillPickerRow(
                                    title = mission.title,
                                    meta = "${mission.sourceName} · ${mission.difficulty}",
                                    onClick = { selectedAuthenticId = mission.id }
                                )
                                Spacer(Modifier.height(DsSpace.sm))
                            }
                            loadedMedia.forEach { mission ->
                                SkillPickerRow(
                                    title = mission.title,
                                    meta = "${mission.sourceName} · ${mission.difficulty}",
                                    onClick = { selectedMediaId = mission.id }
                                )
                                Spacer(Modifier.height(DsSpace.sm))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WritingRouteScreen(
    evalState: AdaptiveProductionEvalUiState,
    writingEvalState: WritingEvalUiState,
    onEvaluate: (AdaptiveLearningTaskEntity, AdaptiveProductionPrompt, String) -> Unit,
    onReset: () -> Unit,
    onEvaluateWriting: (String, String, Boolean, String?) -> Unit,
    onRetryWriting: ((String?) -> Unit)?,
    onSaveWritingSubmission: (String, String, String, String?, WritingDiagnosticResult) -> Unit,
    onResetWritingEval: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalVibePalette.current
    val repository = remember(context) {
        C1CurriculumRepository.getInstance(context.applicationContext)
    }
    val prompts by produceState<List<WritingPromptSpec>?>(null, repository) {
        value = withContext(Dispatchers.IO) { repository.getWritingPrompts() }
    }
    // N-A-03: save the id, not the model — the prompt survives recreation.
    var selectedPromptId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = prompts?.firstOrNull { it.id == selectedPromptId }

    // The writing eval state is shared with the session: clear it when a
    // prompt is picked, so no stale feedback from the previous prompt leaks
    // into the new draft (evaluateWriting only resets per-prompt round state).
    LaunchedEffect(selected?.id) {
        if (selected != null) onResetWritingEval()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            // §5 keyboard adaptation (30 Nov 2026, Instinct): keep the
            // writing editor above the IME.
            .imePadding()
    ) {
        DsBackAction(
            text = "Zurück",
            onClick = {
                if (selectedPromptId != null) selectedPromptId = null else onBack()
            },
            testTag = "writing_back_btn"
        )
        val prompt = selected
        if (prompt != null) {
            // Same beat the session engine builds for a writing candidate
            // (StintSequenceOptimizer, writing candidate): ADAPTIVE_PRODUCTION
            // with RHETORIK as the pillar and the argument-map visual support.
            val beat = remember(prompt.id) {
                DailySessionBeat(
                    id = "route_writing_${prompt.id}",
                    sectorNumber = 0,
                    beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
                    // Writing redesign (4 Dec 2026, Instinct): short timed write, same
                    // shape as the planner's beat (WritingCadencePolicy).
                    title = "Kurzschreiben (${com.example.domain.engine.WritingCadencePolicy.SHORT_WRITE_MINUTES} Min): ${prompt.topic}",
                    controllerReason = "Kurzer zeitbegrenzter Text mit direkter Rückmeldung und Überarbeitung im selben Durchgang",
                    estimatedMinutes = com.example.domain.engine.WritingCadencePolicy.SHORT_WRITE_MINUTES,
                    targetPillar = C1Pillar.RHETORIK,
                    evPerMinute = 22f,
                    writingPrompt = prompt,
                    visualSupport = VisualSupportKind.ARGUMENT_MAP
                )
            }
            renderVisualProductionBeat(
                beat = beat,
                evalState = evalState,
                pillarColor = palette.primaryAccent,
                onEvaluate = onEvaluate,
                onReset = onReset,
                // "Schreibzyklus abschließen" returns to the prompt picker.
                onComplete = { selectedPromptId = null },
                writingEvalState = writingEvalState,
                onEvaluateWriting = onEvaluateWriting,
                onRetryWriting = onRetryWriting,
                onSaveWritingSubmission = onSaveWritingSubmission
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md)
            ) {
                com.example.ui.ds.PhotoHeader(
                    photo = com.example.R.drawable.photo_write_hall,
                    kicker = "SCHREIBEN",
                    title = "Entwurf, Korrektur, Feinschliff."
                )
                Spacer(Modifier.height(DsSpace.lg))
                val loadedPrompts = prompts
                if (loadedPrompts == null) {
                    Text(
                        "Schreibaufgaben werden geladen …",
                        modifier = Modifier.testTag("writing_loading"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else if (loadedPrompts.isEmpty()) {
                    Text(
                        "Keine Schreibaufgaben verfügbar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    Column(modifier = Modifier.testTag("writing_prompt_list")) {
                        loadedPrompts.forEach { writingPrompt ->
                            SkillPickerRow(
                                title = writingPrompt.topic,
                                meta = "${writingPrompt.requiredRegister} · mindestens ${writingPrompt.minWords} Wörter",
                                onClick = { selectedPromptId = writingPrompt.id }
                            )
                            Spacer(Modifier.height(DsSpace.sm))
                        }
                    }
                }
            }
        }
    }
}

/** Quiet text-led picker row: title + one meta line, no card chrome. */
@Composable
private fun SkillPickerRow(
    title: String,
    meta: String,
    onClick: () -> Unit
) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .testTag("skill_picker_entry")
            .padding(vertical = DsSpace.md)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontFamily = com.example.ui.theme.SpectralReadingFamily
                    ),
                    color = palette.textPrimary
                )
                Text(
                    meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Text(
                "↗",
                style = MaterialTheme.typography.titleLarge,
                color = palette.goldAccent
            )
        }
        Spacer(Modifier.height(DsSpace.md))
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxWidth().height(1.dp)
                .background(palette.borderStroke.copy(alpha = 0.65f))
        )
    }
}
