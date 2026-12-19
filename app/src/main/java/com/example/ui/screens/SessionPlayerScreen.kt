package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.ui.unit.sp
import com.example.ui.ds.sonareGlass
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import com.example.ui.ds.sonareSettle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.audio.rememberHybridC1AudioController
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.SessionController
import com.example.domain.engine.SessionResumePlanner
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.WritingDiagnosticResult
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.AuthenticAssessmentUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.components.WordLookupUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.ds.AnchorWaveformHero
import com.example.ui.ds.DsCard
import com.example.ui.ds.WaveformMeter
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion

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
    onListeningFreeResponse: (String, String, String) -> Unit = { _, _, _ -> },
    onPilotPuzzleFirstWrong: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onPilotPuzzleSolved: (String) -> Unit = {},
    onPilotRecallFirstChoice: (String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onPilotContextFirstChoice: (String, String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSlideCheckpoint: (C1Pillar, Int, Boolean, com.example.domain.model.C1SkillDomain) -> Unit = { _, _, _, _ -> },
    onDailyGrammarCheckpoint: ((List<DailySessionBeat>, DailySessionBeat, C1Pillar, Int, Boolean, Long, com.example.domain.model.C1SkillDomain) -> Unit)? = null,
    restoredAssessmentWindowStartMs: Long = 0L,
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
    onCompleteAuthenticPreparation: (String, String) -> Unit = { _, _ -> },
    onResetAuthenticAssessment: () -> Unit = {},
    onEvaluateWriting: (String, String, Boolean, String?) -> Unit = { _, _, _, _ -> },
    onRetryWriting: ((String?) -> Unit)? = null,
    onResetWritingEval: () -> Unit = {},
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
    val placeNotice = LocalSessionPlaceNotice.current
    val queue = controlState.dailySessionQueue

    // --- Controller layer (state machine moved out of UI) ---
    val session = remember(queue, initialBeatIndex, restoredCompletedBeatIds, restoredSkippedBeatIds) {
        SessionController(queue, initialBeatIndex, restoredCompletedBeatIds, restoredSkippedBeatIds)
    }
    // SessionController is a plain mutable state machine. Skipping changes its
    // activeBeat without Compose observing that mutation, so explicitly invalidate
    // this screen after a skip to render the next activity (or completion state).
    // (Bug scan S-01, 29 Nov 2026: pause/resume and the hint toggle mutate the
    // same unobserved controller, so they bump this revision too — otherwise
    // the "Pausiert" scrim sticks and the Tipp card never appears.)
    var sessionUiRevision by remember(queue, initialBeatIndex, restoredCompletedBeatIds, restoredSkippedBeatIds) {
        mutableStateOf(0)
    }
    val sessionStartedAtMs = remember(queue.map { it.id }) { System.currentTimeMillis() }
    val assessmentWindowStartMs = restoredAssessmentWindowStartMs.takeIf { it in 1L..sessionStartedAtMs } ?: sessionStartedAtMs

    val audioController = rememberHybridC1AudioController()
    val liveVoiceController = rememberGeminiLiveVoiceController()

    // Item 5: the audio is the hero — meter the real playback RMS from the
    // active MediaPlayer session while it plays, release with the screen.
    val context = LocalContext.current

    // Editorial cover (29 Nov 2026, innovation run): a weakness-led opening
    // shown ONLY on a fresh start — first beat, nothing restored, nothing
    // completed. Never on resume (restored ids, initialBeatIndex > 0, or a
    // completed beat all skip the cover), and never re-shown after the first
    // beat completes. Dismissal is a tap on "Beginnen", never a timer.
    // Keep dismissal when Android recreates this navigation entry before any
    // beat is resolved. A new day's queue or a different queue still gets its cover.
    // This is only UI state: beginning the cover never records a completed step.
    val coverKey = "${currentLocalEpochDay()}:${SessionResumePlanner.queueSignature(queue)}"
    var begunQueueKey by rememberSaveable { mutableStateOf<String?>(null) }
    val showCover = initialBeatIndex == 0 &&
        restoredCompletedBeatIds.isEmpty() &&
        restoredSkippedBeatIds.isEmpty() &&
        session.completedCount == 0 &&
        begunQueueKey != coverKey
    val coverBeat = session.activeBeat
    // Hero-sentence module, resolved the same way VisualSessionBeat resolves
    // it (orderedModules first, repository fallback) — guarded against an
    // empty module list, which the beat renderer does not guard.
    val coverModule: VisualLessonModule? = remember(coverBeat?.id, controlState.orderedModules) {
        val beat = coverBeat
        if (beat == null || !beat.offersCurriculumModule) {
            null
        } else {
            controlState.orderedModules
                .firstOrNull { it.module.pillar == beat.targetPillar }
                ?.module
                ?: run {
                    val modules = C1CurriculumRepository.getInstance(context.applicationContext)
                        .getModulesForPillar(beat.targetPillar)
                    if (modules.isEmpty()) null
                    else modules.getOrNull(Math.abs(beat.id.hashCode()) % modules.size)
                }
        }
    }
    val coverHeroSentence = remember(coverBeat, coverModule) {
        coverBeat?.let { SessionPlayerTransitions.coverHeroSentence(it, coverModule) } ?: ""
    }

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

    fun stopSessionSound() {
        stopAudio()
        com.example.ui.sound.FocusStageSoundManager.stopAmbience()
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var foreground by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(lifecycle, audioController, liveVoiceController) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> foreground = true
                Lifecycle.Event.ON_STOP -> {
                    foreground = false
                    stopSessionSound()
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            stopSessionSound()
        }
    }

    // Leaving or pausing stops speech and clips; only decorative ambience may
    // return when the learner is back on the stage. A clip needs a new Play tap.
    var confirmExit by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val audioRevision = sessionUiRevision
    val soundAvailable = foreground && !session.paused && !confirmExit
    val ambienceScene = session.activeBeat?.personalizedExercise?.visualSceneType
    DisposableEffect(ambienceScene, soundAvailable) {
        if (soundAvailable) SessionPlayerTransitions.ambienceCueFor(ambienceScene)?.let {
            com.example.ui.sound.FocusStageSoundManager.startAmbience(it)
        }
        onDispose { com.example.ui.sound.FocusStageSoundManager.stopAmbience() }
    }

    fun leaveSession() {
        if (session.activeBeat?.writingPrompt != null) onResetWritingEval()
        onExitToHome()
    }

    // Both exits disclose a pending or failed place-keeping write before leaving.
    fun requestExit(fromSystemBack: Boolean = false) {
        stopSessionSound()
        if (placeNotice.state != com.example.ui.SessionPlaceWriteState.Settled ||
            (fromSystemBack && !showCover && !session.isStintCompleted)) confirmExit = true
        else leaveSession()
    }
    // Own rationale and exit in one handler so dispatch order cannot leave the
    // practice room (or stop audio) while only its disclosure should close.
    var rationaleOpen by remember(session.activeBeat?.id, showCover) { mutableStateOf(false) }
    BackHandler {
        if (rationaleOpen) rationaleOpen = false else requestExit(fromSystemBack = true)
    }
    if (confirmExit) {
        com.example.ui.ds.ImmersiveDialog(
            title = "Sitzung verlassen?",
            onDismiss = { confirmExit = false },
            tag = "session_exit_dialog"
        ) {
            Column {
                com.example.ui.ds.DialogText(sessionExitPlaceMessage(placeNotice.state))
                if (placeNotice.state == com.example.ui.SessionPlaceWriteState.Failed) {
                    androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                    com.example.ui.ds.ImmersiveButton("Erneut speichern", placeNotice.retry, "session_exit_save_retry")
                }
                androidx.compose.foundation.layout.Spacer(Modifier.height(20.dp))
                com.example.ui.ds.ImmersiveButton("Weitermachen", { confirmExit = false }, "session_exit_stay",
                    primary = placeNotice.state != com.example.ui.SessionPlaceWriteState.Failed)
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                com.example.ui.ds.ImmersiveButton(
                    if (placeNotice.state == com.example.ui.SessionPlaceWriteState.Settled) "Verlassen" else "Trotzdem verlassen",
                    {
                        confirmExit = false
                        stopSessionSound()
                        leaveSession()
                    },
                    "session_exit_leave",
                    primary = false
                )
            }
        }
    }

    // Authentic lesson stage begins when its beat becomes active (freeze +
    // crash recovery); assessment state resets when the beat changes.
    // Keyed by id AND position: a queue can repeat an id, and the effect must still reset per step.
    LaunchedEffect(session.activeBeat?.id, session.completedCount + session.skippedBeatIds.size) {
        session.activeBeat?.let { beat ->
            val lessonId = beat.authenticLessonId
            val stageId = beat.authenticLessonStageId
            if (lessonId != null && stageId != null) {
                onBeginAuthenticStage(lessonId, stageId)
            }
            onResetAuthenticAssessment()
        }
    }

    // A fully restored stint was already concluded before the process died;
    // concluding again would double-count session activity. (Bug scan S-02,
    // 29 Nov 2026: the comment stated the hazard but the code had no guard.)
    // Only conclude a stint this composition has actually seen incomplete
    // first: a restored session starts completed and must not re-fire
    // onConcludeStint, while a stint completed live still concludes once.
    // Lane P (3 Dec 2026): conclude from the tap handlers, not from a
    // composition effect. The effect's guards were reset whenever the screen's
    // remember keys changed (restored ids / queue are recomputed from persisted
    // progress), so a stint completed live looked "restored" and was never
    // concluded: minutes stayed 0 and the debrief sat on "Zeit wird berechnet".
    // A handler only runs for a live session that was incomplete before the
    // tap, so a restored (already complete) stint still never concludes twice.
    fun concludeIfJustCompleted(wasCompleted: Boolean) {
        if (!wasCompleted && session.isStintCompleted) {
            onConcludeStint(
                session.completedCount,
                sessionStartedAtMs,
                controlState.dailyGoalMinutes
            )
        }
    }

    // Step-complete bloom: bumps once per completed (not skipped) step.
    var stepCelebration by remember(queue) { mutableStateOf(0) }

    val currentController by rememberUpdatedState(session)
    val haptic = LocalHapticFeedback.current

    // AnimatedContent can briefly host two beats, and a receipt can arrive late. Only
    // the callback that owns the active beat can record or move the session.
    fun advanceToNextSector(expectedBeatId: String, beatType: String) {
        if (currentController !== session) return
        val wasCompleted = session.isStintCompleted
        val completed = session.completeActiveBeat(expectedBeatId) ?: return
        if (completed.writingPrompt != null) onResetWritingEval()
        stopAudio()
        session.setHint(false)
        onBeatCompleted(completed.id, beatType)
        onSessionBeatNavigated(completed.id)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        stepCelebration += 1
        sessionUiRevision += 1
        concludeIfJustCompleted(wasCompleted)
    }

    // Skips are persisted distinctly and the outgoing beat cannot skip the next one.
    fun skipBeat(expectedBeatId: String) {
        if (currentController !== session) return
        val wasCompleted = session.isStintCompleted
        val skipped = session.skipBeat(expectedBeatId) ?: return
        if (skipped.writingPrompt != null) onResetWritingEval()
        stopAudio()
        session.setHint(false)
        onSessionBeatSkipped(skipped.id)
        sessionUiRevision += 1
        concludeIfJustCompleted(wasCompleted)
    }

    val scrollState = rememberScrollState()

    // The controller is not observable. The header and body both derive from
    // the same live queue and must revise together on an advance or skip.
    @Suppress("UNUSED_VARIABLE") val playerRevision = sessionUiRevision
    SessionShell(
        controlState = controlState,
        activeBeat = session.activeBeat,
        queue = queue,
        etaMinutes = session.etaMinutes,
        modifier = modifier,
        onExit = { requestExit() },
        // While the cover is up the header stays hidden, so the cover is the
        // first screen with no dashboard chrome above it.
        showHeader = !showCover,
        rationaleOpen = rationaleOpen,
        onToggleRationale = { rationaleOpen = !rationaleOpen },
        content = {
            if (showCover && coverBeat != null) {
                // The pilot-resume gate stays BEHIND the dismissal: the beat
                // (and its checkpoint load) first composes after "Beginnen",
                // and the skeleton branch below still guards it.
                SessionCover(
                    beat = coverBeat,
                    controlState = controlState,
                    heroSentence = coverHeroSentence,
                    totalBeats = session.totalCount,
                    etaMinutes = session.etaMinutes,
                    stepTitles = SessionStepTitles.friendlyAll(session.queuedBeats.map { it.beatType to it.title })
                        .mapIndexed { index, title ->
                            val beat = session.queuedBeats[index]
                            if (SessionStepTitles.usesGrammarDeckLabel(beat)) SessionStepTitles.dailyCover(beat) else title
                        },
                    onBegin = { begunQueueKey = coverKey },
                    onExit = {
                        stopSessionSound()
                        leaveSession()
                    }
                )
            } else {
            // Session invalidation (pre-existing mechanism — the read matters,
            // not the value): SessionController is a plain mutable state
            // machine, so this read during composition is what re-renders
            // the screen after a skip, a pause/resume or a hint toggle
            // (S-01). It used to feed the theater-glow seed; the glow is
            // deleted, the read stays.
            @Suppress("UNUSED_VARIABLE")
            val uiRevision = sessionUiRevision
            // Focus stage (directive §4.2, 29 Nov 2026, worker W5): the
            // breathing glow + particle drift were decorative motion — the
            // glow animated nothing linguistic, so both are deleted. The
            // stage keeps a static low-alpha tint (the old reduced-motion
            // value), so reduced-motion and full-motion render identically.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("session_activity_host")
                    // Premium wave 1: transparent, so the shell's violet wash reads through behind the step.
                    .padding(horizontal = 18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    // (Bug scan A-13, 29 Nov 2026.) The active beat is
                    // captured once so the null check below and the use in
                    // the else branch can never disagree — the old
                    // `session.activeBeat!!` re-read a plain getter on the
                    // non-observable controller after the check.
                    val activeBeat = session.activeBeat
                    if (session.isStintCompleted) {
                        // 3 Dec 2026, Instinct (lane A): the stint end opens the combined debrief screen
                        // once, as soon as the coach debrief exists. Back returns to this card, which keeps
                        // its buttons; it does not re-open (saved flag).
                        var debriefAutoOpened by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                        val hasReview = hasSessionReviewEvidence(session.completedCount, postSessionAdaptation?.scoredAssessmentCount)
                        val debriefReady = hasReview && postSessionAdaptation?.coachDebrief != null &&
                            placeNotice.state == com.example.ui.SessionPlaceWriteState.Settled
                        LaunchedEffect(debriefReady) {
                            if (debriefReady && !debriefAutoOpened) {
                                debriefAutoOpened = true
                                onOpenCoachDebrief()
                            }
                        }
                        Column(modifier = Modifier.fillMaxSize().drawBehind { drawRect(androidx.compose.ui.graphics.Brush.radialGradient(listOf(com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.30f), androidx.compose.ui.graphics.Color.Transparent), center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.18f), radius = size.width)) }.verticalScroll(scrollState).sonareSettle()) {
                            SessionPlaceSaveWarning(placeNotice)
                            // All distinct steps are resolved in this branch. Exclude navigation-only skips.
                            val resolvedBeats = queue.distinctBy { it.id }
                            val skippedIds = session.skippedBeatIds
                            val completedBeats = resolvedBeats.filterNot { it.id in skippedIds }
                            StintCompletedCard(
                                completedCount = session.completedCount,
                                totalSectorsCount = resolvedBeats.size,
                                overallIndexPercent = controlState.overallC1Index.toInt(),
                                cefrLevel = controlState.cefrLevel,
                                hasScoredEvidence = controlState.hasScoredSkillEvidence &&
                                    hasEvidenceFloorForPercent(
                                        controlState.scoredAssessmentCount,
                                        controlState.scoredSkillCount
                                    ),
                                adaptationSummary = postSessionAdaptation,
                                completedPillars = completedBeats.map { it.targetPillar.titleDe }.distinct(),
                                onBackToHome = { requestExit() },
                                onNextStint = {
                                    onAdvanceStintCycle()
                                },
                                onOpenEngine = onOpenEngineSettings,
                                onOpenCoachDebrief = onOpenCoachDebrief
                            )
                        }
                    } else if (activeBeat == null) {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                            com.example.ui.ds.DsStateView(
                                kind = com.example.ui.ds.DsStateKind.EMPTY,
                                title = if (queue.isEmpty()) "Keine Aufgaben bereit" else "Sitzung wird vorbereitet",
                                body = if (queue.isEmpty()) {
                                    "Dein Lernstand liefert gerade keine passenden Schritte."
                                } else {
                                    "Die ersten Schritte werden zusammengestellt."
                                },
                                actionLabel = if (queue.isEmpty()) "Zurück zu Heute" else null,
                                onAction = if (queue.isEmpty()) onExitToHome else null
                            )
                        }
                    } else {
                        // The two persistent actions keep their familiar order. The optional
                        // skip confirmation gets a full line at narrow widths or large text.
                        val skipAction: (@Composable () -> Unit)? = if (activeBeat.authenticPracticeOnly) null else {
                            var skipArmed by remember(activeBeat.id) { mutableStateOf(false) }
                            LaunchedEffect(skipArmed, activeBeat.id) {
                                if (skipArmed) {
                                    kotlinx.coroutines.delay(4000)
                                    skipArmed = false
                                }
                            }
                            val action: @Composable () -> Unit = {
                                SessionControlChip(
                                    text = if (skipArmed) "Wirklich überspringen?" else "Überspringen",
                                    icon = androidx.compose.material.icons.Icons.Rounded.SkipNext,
                                    active = skipArmed,
                                    tag = "session_skip",
                                    onClick = {
                                        if (skipArmed) {
                                            skipArmed = false
                                            skipBeat(activeBeat.id)
                                        } else {
                                            skipArmed = true
                                        }
                                    }
                                )
                            }
                            action
                        }
                        if (!session.paused) SessionPlaceSaveWarning(placeNotice)
                        if (!session.paused) SessionActionLayout(
                            pause = {
                                SessionControlChip(
                                    text = "Pause",
                                    icon = androidx.compose.material.icons.Icons.Rounded.Pause,
                                    active = false,
                                    tag = "session_pause",
                                    onClick = {
                                        session.togglePause()
                                        if (session.paused) stopSessionSound()
                                        // S-01: the controller is unobserved — bump
                                        // the revision so the label/scrim recompose.
                                        sessionUiRevision += 1
                                    },
                                )
                            },
                            hint = {
                                SessionControlChip(
                                    text = if (session.showHint) "Tipp aus" else "Tipp",
                                    icon = androidx.compose.material.icons.Icons.Rounded.Lightbulb,
                                    active = session.showHint,
                                    tag = "session_hint",
                                    // S-01: bump the revision so the hint card recomposes.
                                    onClick = { session.setHint(!session.showHint); sessionUiRevision += 1 }
                                )
                            },
                            skip = skipAction
                        )
                        // Item 5: the anchor's audio as the focal visual — the
                        // hero waveform follows the real playback amplitude.
                        // 2 Dec 2026: the strip only shows while audio plays; on text steps it
                        // took 56dp of a small screen and cropped the step card.
                        if (!session.paused && audioController.isPlaying) {
                            AnchorWaveformHero(
                                seed = activeBeat.id.hashCode(),
                                playing = audioController.isPlaying,
                                metering = WaveformMeter.active,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                            )
                        }
                        if (!session.paused && session.showHint) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                                    .background(palette.primaryAccent.copy(alpha = 0.10f))
                                    .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
                                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                            ) {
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
                            // Keep the active beat mounted, but take it out of the accessibility tree while paused.
                            Box(Modifier.matchParentSize().then(if (session.paused) Modifier.clearAndSetSemantics {} else Modifier)) {
                              if (pilotUnitId != null && !pilotResumeLoaded) {
                                  Column(
                                      modifier = Modifier.fillMaxWidth().padding(DsSpace.lg),
                                      verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                  ) {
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
                                  // Directional step change: the old step leaves left in 160 ms (accelerate), the new one
                                  // enters from the right over 260 ms (decelerate) after a 60 ms beat. No bounce.
                                  val reveal = com.example.ui.ds.LocalSonareReveal.current
                                  androidx.compose.animation.AnimatedContent(
                                      targetState = activeBeat,
                                      contentKey = { it.id },
                                      transitionSpec = {
                                          if (!reveal) {
                                              androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                          } else {
                                              // Premium transformation: depth, not a page swipe. The finished step sinks
                                              // back (scale 0.96, fade), the next one rises 24 dp into place.
                                              (androidx.compose.animation.slideInVertically(tween(420, delayMillis = 120, easing = com.example.ui.ds.SonareMotion.EaseEnter)) { it / 24 } +
                                                  androidx.compose.animation.scaleIn(tween(420, delayMillis = 120, easing = com.example.ui.ds.SonareMotion.EaseEnter), initialScale = 0.985f) +
                                                  androidx.compose.animation.fadeIn(tween(320, delayMillis = 140, easing = com.example.ui.ds.SonareMotion.EaseEnter))) togetherWith
                                                  (androidx.compose.animation.scaleOut(tween(220, easing = com.example.ui.ds.SonareMotion.EaseExit), targetScale = 0.96f) +
                                                      androidx.compose.animation.fadeOut(tween(200, easing = com.example.ui.ds.SonareMotion.EaseExit)))
                                          }
                                      },
                                      label = "beatTransition"
                                  ) { beatForRender ->
                                      Box(
                                          modifier = Modifier.fillMaxSize()
                                      ) {
                                          DaylightNightScope {
                                          androidx.compose.runtime.CompositionLocalProvider(
                                              com.example.ui.ds.LocalFlatCards provides true,
                                              LocalDailyTempoPaused provides (!soundAvailable || session.activeBeat?.id != beatForRender.id)
                                          ) {
                                          Box(Modifier.fillMaxSize()) {
                                          SessionReadingTheme {
                                          VisualSessionBeat(
                                              modifier = Modifier.fillMaxSize(),
                                              beat = beatForRender,
                                              controlState = controlState,
                                              pilotResumeStage = pilotResumeStage,
                                              onPilotStageAdvanced = onPilotStageAdvanced,
                                              onPilotMediaQuizResult = onPilotMediaQuizResult,
                                              onListeningFreeResponse = onListeningFreeResponse,
                                              onPilotPuzzleFirstWrong = onPilotPuzzleFirstWrong,
                                              onPilotPuzzleSolved = onPilotPuzzleSolved,
                                              onPilotRecallFirstChoice = onPilotRecallFirstChoice,
                                              onPilotContextFirstChoice = onPilotContextFirstChoice,
                                              onSlideCheckpoint = { pillar, slide, correct, skill ->
                                                  if (onDailyGrammarCheckpoint != null && SessionStepTitles.usesGrammarDeckLabel(beatForRender)) {
                                                      onDailyGrammarCheckpoint(queue, beatForRender, pillar, slide, correct, assessmentWindowStartMs, skill)
                                                  } else onSlideCheckpoint(pillar, slide, correct, skill)
                                              },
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
                                                  if (beatId == beatForRender.id) advanceToNextSector(beatId, beatType)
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
                                              onCompleteAuthenticPreparation = onCompleteAuthenticPreparation,
                                              onEvaluateWriting = onEvaluateWriting,
                                              onRetryWriting = onRetryWriting,
                                              onSaveWritingSubmission = onSaveWritingSubmission,
                                              onResetAdaptiveProductionEval = onResetAdaptiveProductionEval,
                                              onResetSituationEval = onResetSituationEval,
                                              onConcludeStint = onConcludeStint,
                                              onAdvanceStintCycle = onAdvanceStintCycle,
                                              onOpenEngineSettings = onOpenEngineSettings,
                                              onExitToHome = onExitToHome,
                                              onOpenLessonArticle = onOpenLessonArticle,
                                              // Owner bug (6 Dec 2026): a payload-less step was a dead
                                              // card; its primary action runs the session's own skip.
                                              onSkipStep = { skipBeat(beatForRender.id) }
                                          )
                                          }
                                          }
                                          }
                                          }
                                      }
                                  }
                              }
                        }
                            StepCompleteBloom(trigger = stepCelebration)
                            // Match the beat box: a following Column child would get zero remaining height.
                            if (session.paused) {
                              com.example.ui.ds.ImmersiveBackdrop(
                                  accent = com.example.ui.ds.SkillAccent.Hoeren,
                                  decor = com.example.ui.ds.HeroDecor.Dots,
                                  modifier = Modifier.matchParentSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                                      .pointerInput(Unit) { detectTapGestures { } }
                              ) {
                                  Column(
                                      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsSpace.xl),
                                      verticalArrangement = Arrangement.spacedBy(DsSpace.lg, Alignment.CenterVertically),
                                      horizontalAlignment = Alignment.CenterHorizontally
                                  ) {
                                      Text(
                                          text = "Pausiert",
                                          style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                          color = androidx.compose.ui.graphics.Color.White
                                      )
                                      com.example.ui.ds.ImmersiveButton(
                                          text = "Weiter lernen",
                                          // S-01: bump the revision so the
                                          // scrim recomposes away on resume.
                                          onClick = { session.togglePause(); sessionUiRevision += 1 },
                                          tag = "session_resume",
                                          accent = com.example.ui.ds.SkillAccent.Hoeren
                                      )
                                      // Leave from the pause sheet: same exit path as the header exit.
                                      com.example.ui.ds.ImmersiveButton(
                                          text = "Sitzung verlassen",
                                          onClick = {
                                              stopSessionSound()
                                              leaveSession()
                                          },
                                          tag = "session_pause_leave",
                                          primary = false
                                      )
                                  }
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


/**
 * Step-complete bloom (premium transformation, 12 Dec 2026): when a step is finished, a violet ring
 * expands from the centre of the stage and a check settles inside it, then both fade (900 ms). It sits
 * above the stage but takes no input, so the next step is usable at once. Skipped steps never bloom.
 * Static renders and reduced motion draw nothing.
 */
@Composable
private fun StepCompleteBloom(trigger: Int) {
    val reveal = com.example.ui.ds.LocalSonareReveal.current
    if (trigger == 0 || !reveal || com.example.ui.theme.renderAnimationsStatic) return
    val progress = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = com.example.ui.ds.SonareMotion.EaseEnter))
    }
    val p = progress.value
    if (p >= 1f) return
    val fade = if (p < 0.55f) 1f else (1f - (p - 0.55f) / 0.45f)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.size(220.dp)) {
            val r = size.minDimension / 2f
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(com.example.ui.ds.SonareColor.Accent.copy(alpha = 0.35f * fade), androidx.compose.ui.graphics.Color.Transparent)
                ),
                radius = r
            )
            drawCircle(
                color = com.example.ui.ds.SonareColor.AccentText.copy(alpha = 0.9f * fade),
                radius = r * (0.30f + 0.62f * p),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = (6f - 4f * p) * density)
            )
        }
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Rounded.Check,
            contentDescription = null,
            tint = com.example.ui.ds.SonareColor.TextPrimary.copy(alpha = fade),
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    val sc = 0.6f + 0.4f * kotlin.math.min(1f, p * 2.2f)
                    scaleX = sc; scaleY = sc
                }
        )
    }
}
