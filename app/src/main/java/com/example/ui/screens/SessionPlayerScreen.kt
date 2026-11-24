package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.audio.rememberHybridC1AudioController
import com.example.domain.engine.MasterControlState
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
import com.example.ui.ds.DsCard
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
    onSessionBeatNavigated: (String) -> Unit = {},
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
    onSaveWritingSubmission: (String, String, String, String?, WritingDiagnosticResult) -> Unit = { _, _, _, _, _ -> },
    onResetAdaptiveProductionEval: () -> Unit,
    onResetSituationEval: () -> Unit,
    onConcludeStint: (Int, Long, Int) -> Unit,
    onAdvanceStintCycle: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onExitToHome: () -> Unit,
    onOpenLessonArticle: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val queue = controlState.dailySessionQueue
    // Place-keeping restore (pilot item 22): beats already advanced past in
    // this same daily queue are skipped after process death, without any
    // replay of their evidence writes.
    val restoredIds = remember(queue) { restoredCompletedBeatIds.intersect(queue.map { it.id }.toSet()) }
    val restoredAllCompleted = remember(queue) { queue.isNotEmpty() && restoredIds.isNotEmpty() && queue.all { it.id in restoredIds } }
    val startBeat = remember(queue) {
        when {
            queue.isEmpty() -> null
            restoredIds.isEmpty() -> queue.getOrNull(initialBeatIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0)))
            else -> queue.firstOrNull { it.id !in restoredIds }
        }
    }
    val completedBeats = remember(queue) {
        mutableStateListOf<com.example.domain.engine.DailySessionBeat>().apply {
            addAll(queue.filter { it.id in restoredIds })
        }
    }
    var pinnedBeat by remember(queue) { mutableStateOf(startBeat) }
    var stintCompleted by remember(queue) { mutableStateOf(restoredAllCompleted) }
    var manualLapCounter by remember(queue) { mutableIntStateOf(0) }
    // §7.6/8 session controls: pause, hint, skip, estimated remaining time.
    var paused by remember(queue) { mutableStateOf(false) }
    var showHint by remember(queue) { mutableStateOf(false) }
    val skippedBeats = remember(queue) { mutableStateListOf<String>() }
    val scrollState = rememberScrollState()
    val sessionStartedAtMs = remember(queue) { System.currentTimeMillis() }
    val audioController = rememberHybridC1AudioController()
    val liveVoiceController = rememberGeminiLiveVoiceController()

    fun stopAudio() {
        audioController.stop()
        liveVoiceController.stopSession()
    }

    DisposableEffect(Unit) {
        onDispose { stopAudio() }
    }

    BackHandler {
        stopAudio()
        onExitToHome()
    }

    // Authentic lesson stage begins when its beat becomes active (freeze +
    // crash recovery); assessment state resets when the beat changes.
    LaunchedEffect(pinnedBeat?.id) {
        pinnedBeat?.let { beat ->
            if (beat.authenticLessonId != null && beat.authenticLessonStageId != null) {
                onBeginAuthenticStage(beat.authenticLessonId!!, beat.authenticLessonStageId!!)
            }
            onResetAuthenticAssessment()
        }
    }

    LaunchedEffect(stintCompleted) {
        // A fully restored stint was already concluded before the process
        // died; concluding again would double-count session activity.
        if (stintCompleted && !restoredAllCompleted) {
            onConcludeStint(
                completedBeats.size,
                sessionStartedAtMs,
                controlState.dailyGoalMinutes
            )
        }
    }

    fun advanceToNextSector() {
        stopAudio()
        pinnedBeat?.let { finished ->
            if (completedBeats.none { it.id == finished.id }) {
                completedBeats.add(finished)
                onSessionBeatNavigated(finished.id)
            }
        }
        val remaining = queue.filter { beat ->
            completedBeats.none { it.id == beat.id }
        }
        if (remaining.isEmpty()) {
            stintCompleted = true
            pinnedBeat = null
        } else {
            pinnedBeat = remaining.first()
        }
    }

    // §7.6 Skip: move to the next activity WITHOUT recording completion evidence.
    // Skipped beats are excluded from progress (they are not "completed", §8.2).
    fun skipBeat() {
        stopAudio()
        showHint = false
        pinnedBeat?.let { current ->
            if (current.id !in skippedBeats) skippedBeats.add(current.id)
        }
        val remaining = queue.filter { beat ->
            completedBeats.none { it.id == beat.id } && beat.id !in skippedBeats
        }
        if (remaining.isEmpty()) {
            stintCompleted = true
            pinnedBeat = null
        } else {
            pinnedBeat = remaining.first()
        }
    }

    ThemedSessionWrapper(
        controlState = controlState,
        modifier = modifier,
        content = {
        // Focus theater: an ambient breathing glow behind the session content
        // pulls the eye to the stage and dims everything else perceptually.
        val activeBeatSeed = pinnedBeat?.id?.hashCode() ?: 0
        val theaterAlpha by rememberInfiniteTransition(label = "theater").animateFloat(
            initialValue = 0.10f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "theaterGlow"
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.primaryAccent.copy(alpha = theaterAlpha), RoundedCornerShape(24.dp))
                .particleDrift(color = palette.goldAccent, count = 10, seed = activeBeatSeed)
                .padding(12.dp)
        ) {
            // Chrome lives in the wrapper header + VisualBeatTopBar (which now
            // carries session_close_btn / session_progress_bar). A third row
            // here stacked three progress bars on device.

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (stintCompleted) {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                    StintCompletedCard(
                        completedCount = completedBeats.size,
                        totalSectorsCount = queue.size,
                        overallIndexPercent = controlState.overallC1Index.toInt(),
                        cefrLevel = controlState.cefrLevel,
                        hasScoredEvidence = controlState.hasScoredSkillEvidence,
                        adaptationSummary = postSessionAdaptation,
                        practicedSkills = completedBeats.map { it.targetPillar.titleDe }.distinct(),
                        expressionsEncountered = completedBeats.sumOf { it.srsCards.size },
                        keyCorrectionDe = controlState.dominantErrorArchetype?.labelDe
                            ?: postSessionAdaptation?.weakestPillarLabel?.takeIf { it.isNotBlank() }
                            ?: "",
                        onBackToHome = onExitToHome,
                        onNextStint = {
                            manualLapCounter++
                            onAdvanceStintCycle()
                        },
                        onOpenEngine = onOpenEngineSettings
                    )
                    }
                } else if (pinnedBeat == null) {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                    DsCard {
                        Text(
                            text = if (queue.isEmpty()) "Für diese Sitzung sind derzeit keine Aufgaben verfügbar." else "Die Sitzung wird vorbereitet...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    DsGhostAction(text = "Zurück", onClick = onExitToHome)
                    }
                } else {
                    val activeBeat = pinnedBeat!!
                    // §7.6/8 control bar: pause / hint / skip + estimated remaining time.
                    val completedIds = completedBeats.map { it.id }.toSet()
                    val etaMinutes = queue
                        .filter { it.id !in completedIds && it.id !in skippedBeats }
                        .sumOf { it.estimatedMinutes }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        DsGhostAction(
                            text = if (paused) "Weiter" else "Pause",
                            onClick = {
                                paused = !paused
                                if (paused) stopAudio()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DsGhostAction(
                            text = "Tipp",
                            onClick = { showHint = !showHint },
                            modifier = Modifier.weight(1f)
                        )
                        DsGhostAction(
                            text = "Skip",
                            onClick = { skipBeat() },
                            modifier = Modifier.weight(1f)
                        )
                        DsPill(text = "≈ $etaMinutes′", mood = DsMood.SECONDARY)
                    }
                    if (showHint) {
                        DsCard {
                            Text(
                                text = "HINWEIS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryAccent
                            )
                            Text(
                                text = activeBeat.controllerReason.ifBlank {
                                    "Konzentriere dich auf die markierte Struktur und produziere dann eigenständig."
                                },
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
                                text = "Der gespeicherte Lernstand wird geladen...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    } else {
                        val reducedMotion = LocalReducedMotion.current
                        Crossfade(
                            targetState = activeBeat,
                            animationSpec = tween(
                                durationMillis = if (reducedMotion) 0 else 420,
                                easing = FastOutSlowInEasing
                            ),
                            label = "beatTransition"
                        ) { beatForRender ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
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
                    // §7.6 Pause: scrim over the (state-preserving) beat; resume returns to it.
                    if (paused) {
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
                                        onClick = { paused = false },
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
        }
    )
}
