package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.C1VisualModulesData
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.components.VisualMemoryCard
import com.example.ui.components.VisualStoryModule
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.paletteForVibe
import com.example.ui.theme.tactilePressScale
import kotlinx.coroutines.launch

/**
 * Visual-First Session Beat - Imprint/Headway Style
 *
 * Replaces text-heavy beats with visual-first learning experiences:
 * - VisualLessonModule beats for grammar concepts
 * - VisualStoryModule beats for situational learning
 * - VisualMemoryCard beats for SRS vocab
 * - All beats share theme-specific visual identity
 * - Minimal text, maximum visual metaphors
 */
@Composable
fun VisualSessionBeat(
    beat: DailySessionBeat,
    controlState: MasterControlState,
    adaptiveProductionEvalState: AdaptiveProductionEvalUiState,
    situationEvalState: SituationEvalUiState,
    spontaneousEvalState: SpontaneousEvalUiState,
    postSessionAdaptation: PostSessionAdaptationSummary? = null,
    onBeatCompleted: (String, String) -> Unit,
    onEvaluateSpontaneous: (PersonalizedExercise, String) -> Unit,
    onResetSpontaneousEval: () -> Unit,
    onRateSrsCard: (C1VocabCard, Int) -> Unit,
    onRecordRepoStep: (String, String) -> Unit,
    onRecordMediaMission: (String, Boolean) -> Unit,
    onSubmitQuizProbe: (com.example.domain.model.C1QuizItem, Int, Long, Boolean) -> Unit,
    onEvaluateSituationReply: (String, String, String, String, C1Pillar) -> Unit,
    onEvaluateAdaptiveProduction: (com.example.data.local.AdaptiveLearningTaskEntity, com.example.domain.model.AdaptiveProductionPrompt, String) -> Unit,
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
    val pillarColor = com.example.ui.components.pillarAccentColor(beat.targetPillar)

    // Visual beat type mapping
    val visualBeatType = resolveVisualBeatType(beat)

    Box(modifier = modifier.fillMaxSize()) {
        // Theme ambient backdrop
        SessionAmbientBackdrop(palette = palette, pillarColor = pillarColor)

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal top bar
            VisualBeatTopBar(
                beat = beat,
                controlState = controlState,
                pillarColor = pillarColor,
                onClose = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onExitToHome() },
                onEngineSettings = onOpenEngineSettings
            )

            // Main visual content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                when (visualBeatType) {
                    VisualBeatType.VISUAL_LESSON -> {
                        renderVisualLessonBeat(beat, pillarColor, onBeatCompleted)
                    }
                    VisualBeatType.VISUAL_STORY -> {
                        renderVisualStoryBeat(beat, pillarColor, onBeatCompleted)
                    }
                    VisualBeatType.VISUAL_MEMORY -> {
                        renderVisualMemoryBeat(beat, pillarColor, onRateSrsCard, onBeatCompleted)
                    }
                    VisualBeatType.VISUAL_PRODUCTION -> {
                        renderVisualProductionBeat(beat, adaptiveProductionEvalState, pillarColor,
                            onEvaluateAdaptiveProduction, onResetAdaptiveProductionEval, onBeatCompleted)
                    }
                    VisualBeatType.VISUAL_SITUATION -> {
                        renderVisualSituationBeat(beat, situationEvalState, pillarColor,
                            onEvaluateSituationReply, onResetSituationEval, onBeatCompleted)
                    }
                    VisualBeatType.VISUAL_MEDIA -> {
                        renderVisualMediaBeat(beat, pillarColor, onRecordMediaMission, onBeatCompleted)
                    }
                    VisualBeatType.VISUAL_TRANSFER -> {
                        renderVisualTransferBeat(beat, pillarColor, onBeatCompleted)
                    }
                }
            }

            // Bottom continue button
            VisualBeatBottomAction(
                beat = beat,
                pillarColor = pillarColor,
                onContinue = { onBeatCompleted(beat.id, "VISUAL_COMPLETE") }
            )
        }
    }
}

// ============================================================
// Visual Beat Type Resolution
// ============================================================

enum class VisualBeatType {
    VISUAL_LESSON,      // Grammar concept lessons
    VISUAL_STORY,       // Situational dialogues
    VISUAL_MEMORY,      // SRS vocab cards
    VISUAL_PRODUCTION,  // Speaking/writing production
    VISUAL_SITUATION,   // Mediation/transfer situations
    VISUAL_MEDIA,       // Native media immersion
    VISUAL_TRANSFER     // Delayed transfer recall
}

fun resolveVisualBeatType(beat: DailySessionBeat): VisualBeatType = when (beat.beatType) {
    DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> VisualBeatType.VISUAL_LESSON
    DailyBeatType.BLIND_LISTENING_SCENE -> VisualBeatType.VISUAL_STORY
    DailyBeatType.SRS_VOCAB_BURST -> VisualBeatType.VISUAL_MEMORY
    DailyBeatType.ADAPTIVE_PRODUCTION -> VisualBeatType.VISUAL_PRODUCTION
    DailyBeatType.DELAYED_TRANSFER -> VisualBeatType.VISUAL_PRODUCTION
    DailyBeatType.LIVE_TACTICAL_TRANSFER -> VisualBeatType.VISUAL_SITUATION
    DailyBeatType.NATIVE_MEDIA_IMMERSION -> VisualBeatType.VISUAL_MEDIA
    DailyBeatType.ADAPTIVE_PROBE_BURST -> VisualBeatType.VISUAL_LESSON
    DailyBeatType.SPONTANEOUS_SPEAKING -> VisualBeatType.VISUAL_PRODUCTION
    else -> VisualBeatType.VISUAL_LESSON
}

// ============================================================
// Top Bar
// ============================================================

@Composable
private fun VisualBeatTopBar(
    beat: DailySessionBeat,
    controlState: MasterControlState,
    pillarColor: Color,
    onClose: () -> Unit,
    onEngineSettings: () -> Unit
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        color = palette.imprintStageSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(44.dp).tactilePressScale()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Sitzung beenden", tint = palette.textPrimary)
                }

                LinearProgressIndicator(
                    progress = { (controlState.minutesToday.toFloat() / controlState.dailyGoalMinutes).coerceIn(0f, 1f) },
                    color = pillarColor,
                    trackColor = palette.elevatedSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                )

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Text(
                        text = "${controlState.minutesToday}' / ${controlState.dailyGoalMinutes}'",
                        style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pillarColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = beat.targetPillar.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = pillarColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = beat.beatType.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                Text("~${beat.estimatedMinutes} min", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }
    }
}

// ============================================================
// Bottom Action
// ============================================================

@Composable
private fun VisualBeatBottomAction(
    beat: DailySessionBeat,
    pillarColor: Color,
    onContinue: () -> Unit
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(64.dp),
        shape = RoundedCornerShape(16.dp),
        color = palette.imprintStageSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.3f))
    ) {
        androidx.compose.material3.Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxSize(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = pillarColor,
                contentColor = contentColorOnAccent(pillarColor)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Weiter zum nächsten Schritt", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

// ============================================================
// Beat Renderers
// ============================================================

@Composable
private fun renderVisualLessonBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onComplete: () -> Unit
) {
    val module = C1VisualModulesData.modules.find { it.pillar == beat.targetPillar }
    if (module == null) return

    // Navigate to full VisualLessonModuleScreen would be ideal
    // For embedded version, show first slide as preview
    val slide = module.slides.firstOrNull()
    slide?.let {
        VisualConceptInfographic(
            diagramType = it.diagramType,
            formulaBefore = it.formulaBefore,
            formulaAfter = it.formulaAfter,
            highlightRule = it.highlightRule,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun renderVisualStoryBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onComplete: () -> Unit
) {
    val exercise = beat.personalizedExercise
    if (exercise == null) return

    val palette = LocalVibePalette.current

    // Use the scene type from exercise or default
    val sceneType = when (exercise.contextTrack) {
        com.example.domain.model.ContextTrack.ENGINEERING -> com.example.ui.components.VisualSceneType.POWERTRAIN_SIGNAL_FLOW
        com.example.domain.model.ContextTrack.COACHING -> com.example.ui.components.VisualSceneType.FUNINO_PITCH_SPLIT
        com.example.domain.model.ContextTrack.SOCIAL -> com.example.ui.components.VisualSceneType.MULTI_SPEAKER_TABLE
        com.example.domain.model.ContextTrack.DAILY_LIFE -> com.example.ui.components.VisualSceneType.RECEIPT_REGISTER_MORPH
        else -> com.example.ui.components.VisualSceneType.RECEIPT_REGISTER_MORPH
    }

    // Determine metaphor type from pillar
    val metaphorType = when (beat.targetPillar) {
        C1Pillar.NOMINALISIERUNG -> com.example.ui.components.VisualMetaphorType.TRANSFORM_FLOW
        C1Pillar.KONJUNKTIV -> com.example.ui.components.VisualMetaphorType.SPECTRUM
        C1Pillar.MODALPARTIKELN -> com.example.ui.components.VisualMetaphorType.MATRIX
        C1Pillar.SATZGEFUEGE -> com.example.ui.components.VisualMetaphorType.PIPELINE
        C1Pillar.RHETORIK -> com.example.ui.components.VisualMetaphorType.PYRAMID
        C1Pillar.NOMEN_VERB -> com.example.ui.components.VisualMetaphorType.NETWORK
    }

    val metaphor = com.example.ui.components.VisualMetaphor(
        type = metaphorType,
        steps = (1..3).map { index ->
            com.example.ui.components.VisualMetaphorStep(
                label = "Schritt $index",
                description = "Visueller Schritt $index von 3 für ${beat.targetPillar.shortLabel}",
                icon = "",
                color = pillarColor
            )
        }
    )

    VisualStoryModule(
        sceneType = sceneType,
        title = exercise.situationDe ?: "Situation",
        visualMetaphor = metaphor,
        keyInsight = exercise.learningObjectiveDe ?: "Kern-Lernziel dieser Situation",
        pillarColor = pillarColor,
        onSceneComplete = onComplete
    )
}

@Composable
private fun renderVisualMemoryBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onRateCard: (C1VocabCard, Int) -> Unit,
    onComplete: () -> Unit
) {
    // For embedded version, show a sample card
    // Full version would navigate to SrsVisualTrainerScreen
    val sampleCards = com.example.data.curriculum.C1VocabAndQuizData.vocabCards
        .filter { it.pillar == beat.targetPillar }
        .take(1)

    sampleCards.forEach { card ->
        VisualMemoryCard(
            card = card,
            pillarColor = pillarColor,
            stabilityDays = 5f, // Sample
            onRate = { rating ->
                onRateCard(card, rating)
                onComplete()
            },
            onSpeak = { /* TTS */ }
        )
    }
}

@Composable
private fun renderVisualProductionBeat(
    beat: DailySessionBeat,
    evalState: AdaptiveProductionEvalUiState,
    pillarColor: Color,
    onEvaluate: (com.example.data.local.AdaptiveLearningTaskEntity, com.example.domain.model.AdaptiveProductionPrompt, String) -> Unit,
    onReset: () -> Unit,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current

    // Visual production prompt
    beat.personalizedExercise?.let { exercise ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Visual prompt card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.5.dp, pillarColor.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                drawCircle(color = pillarColor, radius = cx, center = Offset(cx, cx))
                                drawCircle(color = com.example.ui.theme.contentColorOnAccent(pillarColor), radius = cx * 0.4f, center = Offset(cx, cx))
                            }
                        }
                        Column {
                            Text("FREIE PRODUKTION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                            Text(exercise.situationDe ?: "Sprechen Sie über...", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        }
                    }

                    // Visual speaking cue
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = pillarColor.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("IHR IMPULS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                                Box(modifier = Modifier.width(24.dp).height(2.dp).background(pillarColor.copy(alpha = 0.4f)))
                            }
                            Text(
                                text = exercise.promptDe ?: "Formulieren Sie einen C1-Satz zu dieser Situation.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary
                            )
                        }
                    }

                    // Target structures visual chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Nominalstil", "Konjunktiv II", "Partizipialattribut", "Modalpartikel")
                            .forEach { structure ->
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
                                ) {
                                    Text(
                                        text = structure,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                    }
                }
            }
        }
    }
}

@Composable
private fun renderVisualSituationBeat(
    beat: DailySessionBeat,
    evalState: SituationEvalUiState,
    pillarColor: Color,
    onEvaluate: (String, String, String, String, C1Pillar) -> Unit,
    onReset: () -> Unit,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current

    // Visual mediation funnel
    beat.personalizedExercise?.let { exercise ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Visual mediation funnel card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.5.dp, pillarColor.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("SPRACHMITTLUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    Text(exercise.situationDe ?: "Mediation Situation", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)

                    // Source -> Filter -> Target visual
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VisualMediationBlock("QUELLTEXT", "Fachtext\nauf Deutsch", palette.secondaryAccent)
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = pillarColor, modifier = Modifier.size(24.dp).padding(horizontal = 4.dp))
                        VisualMediationBlock("FILTER", "Kernbotschaft\nextrahieren", pillarColor)
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.tertiaryAccent, modifier = Modifier.size(24.dp).padding(horizontal = 4.dp))
                        VisualMediationBlock("ZIELTEXT", "Für Adressat\nformulieren", palette.tertiaryAccent)
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualMediationBlock(label: String, text: String, color: Color) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.weight(1f).height(80.dp),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.5.dp, color)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
            Spacer(Modifier.height(4.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun renderVisualMediaBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onRecordMission: (String, Boolean) -> Unit,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current

    beat.mediaMission?.let { mission ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Visual media card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.5.dp, pillarColor.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                drawCircle(color = pillarColor, radius = cx, center = Offset(cx, cx))
                                drawCircle(color = com.example.ui.theme.contentColorOnAccent(pillarColor), radius = cx * 0.4f, center = Offset(cx, cx))
                            }
                        }
                        Column {
                            Text("NATIVE MEDIA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                            Text(mission.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        }
                    }

                    Text(mission.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)

                    // Visual progress indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..3).forEach { step ->
                            Surface(
                                modifier = Modifier.weight(1f).height(40.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = if (step == 1) pillarColor else palette.elevatedSurface,
                                border = BorderStroke(1.dp, if (step == 1) pillarColor else palette.borderStroke)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Schritt $step", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (step == 1) com.example.ui.theme.contentColorOnAccent(pillarColor) else palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun renderVisualTransferBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Visual delayed transfer card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = palette.imprintStageBg,
            border = BorderStroke(1.5.dp, pillarColor.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            drawCircle(color = palette.goldAccent, radius = cx, center = Offset(cx, cx))
                            drawCircle(color = com.example.ui.theme.contentColorOnAccent(palette.goldAccent), radius = cx * 0.4f, center = Offset(cx, cx))
                        }
                    }
                    Column {
                        Text("VERZÖGERTER TRANSFER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent)
                        Text("Erinnerung abrufen", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                    }
                }

                Text(
                    "Rufen Sie die Struktur aus der letzten Sitzung ab – ohne Vorlage.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )

                // Visual cue for what to recall
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.goldAccent.copy(alpha = 0.1f),
                    border = BorderStroke(1.5.dp, palette.goldAccent)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("ABRUF-ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent)
                            Box(modifier = Modifier.width(24.dp).height(2.dp).background(palette.goldAccent.copy(alpha = 0.4f)))
                        }
                        Text(
                            beat.personalizedExercise?.promptDe ?? "Wenden Sie das Gelernte in einem neuen Kontext an.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

// ============================================================
// Ambient Backdrop (shared)
// ============================================================

@Composable
private fun SessionAmbientBackdrop(
    palette: com.example.ui.theme.VibePalette,
    pillarColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            pillarColor == Color(0xFFC8102E) -> TrackTelemetryGrid(palette = palette)
            pillarColor == Color(0xFFFF2440) -> DynoGraphBackdrop(palette = palette)
            pillarColor == Color(0xFF2DE6D3) -> EnergyFlowBackdrop(palette = palette)
            pillarColor == Color(0xFFFFD52A) -> PitchZonesBackdrop(palette = palette)
            else -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = Brush.verticalGradient(listOf(palette.canvasBg, palette.canvasBg.copy(alpha = 0.95f), palette.canvasBg)))
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Transparent, palette.canvasBg.copy(alpha = 0.15f), palette.canvasBg.copy(alpha = 0.35f)),
                        center = Offset(size.width / 2f, size.height * 0.3f),
                        radius = size.maxDimension * 0.8f
                    )
                )
        )
    }
}

@Composable
private fun TrackTelemetryGrid(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val strokeWidth = 0.5.dp.toPx()
        val color = palette.heroSecondaryAccent.copy(alpha = 0.06f)
        val gridSpacing = (width / 12).coerceAtLeast(40f)
        for (i in 0..12) {
            val x = i * gridSpacing
            drawLine(color = color, start = Offset(x, 0f), end = Offset(x, height), strokeWidth = strokeWidth)
        }
        for (i in 1..5) {
            val y = height * i / 6f
            drawLine(color = color.copy(alpha = 0.04f), start = Offset(0f, y), end = Offset(width, y), strokeWidth = strokeWidth)
        }
    }
}

@Composable
private fun DynoGraphBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val color = palette.primaryAccent.copy(alpha = 0.05f)
        val secondaryColor = palette.secondaryAccent.copy(alpha = 0.04f)
        val path = Path()
        val steps = 20
        for (i in 0..steps) {
            val x = width * i / steps
            val torqueY = height * (0.7f - 0.3f * kotlin.math.sin(i * 0.6f + 0.5f))
            if (i == 0) path.moveTo(x, torqueY) else path.lineTo(x, torqueY)
        }
        drawPath(path, color, style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun EnergyFlowBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val primaryColor = palette.primaryAccent.copy(alpha = 0.06f)
        val secondaryColor = palette.secondaryAccent.copy(alpha = 0.04f)
        val accentColor = palette.heroSecondaryAccent.copy(alpha = 0.05f)
        for (layer in 0..2) {
            val offset = layer * 80f
            val path = Path()
            val steps = 30
            for (i in 0..steps) {
                val x = width * i / steps
                val amplitude = 40f + layer * 15f
                val y = height * 0.5f + amplitude * kotlin.math.sin(i * 0.4f + offset * 0.01f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val colors = listOf(primaryColor, secondaryColor, accentColor)
            drawPath(path, colors[layer], style = Stroke(1.2.dp.toPx()))
        }
    }
}

@Composable
private fun PitchZonesBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val color = palette.primaryAccent.copy(alpha = 0.04f)
        val accentColor = palette.secondaryAccent.copy(alpha = 0.05f)
        val marginX = width * 0.08f
        val marginY = height * 0.12f
        val pitchWidth = width - 2 * marginX
        val pitchHeight = height - 2 * marginY
        drawCircle(color = color, center = Offset(width / 2f, height / 2f), radius = (pitchWidth * 0.12f).coerceAtMost(60.dp.toPx()), style = Stroke(1.dp.toPx()))
        drawLine(color = color, start = Offset(width / 2f, marginY), end = Offset(width / 2f, height - marginY), strokeWidth = 0.5.dp.toPx())
        val boxWidth = pitchWidth * 0.18f
        val boxHeight = pitchHeight * 0.35f
        val leftBoxX = marginX
        val rightBoxX = width - marginX - boxWidth
        val boxY = (height - boxHeight) / 2f
        val leftPath = Path().apply { moveTo(leftBoxX, boxY); lineTo(leftBoxX + boxWidth, boxY); lineTo(leftBoxX + boxWidth, boxY + boxHeight); lineTo(leftBoxX, boxY + boxHeight); close() }
        drawPath(leftPath, color, style = Stroke(0.8.dp.toPx()))
        val rightPath = Path().apply { moveTo(rightBoxX, boxY); lineTo(rightBoxX + boxWidth, boxY); lineTo(rightBoxX + boxWidth, boxY + boxHeight); lineTo(rightBoxX, boxY + boxHeight); close() }
        drawPath(rightPath, color, style = Stroke(0.8.dp.toPx()))
    }
}