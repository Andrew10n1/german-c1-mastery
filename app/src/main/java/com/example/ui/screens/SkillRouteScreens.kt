package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.SceneKind
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SkillScene
import com.example.ui.ds.pressScale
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
    savedVocabularyWords: List<String> = emptyList(),
    onListeningFreeResponse: (String, String, String) -> Unit = { _, _, _ -> }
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

    if (authenticMission == null && mediaMission == null) {
        val la = authenticMissions
        val lm = mediaMissions
        ImmersivePicker(
            kicker = "HÖREN", title = "Echtes Deutsch, Ohr zuerst.",
            scene = SceneKind.Hoeren, accent = SkillAccent.Hoeren,
            backTag = "listening_back_btn", onBack = onBack,
            loading = la == null || lm == null, loadingText = "Hörmissionen werden geladen …", loadingTag = "listening_loading",
            emptyText = "Keine Hörmissionen verfügbar.", listTag = "listening_mission_list",
            rows = if (la == null || lm == null) emptyList() else
                la.map { m -> Triple(m.title, "${m.sourceName} · ${m.difficulty}", { selectedAuthenticId = m.id }) } +
                    lm.map { m -> Triple(m.title, "${m.sourceName} · ${m.difficulty}", { selectedMediaId = m.id }) },
        )
        return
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
                    onListeningFreeResponse = onListeningFreeResponse,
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
                    onListeningFreeResponse = onListeningFreeResponse,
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
    onEvaluateWriting: (com.example.ui.WritingSubmissionRequest) -> Unit,
    onRetryWriting: ((com.example.ui.WritingSubmissionRequest) -> Unit)?,
    onInvalidateWriting: (String) -> Unit = {},
    onSaveWritingSubmission: suspend (String, String, String, String?, WritingDiagnosticResult) -> Boolean,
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

    var teil2Open by rememberSaveable { mutableStateOf(false) }
    if (selected == null && teil2Open) {
        Schreiben2TrainingRoute(onBack = { teil2Open = false })
        return
    }
    if (selected == null) {
        val lp = prompts
        ImmersivePicker(
            kicker = "SCHREIBEN", title = "Entwurf, Korrektur, Feinschliff.",
            scene = SceneKind.Schreiben, accent = SkillAccent.Schreiben,
            backTag = "writing_back_btn", onBack = onBack,
            loading = lp == null, loadingText = "Schreibaufgaben werden geladen …", loadingTag = "writing_loading",
            emptyText = "Keine Schreibaufgaben verfügbar.", listTag = "writing_prompt_list",
            rows = (if (lp.isNullOrEmpty()) emptyList() else listOf(Triple("Teil 2 Übung: formelle E-Mail", "Lückentext-Aufgaben · KI-entworfen (modellgeschätzt)", { teil2Open = true }))) +
                lp.orEmpty().map { w -> Triple(w.topic, "${w.requiredRegister} · mindestens ${w.minWords} Wörter", { selectedPromptId = w.id }) },
        )
        return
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
                    title = "Schreibzyklus: ${prompt.topic}",
                    controllerReason = "C1-Struktur, Register und Wiederholung aus eigenen Fehlern steuern",
                    estimatedMinutes = 12,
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
                onInvalidateWriting = onInvalidateWriting,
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

/** Immersive picker page: accent backdrop, vector scene, big title, one flat glass row per entry. */
@Composable
internal fun ImmersivePicker(
    kicker: String,
    title: String,
    scene: SceneKind,
    accent: SkillAccent,
    backTag: String,
    onBack: () -> Unit,
    loading: Boolean,
    loadingText: String,
    loadingTag: String,
    emptyText: String,
    listTag: String,
    rows: List<Triple<String, String, () -> Unit>>,
) {
    ImmersiveBackdrop(accent = accent, decor = HeroDecor.Dots) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2).pressScale(onBack).testTag(backTag),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White, modifier = Modifier.size(24.dp)) }
            SkillScene(scene, accent, Modifier.fillMaxWidth().height(168.dp))
            Text(kicker, style = DaylightLabel, color = accent.glow)
            Text(
                title,
                style = com.example.ui.ds.daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 38.sp),
                color = Color.White,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(4.dp))
            when {
                // Quiet flat state panels (spec 6): Surface 1, radius 16, one line of text, no spinner glow.
                loading -> Text(
                    loadingText, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(18.dp).testTag(loadingTag)
                )
                rows.isEmpty() -> Text(
                    emptyText, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(18.dp)
                )
                else -> Column(Modifier.testTag(listTag), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { (t, m, click) -> SkillPickerRow(t, m, accent, click) }
                }
            }
        }
    }
}

/** Flat glass picker row: bold title, one meta line, chevron disc. */
@Composable
private fun SkillPickerRow(title: String, meta: String, accent: SkillAccent = SkillAccent.Hoeren, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Glass)
            .pressScale(onClick).testTag("skill_picker_entry").padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(meta, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        Spacer(Modifier.size(12.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
    }
}
