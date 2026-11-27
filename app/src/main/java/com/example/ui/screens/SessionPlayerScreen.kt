package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.audio.rememberHybridC1AudioController
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.SessionController
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.model.WritingDiagnosticResult
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.AuthenticAssessmentUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.WordLookupUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.ds.AnchorWaveformHero
import com.example.ui.ds.DsCard
import com.example.ui.ds.WaveformMeter
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMonoValue
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion
import com.example.ui.theme.reducedDuration
import com.example.ui.theme.particleDrift

@Composable
fun SessionPlayerScreen(
    controlState: MasterControlState,
    initialBeatIndex: Int = 0,
    spontaneousEvalState: SpontaneousEvalUiState,
    situationEvalState: SituationEvalUiState,
    adaptiveProductionEvalState: AdaptiveProductionEvalUiState,
    writingEvalState: WritingEvalUiState = WritingEvalUiState.Idle,
    authenticAssessmentState: AuthenticAssessmentUiState = AuthenticAssessmentUiState.Idle,
    wordLookupState: WordLookupUiState = WordLookupUiState.Idle,
    onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    postSessionAdaptation: PostSessionAdaptationSummary? = null,
    onBeatCompleted: (String, String) -> Unit,
    restoredCompletedBeatIds: Set<String> = emptySet(),
    restoredSkippedBeatIds: Set<String> = emptySet(),
    onSessionBeatNavigated: (String) -> Unit = {},
    onSessionBeatSkipped: (String) -> Unit = {},
    onRecordReadingResult: (String, com.example.domain.model.C1Pillar, Map<Int, Boolean>, Int) -> Unit = { _, _, _, _ -> },
    pilotResumeStageLoader: (String, (Int?) -> Unit) -> Unit = { _, onResult -> onResult(null) },
    onPilotStageAdvanced: (String, Int) -> Unit = { _, _ -> },
    onPilotMediaQuizResult: (String, String, Map<Int, Boolean>, Int) -> Unit = { _, _, _, _ -> },
    onPilotPuzzleFirstWrong: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onPilotPuzzleSolved: (String) -> Unit = {},
    onPilotRecallFirstChoice: (String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onPilotContextFirstChoice: (String, String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSlideCheckpoint: (C1Pillar, Int, Boolean) -> Unit = { _, _, _ -> },
    onEvaluateSpontaneous: (PersonalizedExercise, String) -> Unit,
    onResetSpontaneousEval: () -> Unit,
    onRateSrsCard: (C1VocabCard, Int) -> Unit,
    onAssessVocabulary: (C1VocabCard, String, String, (Result<com.example.domain.model.AdaptiveProductionAssessment>) -> Unit) -> Unit = { _, _, _, done ->
        done(Result.failure(IllegalStateException("Bewertung ist hier nicht verfügbar.")))
    },
    onRecordRepoStep: (String, String) -> Unit,
    onRecordMediaMission: (String, Boolean) -> Unit,
    onSubmitQuizProbe: (C1QuizItem, Int, Long, Boolean) -> Unit,
    onEvaluateSituationReply: (String, String, String, String, C1Pillar) -> Unit,
    onEvaluateAdaptiveProduction: (AdaptiveLearningTaskEntity, AdaptiveProductionPrompt, String) -> Unit,
    onBeginAuthenticStage: (String, String) -> Unit = { _, _ -> },
    onSubmitAuthenticStage: (String, String, String) -> Unit = { _, _, _ -> },
    onResetAuthenticAssessment: () -> Unit = {},
    onEvaluateWriting: (String, String, Boolean, String?) -> Unit = { _, _, _, _ -> },
    onRetryWriting: ((String?) -> Unit)? = null,
    onSaveWritingSubmission: (String, String, String, String?, WritingDiagnosticResult) -> Unit = { _, _, _, _, _ -> },
    onResetAdaptiveProductionEval: () -> Unit,
    onResetSituationEval: () -> Unit,
    onConcludeStint: (Int, Long, Int) -> Unit,
    onAdvanceStintCycle: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onExitToHome: () -> Unit,
    onOpenLessonArticle: (String) -> Unit = {},
    onOpenCoachDebrief: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    val queue = controlState.dailySessionQueue

    // --- Controller layer (state machine moved out of UI) ---
    val session = remember(queue, initialBeatIndex, restoredCompletedBeatIds, restoredSkippedBeatIds) {
        SessionController(queue, initialBeatIndex, restoredCompletedBeatIds, restoredSkippedBeatIds)
    }
    // SessionController is a plain mutable state machine. Skipping changes its
    // activeBeat without Compose observing that mutation, so explicitly invalidate
    // this screen after a skip to render the next activity (or completion state).
    var sessionSkipRevision by remember(queue, initialBeatIndex, restoredCompletedBeatIds, restoredSkippedBeatIds) {
        mutableStateOf(0)
    }
    val sessionStartedAtMs = remember(queue) { System.currentTimeMillis() }

    val audioController = rememberHybridC1AudioController()
    val liveVoiceController = rememberGeminiLiveVoiceController()

    // Item 5: the audio is the hero — meter the real playback RMS from the
    // active MediaPlayer session while it plays, release with the screen.
    val context = LocalContext.current

    // Diagnostic checkpoint: proves the session screen actually entered composition,
    // so an export shows whether a reported "start closes the app" failure happens
    // before or after navigation.
    LaunchedEffect(Unit) {
        com.example.diagnostics.FunnelLog.log(
            java.io.File(context.filesDir, "diagnostics"),
            com.example.diagnostics.FunnelLog.Events.SESSION_SCREEN_SHOWN,
            mapOf("beats" to queue.size, "startIndex" to initialBeatIndex)
        )
    }
    DisposableEffect(audioController.audioSessionId) {
        val sessionId = audioController.audioSessionId
        if (sessionId != 0) {
            WaveformMeter.attach(context, sessionId)
        } else {
            WaveformMeter.release()
        }
        onDispose { WaveformMeter.release() }
    }

    fun stopAudio() {
        audioController.stop()
        liveVoiceController.stopSession()
    }

    DisposableEffect(Unit) {
        // Sound language (item 2): the session's world ambience starts with the
        // session and stops with it; muted in Profil, silent when the mute is on.
        val ambienceCue = when (session.activeBeat?.personalizedExercise?.visualSceneType) {
            com.example.domain.model.VisualSceneType.FUNINO_PITCH_SPLIT,
            com.example.domain.model.VisualSceneType.TOWN_HALL ->
                com.example.ui.sound.FocusStageSoundManager.Cue.AMBIENCE_PLATZ
            com.example.domain.model.VisualSceneType.ACADEMIC_PODIUM,
            com.example.domain.model.VisualSceneType.LITERATURHAUS ->
                com.example.ui.sound.FocusStageSoundManager.Cue.AMBIENCE_UNI
            com.example.domain.model.VisualSceneType.RECEIPT_REGISTER_MORPH,
            com.example.domain.model.VisualSceneType.MULTI_SPEAKER_TABLE ->
                com.example.ui.sound.FocusStageSoundManager.Cue.AMBIENCE_KANTINE
            null -> null
            else -> com.example.ui.sound.FocusStageSoundManager.Cue.AMBIENCE_BUERO
        }
        ambienceCue?.let { com.example.ui.sound.FocusStageSoundManager.startAmbience(it) }
        onDispose {
            stopAudio()
            com.example.ui.sound.FocusStageSoundManager.stopAmbience()
        }
    }

    BackHandler {
        stopAudio()
        onExitToHome()
    }

    // Authentic lesson stage begins when its beat becomes active (freeze +
    // crash recovery); assessment state resets when the beat changes.
    LaunchedEffect(session.activeBeat?.id) {
        session.activeBeat?.let { beat ->
            if (beat.authenticLessonId != null && beat.authenticLessonStageId != null) {
                onBeginAuthenticStage(beat.authenticLessonId!!, beat.authenticLessonStageId!!)
            }
            onResetAuthenticAssessment()
        }
    }

    // A fully restored stint was already concluded before the process died;
    // concluding again would double-count session activity.
    LaunchedEffect(session.isStintCompleted) {
        if (session.isStintCompleted) {
            onConcludeStint(
                session.completedCount,
                sessionStartedAtMs,
                controlState.dailyGoalMinutes
            )
        }
    }

    // Advance to the next beat (idempotent completion via SessionController).
    fun advanceToNextSector() {
        stopAudio()
        session.activeBeat?.let { finished ->
            session.completeBeat(finished)?.let { completed ->
                onSessionBeatNavigated(completed.id)
            }
        }
    }

    // Skip: move to the next activity WITHOUT recording completion evidence.
    // The skip is persisted distinctly (Task 5) so it survives interruption.
    fun skipBeat() {
        stopAudio()
        session.setHint(false)
        session.skipBeat()?.let { skipped ->
            onSessionBeatSkipped(skipped.id)
            sessionSkipRevision += 1
        }
    }

    val scrollState = rememberScrollState()

    val haptic = LocalHapticFeedback.current

    ThemedSessionWrapper(
        controlState = controlState,
        activeBeat = session.activeBeat,
        modifier = modifier,
        onExit = {
            stopAudio()
            com.example.ui.sound.FocusStageSoundManager.stopAmbience()
            onExitToHome()
        },
        content = {
            // Focus theater: an ambient breathing glow behind the session content
            // pulls the eye to the stage and dims everything else perceptually.
            val activeBeatSeed = (session.activeBeat?.id?.hashCode() ?: 0) xor sessionSkipRevision
            val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
            val theaterGlow = rememberInfiniteTransition(label = "theater").animateFloat(
                initialValue = 0.03f,
                targetValue = 0.07f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "theaterGlow"
            )
            val theaterAlpha = if (reducedMotion) 0.05f else theaterGlow.value
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.primaryAccent.copy(alpha = theaterAlpha), RoundedCornerShape(24.dp))
                    .particleDrift(color = palette.goldAccent, count = 10, seed = activeBeatSeed)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (session.isStintCompleted) {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                            StintCompletedCard(
                                completedCount = session.completedCount,
                                totalSectorsCount = session.totalCount,
                                overallIndexPercent = controlState.overallC1Index.toInt(),
                                cefrLevel = controlState.cefrLevel,
                                hasScoredEvidence = controlState.hasScoredSkillEvidence,
                                adaptationSummary = postSessionAdaptation,
                                practicedSkills = queue.map { it.targetPillar.titleDe }.distinct(),
                                expressionsEncountered = queue.sumOf { it.srsCards.size },
                                keyCorrectionDe = controlState.dominantErrorArchetype?.labelDe
                                    ?: postSessionAdaptation?.weakestPillarLabel?.takeIf { it.isNotBlank() }
                                    ?: "",
                                onBackToHome = onExitToHome,
                                onNextStint = {
                                    onAdvanceStintCycle()
                                },
                                onOpenEngine = onOpenEngineSettings,
                                onOpenCoachDebrief = onOpenCoachDebrief
                            )
                        }
                    } else if (session.activeBeat == null) {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                            com.example.ui.ds.DsStateView(
                                kind = com.example.ui.ds.DsStateKind.EMPTY,
                                title = if (queue.isEmpty()) "Keine Aufgaben bereit" else "Sitzung wird vorbereitet",
                                body = if (queue.isEmpty()) {
                                    "Dein Lernstand liefert gerade keine passenden Schritte. Kehre zu Heute zurück – dort baut der Coach den Plan neu auf."
                                } else {
                                    "Die ersten Schritte werden zusammengestellt."
                                },
                                actionLabel = if (queue.isEmpty()) "Zurück zu Heute" else null,
                                onAction = if (queue.isEmpty()) onExitToHome else null
                            )
                        }
                    } else {
                        val activeBeat = session.activeBeat!!
                        // §7.6/8 control bar: meta line, then pause / hint / skip
                        // evenly — the ETA no longer competes with three actions
                        // in one row on a 320 dp phone.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Schritt ${session.completedCount + 1} von ${session.totalCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            DsPill(text = "≈ ${session.etaMinutes}′", mood = DsMood.SECONDARY)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            DsGhostAction(
                                text = if (session.paused) "Weiter" else "Pause",
                                onClick = {
                                    session.togglePause()
                                    if (session.paused) stopAudio()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DsGhostAction(
                                text = "Tipp",
                                onClick = { session.setHint(!session.showHint) },
                                modifier = Modifier.weight(1f)
                            )
                            DsGhostAction(
                                text = "Überspringen",
                                onClick = { skipBeat() },
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                        // Item 5: the anchor's audio as the focal visual — the
                        // hero waveform follows the real playback amplitude.
                        AnchorWaveformHero(
                            seed = activeBeat.id.hashCode(),
                            playing = audioController.isPlaying,
                            metering = WaveformMeter.active,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        )
                        if (session.showHint) {
                            DsCard {
                                Text(
                                    text = "HINWEIS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryAccent
                                )
                                Text(
                                    text = session.activeBeatHint()?.takeIf { it.isNotBlank() }
                                        ?: "Konzentriere dich auf die markierte Struktur und produziere dann eigenständig.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                            }
                        }
                        val pilotUnitId = activeBeat.repoUnit?.unit?.id
                        // Tri-state resume gate: null = no checkpoint (fresh start), and the beat
                        // must not compose until the load finished, because VisualSessionBeat seeds
                        // its section stage in remember(beat.id) at first composition. A resume value
                        // arriving after first composition could never apply, so the restored
                        // progress would be silently ignored and the just-completed checkpoint write
                        // could then overwrite a more advanced live session on the next resume.
                        var pilotResumeLoaded by remember(pilotUnitId) { mutableStateOf(pilotUnitId == null) }
                        var pilotResumeStage by remember(pilotUnitId) { mutableStateOf<Int?>(null) }
                        LaunchedEffect(pilotUnitId) {
                            if (pilotUnitId != null) {
                                pilotResumeStageLoader(pilotUnitId) { loaded ->
                                    pilotResumeStage = loaded
                                    pilotResumeLoaded = true
                                }
                            }
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (pilotUnitId != null && !pilotResumeLoaded) {
                                DsCard {
                                    Text(
                                        text = "Gespeicherter Lernstand wird geladen",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textSecondary
                                    )
                                    com.example.ui.ds.DsSkeletonLine(widthFraction = 0.85f)
                                    com.example.ui.ds.DsSkeletonLine(widthFraction = 0.6f)
                                    com.example.ui.ds.DsSkeletonLine(widthFraction = 0.4f)
                                }
                            } else {
                                Crossfade(
                                    targetState = activeBeat,
                                    animationSpec = tween(
                                        durationMillis = reducedDuration(reducedMotion, Motion.LAYOUT_MS),
                                        easing = Motion.easeEnter
                                    ),
                                    label = "beatTransition"
                                ) { beatForRender ->
                                    // Directional read: each new phase enters from the
                                    // right and settles — the session moves forward.
                                    val slide = remember(beatForRender) { Animatable(if (reducedMotion) 0f else 1f) }
                                    LaunchedEffect(beatForRender) {
                                        slide.animateTo(
                                            0f,
                                            tween(durationMillis = reducedDuration(reducedMotion, Motion.LAYOUT_MS), easing = Motion.easeEnter)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                translationX = slide.value * 28.dp.toPx()
                                                alpha = 1f - 0.3f * slide.value
                                            }
                                            .particleDrift(
                                                color = palette.goldAccent,
                                                count = 8,
                                                seed = beatForRender.hashCode()
                                            )
                                    ) {
                                        VisualSessionBeat(
                                            modifier = Modifier.fillMaxSize(),
                                            beat = beatForRender,
                                            controlState = controlState,
                                            pilotResumeStage = pilotResumeStage,
                                            onPilotStageAdvanced = onPilotStageAdvanced,
                                            onPilotMediaQuizResult = onPilotMediaQuizResult,
                                            onPilotPuzzleFirstWrong = onPilotPuzzleFirstWrong,
                                            onPilotPuzzleSolved = onPilotPuzzleSolved,
                                            onPilotRecallFirstChoice = onPilotRecallFirstChoice,
                                            onPilotContextFirstChoice = onPilotContextFirstChoice,
                                            onSlideCheckpoint = onSlideCheckpoint,
                                            adaptiveProductionEvalState = adaptiveProductionEvalState,
                                            writingEvalState = writingEvalState,
                                            authenticAssessmentState = authenticAssessmentState,
                                            wordLookupState = wordLookupState,
                                            onWordTapped = onWordTapped,
                                            onSaveTappedWord = onSaveTappedWord,
                                            onDismissWordSheet = onDismissWordSheet,
                                            audioController = audioController,
                                            situationEvalState = situationEvalState,
                                            spontaneousEvalState = spontaneousEvalState,
                                            postSessionAdaptation = postSessionAdaptation,
                                            onBeatCompleted = { beatId, beatType ->
                                                onBeatCompleted(beatId, beatType)
                                                // Tactile confirmation: the phase is done.
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                advanceToNextSector()
                                            },
                                            onRecordReadingResult = onRecordReadingResult,
                                            onEvaluateSpontaneous = onEvaluateSpontaneous,
                                            onResetSpontaneousEval = onResetSpontaneousEval,
                                            onRateSrsCard = onRateSrsCard,
                                            onAssessVocabulary = onAssessVocabulary,
                                            onRecordRepoStep = onRecordRepoStep,
                                            onRecordMediaMission = onRecordMediaMission,
                                            onSubmitQuizProbe = onSubmitQuizProbe,
                                            onEvaluateSituationReply = onEvaluateSituationReply,
                                            onEvaluateAdaptiveProduction = onEvaluateAdaptiveProduction,
                                            onSubmitAuthenticStage = onSubmitAuthenticStage,
                                            onEvaluateWriting = onEvaluateWriting,
                                            onSaveWritingSubmission = onSaveWritingSubmission,
                                            onResetAdaptiveProductionEval = onResetAdaptiveProductionEval,
                                            onResetSituationEval = onResetSituationEval,
                                            onConcludeStint = onConcludeStint,
                                            onAdvanceStintCycle = onAdvanceStintCycle,
                                            onOpenEngineSettings = onOpenEngineSettings,
                                            onExitToHome = onExitToHome,
                                            onOpenLessonArticle = onOpenLessonArticle
                                        )
                                    }
                                }
                            }
                        }
                        // §7.6 Pause: scrim over the (state-preserving) beat; resume returns to it.
                        if (session.paused) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = palette.canvasBg.copy(alpha = 0.94f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    DsCard {
                                        Text(
                                            text = "Pausiert",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Dein Fortschritt bleibt erhalten. Mach weiter, wenn du bereit bist.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                        DsGlowButton(
                                            text = "Weiter lernen",
                                            onClick = { session.togglePause() },
                                            mood = DsMood.PRIMARY
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}
