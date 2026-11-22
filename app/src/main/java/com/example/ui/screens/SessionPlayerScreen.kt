package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMonoValue
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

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
    onEvaluateSpontaneous: (PersonalizedExercise, String) -> Unit,
    onResetSpontaneousEval: () -> Unit,
    onRateSrsCard: (C1VocabCard, Int) -> Unit,
    onRecordRepoStep: (String, String) -> Unit,
    onRecordMediaMission: (String, Boolean) -> Unit,
    onSubmitQuizProbe: (C1QuizItem, Int, Long, Boolean) -> Unit,
    onEvaluateSituationReply: (String, String, String, String, C1Pillar) -> Unit,
    onEvaluateAdaptiveProduction: (AdaptiveLearningTaskEntity, AdaptiveProductionPrompt, String) -> Unit,
    onBeginAuthenticStage: (String, String) -> Unit = { _, _ -> },
    onSubmitAuthenticStage: (String, String, String) -> Unit = { _, _, _ -> },
    onResetAuthenticAssessment: () -> Unit = {},
    onEvaluateWriting: (String, String) -> Unit = { _, _ -> },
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
    val startBeat = queue.getOrNull(initialBeatIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0)))
    val completedBeats = remember(queue) { mutableStateListOf<com.example.domain.engine.DailySessionBeat>() }
    var pinnedBeat by remember(queue) { mutableStateOf(startBeat) }
    var stintCompleted by remember(queue) { mutableStateOf(false) }
    var manualLapCounter by remember(queue) { mutableIntStateOf(0) }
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
        if (stintCompleted) {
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

    ThemedSessionWrapper(
        controlState = controlState,
        modifier = modifier,
        content = {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            // Session chrome: exit affordance + live sector progress (design system)
            val progress = if (queue.isEmpty()) 0f else
                completedBeats.size.toFloat().coerceIn(0f, queue.size.toFloat()) / queue.size.toFloat()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                Box(
                    modifier = Modifier
                        .testTag("session_close_btn")
                        .semantics { contentDescription = "Session beenden" }
                        .clip(CircleShape)
                        .clickable {
                            stopAudio()
                            onExitToHome()
                        }
                ) {
                    DsIconChip(
                        icon = AppIcon.CHEVRON_LEFT,
                        mood = DsMood.NEUTRAL,
                        size = 40.dp
                    )
                }
                DsLinearProgress(
                    progress = progress,
                    mood = DsMood.PRIMARY,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("session_progress_bar")
                )
                DsMonoValue(
                    text = "${completedBeats.size}/${queue.size}",
                    color = palette.textSecondary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (stintCompleted) {
                    StintCompletedCard(
                        completedCount = completedBeats.size,
                        totalSectorsCount = queue.size,
                        overallIndexPercent = controlState.overallC1Index.toInt(),
                        cefrLevel = controlState.cefrLevel,
                        hasScoredEvidence = controlState.hasScoredSkillEvidence,
                        adaptationSummary = postSessionAdaptation,
                        onBackToHome = onExitToHome,
                        onNextStint = {
                            manualLapCounter++
                            onAdvanceStintCycle()
                        },
                        onOpenEngine = onOpenEngineSettings
                    )
                } else if (pinnedBeat == null) {
                    DsCard {
                        Text(
                            text = if (queue.isEmpty()) "Für diese Sitzung sind derzeit keine Aufgaben verfügbar." else "Die Sitzung wird vorbereitet...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    DsGhostAction(text = "Zurück", onClick = onExitToHome)
                } else {
                    val activeBeat = pinnedBeat!!
                    VisualSessionBeat(
                        beat = activeBeat,
                        controlState = controlState,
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
                        onEvaluateSpontaneous = onEvaluateSpontaneous,
                        onResetSpontaneousEval = onResetSpontaneousEval,
                        onRateSrsCard = onRateSrsCard,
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
    )
}
