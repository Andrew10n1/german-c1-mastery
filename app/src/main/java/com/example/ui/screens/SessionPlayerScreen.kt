package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.domain.model.C1VocabCard
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.ui.SituationEvalUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.audio.rememberHybridC1AudioController
import com.example.ui.screens.VisualLessonModuleScreen
import com.example.ui.screens.VisualSessionBeat
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.tactilePressScale
import kotlinx.coroutines.launch

/**
 * Dedicated Busuu-Style Individual Full-Screen Session Player:
 * - Hides app bottom navigation so the learner stays immersed in one active exercise at a time.
 * - Top minimal chrome: Close (X), animated continuous progress bar, step counter & active pillar badge.
 * - Seamless transition at the end into the 3-part Post-Session Report:
 *   1) Total Completion, 2) Diagnostic Findings, 3) Controller Decision.
 * - Wrapped by ThemedSessionWrapper for theme-specific visual identity.
 */
@Composable
fun SessionPlayerScreen(
    controlState: MasterControlState,
    initialBeatIndex: Int = 0,
    spontaneousEvalState: SpontaneousEvalUiState,
    situationEvalState: SituationEvalUiState,
    adaptiveProductionEvalState: AdaptiveProductionEvalUiState,
    writingEvalState: WritingEvalUiState = WritingEvalUiState.Idle,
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
    onEvaluateWriting: (String, String) -> Unit = { _, _ -> },
    onSaveWritingSubmission: (String, String, String, String?, com.example.domain.model.WritingDiagnosticResult) -> Unit = { _, _, _, _, _ -> },
    onResetAdaptiveProductionEval: () -> Unit,
    onResetSituationEval: () -> Unit,
    onConcludeStint: (Int, Long, Int) -> Unit,
    onAdvanceStintCycle: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onExitToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val queue = controlState.dailySessionQueue

    val cmd = controlState.commanderConfig
    val trackResetToken = if (controlState.isAutoRotateTrack) "AUTO" else controlState.selectedContextTrack.id
    val stintResetKey = "${controlState.dailyGoalMinutes}_${trackResetToken}_${cmd.commanderEnabled}_${cmd.pinnedFocusPillar?.id}_${cmd.enabledBeatTypes.size}_${cmd.difficultyOffset}"
    var manualLapCounter by remember { mutableIntStateOf(0) }
    val sessionKey = "${stintResetKey}_${manualLapCounter}_$initialBeatIndex"
    val sessionStartedAtMs = remember(sessionKey) { System.currentTimeMillis() }

    val startBeat = queue.getOrNull(initialBeatIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0)))
    // Starting at a later beat is a navigation choice, not evidence of completed work.
    val completedBeats = remember(sessionKey) { mutableStateListOf<DailySessionBeat>() }
    var pinnedBeat by remember(sessionKey) { mutableStateOf<DailySessionBeat?>(startBeat) }
    var stintCompleted by remember(sessionKey) { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()

    val audioController = rememberHybridC1AudioController()
    val liveVoiceController = rememberGeminiLiveVoiceController()
    var fastNaturalRate by remember { mutableStateOf(true) }

    fun speakGerman(text: String, rateOverride: Float? = null) {
        val adaptedFast = pinnedBeat?.adaptation?.recommendedAudioRate?.coerceAtLeast(1.12f) ?: 1.15f
        val rate = rateOverride ?: if (fastNaturalRate) adaptedFast else 0.96f
        audioController.speakPhrase(text, rate)
    }

    fun stopAudio() {
        audioController.stop()
        liveVoiceController.stopSession()
    }

    DisposableEffect(Unit) {
        onDispose {
            audioController.stop()
            liveVoiceController.stopSession()
        }
    )

    BackHandler {
        stopAudio()
        if (stintCompleted) {
            onAdvanceStintCycle()
        }
        onExitToHome()
    }

    LaunchedEffect(sessionKey, queue.size) {
        if (pinnedBeat == null && queue.isNotEmpty() && !stintCompleted) {
            pinnedBeat = queue.getOrNull(initialBeatIndex.coerceIn(0, queue.lastIndex)) ?: queue.first()
        }
    }

    LaunchedEffect(pinnedBeat?.id) {
        scrollState.scrollTo(0)
        val recRate = pinnedBeat?.adaptation?.recommendedAudioRate
        if (recRate != null) {
            fastNaturalRate = recRate >= 1.08f
        }
    }

    LaunchedEffect(stintCompleted, sessionKey) {
        if (stintCompleted && postSessionAdaptation == null) {
            onConcludeStint(
                completedBeats.size,
                sessionStartedAtMs,
                controlState.dailyGoalMinutes
            }
        }
    }

    val targetTotalSectors = queue.size.coerceAtLeast(1)
    val currentDisplayIndex = completedBeats.size.coerceAtMost(targetTotalSectors - 1)

    fun advanceToNextSector() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        stopAudio()
        onResetSpontaneousEval()
        onResetSituationEval()
        onResetAdaptiveProductionEval()
        pinnedBeat?.let { finished ->
            if (completedBeats.none { it.id == finished.id }) {
                completedBeats.add(finished)
            }
        }
        if (completedBeats.size >= targetTotalSectors) {
            stintCompleted = true
            pinnedBeat = null
        } else {
            val doneIds = completedBeats.map { it.id }.toSet()
            val doneTypes = completedBeats.map { it.beatType }.toSet()
            val nextDynamicPick = queue.firstOrNull { it.id !in doneIds && it.beatType !in doneTypes }
                ?: queue.firstOrNull { it.id !in doneIds }
            if (nextDynamicPick != null) {
                pinnedBeat = nextDynamicPick
            } else {
                stintCompleted = true
                pinnedBeat = null
            }
        }
    }

    val rawProgress = if (stintCompleted) {
        1f
    } else {
        (completedBeats.size.toFloat() / targetTotalSectors.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "sessionLinearProgress"
    )

    // Wrap with theme-specific session wrapper
    ThemedSessionWrapper(controlState = controlState, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
        ) {
            // MINIMAL BUSUU-STYLE TOP LESSON BAR (overlay on top of theme backdrop)
            LuxuryGlassSurface(
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                elevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                stopAudio()
                                if (stintCompleted) {
                                    onAdvanceStintCycle()
                                }
                                onExitToHome()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("session_close_btn")
                                .tactilePressScale()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Session beenden",
                                tint = palette.textPrimary
                            }
                        }

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = if (stintCompleted) palette.tertiaryAccent else palette.primaryAccent,
                            trackColor = palette.elevatedSurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .testTag("session_progress_bar")
                        )

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.elevatedSurface,
                            border = BorderStroke(1.dp, palette.borderStroke)
                        ) {
                            Text(
                                text = if (stintCompleted) "Fertig" else "${currentDisplayIndex + 1}/$targetTotalSectors",
                                style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                                color = if (stintCompleted) palette.tertiaryAccent else palette.primaryAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        }
                    }
                }

                    val activeBeat = pinnedBeat
                    if (!stintCompleted && activeBeat != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.primaryAccent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = activeBeat.beatType.shortSectorLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryAccent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = activeBeat.targetPillar.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeBeat.adaptation?.let { spec ->
                                    val cleanBadge = spec.adaptationBadge.removePrefix("AUTO-MOD: ")
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.secondaryAccent.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Bolt,
                                                contentDescription = null,
                                                tint = palette.secondaryAccent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = cleanBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.secondaryAccent,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "~${activeBeat.estimatedMinutes}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // FOCUSED SESSION SCROLL BODY
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val activeBeat = pinnedBeat
                if (stintCompleted) {
                    StintCompletedCard(
                        completedCount = completedBeats.size,
                        totalSectorsCount = targetTotalSectors,
                        overallIndexPercent = controlState.overallC1Index.toInt(),
                        cefrLevel = controlState.cefrLevel,
                        hasScoredEvidence = controlState.hasScoredSkillEvidence,
                        adaptationSummary = postSessionAdaptation,
                        onBackToHome = {
                            stopAudio()
                            onAdvanceStintCycle()
                            onExitToHome()
                        },
                        onNextStint = {
                            stopAudio()
                            onAdvanceStintCycle()
                            manualLapCounter++
                        },
                        onOpenEngine = {
                            stopAudio()
                            if (stintCompleted) {
                                onAdvanceStintCycle()
                            }
                            onOpenEngineSettings()
                        }
                    )
                } else if (queue.isEmpty() || activeBeat == null) {
                    Text(
                        text = if (queue.isEmpty()) "Für diese Sitzung sind derzeit keine Aufgaben verfügbar." else "Die Sitzung wird vorbereitet …",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary
                    )
                    OutlinedButton(onClick = { stopAudio(); onExitToHome() }) { Text("Zurück") }
                } else {
                    // VISUAL-FIRST SESSION BEAT - Imprint/Headway Style
                    VisualSessionBeat(
                        beat = activeBeat,
                        controlState = controlState,
                        adaptiveProductionEvalState = adaptiveProductionEvalState,
                        writingEvalState = writingEvalState,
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
                        onEvaluateWriting = onEvaluateWriting,
                        onSaveWritingSubmission = onSaveWritingSubmission,
                        onResetAdaptiveProductionEval = onResetAdaptiveProductionEval,
                        onResetSituationEval = onResetSituationEval,
                        onConcludeStint = onConcludeStint,
                        onAdvanceStintCycle = onAdvanceStintCycle,
                        onOpenEngineSettings = onOpenEngineSettings,
                        onExitToHome = onExitToHome
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    )
}