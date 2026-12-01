package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.VisualSupportKind
import com.example.domain.engine.AuthenticListeningMission
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionActivityDurationEstimator
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1Pillar
import com.example.domain.model.asReadingPassage
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ListeningEpisodeInfo
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediaQuizQuestion
import com.example.domain.model.shuffledOptions
import com.example.domain.engine.PilotSessionRetention
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.vocabulary.ReadingHighlights
import com.example.domain.model.VisualLessonModule
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.AuthenticAssessmentUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.WordLookupUiState
import com.example.audio.HybridC1AudioController
import com.example.audio.DialogueTtsController
import com.example.audio.speedLabel
import com.example.audio.PodcastEpisodeItem
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.components.PublisherMediaPage
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordMeaningSheet
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.components.VisualMediationFunnelCard
import com.example.ui.components.VisualMemoryCard
import com.example.ui.components.VisualConceptInfographic
import com.example.domain.model.VisualDiagramType
import com.example.ui.components.VisualStoryModule
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsShape
import com.example.ui.ds.SceneStageBackdrop
import com.example.domain.model.ContextTrack
import com.example.ui.components.InteractiveExercise
import com.example.ui.components.LessonSummaryVisual
import com.example.ui.components.ReadingContext
import com.example.ui.components.SentenceBuilder
import com.example.ui.components.UnitVisualLearningExperience
import com.example.ui.components.visuallearning.ArgumentMap
import com.example.ui.components.visuallearning.CollocationPartnerChoice
import com.example.ui.components.visuallearning.CollocationWeb
import com.example.ui.components.visuallearning.DiscussionMapCard
import com.example.ui.components.visuallearning.GrammarVisualChoice
import com.example.ui.components.visuallearning.KonnektorenArgumentMap
import com.example.ui.components.visuallearning.ListeningSupportCard
import com.example.ui.components.visuallearning.MascotTyping
import com.example.ui.components.visuallearning.SemanticMap
import com.example.ui.components.visuallearning.SpeakingScaffoldCard
import com.example.ui.components.visuallearning.TextStructure
import com.example.ui.components.visuallearning.WordFormation
import com.example.ui.components.visuallearning.WritingAnnotatedDraft
import com.example.ui.components.visuallearning.WritingStructureCard
import com.example.ui.components.visuallearning.argumentMapForPassage
import com.example.ui.components.visuallearning.centreWordFor
import com.example.ui.components.visuallearning.collocationPartnerTaskFor
import com.example.ui.components.visuallearning.collocationWebFor
import com.example.ui.components.visuallearning.discussionMapFromTopic
import com.example.ui.components.visuallearning.enrichTextStructure
import com.example.ui.components.visuallearning.firstSplittableToken
import com.example.ui.components.visuallearning.listeningSupportFromMission
import com.example.ui.components.visuallearning.paragraphsFromText
import com.example.ui.components.visuallearning.parseSynonymAntonymBank
import com.example.ui.components.visuallearning.selectGrammarVisual
import com.example.ui.components.visuallearning.semanticMapFor
import com.example.ui.components.visuallearning.speakingScaffoldFromExercise
import com.example.ui.components.visuallearning.speakingScaffoldFromPrompt
import com.example.ui.components.visuallearning.wordFormationFor
import com.example.ui.components.visuallearning.writingStructureFromProductionPrompt
import com.example.ui.components.visuallearning.writingStructureFromPrompt
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSkeletonLine
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.DsReadingBodyCompact
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.tactilePressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.settings.DraftPrefs
import com.example.data.settings.draftsDataStore
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.aspectRatio
import com.example.ui.components.TopicImageWithCredit
import com.example.ui.components.SourceGenreVisualCard
import com.example.ui.components.sourceGenreFor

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
    writingEvalState: WritingEvalUiState = WritingEvalUiState.Idle,
    authenticAssessmentState: AuthenticAssessmentUiState = AuthenticAssessmentUiState.Idle,
    wordLookupState: WordLookupUiState = WordLookupUiState.Idle,
    onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    audioController: HybridC1AudioController? = null,
    situationEvalState: SituationEvalUiState,
    spontaneousEvalState: SpontaneousEvalUiState,
    postSessionAdaptation: PostSessionAdaptationSummary? = null,
    onBeatCompleted: (String, String) -> Unit,
    onRecordReadingResult: (String, C1Pillar, Map<Int, Boolean>, Int) -> Unit = { _, _, _, _ -> },
    onSubmitAuthenticStage: (String, String, String) -> Unit = { _, _, _ -> },
    onEvaluateSpontaneous: (PersonalizedExercise, String) -> Unit,
    onResetSpontaneousEval: () -> Unit,
    onRateSrsCard: (C1VocabCard, Int) -> Unit,
    onAssessVocabulary: (C1VocabCard, String, String, (Result<com.example.domain.model.AdaptiveProductionAssessment>) -> Unit) -> Unit = { _, _, _, done ->
        done(Result.failure(IllegalStateException("Bewertung ist hier nicht verfügbar.")))
    },
    onRecordRepoStep: (String, String) -> Unit,
    pilotInitialStage: Int? = null,
    pilotResumeStage: Int? = null,
    onPilotStageAdvanced: (String, Int) -> Unit = { _, _ -> },
    onPilotMediaQuizResult: (String, String, Map<Int, Boolean>, Int) -> Unit = { _, _, _, _ -> },
    onPilotPuzzleFirstWrong: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onPilotPuzzleSolved: (String) -> Unit = {},
    onPilotRecallFirstChoice: (String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onPilotContextFirstChoice: (String, String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSlideCheckpoint: (C1Pillar, Int, Boolean) -> Unit = { _, _, _ -> },
    onRecordMediaMission: (String, Boolean) -> Unit,
    onSubmitQuizProbe: (com.example.domain.model.C1QuizItem, Int, Long, Boolean) -> Unit,
    onEvaluateSituationReply: (String, String, String, String, C1Pillar) -> Unit,
    onEvaluateAdaptiveProduction: (com.example.data.local.AdaptiveLearningTaskEntity, com.example.domain.model.AdaptiveProductionPrompt, String) -> Unit,
    onEvaluateWriting: (String, String, Boolean, String?) -> Unit = { _, _, _, _ -> },
    onSaveWritingSubmission: (String, String, String, String?, com.example.domain.model.WritingDiagnosticResult) -> Unit = { _, _, _, _, _ -> },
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
    val haptic = LocalHapticFeedback.current
    val queue = controlState.dailySessionQueue
    // One signal accent: amber. Pillar identity lives in label + icon, not hue.
    val pillarColor = palette.primaryAccent

    // Visual beat type mapping
    val visualBeatType = resolveVisualBeatType(beat)

    Box(modifier = modifier.fillMaxSize()) {
        // Theme ambient backdrop
        SessionAmbientBackdrop(palette = palette, pillarColor = pillarColor)
        // Focus Stage scene stage (item 1): full-bleed key art for this beat's
        // scene type, drifting slowly behind the content, scrimmed for readability.
        val stageSceneType = beat.personalizedExercise?.visualSceneType
        if (stageSceneType != null) {
            SceneStageBackdrop(
                sceneType = stageSceneType,
                modifier = Modifier.fillMaxSize()
            )
        }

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
                    // §5 keyboard adaptation (30 Nov 2026, Instinct): the
                    // writing editor in production beats sat under the IME;
                    // imePadding keeps the field above the keyboard.
                    .imePadding()
                    .padding(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                val isAuthenticStage = beat.authenticLessonStageId != null &&
                    beat.authenticListeningMission == null && beat.readingPassage == null
                val gatePass = beatHasRenderableContent(
                    beat,
                    moduleAvailable = beat.offersCurriculumModule && controlState.orderedModules.any { it.module.pillar == beat.targetPillar }
                )
                if (isAuthenticStage) {
                    // Persisted lesson stages render self-contained from their
                    // prompts — never via mission/exercise-dependent renderers.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
                    ) {
                        beat.adaptiveProductionPrompts.forEach { prompt ->
                            AdaptiveProductionPracticeCard(
                                prompt = prompt,
                                pillar = beat.targetPillar,
                                pillarColor = pillarColor,
                                anchorImageUrl = beat.anchorImageUrl,
                                anchorImageCreditDe = beat.anchorImageCreditDe,
                                badge = beat.adaptation?.adaptationBadge,
                                expandContextInitially = beat.sessionPhase in setOf(
                                    com.example.domain.engine.SessionPhase.INPUT,
                                    com.example.domain.engine.SessionPhase.LANGUAGE,
                                    com.example.domain.engine.SessionPhase.REFINE
                                ),
                                onOpenArticle = prompt.sourceResourceId?.let { id ->
                                    { onOpenLessonArticle(id) }
                                }
                            )
                            // Visual support stamped by the generator: the
                            // speaking scaffold / argument map for this stage's
                            // prompt. Structure only — no chatbot, no model answer.
                            if (beat.visualSupport == VisualSupportKind.SPEAKING_SCAFFOLD &&
                                prompt.skill == com.example.domain.model.C1SkillDomain.SPEAKING
                            ) {
                                SpeakingScaffoldCard(data = speakingScaffoldFromPrompt(prompt))
                            }
                            if (beat.visualSupport == VisualSupportKind.ARGUMENT_MAP &&
                                prompt.skill == com.example.domain.model.C1SkillDomain.WRITING
                            ) {
                                WritingStructureCard(data = writingStructureFromProductionPrompt(prompt))
                            }
                        }
                    }
                } else if (!gatePass) {
                    // Fresh install / cold start: the queue holds beats whose
                    // payloads are not loaded yet. Honest state, never blank.
                    VisualBeatEmptyCard(beat = beat, pillarColor = pillarColor)
                } else when (visualBeatType) {
                    VisualBeatType.VISUAL_LESSON -> {
                        // Saved-word-only slices carry placeholder pillar taxonomy; they
                        // must not resolve that pillar's curriculum module.
                        val module = if (beat.offersCurriculumModule) {
                            // Prefer the module from orderedModules (rotation-aware), then
                            // fall back to rotating through ALL modules for the pillar so
                            // mod_relativsatz / mod_passiv are not permanently shadowed.
                            controlState.orderedModules
                                .firstOrNull { it.module.pillar == beat.targetPillar }
                                ?.module
                                ?: C1CurriculumRepository.getInstance(androidx.compose.ui.platform.LocalContext.current.applicationContext)
                                    .getModulesForPillar(beat.targetPillar)
                                    .getOrNull(Math.abs(beat.id.hashCode()) % C1CurriculumRepository.getInstance(androidx.compose.ui.platform.LocalContext.current.applicationContext).getModulesForPillar(beat.targetPillar).size)
                        } else {
                            null
                        }
                        renderVisualLessonBeat(beat, module, pillarColor, onWordTapped, onRecordReadingResult, audioController, onRecordRepoStep, pilotInitialStage, pilotResumeStage, onPilotStageAdvanced, onPilotMediaQuizResult, onPilotPuzzleFirstWrong, onPilotPuzzleSolved, onPilotRecallFirstChoice, onPilotContextFirstChoice, onSlideCheckpoint) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                    VisualBeatType.VISUAL_STORY -> {
                        renderVisualStoryBeat(beat, pillarColor) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                    VisualBeatType.VISUAL_MEMORY -> {
                        renderVisualMemoryBeat(
                            beat, pillarColor, onRateSrsCard, audioController,
                            onAssessVocabulary,
                            allCards = C1CurriculumRepository.getInstance(
                                androidx.compose.ui.platform.LocalContext.current.applicationContext
                            ).getAllVocabCards()
                        ) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                    VisualBeatType.VISUAL_PRODUCTION -> {
                        renderVisualProductionBeat(
                            beat = beat,
                            evalState = adaptiveProductionEvalState,
                            pillarColor = pillarColor,
                            onEvaluate = onEvaluateAdaptiveProduction,
                            onReset = onResetAdaptiveProductionEval,
                            onComplete = { onBeatCompleted(beat.id, beat.beatType.name) },
                            writingEvalState = writingEvalState,
                            onEvaluateWriting = onEvaluateWriting,
                            onSaveWritingSubmission = onSaveWritingSubmission
                        )
                    }
                    VisualBeatType.VISUAL_SITUATION -> {
                        renderVisualSituationBeat(beat, situationEvalState, pillarColor,
                            onEvaluateSituationReply, onResetSituationEval) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                    VisualBeatType.VISUAL_MEDIA -> {
                        renderVisualMediaBeat(beat, pillarColor, onRecordMediaMission, onWordTapped, audioController, controlState.savedVocabularyWords) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                    VisualBeatType.VISUAL_TRANSFER -> {
                        renderVisualTransferBeat(beat, pillarColor) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                }

                // Authentic lesson stage: response + assessed advancement.
                // Advancement happens ONLY on assessment success — never via
                // the generic continue below.
                if (beat.authenticLessonId != null && beat.authenticLessonStageId != null) {
                    AuthenticStageResponseCard(
                        beat = beat,
                        assessmentState = authenticAssessmentState,
                        pillarColor = pillarColor,
                        onSubmit = { response ->
                            onSubmitAuthenticStage(
                                beat.authenticLessonId!!,
                                beat.authenticLessonStageId!!,
                                response
                            )
                        },
                        onAdvance = { onBeatCompleted(beat.id, beat.beatType.name) }
                    )
                }
            }

            // Tap-a-word gloss sheet (reader + transcript surfaces)
            WordMeaningSheet(
                state = wordLookupState,
                onSave = onSaveTappedWord,
                onDismiss = onDismissWordSheet
            )

            // Bottom continue button — hidden for authentic lesson stages;
            // their completion belongs to the assessed response only.
            val authenticStagePassed =
                (authenticAssessmentState as? AuthenticAssessmentUiState.Success)
                    ?.takeIf { it.stageId == beat.authenticLessonStageId } != null
            if (beat.authenticLessonStageId == null || authenticStagePassed) {
                VisualBeatBottomAction(
                    beat = beat,
                    pillarColor = pillarColor,
                    onContinue = { onBeatCompleted(beat.id, "VISUAL_COMPLETE") }
                )
            }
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
    DailyBeatType.DELAYED_TRANSFER -> VisualBeatType.VISUAL_TRANSFER
    DailyBeatType.LIVE_TACTICAL_TRANSFER -> VisualBeatType.VISUAL_SITUATION
    DailyBeatType.NATIVE_MEDIA_IMMERSION -> VisualBeatType.VISUAL_MEDIA
    DailyBeatType.ADAPTIVE_PROBE_BURST -> VisualBeatType.VISUAL_LESSON
    DailyBeatType.SPONTANEOUS_SPEAKING -> VisualBeatType.VISUAL_PRODUCTION
    else -> VisualBeatType.VISUAL_LESSON
}

/**
 * Content gate: does this beat have anything renderable? Fresh installs and
 * cold starts can queue beats whose payloads are not loaded yet; without this
 * gate the session renders chrome over a blank body. A beat that fails the
 * gate gets an honest unavailable state, never empty space.
 */
internal fun beatHasRenderableContent(beat: DailySessionBeat, moduleAvailable: Boolean): Boolean =
    when (resolveVisualBeatType(beat)) {
        VisualBeatType.VISUAL_LESSON -> beat.readingPassage != null || beat.repoUnit != null || moduleAvailable
        VisualBeatType.VISUAL_STORY -> beat.personalizedExercise != null
        VisualBeatType.VISUAL_MEMORY -> beat.srsCards.isNotEmpty()
        VisualBeatType.VISUAL_PRODUCTION ->
            beat.writingPrompt != null || beat.personalizedExercise != null ||
                beat.adaptiveProductionPrompts.isNotEmpty()
        VisualBeatType.VISUAL_SITUATION ->
            beat.personalizedExercise != null || beat.mediationScenario != null || beat.adaptiveProductionPrompts.isNotEmpty()
        VisualBeatType.VISUAL_MEDIA -> beat.authenticListeningMission != null || beat.mediaMission != null
        VisualBeatType.VISUAL_TRANSFER -> true
    }

private fun iconForEmptyBeat(beat: DailySessionBeat): AppIcon = when (resolveVisualBeatType(beat)) {
    VisualBeatType.VISUAL_LESSON -> AppIcon.READING
    VisualBeatType.VISUAL_STORY -> AppIcon.CONVERSATION
    VisualBeatType.VISUAL_MEMORY -> AppIcon.SRS
    VisualBeatType.VISUAL_PRODUCTION -> AppIcon.WRITING
    VisualBeatType.VISUAL_SITUATION -> AppIcon.CONVERSATION
    VisualBeatType.VISUAL_MEDIA -> AppIcon.LISTENING
    VisualBeatType.VISUAL_TRANSFER -> AppIcon.TRANSFER
}

@Composable
private fun VisualBeatEmptyCard(beat: DailySessionBeat, pillarColor: Color) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
        shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.5.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier.padding(DsSpace.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            DsIconChip(
                icon = iconForEmptyBeat(beat),
                mood = pillarMood(beat.targetPillar),
                size = 56.dp
            )
            Text(
                text = "Dieser Schritt ist noch nicht bereit",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.imprintStageText,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Die Inhalte laden noch oder sind gerade nicht verfügbar. Tippe auf Weiter — deine Session läuft normal weiter.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Map a learning pillar to the nearest ds mood for accent-driven chrome. */
private fun pillarMood(pillar: C1Pillar): DsMood = DsMood.PRIMARY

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
        shape = RoundedCornerShape(bottomStart = palette.visualStyle.stageRadiusDp.dp, bottomEnd = palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.md, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                // Compact 36dp visual, full 48dp hit area (accessibility minimum).
                // 26 Nov 2026 (Instinct): labelled button semantics for the back target.
                Box(
                    modifier = Modifier
                        .testTag("session_close_btn")
                        .size(48.dp)
                        .semantics {
                            contentDescription = "Zurück"
                            role = Role.Button
                        }
                        .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    DsIconChip(
                        icon = AppIcon.CHEVRON_LEFT,
                        mood = DsMood.NEUTRAL,
                        size = 36.dp
                    )
                }

                DsLinearProgress(
                    // N-A-10: a goal of 0 made this NaN (0/0), and a NaN
                    // progress is not drawable; treat "no goal" as 0 %.
                    progress = if (controlState.dailyGoalMinutes <= 0) 0f else
                        (controlState.minutesToday.toFloat() / controlState.dailyGoalMinutes).coerceIn(0f, 1f),
                    mood = pillarMood(beat.targetPillar),
                    modifier = Modifier.weight(1f).testTag("session_progress_bar")
                )

                Surface(
                    shape = DsShape.pill,
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Text(
                        text = "Tag ${controlState.minutesToday}' / ${controlState.dailyGoalMinutes}'",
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
                    DsPill(
                        text = beat.targetPillar.shortLabel,
                        mood = pillarMood(beat.targetPillar)
                    )
                    Text(
                        text = beat.beatType.shortSectorLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                val playableSeconds = SessionActivityDurationEstimator.totalSeconds(controlState.dailySessionQueue)
                val playableMinutes = SessionActivityDurationEstimator.ceilMinutes(playableSeconds)
                val phaseCount = controlState.dailySessionQueue.mapNotNull { it.sessionPhase }.distinct().size
                val phaseLabel = if (phaseCount > 0) "$phaseCount/7 Phasen · " else ""
                val estimateLabel = when {
                    playableSeconds <= 0 -> "Keine verfügbare Aktivität"
                    playableSeconds < controlState.dailyGoalMinutes * 60 ->
                        phaseLabel + "verfügbar ~${playableMinutes} min · Ziel ${controlState.dailyGoalMinutes} min"
                    else -> phaseLabel + "Aktivität ~${beat.estimatedMinutes} min · Session ~${playableMinutes} min"
                }
                Text(estimateLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.screenX, vertical = DsSpace.md)
    ) {
        DsGlowButton(
            text = "Weiter zum nächsten Schritt",
            onClick = onContinue,
            mood = pillarMood(beat.targetPillar)
        )
    }
}

// ============================================================
// Beat Renderers
// ============================================================

/**
 * Builds the hosted grammar visual for a lesson beat, or null when no
 * honest mapping exists (see `selectGrammarVisual` in
 * `GrammarVisualSelection.kt` — the deck renders the slide's own
 * `ConceptVisual` when this is null). `lessonModule` is reserved for
 * slide-aware selection; no slide carries structured grammar data today,
 * so selection uses beat data only. The pilot stage-0 path is
 * deliberately untouched: a `GRAMMAR_DIAGRAM` beat at stage 0 renders
 * the unit deck + clause puzzle and never reaches the deck.
 */
@Composable
private fun grammarVisualForBeat(
    beat: DailySessionBeat,
    lessonModule: VisualLessonModule?
): @Composable (() -> Unit)? {
    val choice = remember(beat.id, beat.visualSupport) { selectGrammarVisual(beat) } ?: return null
    return when (choice) {
        is GrammarVisualChoice.Konnektoren -> ({ KonnektorenArgumentMap(model = choice.model) })
    }
}

@Composable
internal fun renderVisualLessonBeat(
    beat: DailySessionBeat,
    module: VisualLessonModule?,
    pillarColor: Color,
    onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    onRecordReadingResult: (String, C1Pillar, Map<Int, Boolean>, Int) -> Unit = { _, _, _, _ -> },
    audioController: HybridC1AudioController? = null,
    onRecordRepoStep: (String, String) -> Unit = { _, _ -> },
    pilotInitialStage: Int? = null,
    pilotResumeStage: Int? = null,
    onPilotStageAdvanced: (String, Int) -> Unit = { _, _ -> },
    onPilotMediaQuizResult: (String, String, Map<Int, Boolean>, Int) -> Unit = { _, _, _, _ -> },
    onPilotPuzzleFirstWrong: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onPilotPuzzleSolved: (String) -> Unit = {},
    onPilotRecallFirstChoice: (String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onPilotContextFirstChoice: (String, String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSlideCheckpoint: (C1Pillar, Int, Boolean) -> Unit = { _, _, _ -> },
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current
    val unit = beat.repoUnit?.unit
    val unitDeck = unit?.visualDeck
    // Pilot session engine: one unit, one subject, staged flow
    // 0 visual deck+puzzle -> 1 vocab -> 2 listening -> 3 video -> 4 reading -> 5 recall.
    // Resume: a persisted checkpoint restarts the flow at the highest stage REACHED.
    // A finished flow (6) re-opens at recall so the learner can re-finish - it never
    // auto-completes and never skips into a stage beyond recall.
    var pilotStage by remember(beat.id) {
        mutableIntStateOf(
            SessionPlayerTransitions.resolvePilotStage(
                pilotInitialStage = pilotInitialStage,
                pilotResumeStage = pilotResumeStage,
                hasVisualDeck = unit?.visualDeck != null
            )
        )
    }
    fun advanceTo(stage: Int) {
        pilotStage = stage
        unit?.id?.let { onPilotStageAdvanced(it, stage) }
    }
    // (Bug scan A-14 remainder, 29 Nov 2026.) The primitive in-beat states
    // that are safe to keep across rotation/process death are
    // rememberSaveable now (puzzle flags, recall text, passage navigation,
    // deck index, stage response, probe selection, mission phase); the recall
    // text pairs with pilotStage, which already resumes from a persisted
    // checkpoint. Deliberately NOT converted: the writing drafts (a
    // LaunchedEffect resets them per prompt, which would wipe a restored
    // value), and the maps/results (not saveable without a Saver).
    var showPuzzle by rememberSaveable(beat.id) { mutableStateOf(false) }
    var puzzleSolved by rememberSaveable(beat.id) { mutableStateOf(false) }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    fun hostOf(url: String) = url.substringAfter("://").substringBefore('/')
    // A unit lesson opens with the unit's OWN visual deck (same objective as its reading and check).
    if (unitDeck != null && pilotStage == 0) {
        @Composable
        fun pilotStageDeckPuzzle() {
        Column(Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md).testTag("unit_visual_deck"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            if (!showPuzzle) {
                UnitVisualLearningExperience(
                    deck = unitDeck,
                    activeContextTrack = unit.subjectTrack ?: ContextTrack.GENERAL,
                    accent = pillarColor,
                    onSpeakLine = { line -> audioController?.speakPhrase(line) },
                    onVisualStoryCompleted = { onRecordRepoStep(unit.id, "VISUAL") },
                    onRecallCompleted = {},
                    onRecallFirstChoice = { selectedIndex, isCorrect ->
                        unit?.id?.let { unitId ->
                            val check = unitDeck.microCheck
                            onPilotRecallFirstChoice(
                                unitId,
                                beat.targetPillar.id,
                                check.prompt,
                                check.options.getOrElse(selectedIndex) { "Unbekannte Option" },
                                check.options.getOrElse(check.correctIndex) { "" },
                                check.explanation,
                                isCorrect
                            )
                        }
                    },
                    onProceedToPractice = { showPuzzle = true },
                    onContextFirstChoice = { chosen, correct, scene, hint, isCorrect ->
                        unit?.id?.let { unitId ->
                            onPilotContextFirstChoice(
                                unitId,
                                (unit.subjectTrack ?: ContextTrack.GENERAL).id,
                                beat.targetPillar.id,
                                chosen,
                                correct,
                                scene,
                                hint,
                                isCorrect
                            )
                        }
                    }
                )
            } else {
                SentenceBuilder(
                    puzzle = unitDeck.clausePuzzle,
                    onSolved = {
                        puzzleSolved = true
                        onRecordRepoStep(unit.id, "PUZZLE")
                        onPilotPuzzleSolved(unit.id)
                    },
                    onFirstWrongCheck = { submitted ->
                        onPilotPuzzleFirstWrong(
                            unit.id,
                            beat.targetPillar.id,
                            submitted.joinToString(" "),
                            unitDeck.clausePuzzle.targetOrder.joinToString(" "),
                            unitDeck.clausePuzzle.syntaxRule
                        )
                    }
                )
                DsGlowButton(text = "Weiter zum Wortschatz", onClick = { advanceTo(1) }, mood = pillarMood(beat.targetPillar))
                DsGhostAction(text = "Zurück zur Erklärung", onClick = { showPuzzle = false }, background = palette.elevatedSurface)
            }
        }
        }
        pilotStageDeckPuzzle()
        return
    }
    if (unit != null && pilotStage == 1) {
        @Composable
        fun pilotStageVocab() {
        Column(Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md).testTag("pilot_vocab_step"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            DsCard {
                Text("SCHRITT 2/6 · WORTSCHATZ ZU „${unit.title.uppercase()}“", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                unit.content.expressions.forEach { expr ->
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                        color = palette.elevatedSurface,
                        border = BorderStroke(1.dp, palette.borderStroke),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp)).clickable { audioController?.speakPhrase(expr.substringBefore(" – ")) }
                    ) {
                        Text(expr, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.padding(horizontal = DsSpace.md, vertical = 10.dp))
                    }
                }
                val podcastTerms = unit.listeningEpisode?.keyTerms.orEmpty()
                if (podcastTerms.isNotEmpty()) {
                    Text("AUS DEM PODCAST (SCHRITT 3)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    podcastTerms.forEach { term ->
                        Surface(
                            shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.borderStroke),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp)).clickable { audioController?.speakPhrase(term) }
                        ) {
                            Text(term, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.padding(horizontal = DsSpace.md, vertical = 10.dp))
                        }
                    }
                }
                val videoTerms = unit.video?.keyTerms.orEmpty()
                if (videoTerms.isNotEmpty()) {
                    Text("AUS DEM VIDEO (SCHRITT 4)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    videoTerms.forEach { term ->
                        Surface(
                            shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.borderStroke),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp)).clickable { audioController?.speakPhrase(term) }
                        ) {
                            Text(term, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.padding(horizontal = DsSpace.md, vertical = 10.dp))
                        }
                    }
                }
            }
            DsGlowButton(text = "Weiter zum Hören", onClick = { advanceTo(2) }, mood = pillarMood(beat.targetPillar))
        }
        }
        pilotStageVocab()
        return
    }
    if (unit != null && pilotStage == 2) {
        @Composable
        @Composable
        fun pilotListeningEpisodeCard(episode: ListeningEpisodeInfo?, playableEpisode: PodcastEpisodeItem?) {
            DsCard {
                Text("SCHRITT 3/6 · HÖREN · GLEICHES THEMA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                if (episode != null) {
                    Text(episode.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    // Difficulty + speech-type provenance: authentic broadcast speech vs
                    // learner-adapted material, and optional warm-ups outside the C1 path.
                    Text(
                        buildString {
                            append("Schwierigkeit: ${episode.difficulty}")
                            if (episode.optionalWarmup) append(" · optionaler Warm-up (zählt nicht zur C1-Pflicht)")
                            append(" · Sprechweise: ${episode.speechType}")
                            append(" · Quelle: ${episode.sourceLabel ?: hostOf(episode.url)}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (episode.optionalWarmup) palette.textSecondary else pillarColor
                    )
                    Text("Aufgabe: ${episode.task}", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text(
                        if (playableEpisode != null) {
                            "In-App-Wiedergabe; verfügbare Transkripte sind antippbar und fehlende lassen sich gegebenenfalls lokal erstellen. "
                        } else if (episode.audioUrl != null) {
                            "Direktes Episoden-Audio ist vorhanden, aber der In-App-Player ist hier nicht verfügbar. "
                        } else {
                            "Kein verifiziertes direktes Episoden-Audio; Quellseite (${hostOf(episode.url)}). "
                        } + if (episode.review == "metadata_only") "Von uns bisher nur die Seite geprüft, nicht den Inhalt." else "Inhalt von uns per Transkript geprüft.",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                    DsGhostAction(text = "Quellseite öffnen", onClick = { uriHandler.openUri(episode.url) })
                } else {
                    Text("Für diese Einheit ist noch kein passender Hörbeitrag kuratiert. Es wird bewusst kein beliebiger Podcast eingesetzt.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }
        }

        @Composable
        fun pilotListeningDialogueSpeakingCards() {
            val context = androidx.compose.ui.platform.LocalContext.current
            val dialogueTts = remember(context) { DialogueTtsController(context) }
            DisposableEffect(dialogueTts) {
                onDispose { dialogueTts.release() }
            }
            if (unit.content.listening.isNotBlank()) {
                DsCard {
                    Text(
                        "DIALOG DER EINHEIT · MITLESEN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor,
                        modifier = Modifier.testTag("unit_listening_dialogue")
                    )
                    Text(
                        "Synthetische Stimme · lokale Sprachausgabe, offline und kostenlos",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("unit_listening_voice_label")
                    )
                    unit.content.listening.lines().forEach { line ->
                        if (line.isBlank()) return@forEach
                        val speaker = line.substringBefore(": ", missingDelimiterValue = "")
                        if (speaker.isBlank() || speaker == line) {
                            Text(line, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        } else {
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.textPrimary)) {
                                        append("$speaker: ")
                                    }
                                    withStyle(SpanStyle(color = palette.textSecondary)) {
                                        append(line.substringAfter(": "))
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    DsGhostAction(
                        text = if (dialogueTts.isSpeaking) "Vorlesen … (Stoppen)" else "Vorlesen",
                        onClick = {
                            if (dialogueTts.isSpeaking) dialogueTts.stop() else dialogueTts.speak(unit.content.listening)
                        },
                        testTag = "dialogue_play"
                    )
                    DsGhostAction(
                        text = "Wiederholen",
                        onClick = { dialogueTts.replay() },
                        testTag = "dialogue_replay"
                    )
                    DsGhostAction(
                        text = "Tempo: ${speedLabel(dialogueTts.speed)}",
                        onClick = { dialogueTts.cycleSpeed() },
                        testTag = "dialogue_speed"
                    )
                    dialogueTts.errorMessage?.let { message ->
                        Text(
                            message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
            // Authentic-content-first (owner directive, 1 Dec 2026): a verified
            // anchor's source-grounded speaking prompt leads when curated; the
            // generic unit task remains the fallback.
            val anchorSpeakingPrompt = remember(unit.id) {
                runCatching {
                    C1CurriculumRepository.getInstance(context.applicationContext)
                        .getAuthenticAnchor(unit.id)?.speakingPromptDe
                }.getOrNull()?.takeIf { it.isNotBlank() }
            }
            val speakingTask = anchorSpeakingPrompt ?: unit.content.speaking
            if (speakingTask.isNotBlank()) {
                DsCard {
                    Text(
                        "SCHRITT 4/6 · SPRECHEN · LAUT AUSSPRECHEN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor,
                        modifier = Modifier.testTag("unit_speaking_task")
                    )
                    Text(
                        "Sprich die Aufgabe laut aus, bevor du weiterliest. Deine Stimme, dein Tempo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        speakingTask,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    DsGhostAction(
                        text = "Vorlesen (synthetische Stimme)",
                        onClick = { dialogueTts.speak(speakingTask) },
                        testTag = "unit_speaking_speak"
                    )
                }
            }
        }

        @Composable
        fun pilotListeningInteractionTransferCards() {
            if (unit.content.interaction.isNotBlank()) {
                DsCard {
                    Text(
                        "SCHRITT 5/6 · INTERAKTION · ZU ZWEIT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor,
                        modifier = Modifier.testTag("unit_interaction_task")
                    )
                    Text(
                        "Spiele die Situation mit einer Partnerin, einem Partner oder allein in beiden Rollen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        unit.content.interaction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }
            if (unit.content.transfer.isNotBlank()) {
                DsCard {
                    Text(
                        "SCHRITT 6/6 · TRANSFER · NEUE SITUATION",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor,
                        modifier = Modifier.testTag("unit_transfer_task")
                    )
                    Text(
                        "Übertrage das Gelernte auf eine eigene Situation – ohne Vorlage, frei formuliert.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        unit.content.transfer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }
        }

        fun pilotStageListening() {
        val episode = unit.listeningEpisode
        val playableEpisode = if (episode?.audioUrl != null && audioController != null) {
            PodcastEpisodeItem(
                feedId = "curated_lesson",
                sourceName = hostOf(episode.url),
                title = episode.title,
                audioUrl = episode.audioUrl,
                pubDate = "",
                durationLabel = "Episoden-Audio",
                summaryDe = episode.task,
                sourceUrl = episode.url
            )
        } else {
            null
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md).testTag("pilot_listening_step"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            pilotListeningEpisodeCard(episode, playableEpisode)
            pilotListeningDialogueSpeakingCards()
            pilotListeningInteractionTransferCards()
            if (episode != null && playableEpisode == null) {
                Text(
                    if (episode.audioUrl.isNullOrBlank()) {
                        "Die geprüfte Publisher-Seite ist eingebettet. Eine direkte Audiodatei ist für diese Folge nicht bestätigt; lokale Whisper-Transkription ist daher nicht verfügbar."
                    } else {
                        "Die Publisher-Seite ist eingebettet; für direkte In-App-Audiowiedergabe fehlt hier der Player."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                PublisherMediaPage(
                    url = episode.url,
                    title = episode.title,
                    height = 300
                )
            }
            if (episode != null && playableEpisode != null && audioController != null) {
                PodcastPlayerCard(
                    mission = MediaImmersionMission(
                        id = "lesson_${episode.unitId}",
                        title = episode.title,
                        sourceName = playableEpisode.sourceName,
                        sourceType = "PODCAST_EPISODE",
                        podcastFeedId = "",
                        externalUrl = episode.url,
                        contextTrack = unit.subjectTrack ?: ContextTrack.GENERAL,
                        mappedPillar = beat.targetPillar,
                        difficulty = "C1",
                        goetheExamPartTag = "",
                        listeningMissionDe = episode.task,
                        keyCollocationsToCatch = episode.keyTerms,
                        spokenFeaturesNoteDe = "",
                        checkQuestionDe = "",
                        checkOptions = emptyList(),
                        correctOptionIndex = 0,
                        checkExplanationDe = "",
                        activeReactionPromptDe = "",
                        sampleSovereignReactionDe = ""
                    ),
                    audioController = audioController,
                    onWordTapped = onWordTapped,
                    highlightedWords = episode.keyTerms,
                    episodeOverride = playableEpisode,
                    workflowQuestions = episode.quiz,
                    onWorkflowQuizResult = { firstChoice ->
                        unit?.id?.let {
                            onPilotMediaQuizResult(
                                it,
                                PilotSessionRetention.MEDIA_KIND_LISTENING,
                                firstChoice,
                                episode.quiz.size
                            )
                        }
                    }
                )
            }
            DsGlowButton(text = "Weiter zum Video", onClick = { advanceTo(3) }, mood = pillarMood(beat.targetPillar))
        }
        }
        pilotStageListening()
        return
    }
    if (unit != null && pilotStage == 3) {
        @Composable
        fun pilotStageVideo() {
        val video = unit.video
        Column(Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md).testTag("pilot_video_step"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            DsCard {
                Text("SCHRITT 4/6 · VIDEO · GLEICHES THEMA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                if (video != null) {
                    Text(video.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text("Aufgabe: ${video.task}", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text(
                        "Externer Link (${hostOf(video.url)}). " + if (video.review == "reviewed_transcript") "Inhalt von uns per Transkript geprüft." else "Von uns bisher nur die Seite geprüft, nicht der Inhalt.",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                    DsGhostAction(text = "Video öffnen", onClick = { uriHandler.openUri(video.url) })
                } else {
                    Text("Für diese Einheit ist noch kein passendes Video kuratiert. Es wird bewusst kein beliebiger Kanal verlinkt.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }
            video?.let {
                com.example.ui.components.VideoLearningPlayer(
                    resourceUrl = it.url,
                    title = it.title,
                    onWordTapped = { word, sentence ->
                        onWordTapped(word, sentence, it.title, it.url)
                    },
                    onOpenOriginal = { uriHandler.openUri(it.url) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (video != null && video.quiz.isNotEmpty()) {
                PilotMediaQuizCard(
                    questions = video.quiz,
                    pillarColor = pillarColor,
                    onFirstChoiceComplete = { firstChoice ->
                        unit?.id?.let { onPilotMediaQuizResult(it, PilotSessionRetention.MEDIA_KIND_VIDEO, firstChoice, video.quiz.size) }
                    }
                )
            }
            DsGlowButton(text = "Weiter zum Text", onClick = { advanceTo(4) }, mood = pillarMood(beat.targetPillar))
        }
        }
        pilotStageVideo()
        return
    }
    if (unit != null && pilotStage == 5) {
        @Composable
        fun pilotStageRecall() {
        val deck = unit.visualDeck
        var retrievalText by rememberSaveable(beat.id) { mutableStateOf("") }
        var solutionRevealed by rememberSaveable(beat.id) { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md).testTag("pilot_recall_step"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            DsCard {
                Text("SCHRITT 6/6 · RÜCKBLICK OHNE HILFE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                Text("Schreib die Kernideen und die Redemittel jetzt aus dem Gedächtnis auf, ohne nachzusehen. Erst danach deckst du die Musterlösung zum Abgleich auf.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                OutlinedTextField(
                    value = retrievalText,
                    onValueChange = { retrievalText = it },
                    enabled = !solutionRevealed,
                    minLines = 3,
                    placeholder = { Text("Dein Abruf aus dem Gedächtnis …") },
                    modifier = Modifier.fillMaxWidth().testTag("pilot_recall_input")
                )
                if (!solutionRevealed) {
                    DsGhostAction(
                        text = "Abgleichen & Lösung aufdecken",
                        testTag = "pilot_recall_reveal",
                        onClick = { if (retrievalText.isNotBlank()) solutionRevealed = true }
                    )
                }
            }
            if (solutionRevealed && deck != null) {
                LessonSummaryVisual(
                    deck = deck,
                    accent = pillarColor,
                    modifier = Modifier.testTag("pilot_recall_summary"),
                    visualTestTag = "pilot_recall_visual_summary"
                )
            }
            DsGlowButton(text = "Einheit abschließen", onClick = {
                unit?.id?.let { onPilotStageAdvanced(it, PilotSessionRetention.STAGE_FINISHED) }
                onComplete()
            }, mood = pillarMood(beat.targetPillar), enabled = solutionRevealed)
        }
        }
        pilotStageRecall()
        return
    }
    (beat.readingPassage ?: beat.repoUnit?.unit?.asReadingPassage())?.let { passage ->
        @Composable
        fun pilotReadingPassageBody() {
        // First tap per question is the only evidence; later taps (after the explanation) are not.
        val firstChoice = remember(passage.id) { mutableStateMapOf<Int, Boolean>() }
        var openGloss by rememberSaveable(passage.id) { mutableIntStateOf(-1) }
        var taskIndex by rememberSaveable(passage.id) { mutableIntStateOf(0) }
        var selected by rememberSaveable(passage.id) { mutableStateOf<Int?>(null) }
        var retrievalMode by rememberSaveable(passage.id) { mutableStateOf(false) }
        val task = passage.comprehensionTasks.getOrNull(taskIndex)
        var showText by rememberSaveable(passage.id) { mutableStateOf(false) }
        val questionBlock: @Composable () -> Unit = {
            if (retrievalMode) {
                task?.let { currentTask ->
                    DsCard {
                        InteractiveExercise(
                            kicker = "ABRUFFRAGE ${taskIndex + 1}/${passage.comprehensionTasks.size} · ${currentTask.type}",
                            kickerColor = pillarColor,
                            prompt = currentTask.question,
                            options = currentTask.options,
                            correctIndex = currentTask.correctIndex,
                            selectedIndex = selected,
                            explanation = currentTask.explanation,
                            // Feedback is a lesson, not a verdict (directive
                            // §3.5, 29 Nov 2026): the explanation is framed
                            // as the WHY; a wrong pick names the correct
                            // form, marks the learner's pick (letter
                            // prefixes) and scaffolds with a first letter —
                            // never the answer itself.
                            subtitle = if (selected != null && selected != currentTask.correctIndex) {
                                currentTask.options.getOrNull(currentTask.correctIndex)?.firstOrNull()?.let { first ->
                                    "Tipp: Die richtige Antwort beginnt mit „$first“ — lies den Satz noch einmal und achte auf die Struktur."
                                }
                            } else null,
                            lockAfterSelection = false,
                            showLetterPrefixes = true,
                            correctMessagePrefix = "Warum das stimmt · ",
                            wrongMessagePrefix = "Nicht ganz · Richtig ist: „${currentTask.options.getOrNull(currentTask.correctIndex) ?: ""}“ · ",
                            onSelect = { index ->
                                if (taskIndex !in firstChoice) firstChoice[taskIndex] = (index == currentTask.correctIndex)
                                selected = index
                            },
                            footer = {
                                if (selected != null) {
                                    DsGlowButton(
                                        text = if (taskIndex < passage.comprehensionTasks.lastIndex) "Nächste Abruffrage" else "Lesemission abschließen",
                                        onClick = {
                                            if (taskIndex < passage.comprehensionTasks.lastIndex) {
                                                taskIndex++
                                                selected = null
                                            } else {
                                                onRecordReadingResult(passage.id, beat.targetPillar, firstChoice.toMap(), passage.comprehensionTasks.size)
                                                if (unit != null) advanceTo(5) else onComplete()
                                            }
                                        },
                                        mood = pillarMood(beat.targetPillar)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
        val glosses = unit?.content?.readingGlosses.orEmpty()
        // Authentic-content-first (owner directive, 1 Dec 2026): the unit's verified
        // authentic source leads; the AI passage below becomes labeled support.
        val anchor = remember(unit?.id) {
            unit?.id?.let {
                C1CurriculumRepository.getInstance(
                    androidx.compose.ui.platform.LocalContext.current.applicationContext
                ).getAuthenticAnchor(it)
            }
        }
        val readingFooterExtra: @Composable () -> Unit = {
            if (!retrievalMode || showText) {
                if (glosses.isNotEmpty()) {
                    Text("MARKANTE WÖRTER · IM TEXT MARKIERT, HIER ERKLÄRT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    glosses.forEachIndexed { glossIndex, gloss ->
                        val glossOpen = openGloss == glossIndex
                        Surface(
                            shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, if (glossOpen) palette.primaryAccent else palette.borderStroke),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp)).clickable { openGloss = if (glossOpen) -1 else glossIndex }.testTag("pilot_gloss_$glossIndex")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = DsSpace.md, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(gloss.word, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                                if (glossOpen) {
                                    Text(gloss.explanationDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.testTag("pilot_gloss_explanation_$glossIndex"))
                                }
                            }
                        }
                    }
                }
                if (!retrievalMode) DsGlowButton(
                    text = "Abruffragen starten",
                    onClick = { retrievalMode = true; showText = false },
                    mood = pillarMood(beat.targetPillar)
                ) else DsGhostAction(
                    text = "Text wieder ausblenden",
                    onClick = { showText = false }
                )
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                    color = palette.cardSurface
                ) {
                    Text(
                        "Der Text ist versteckt. Antworte erst aus dem Gedächtnis — öffne ihn nur zum Nachprüfen.",
                        modifier = Modifier.padding(DsSpace.md),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                DsGhostAction(
                    text = "Text zum Nachprüfen öffnen",
                    onClick = { showText = true }
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            if (anchor != null) {
                com.example.ui.components.AuthenticAnchorCard(
                    anchor = anchor,
                    accent = pillarColor,
                    onOpenOriginal = {
                        onOpenLessonArticle(
                            com.example.data.curriculum.AuthenticReadingLoader.resourceIdFor(anchor.unitId)
                        )
                    },
                    onOpenFallback = anchor.fallback?.let { fallback ->
                        { uriHandler.openUri(fallback.url) }
                    }
                )
                com.example.ui.components.SourceVocabularySection(
                    anchor = anchor,
                    accent = pillarColor,
                    // Same lookup -> save -> SRS flow as a tapped word in the reader.
                    onTermTapped = { expression, contextSentence ->
                        onWordTapped(expression, contextSentence, anchor.primary.title, anchor.primary.url)
                    }
                )
                Text(
                    com.example.ui.components.AI_LERNTEXT_LABEL,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary,
                    modifier = Modifier.testTag("ai_lerntext_label")
                )
            }
            if (retrievalMode && showText) questionBlock()
            ReadingContext(
                kicker = "LESEN · ${passage.wordCount} WÖRTER · ≈${((passage.wordCount + 119) / 120).coerceAtLeast(1)} MIN · ${passage.textType}",
                // No type token (28 Nov 2026): 16.sp/26.sp reading body is a single use; DsReadingBody is 17.sp/28.sp.
                bodyStyle = com.example.ui.theme.DsReadingBody.copy(fontSize = 16.sp, lineHeight = 26.sp),
                kickerColor = pillarColor,
                title = passage.title,
                sourceLine = passage.source,
                bodyParagraphs = if (!retrievalMode || showText) listOf(passage.text) else emptyList(),
                highlightedWords = glosses.map { it.word },
                textTestTag = "pilot_reading_text",
                onWordTapped = { word, sentence ->
                    val glossIndex = ReadingHighlights.termIndex(word, glosses.map { it.word })
                    if (glossIndex >= 0) openGloss = glossIndex
                    onWordTapped(word, sentence, passage.title, null)
                },
                footerExtra = readingFooterExtra,
            )
            if (anchor != null && anchor.comprehension.isNotEmpty()) {
                com.example.ui.components.SourceComprehensionSection(
                    anchor = anchor,
                    accent = pillarColor,
                    onFinished = { firstChoice, total ->
                        onRecordReadingResult(
                            "unit_anchor_quiz_${anchor.unitId}",
                            beat.targetPillar,
                            firstChoice,
                            total
                        )
                    }
                )
            }
            // Visual support (28 Nov 2026, completion run): the argument map
            // and text structure for the passage on stage, derived at runtime
            // from the passage text itself (DiscourseMarkers, 47-entry
            // catalogue from repo texts) — no invented structure. Hidden
            // while the text is hidden for retrieval, exactly like the
            // passage. The map renders only when the passage carries
            // discourse relations; the structure strip always renders from
            // the real paragraphs.
            val argumentMap = remember(passage.id) { argumentMapForPassage(passage.title, passage.text) }
            val enrichedStructure = remember(passage.id) {
                enrichTextStructure(paragraphsFromText(passage.text, passage.title))
            }
            // Grammar wiring (29 Nov 2026, deck-path fix): a GRAMMAR_DIAGRAM
            // beat with a passage never reaches the deck — this branch
            // returns first. The selector's Konnektoren model is derived
            // from THIS passage (same argumentMapForPassage derivation as
            // the ArgumentMap above), so it renders here, beside the
            // passage it visualises. No other visual can fire: the
            // selector returns null for every other visualisation (see
            // GrammarVisualSelection.kt — missing data per visualisation).
            val grammarVisual = grammarVisualForBeat(beat, module)
            if (!retrievalMode || showText) {
                if (argumentMap.nodes.isNotEmpty()) {
                    ArgumentMap(data = argumentMap)
                }
                // The grammar visual for this passage, when the selector
                // returns one — hidden during retrieval, exactly like the
                // passage itself.
                grammarVisual?.invoke()
                TextStructure(data = enrichedStructure)
            }
            if (retrievalMode && !showText) questionBlock()
        }
        }
        pilotReadingPassageBody()
        return
    }
    val lessonModule = module ?: return
    Column(Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md)) {
        VisualLessonDeck(
            module = lessonModule,
            finishText = "Lektion abschließen",
            onCheckpoint = { slideId, correct ->
                val slideIndex = lessonModule.slides.indexOfFirst { it.id == slideId }
                if (slideIndex >= 0) onSlideCheckpoint(lessonModule.pillar, slideIndex, correct)
            },
            // Grammar wiring (29 Nov 2026): the deck host slot is fed the
            // beat's declared support plus the selector's visualisation
            // (null = no hosted visual, the slide's ConceptVisual renders).
            visualSupport = beat.visualSupport,
            grammarVisual = grammarVisualForBeat(beat, lessonModule),
            onFinished = onComplete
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
    val sceneType = exercise.visualSceneType

    // Determine metaphor type from pillar
    val metaphorType = when (beat.targetPillar) {
        C1Pillar.NOMINALISIERUNG -> com.example.ui.components.VisualMetaphorType.TRANSFORM_FLOW
        C1Pillar.KONJUNKTIV -> com.example.ui.components.VisualMetaphorType.SPECTRUM
        C1Pillar.MODALPARTIKELN -> com.example.ui.components.VisualMetaphorType.MATRIX
        C1Pillar.SATZGEFUEGE -> com.example.ui.components.VisualMetaphorType.PIPELINE
        C1Pillar.RHETORIK -> com.example.ui.components.VisualMetaphorType.PYRAMID
        C1Pillar.NOMEN_VERB,
        // D7 (29 Nov 2026): the collocation patterns share the network metaphor.
        C1Pillar.ADJEKTIV_NOMEN,
        C1Pillar.VERB_ADVERB -> com.example.ui.components.VisualMetaphorType.NETWORK
    }

    val metaphor = com.example.ui.components.VisualMetaphor(
        type = metaphorType,
        // Real exercise content only; blank fields are skipped rather than padded with filler.
        steps = listOf(
            "Lage" to exercise.germanInput.trim().let { if (it.length > 140) it.take(140).trimEnd() + "…" else it },
            "Ausdruck" to (exercise.usefulExpressions.firstOrNull() ?: exercise.vocabulary.firstOrNull().orEmpty()),
            "Muster" to exercise.grammarPatterns.firstOrNull().orEmpty(),
            "Du sagst" to exercise.speakingTask.trim()
        ).filter { it.second.isNotBlank() }.map { (label, text) ->
            com.example.ui.components.VisualMetaphorStep(
                label = label,
                description = text,
                icon = "",
                color = pillarColor
            )
        }
    )

    VisualStoryModule(
        sceneType = sceneType,
        title = exercise.situationDe ?: "Situation",
        visualMetaphor = metaphor,
        keyInsight = exercise.learningObjective,
        pillarColor = pillarColor,
        onSceneComplete = onComplete
    )
}

@Composable
// internal (29 Nov 2026, Partnerwahl): testable like renderVisualLessonBeat
// — the wiring test calls this directly with fixture cards.
internal fun renderVisualMemoryBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onRateCard: (C1VocabCard, Int) -> Unit,
    audioController: HybridC1AudioController?,
    onAssessVocabulary: (C1VocabCard, String, String, (Result<com.example.domain.model.AdaptiveProductionAssessment>) -> Unit) -> Unit,
    allCards: List<C1VocabCard> = emptyList(),
    onComplete: () -> Unit
) {
    // Imprint-style mini-deck: every queued card for this pillar, one card
    // on stage at a time with deck progress — not a single sample card.
    val deck = remember(beat.id) {
        beat.srsCards.filter { it.card.pillar == beat.targetPillar }
            .ifEmpty { beat.srsCards }
    }
    if (deck.isEmpty()) {
        return
    }
    val palette = LocalVibePalette.current
    var cardIndex by rememberSaveable(beat.id) { mutableIntStateOf(0) }
    val entry = deck[cardIndex.coerceAtMost(deck.lastIndex)]
    val draftsDataStore = androidx.compose.ui.platform.LocalContext.current.applicationContext.draftsDataStore
    // Synonym/antonym bank (29 Nov 2026, push lane P5): loaded ONCE per
    // beat from `c1_synonym_antonym_bank.json` via the same
    // `context.assets.open(...)` pattern YearExpansionLoader.readAssetFile
    // uses, then parsed by the pure parseSynonymAntonymBank (no I/O of its
    // own). A missing or malformed bank yields emptyList() — the semantic
    // map then renders exactly as before (SYNONYM/ANTONYM groups stay
    // empty by design; no invented relations). The bank is AI-curated,
    // review pending; every surfaced node names its entry id plus the
    // review-pending label (see VocabularySources.kt).
    val context = androidx.compose.ui.platform.LocalContext.current
    // (Bug scan A-01, 29 Nov 2026.) The bank JSON was read and parsed on the
    // main thread inside remember during composition. The asset read now
    // runs on Dispatchers.IO in a LaunchedEffect; only the pure parse stays
    // in remember, so a missing or malformed bank still yields emptyList().
    var synonymBankJson by remember(beat.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(beat.id) {
        synonymBankJson = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("c1_synonym_antonym_bank.json").bufferedReader().use { it.readText() }
            }.getOrNull()
        }
    }
    val synonymAntonymPairs = remember(beat.id, synonymBankJson) {
        synonymBankJson?.let { parseSynonymAntonymBank(it) }.orEmpty()
    }
    var seenAt by remember(beat.id, cardIndex) { mutableStateOf(0L) }
    // (Bug scan S-07, 29 Nov 2026.) productionMode used to be seeded once
    // from the 0L seenAt default ("never seen") and never corrected when the
    // real seenAt arrived — and the effect below then wrote a fresh "seen"
    // timestamp from that stale mode, corrupting future scheduling. The
    // remember is now keyed on seenAt so it re-seeds from the corrected
    // eligibility, and nothing is written until seenAt has actually loaded.
    var seenLoaded by remember(beat.id, cardIndex) { mutableStateOf(false) }
    LaunchedEffect(beat.id, cardIndex) {
        seenAt = DraftPrefs.readSeen(draftsDataStore, entry.card.id)
        seenLoaded = true
    }
    val delayedEligible = remember(beat.id, cardIndex, seenAt) {
        com.example.domain.vocabulary.VocabularyMasteryPolicy.delayedRecallEligible(
            maxOf(seenAt, entry.state?.lastReviewedAt ?: 0L),
            entry.card.meaningEn, entry.card.expression, System.currentTimeMillis()
        )
    }
    var productionMode by remember(beat.id, cardIndex, seenAt) { mutableStateOf(delayedEligible) }
    LaunchedEffect(entry.card.id, productionMode, seenLoaded) {
        if (seenLoaded && !productionMode) DraftPrefs.writeSeen(draftsDataStore, entry.card.id, System.currentTimeMillis())
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                deck.indices.take(12).forEach { i ->
                    Box(
                        modifier = Modifier
                            .size(if (i == cardIndex) 9.dp else 6.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(
                                if (i <= cardIndex) pillarColor
                                else palette.textSecondary.copy(alpha = 0.25f)
                            )
                    )
                }
            }
            Text(
                text = "${cardIndex + 1}/${deck.size}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.textSecondary,
                // 28 Nov 2026 (worker A): bare over the stage backdrop; the
                // opaque pill makes it 5.53:1 instead of 1.60:1 at the top.
                modifier = Modifier
                    .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        Text(
            "Belegter Stand: ${entry.masteryStage.labelDe}",
            color = palette.textSecondary,
            // 28 Nov 2026 (worker A): bare over the stage backdrop; the
            // opaque pill makes it 5.53:1 instead of 1.60:1 at the top.
            modifier = Modifier
                .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
        if (productionMode) {
            com.example.ui.components.VocabularyProductionPractice(
                card = entry.card, stage = entry.masteryStage, onAssess = onAssessVocabulary,
                onClose = { productionMode = false }, independentRecall = delayedEligible
            )
        } else {
        DsGhostAction(text = "Eigenständig verwenden und prüfen", onClick = { productionMode = true }, background = palette.elevatedSurface)
        VisualMemoryCard(
            card = entry.card,
            pillarColor = pillarColor,
            stabilityDays = entry.state?.stabilityDays ?: 0f,
            onRate = { rating ->
                onRateCard(entry.card, rating)
                if (cardIndex >= deck.lastIndex) onComplete() else cardIndex++
            },
            onSpeak = audioController?.let { audio -> { audio.speakPhrase(entry.card.expression) } }
        )
        // Visual support stamped by the generator (28 Nov 2026, completion
        // run; rewired 29 Nov 2026, visual maps): the semantic map /
        // collocation web / word formation for the card on stage, built
        // from the whole merged bank (real repo cards) via
        // VocabularySources — not only the ≤3 cards of the SRS deck, so
        // the map and the web can actually show relations. Rendered only
        // on SEMANTIC_MAP beats. Centre word = the longest capitalised
        // token of the expression, the content noun of a German
        // collocation ("eine Untersuchung durchführen" -> "Untersuchung");
        // a headword-less card centres on its longest token ("ein Studium
        // aufnehmen" -> "aufnehmen"). All three components carry their
        // own honest empty states ("Keine verwandten Wörter hinterlegt."
        // / "Keine Kollokationen hinterlegt." / "Keine Wortbildung
        // hinterlegt."), so no silent guard is needed here: a card with
        // no relations for its centre still renders the empty text
        // instead of vanishing. Synonym/antonym nodes come from the
        // expression's own tokens ("Kosten deutlich senken" -> "erheblich"
        // / "markant" via "deutlich"); the formation chips come from the
        // longest token with a vetted split ("aufnehmen" in "ein Studium
        // aufnehmen"), falling back to the centre word when no token
        // splits, so the formation's own empty text renders. Nothing is
        // invented: every node, chip and example is attested in the bank
        // or the vetted morpheme table.
        if (beat.visualSupport == VisualSupportKind.SEMANTIC_MAP) {
            val centreWord = centreWordFor(entry.card.expression)
            if (centreWord.isNotEmpty()) {
                val semanticMap = semanticMapFor(
                    headword = centreWord,
                    cards = allCards,
                    synonymAntonymPairs = synonymAntonymPairs,
                    expression = entry.card.expression
                )
                SemanticMap(data = semanticMap)
                val webNodes = collocationWebFor(centreWord, allCards)
                CollocationWeb(headword = centreWord, nodes = webNodes)
                // Partnerwahl (29 Nov 2026, innovation run): the collocation
                // partner choice for the card on stage — the learner completes
                // the dictionary-form frame from four real bank words, then
                // sees the attested sentence as evidence. Renders only when
                // the card decomposes cleanly (602/750 bank entries); when
                // the task is null, nothing renders and the beat is exactly
                // the current UI. The choice writes nothing to SRS.
                collocationPartnerTaskFor(entry.card, allCards)?.let { task ->
                    CollocationPartnerChoice(
                        task = task,
                        audioController = audioController,
                        isDue = entry.isDue,
                        retrievabilityPercent = entry.retrievabilityPercent
                    )
                }
                val formationWord = firstSplittableToken(entry.card.expression) ?: centreWord
                WordFormation(data = wordFormationFor(formationWord))
            }
        }
        }
        audioController?.errorMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = LocalVibePalette.current.warningRed)
        }
    }
}

@Composable
private fun AuthenticStageResponseCard(
    beat: DailySessionBeat,
    assessmentState: AuthenticAssessmentUiState,
    pillarColor: Color,
    onSubmit: (String) -> Unit,
    onAdvance: () -> Unit
) {
    val palette = LocalVibePalette.current
    val stageId = beat.authenticLessonStageId ?: return
    var response by rememberSaveable(stageId) { mutableStateOf("") }
    val stageState = when (assessmentState) {
        is AuthenticAssessmentUiState.Loading -> assessmentState.takeIf { it.stageId == stageId }
        is AuthenticAssessmentUiState.Success -> assessmentState.takeIf { it.stageId == stageId }
        is AuthenticAssessmentUiState.Error -> assessmentState.takeIf { it.stageId == stageId }
        AuthenticAssessmentUiState.Idle -> null
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.lg, vertical = DsSpace.sm),
        shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.5.dp, palette.borderStroke)
    ) {
        Column(modifier = Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            Text(
                "DEINE ANTWORT",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pillarColor
            )
            when (stageState) {
                is AuthenticAssessmentUiState.Success -> {
                    val assessment = stageState.assessment
                    // Feedback is a lesson, not a verdict (directive §3.5,
                    // 29 Nov 2026): the feedback leads; the collapsed score
                    // is a quiet line underneath, never the headline.
                    Text(assessment.feedbackDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    if (assessment.nextStepDe.isNotBlank()) {
                        Text(assessment.nextStepDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Text(
                        "Bewertung: ${assessment.scorePercent}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    DsGlowButton(
                        text = "Weiter",
                        onClick = onAdvance,
                        mood = DsMood.SUCCESS
                    )
                }
                else -> {
                    OutlinedTextField(
                        value = response,
                        onValueChange = { response = it },
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        label = { Text("Schreibe deine Antwort auf Deutsch") },
                        enabled = stageState !is AuthenticAssessmentUiState.Loading
                    )
                    if (stageState is AuthenticAssessmentUiState.Loading) {
                        // Loading state (directive §5.3, 29 Nov 2026): skeleton
                        // lines, not a spinner — the state is designed, not a
                        // bare indicator.
                        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            Text("Dein Coach bewertet …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            DsSkeletonLine(widthFraction = 0.85f)
                            DsSkeletonLine(widthFraction = 0.6f)
                        }
                    }
                    if (stageState is AuthenticAssessmentUiState.Error) {
                        Text(
                            stageState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentFor(DsMood.DANGER)
                        )
                    }
                    DsGlowButton(
                        text = if (stageState is AuthenticAssessmentUiState.Error) "Erneut bewerten" else "Antwort bewerten",
                        onClick = { onSubmit(response.trim()) },
                        mood = pillarMood(beat.targetPillar),
                        enabled = response.isNotBlank() && stageState !is AuthenticAssessmentUiState.Loading
                    )
                }
            }
        }
    }
}

@Composable
private fun articlePracticeIcon(skill: com.example.domain.model.C1SkillDomain): AppIcon = when (skill) {
    com.example.domain.model.C1SkillDomain.LISTENING -> AppIcon.LISTENING
    com.example.domain.model.C1SkillDomain.READING -> AppIcon.READING
    com.example.domain.model.C1SkillDomain.SPEAKING -> AppIcon.SPEAK
    com.example.domain.model.C1SkillDomain.WRITING -> AppIcon.WRITING
    com.example.domain.model.C1SkillDomain.VOCABULARY -> AppIcon.VOCABULARY
    com.example.domain.model.C1SkillDomain.GRAMMAR -> AppIcon.GRAMMAR
    else -> AppIcon.QUIZ
}

@Composable
internal fun AdaptiveProductionPracticeCard(
    prompt: com.example.domain.model.AdaptiveProductionPrompt,
    pillar: C1Pillar,
    pillarColor: Color,
    anchorImageUrl: String? = null,
    anchorImageCreditDe: String? = null,
    badge: String? = null,
    expandContextInitially: Boolean = false,
    onOpenArticle: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    // Visual-first (Imprint directive): a cover band carries the anchor, one
    // idea per card. Provenance notes (public-page text, missing images) stay
    // one tap away behind the Kontext toggle — accessible, never deleted.
    var contextExpanded by androidx.compose.runtime.remember(prompt.promptId) {
        androidx.compose.runtime.mutableStateOf(expandContextInitially)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.5.dp, palette.borderStroke)
    ) {
        Column {
            // Anchor-article image as a 16:9 hero; absent without a credited
            // image the pattern's own teaching graphic leads (never a
            // substitute photo, never an icon band).
            TopicImageWithCredit(
                imageUrl = anchorImageUrl,
                creditDe = anchorImageCreditDe,
                creditUrl = null,
                imageModifier = Modifier.aspectRatio(16f / 9f)
            )
            Column(modifier = Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val genreAid = sourceGenreFor(prompt.sourceResourceTitle, prompt.sourceResourceUrl, prompt.sourceResourceId)
            // Feature review #1: teach the ACTUAL source with labelled, sourced
            // lines instead of the blank-prompt genre template. Falls back to
            // the genre card when no real source context is present.
            val sourceInsight = com.example.domain.engine.SourceInsightExtractor.from(prompt)
            if (sourceInsight != null) {
                com.example.ui.components.SourceInsightVisual(insight = sourceInsight)
            } else {
                genreAid?.let { SourceGenreVisualCard(it) }
            }
            // The pillar fallback diagram only leads when no source aid is shown.
            if (sourceInsight == null && genreAid == null && (anchorImageUrl == null || anchorImageCreditDe == null)) {
                val (diagram, before, after) = practiceDiagramFor(pillar)
                VisualConceptInfographic(
                    diagramType = diagram,
                    formulaBefore = before,
                    formulaAfter = after,
                    highlightRule = prompt.targetObjectiveDe.ifBlank { prompt.instructionDe }
                )
            }
            Text(
                (badge ?: "ÜBUNG") + " · ${prompt.skill.labelDe.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pillarColor
            )
            // No type token (28 Nov 2026): 22.sp/28.sp matches headlineMedium except letterSpacing (-0.1 vs -0.25sp); left as an override rather than silently changing spacing.
            Text(prompt.titleDe, style = DsArticleTitle.copy(fontSize = 22.sp, lineHeight = 28.sp), color = palette.imprintStageText)
            Text(prompt.instructionDe, style = DsReadingBodyCompact, color = palette.textPrimary)
            if (prompt.contextDe.isNotBlank()) {
                Row(
                    modifier = Modifier.clickable { contextExpanded = !contextExpanded },
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (contextExpanded) "Kontext ausblenden" else "Kontext & Quellenhinweis",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor
                    )
                }
                if (contextExpanded) {
                    Text(prompt.contextDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            if (prompt.targetObjectiveDe.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm), verticalAlignment = Alignment.CenterVertically) {
                    Text("ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    Text(prompt.targetObjectiveDe, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                }
            }
            if (onOpenArticle != null) {
                DsGhostAction(text = "Artikel in der Lesansicht öffnen", onClick = onOpenArticle)
            }
            }
        }
    }
}

/** Canonical teaching diagram per pillar for the no-image practice fallback. */
private fun practiceDiagramFor(pillar: C1Pillar): Triple<VisualDiagramType, String, String> = when (pillar) {
    C1Pillar.NOMINALISIERUNG -> Triple(VisualDiagramType.NOMINAL_TRANSFORM_FLOW, "weil er schnell entschied", "wegen seiner schnellen Entscheidung")
    C1Pillar.KONJUNKTIV -> Triple(VisualDiagramType.KONJUNKTIV_SPECTRUM, "", "")
    C1Pillar.SATZGEFUEGE -> Triple(VisualDiagramType.TEKAMOLO_PIPELINE, "", "")
    C1Pillar.NOMEN_VERB,
    // D7 (29 Nov 2026): the collocation patterns share the collocation network.
    C1Pillar.ADJEKTIV_NOMEN,
    C1Pillar.VERB_ADVERB -> Triple(VisualDiagramType.COLLOCATION_NETWORK, "", "")
    C1Pillar.MODALPARTIKELN -> Triple(VisualDiagramType.MODAL_PARTICLE_MATRIX, "", "")
    C1Pillar.RHETORIK -> Triple(
        VisualDiagramType.CONCESSION_CONTRAST,
        "Sie hatte wenig Zeit, …",
        "… sie half trotzdem."
    )
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
// GAP-2 option C (29 Nov 2026): internal (was private) so the standalone
// writing route (SkillRouteScreens.kt) can render the same writing cycle
// with a synthetic beat; the session host is unchanged.
internal fun renderVisualProductionBeat(
    beat: DailySessionBeat,
    evalState: AdaptiveProductionEvalUiState,
    pillarColor: Color,
    onEvaluate: (com.example.data.local.AdaptiveLearningTaskEntity, com.example.domain.model.AdaptiveProductionPrompt, String) -> Unit,
    onReset: () -> Unit,
    onComplete: () -> Unit,
    writingEvalState: WritingEvalUiState = WritingEvalUiState.Idle,
    onEvaluateWriting: (String, String, Boolean, String?) -> Unit = { _, _, _, _ -> },
    onRetryWriting: ((String?) -> Unit)? = null,
    onSaveWritingSubmission: (String, String, String, String?, com.example.domain.model.WritingDiagnosticResult) -> Unit = { _, _, _, _, _ -> }
) {
    val palette = LocalVibePalette.current
    beat.writingPrompt?.let { prompt ->
        // Drafts and editing mode survive activity recreation. The prompt id
        // is the save key, so selecting another prompt cannot inherit this text.
        // Evaluation results are deliberately not saveable: they are non-primitive
        // domain objects and the host remains the source of truth for feedback.
        var originalDraft by rememberSaveable(prompt.id) { mutableStateOf("") }
        var revisedDraft by rememberSaveable(prompt.id) { mutableStateOf("") }
        var rewriteMode by rememberSaveable(prompt.id) { mutableStateOf(false) }
        var showModel by rememberSaveable(prompt.id) { mutableStateOf(false) }
        var initialResult by remember(prompt.id) { mutableStateOf<com.example.domain.model.WritingDiagnosticResult?>(null) }
        var revisionResult by remember(prompt.id) { mutableStateOf<com.example.domain.model.WritingDiagnosticResult?>(null) }
        /** Saved once when the learner first enters independent revision. */
        var firstDraftSaved by rememberSaveable(prompt.id) { mutableStateOf(false) }

        // Draft persistence beyond recreation (30 Nov 2026, Instinct):
        // rememberSaveable covers rotation and process death while the task
        // lives; DataStore keeps the draft when the learner leaves the
        // Schreibzyklus and returns later. Loads never overwrite text typed
        // after they started, and writes start only after the load ran.
        val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
        val draftsStore = appContext.draftsDataStore
        val draftScope = rememberCoroutineScope()
        val originalKey = "writing:${prompt.id}:original"
        val revisedKey = "writing:${prompt.id}:revised"
        val modeKey = "writing:${prompt.id}:rewriteMode"
        var originalEdited by remember(prompt.id) { mutableStateOf(false) }
        var revisedEdited by remember(prompt.id) { mutableStateOf(false) }
        var draftsLoaded by remember(prompt.id) { mutableStateOf(false) }
        LaunchedEffect(prompt.id) {
            val savedOriginal = runCatching { DraftPrefs.readDraft(draftsStore, originalKey) }.getOrDefault("")
            val savedRevised = runCatching { DraftPrefs.readDraft(draftsStore, revisedKey) }.getOrDefault("")
            val savedMode = runCatching { DraftPrefs.readDraft(draftsStore, modeKey) }.getOrDefault("")
            if (!originalEdited && originalDraft.isBlank()) originalDraft = savedOriginal
            if (!revisedEdited && revisedDraft.isBlank()) revisedDraft = savedRevised
            if (savedMode == "1" && savedOriginal.isNotBlank()) rewriteMode = true
            draftsLoaded = true
        }
        LaunchedEffect(rewriteMode, draftsLoaded) {
            if (draftsLoaded) {
                runCatching { DraftPrefs.writeDraft(draftsStore, modeKey, if (rewriteMode) "1" else "0") }
            }
        }

        val activeText = if (rewriteMode) revisedDraft else originalDraft
        val wordCount = activeText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val isUnchanged = rewriteMode && revisedDraft.trim().equals(originalDraft.trim(), ignoreCase = true)

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            // §07 WRITE (29 Nov 2026): the document surface, not a stage
            // card — kicker, topic as the headline, the prompt as one deck
            // line, the word count as a quiet meta line. No Surface, no
            // border: the text is the interface.
            Text("C1 SCHREIBZYKLUS (§17)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
            Text(prompt.topic, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            Text(prompt.promptDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            Text("Mindestens ${prompt.minWords} Wörter · ${prompt.requiredRegister} · Aktuell: $wordCount Wörter", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)

            // Visual support stamped by the generator: the argument-structure
            // planner for this writing prompt (blocks, register note, rubric
            // checklist). The draft field and evaluation below are unchanged.
            if (beat.visualSupport == VisualSupportKind.ARGUMENT_MAP) {
                WritingStructureCard(data = writingStructureFromPrompt(prompt))
            }

            // Original draft reference when in rewrite mode: plain text
            // under a quiet kicker, not a card — the revision reads against
            // the first draft, and the draft itself is the reference.
            if (rewriteMode && originalDraft.isNotBlank()) {
                Text("DEINE ERSTE FASSUNG (REFERENZ)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                Text(originalDraft, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
            }

            // The document surface: the field label becomes a quiet kicker
            // above the field, so the text area itself is bare — the text
            // is the interface, chrome reduced to the minimum.
            Text(
                if (rewriteMode) "Überarbeitete Fassung (eigenständige Korrektur)" else "Deine eigene Fassung (Erster Entwurf)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            OutlinedTextField(
                value = if (rewriteMode) revisedDraft else originalDraft,
                onValueChange = {
                    if (rewriteMode) {
                        revisedEdited = true
                        revisedDraft = it
                    } else {
                        originalEdited = true
                        originalDraft = it
                    }
                    val key = if (rewriteMode) revisedKey else originalKey
                    val text = if (rewriteMode) revisedDraft else originalDraft
                    draftScope.launch { runCatching { DraftPrefs.writeDraft(draftsStore, key, text) } }
                },
                modifier = Modifier.fillMaxWidth().height(220.dp),
                // 28 Nov 2026 (worker A): the field's default container is
                // transparent, so text sat bare over the stage
                // backdrop. An opaque cardSurface container puts them on
                // 6.48:1 (textSecondary) / 14.68:1 (textPrimary) instead.
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.cardSurface,
                    unfocusedContainerColor = palette.cardSurface,
                    disabledContainerColor = palette.cardSurface,
                    errorContainerColor = palette.cardSurface
                )
            )

            if (isUnchanged) {
                Text(
                    text = "Bitte passe deinen Text anhand des Feedbacks an, bevor du die Überarbeitung bewertest.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.warningRed,
                    // 28 Nov 2026 (worker A): bare over the stage backdrop;
                    // the opaque pill makes it 4.85:1 instead of 1.40:1 at
                    // the top of the stage (scrim 0.55).
                    modifier = Modifier
                        .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm), modifier = Modifier.fillMaxWidth()) {
                DsGlowButton(
                    text = if (rewriteMode) "Überarbeitung bewerten" else "Entwurf bewerten",
                    onClick = {
                        val textToEval = if (rewriteMode) revisedDraft else originalDraft
                        onEvaluateWriting(textToEval, prompt.topic, rewriteMode, if (rewriteMode) originalDraft else null)
                    },
                    modifier = Modifier.weight(1f),
                    mood = pillarMood(beat.targetPillar),
                    enabled = wordCount >= prompt.minWords && (!rewriteMode || !isUnchanged)
                )
                DsGhostAction(
                    text = if (showModel) "Muster ausblenden" else "C1-Muster prüfen",
                    onClick = { showModel = !showModel },
                    modifier = Modifier.weight(1f),
                    background = palette.elevatedSurface
                )
                if (rewriteMode) {
                    DsGhostAction(
                        text = "Zurück zu Entwurf",
                        onClick = { rewriteMode = false },
                        modifier = Modifier.weight(1f),
                        background = palette.elevatedSurface
                    )
                }
            }

            when (writingEvalState) {
                is WritingEvalUiState.Loading -> {
                    // Loading state (directive §5.3, 29 Nov 2026): skeleton
                    // lines with a plain-language label, not a spinner.
                    DsCard {
                        Text(
                            "Entwurf wird bewertet …",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textSecondary
                        )
                        // Session companion (29 Nov 2026): Fux types while
                        // the evaluation runs — the wait has a face, not just
                        // lines. Under reduced motion he sits still and the
                        // code shows in full at once; the label and the
                        // skeletons below are unchanged.
                        MascotTyping()
                        DsSkeletonLine(widthFraction = 0.85f)
                        DsSkeletonLine(widthFraction = 0.6f)
                        DsSkeletonLine(widthFraction = 0.4f)
                    }
                }
                is WritingEvalUiState.Error -> {
                    Text(
                        writingEvalState.message,
                        color = palette.warningRed,
                        // 28 Nov 2026 (worker A): bare over the stage
                        // backdrop; the opaque pill makes it 4.85:1 instead
                        // of 1.40:1 at the top of the stage (scrim 0.55).
                        modifier = Modifier
                            .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    // The draft was kept — offer to resubmit the same text instead of retyping.
                    if (writingEvalState.canRetry) {
                        val retryTopic = writingEvalState.retryTopic
                        DsGhostAction(
                            text = "Erneut bewerten",
                            onClick = { onRetryWriting?.invoke(retryTopic) },
                            background = palette.elevatedSurface
                        )
                    }
                }
                is WritingEvalUiState.Success -> {
                    val result = writingEvalState.result
                    if (!rewriteMode) {
                        initialResult = result
                    } else {
                        revisionResult = result
                    }

                    // §07 WRITE (29 Nov 2026): the correction box is gone.
                    // Feedback lives in the text: the learner's draft renders
                    // with the evaluator's suggestions as tappable spans
                    // (WritingAnnotatedDraft) — accept edits the span in
                    // place, reject dismisses it, understand shows the
                    // reasoning. The register compare is NOT rendered here
                    // any more: it listed the same transformations a second
                    // time. The revision checklist stays — it is the
                    // contextual grammar / vocabulary / cohesion tool, driven
                    // by the diagnostic's dimension scores. The full
                    // corrected text (result.upgradedText) is deliberately
                    // never shown: the AI teaches revision, not replacement.
                    // An open Column, not a card: no chrome around feedback.
                    // §7 a11y (30 Nov 2026, Instinct): TalkBack announces the
                    // arrived feedback.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
                    ) {
                        // Delegated (remember) properties can't be smart-cast; capture values into locals.
                        val initialScore = initialResult?.c1Score
                        val revisionScore = revisionResult?.c1Score
                        val isRevision = rewriteMode && initialScore != null && revisionScore != null
                        // Feedback is a lesson, not a verdict (directive §3.5,
                        // 29 Nov 2026): the collapsed c1Score is demoted to a
                        // quiet line. The five separate dimensions render
                        // below via WritingStructureCard (planner + revision
                        // checklist from the diagnostic), never as one
                        // percentage.
                        val header = if (isRevision) {
                            "ÜBERARBEITUNG · RUNDE 2"
                        } else {
                            "STRUKTUR- UND FEHLERFEEDBACK"
                        }
                        val scoreLine = if (isRevision) {
                            // initialScore is non-null when isRevision holds,
                            // but it is a captured local (no smart cast
                            // through the boolean) — Elvis keeps this safe.
                            val delta = result.c1Score - (initialScore ?: result.c1Score)
                            val deltaPrefix = if (delta >= 0) "+$delta" else "$delta"
                            "Bewertung: ${result.c1Score}/100 ($deltaPrefix Pkt.) · ${result.estimatedLevel}"
                        } else {
                            "Bewertung: ${result.c1Score}/100 · ${result.estimatedLevel}"
                        }

                        Text(header, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                        Text(result.diagnosticFeedback, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        Text(scoreLine, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)

                        WritingAnnotatedDraft(
                            draftText = activeText,
                            result = result,
                            onApplySuggestion = { _, newText ->
                                if (rewriteMode) revisedDraft = newText else originalDraft = newText
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        WritingStructureCard(
                            data = writingStructureFromPrompt(prompt),
                            diagnostic = result,
                            showRegisterCompare = false
                        )

                        if (!rewriteMode) {
                            DsGlowButton(
                                text = "Jetzt eigenständig überarbeiten",
                                onClick = {
                                    // Save the first draft before independent revision (§17 REFINE → REWRITE).
                                    if (!firstDraftSaved) {
                                        val initial = initialResult
                                        if (initial != null) {
                                            onSaveWritingSubmission(
                                                prompt.id,
                                                prompt.writingType,
                                                originalDraft,
                                                null,
                                                initial
                                            )
                                            firstDraftSaved = true
                                        }
                                    }
                                    revisedDraft = originalDraft
                                    rewriteMode = true
                                    // Clear prior round results so no stale revision data is shown.
                                    revisionResult = null
                                },
                                mood = pillarMood(beat.targetPillar)
                            )
                        } else {
                            DsGlowButton(
                                text = "Schreibzyklus abschließen",
                                onClick = {
                                    onSaveWritingSubmission(
                                        prompt.id,
                                        prompt.writingType,
                                        originalDraft,
                                        revisedDraft,
                                        result
                                    )
                                    onComplete()
                                },
                                enabled = !isUnchanged,
                                mood = pillarMood(beat.targetPillar)
                            )
                        }
                    }
                }
                WritingEvalUiState.Idle -> Unit
            }

            if (showModel) {
                Text("C1-MUSTERSTRUKTUR (REFERENZ)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                Text(prompt.modelResponse, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
            }
        }
        return
    }

    // Visual production prompt
    beat.personalizedExercise?.let { exercise ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
        ) {
            // Visual prompt card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.5.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(DsSpace.xxl),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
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
                            Text(exercise.situationDe ?: "Sprich frei über...", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        }
                    }

                    // Visual speaking cue
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                        color = pillarColor.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Column(
                            modifier = Modifier.padding(DsSpace.lg),
                            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                            ) {
                                Text("DEIN IMPULS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                                Box(modifier = Modifier.width(24.dp).height(2.dp).background(pillarColor.copy(alpha = 0.4f)))
                            }
                            Text(
                                text = exercise.promptDe ?: "Formuliere einen C1-Satz zu dieser Situation.",
                                // The task sentence is the dominant element
                                // (directive §3.5): large Spectral, not a
                                // body-text line inside the cue surface.
                                style = DsArticleTitle,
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
                                    shape = DsShape.pill,
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.borderStroke)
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

            // Visual support stamped by the generator: conversation structure
            // (opening / argument / response / closing) for this exercise.
            if (beat.visualSupport == VisualSupportKind.SPEAKING_SCAFFOLD) {
                SpeakingScaffoldCard(data = speakingScaffoldFromExercise(exercise))
            }

            // Discussion visual stamped by the generator: the
            // multi-perspective argument map for a discussion beat — its own
            // visual, not the speaking scaffold. Fires only when the beat
            // carries a discussion topic; turns and progress come from the
            // discussion feature state (empty until the learner contributes,
            // so the map shows the curated topic with an honest empty note).
            if (beat.visualSupport == VisualSupportKind.DISCUSSION_MAP &&
                beat.discussionTopic != null
            ) {
                DiscussionMapCard(
                    data = discussionMapFromTopic(
                        topic = beat.discussionTopic,
                        turns = emptyList(),
                        progress = com.example.domain.engine.DiscussionProgress.EMPTY
                    )
                )
            }

            // Pronunciation / adaptive production practice attached to this beat:
            // extra practice block, the existing exercise stays visible.
            beat.adaptiveProductionPrompts.forEach { prompt ->
                AdaptiveProductionPracticeCard(
                    prompt = prompt,
                    pillar = beat.targetPillar,
                    pillarColor = pillarColor,
                    anchorImageUrl = beat.anchorImageUrl,
                    anchorImageCreditDe = beat.anchorImageCreditDe,
                    expandContextInitially = beat.sessionPhase in setOf(
                        com.example.domain.engine.SessionPhase.INPUT,
                        com.example.domain.engine.SessionPhase.LANGUAGE,
                        com.example.domain.engine.SessionPhase.REFINE
                    )
                )
            }
        }
    }

    // Standalone adaptive production prompts without an eval task (Phase A
    // authentic beats, pronunciation payloads) — learner-visible, completed
    // via the bottom continue action.
    if (beat.writingPrompt == null && beat.personalizedExercise == null &&
        beat.adaptiveProductionPrompts.isNotEmpty()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            beat.adaptiveProductionPrompts.forEach { prompt ->
                AdaptiveProductionPracticeCard(
                    prompt = prompt,
                    pillar = beat.targetPillar,
                    pillarColor = pillarColor,
                    anchorImageUrl = beat.anchorImageUrl,
                    anchorImageCreditDe = beat.anchorImageCreditDe
                )
            }
        }
    }
}

@Composable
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

    // Each new scenario gets a clean draft and cannot inherit an old assessment.
    beat.mediationScenario?.let { med ->
        var response by rememberSaveable(med.id) { mutableStateOf("") }
        var showModel by rememberSaveable(med.id) { mutableStateOf(false) }
        LaunchedEffect(med.id) {
            response = ""
            showModel = false
            onReset()
        }
        val canAssess = response.trim().length >= 40 && evalState !is SituationEvalUiState.Loading &&
            evalState !is SituationEvalUiState.Success
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
        ) {
            VisualMediationFunnelCard(
                mediationType = med.mediationType.ifBlank { "Sprachmittlung" },
                title = med.title,
                sourceMaterial = med.sourceMaterial,
                recipientContext = med.recipientContext,
                pitfalls = med.criticalPitfallsToAvoid
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.5.dp, palette.borderStroke)
            ) {
                Column(Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                    if (med.cefrDescriptor.isNotBlank()) {
                        Text("CEFR-BESCHREIBER: " + med.cefrDescriptor, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    if (med.targetRegister != "neutral") {
                        Text("REGISTER: " + med.targetRegister, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Text(med.sourceMaterial, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text("Adressat: " + med.recipientContext, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    if (med.criticalPitfallsToAvoid.isNotEmpty()) {
                        Text("Typische Fallstricke:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        med.criticalPitfallsToAvoid.forEach { pit ->
                            Text("· " + pit, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                    DsGhostAction(
                        text = if (showModel) "Muster ausblenden" else "Musterreformulierung ansehen",
                        onClick = { showModel = !showModel },
                        background = palette.elevatedSurface
                    )
                    if (showModel) {
                        Text(med.targetReformulationModel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
            Text("DEINE VERMITTLUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
            Text(
                "Fasse die wesentlichen Informationen für den genannten Adressaten zusammen. Bewahre die Aussage, passe Register und Detailtiefe an und vermeide die markierten Fallstricke.",
                style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary
            )
            OutlinedTextField(
                value = response,
                onValueChange = {
                    response = it.take(5000)
                    if (evalState is SituationEvalUiState.Error) onReset()
                },
                modifier = Modifier.fillMaxWidth().testTag("situation_response_input"),
                minLines = 4,
                enabled = evalState !is SituationEvalUiState.Loading && evalState !is SituationEvalUiState.Success,
                label = { Text("Deine eigene Formulierung") }
            )
            when (evalState) {
                is SituationEvalUiState.Loading -> Text("Deine Antwort wird bewertet …", color = palette.textSecondary)
                is SituationEvalUiState.Error -> Text(evalState.message, color = palette.warningRed)
                else -> Unit
            }
            if (evalState !is SituationEvalUiState.Success) {
                DsGlowButton(
                    text = if (evalState is SituationEvalUiState.Error) "Erneut bewerten" else "Vermittlung bewerten",
                    onClick = { onEvaluate(med.title, med.sourceMaterial, med.recipientContext, response.trim(), beat.targetPillar) },
                    mood = DsMood.PRIMARY,
                    enabled = canAssess,
                    testTag = "situation_assess_btn"
                )
            }
            SituationAssessmentResult(evalState, pillarColor, onComplete)
        }
        return
    }

    beat.personalizedExercise?.let { exercise ->
        var response by rememberSaveable(exercise.id) { mutableStateOf("") }
        LaunchedEffect(exercise.id) {
            response = ""
            onReset()
        }
        val canAssess = response.trim().length >= 40 && evalState !is SituationEvalUiState.Loading &&
            evalState !is SituationEvalUiState.Success
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.5.dp, palette.borderStroke)
            ) {
                Column(Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                    Text("SITUATION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    Text(exercise.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                    Text(exercise.learningObjective, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    if (exercise.context.isNotBlank()) Text("Kontext: " + exercise.context, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    if (exercise.subRegister.isNotBlank()) Text("Register: " + exercise.subRegister, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Text("DEINE AUFGABE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    Text(exercise.speakingTask, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    if (exercise.interactionTask.isNotBlank()) {
                        Text("UNERWARTETE REAKTION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                        Text(exercise.interactionTask, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    }
                    if (exercise.usefulExpressions.isNotEmpty()) {
                        Text("NÜTZLICHE AUSDRÜCKE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                        Text(exercise.usefulExpressions.take(5).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
            Text("DEINE ANTWORT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
            OutlinedTextField(
                value = response,
                onValueChange = {
                    response = it.take(5000)
                    if (evalState is SituationEvalUiState.Error) onReset()
                },
                modifier = Modifier.fillMaxWidth().testTag("situation_response_input"),
                minLines = 4,
                enabled = evalState !is SituationEvalUiState.Loading && evalState !is SituationEvalUiState.Success,
                label = { Text("Deine eigene Formulierung") }
            )
            when (evalState) {
                is SituationEvalUiState.Loading -> Text("Deine Antwort wird bewertet …", color = palette.textSecondary)
                is SituationEvalUiState.Error -> Text(evalState.message, color = palette.warningRed)
                else -> Unit
            }
            if (evalState !is SituationEvalUiState.Success) {
                DsGlowButton(
                    text = if (evalState is SituationEvalUiState.Error) "Erneut bewerten" else "Antwort bewerten",
                    onClick = { onEvaluate(exercise.title, exercise.interactionTask, exercise.learningObjective, response.trim(), exercise.mappedPillar) },
                    mood = DsMood.PRIMARY,
                    enabled = canAssess,
                    testTag = "situation_assess_btn"
                )
            }
            SituationAssessmentResult(evalState, pillarColor, onComplete)
        }
    }
}

@Composable
private fun SituationAssessmentResult(
    state: SituationEvalUiState,
    pillarColor: Color,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current
    val result = (state as? SituationEvalUiState.Success)?.feedback ?: return
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md), modifier = Modifier.fillMaxWidth()) {
        Text("DEIN FEEDBACK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
        Text("Bewertung: " + result.scorePercent + "/100", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (result.registerVerdict.isNotBlank()) Text(result.registerVerdict, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        if (result.dimensionScores.isNotEmpty()) {
            result.dimensionScores.forEach { (name, score) ->
                Text(name + ": " + score + "/100", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }
        if (result.strengthsDe.isNotBlank()) {
            Text("DAS GELANG DIR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
            Text(result.strengthsDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        }
        if (result.upgradedResponseDe.isNotBlank()) {
            Text("C1-FORMULIERUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
            Text(result.upgradedResponseDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        }
        if (result.keyTakeawayDe.isNotBlank()) {
            Text("DAS NIMMST DU MIT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
            Text(result.keyTakeawayDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        }
        DsGlowButton(text = "Weiter", onClick = onComplete, mood = DsMood.PRIMARY, testTag = "situation_complete_btn")
    }
}
@Composable
private fun MediaProbeCard(probe: com.example.domain.model.C1QuizItem, pillarColor: Color) {
    val palette = LocalVibePalette.current
    var selected by rememberSaveable(probe.id) { mutableStateOf<Int?>(null) }
    // Feedback is a lesson, not a verdict (directive §3.5, 29 Nov 2026):
    // correct → the explanation is framed as the WHY; incorrect → the
    // correct form is named and the learner's pick is marked (letter
    // prefixes); difficult → after a wrong pick a first-letter scaffold
    // appears without revealing the answer, and the learner may retry
    // (selection is local only; no evidence is recorded here).
    val wrongPick = selected != null && selected != probe.correctIndex
    val scaffold = if (wrongPick) {
        probe.options.getOrNull(probe.correctIndex)?.firstOrNull()?.let { first ->
            "Tipp: Die richtige Antwort beginnt mit „$first“ — lies den Satz noch einmal und achte auf die Struktur."
        }
    } else null
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        InteractiveExercise(
            prompt = probe.promptDe,
            options = probe.options,
            correctIndex = probe.correctIndex,
            selectedIndex = selected,
            explanation = probe.explanationDe.takeIf { it.isNotBlank() },
            subtitle = scaffold,
            lockAfterSelection = false,
            showOutcomeIcons = true,
            showLetterPrefixes = true,
            correctMessagePrefix = "Warum das stimmt · ",
            wrongMessagePrefix = "Nicht ganz · Richtig ist: „${probe.options.getOrNull(probe.correctIndex) ?: ""}“ · ",
            kickerColor = pillarColor,
            onSelect = { selected = it },
            modifier = Modifier.padding(DsSpace.lg)
        )
    }
}

@Composable
private fun RowScope.VisualMediationBlock(label: String, text: String, color: Color) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.weight(1f).height(80.dp),
        shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.5.dp, color)
    ) {
        Column(
            modifier = Modifier.padding(DsSpace.md),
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaBeatPhaseChips(phase: Int, onPhaseSelected: (Int) -> Unit) {
    val palette = LocalVibePalette.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf("Blindhören", "Notizen", "Antworten (ohne Text)", "Transkript").forEachIndexed { index, label ->
            val active = phase == index
            Surface(
                shape = DsShape.pill,
                color = if (active) palette.primaryAccent else palette.elevatedSurface,
                border = BorderStroke(1.dp, if (active) palette.primaryAccent else palette.borderStroke),
                modifier = Modifier.clip(DsShape.pill).clickable { phase = index }
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (active) com.example.ui.theme.contentColorOnAccent(palette.primaryAccent) else palette.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = DsSpace.sm)
                )
            }
        }
    }
}

@Composable
private fun MediaBeatSpeakingCard(
    mission: AuthenticListeningMission,
    pillarColor: Color,
    onRecordMission: (String, Boolean) -> Unit
) {
    val palette = LocalVibePalette.current
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
            color = palette.elevatedSurface,
            border = BorderStroke(1.dp, palette.borderStroke)
        ) {
            Column(modifier = Modifier.padding(DsSpace.lg), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                Text(
                    "SPRECHEN · OHNE VORLAGE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = pillarColor
                )
                Text(
                    mission.speakingReactionPromptDe.ifBlank {
                        "Nimm Stellung: Was hast du verstanden, wie bewertest du es?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    "Das Transkript bleibt ausgeblendet, bis du im nächsten Schritt danach schaust.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                DsGhostAction(
                    text = "Antwort als Sprachnachricht aufnehmen",
                    onClick = { onRecordMission(mission.id, true) },
                    testTag = "media_beat_speak_reply"
                )
            }
        }
}

@Composable
private fun MediaBeatAudioSection(
    mission: AuthenticListeningMission,
    phase: Int,
    pillarColor: Color,
    audioController: HybridC1AudioController?,
    onWordTapped: (String, String, String, String?) -> Unit,
    savedVocabularyWords: List<String>
) {
    val palette = LocalVibePalette.current
    if (audioController != null && mission.podcastFeedId.isNotBlank()) {
        PodcastPlayerCard(
            mission = com.example.domain.model.asLiveMediaMission(mission),
            audioController = audioController,
            onWordTapped = onWordTapped,
            showTranscript = phase >= 3,
            highlightedWords = savedVocabularyWords
        )
        Text(
            "Folge und Titel stammen aus dem Feed. Ein Transkript liegt nur vor, wenn der Anbieter eines veröffentlicht. Selbstkontrolle, kein bewerteter Hörtest.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            // 28 Nov 2026 (worker A): bare over the stage backdrop;
            // the opaque pill makes it 5.53:1 instead of 1.60:1 at
            // the top.
            modifier = Modifier
                .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    } else {
        // No real feed: offer AI-generated speech from the (fictional)
        // transcript so the learner can still listen, then tap words in
        // the transcript for translation + vocab saving. Honest label.
        if (audioController != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                color = palette.elevatedSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(modifier = Modifier.padding(DsSpace.md), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text("KI-HÖRBEISPIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    Text(
                        "Dieses Hörbeispiel ist eine KI-Stimme aus einem fiktiven Übungstext – kein echter Rundfunkbeitrag.",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                    DsGlowButton(
                        text = if (audioController.activeKey?.startsWith("mis_") == true && audioController.isPlaying)
                            "KI-Stimme stoppen" else "KI-Stimme abspielen",
                        onClick = { audioController.speakMissionTranscript(mission.transcriptDe, mission.id) },
                        mood = DsMood.PRIMARY
                    )
                    if (audioController.isLoading && audioController.activeKey?.startsWith("mis_") == true) {
                        Text("KI-Stimme wird erzeugt …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    audioController.errorMessage?.takeIf { audioController.activeKey?.startsWith("mis_") == true }?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
                    }
                    if (audioController.activeKey?.startsWith("mis_") == true && audioController.durationMs > 0) {
                        LinearProgressIndicator(
                            progress = (audioController.positionMs.toFloat() / audioController.durationMs).coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        // 28 Nov 2026 (worker A): these instructions were bare over
        // the stage backdrop; the opaque pill makes them 12.53:1
        // (textPrimary on elevatedSurface) instead of 3.62:1 at the
        // top of the stage (scrim 0.55).
        when (phase) {
            0 -> Text("Hör zuerst blind: Thema, Sprecherrolle, drei Belege und Unsicherheiten.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            1 -> Text("Dann hörst du mit Notizen bei normaler Geschwindigkeit. Prüfe Namen, Zahlen und Argumentstruktur.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            2 -> Text("Antworte jetzt laut – ohne Vorlage. Erst im nächsten Schritt zeigst du dir das Transkript.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            else -> {
                TappableGermanText(
                    text = mission.transcriptDe,
                    onWordTapped = { word, sentence -> onWordTapped(word, sentence, mission.title, null) },
                    style = DsReadingBody,
                    color = palette.textPrimary
                )
                mission.comprehensionProbes.forEach { probe ->
                    MediaProbeCard(probe = probe, pillarColor = pillarColor)
                }
            }
        }
    }
}

internal fun renderVisualMediaBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onRecordMission: (String, Boolean) -> Unit,
    onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    audioController: HybridC1AudioController? = null,
    savedVocabularyWords: List<String> = emptyList(),
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current
    beat.authenticListeningMission?.let { mission ->
        var phase by rememberSaveable(mission.id) { mutableIntStateOf(0) }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            // Anchor article's topic image as the mission header (16:9); only
            // when the engine carried a credited image, never a substitute.
            TopicImageWithCredit(
                imageUrl = beat.anchorImageUrl,
                creditDe = beat.anchorImageCreditDe,
                creditUrl = null,
                imageModifier = Modifier.aspectRatio(16f / 9f)
            )
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp), color = palette.imprintStageBg, border = BorderStroke(1.5.dp, palette.borderStroke)) {
                Column(modifier = Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(if (mission.authenticityVerified && mission.audioUrl.isNotBlank()) "ECHTES HÖRVERSTEHEN" else "HÖRVERSTEHEN (externer Feed)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    Text(mission.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                    Text("${mission.sourceName} · ${if (mission.authenticityVerified) "Authentizität geprüft" else "Externe Quelle, nicht unabhängig verifiziert"}${if (mission.audioUrl.isBlank()) " · kein eingebettetes Audio" else ""}", style = MaterialTheme.typography.labelSmall, color = if (mission.authenticityVerified) palette.tertiaryAccent else palette.warningRed)
                    Text(mission.listeningConditions, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text(mission.listeningMissionDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
            sourceGenreFor(mission.sourceName, mission.title, mission.podcastFeedId)?.let { genre ->
                SourceGenreVisualCard(genre)
            }
            MediaBeatPhaseChips(phase = phase, onPhaseSelected = { phase = it })
            // Visual support stamped by the generator: speaker/context card,
            // focus cues, replay controls, selective transcript reveal and the
            // post-attempt key-phrase strip. The phase-gated transcript below
            // (phase >= 3) is unchanged.
            if (beat.visualSupport == VisualSupportKind.LISTENING_FOCUS) {
                ListeningSupportCard(
                    data = listeningSupportFromMission(mission),
                    audioController = audioController
                )
            }
            if (phase == 2) {
                MediaBeatSpeakingCard(mission = mission, pillarColor = pillarColor, onRecordMission = onRecordMission)
            }
            MediaBeatAudioSection(mission = mission, phase = phase, pillarColor = pillarColor, audioController = audioController, onWordTapped = onWordTapped, savedVocabularyWords = savedVocabularyWords)
        }
        return
    }

    beat.mediaMission?.let { mission ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
        ) {
            // Visual media card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.5.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(DsSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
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

                    Text(mission.listeningMissionDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }

            // Podcast player with cue-synced tappable transcript (explicit
            // ASR controls live inside the card; nothing auto-transcribes)
            if (audioController != null) {
                PodcastPlayerCard(
                    mission = mission,
                    audioController = audioController,
                    onWordTapped = onWordTapped,
                    modifier = Modifier.fillMaxWidth(),
                    segmentStartSec = mission.segmentStartSec,
                    segmentEndSec = mission.segmentEndSec,
                    highlightedWords = savedVocabularyWords
                )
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
            .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
    ) {
        // Visual delayed transfer card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
            color = palette.imprintStageBg,
            border = BorderStroke(1.5.dp, palette.borderStroke)
        ) {
            Column(
                modifier = Modifier.padding(DsSpace.xxl),
                verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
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
                    "Ruf die Struktur aus der letzten Sitzung ab – ohne Vorlage.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )

                // Visual cue for what to recall
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                    color = palette.goldAccent.copy(alpha = 0.1f),
                    border = BorderStroke(1.5.dp, palette.goldAccent)
                ) {
                    Column(
                        modifier = Modifier.padding(DsSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            Text("ABRUF-ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent)
                            Box(modifier = Modifier.width(24.dp).height(2.dp).background(palette.goldAccent.copy(alpha = 0.4f)))
                        }
                        Text(
                            beat.personalizedExercise?.promptDe ?: "Wende das Gelernte in einem neuen Kontext an.",
                            // The recall target is the task sentence — the
                            // dominant element (directive §3.5): large
                            // Spectral, not a body-text line.
                            style = DsArticleTitle,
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

/**
 * G9 legibility contract (29 Nov 2026 — see
 * docs/qa/session-stage-legibility-2026-11-29.md): backdrops are atmosphere,
 * not competition. The per-accent backdrops draw at 0.04–0.06 alpha, the
 * radial scrim below only deepens the ink toward the edges, and the top bar
 * and empty card sit on 0.92-opaque surfaces — so the sentence and the task
 * stay legible on every stage width. If a backdrop ever reduces legibility
 * by any amount, the backdrop loses.
 */
@Composable
private fun SessionAmbientBackdrop(
    palette: com.example.ui.theme.VibePalette,
    pillarColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            // Match the actual AccentStyle colors (set by the styled palette),
            // not stale hard-coded values — otherwise these premium backdrops
            // never render and every session falls back to a flat gradient.
            // 28 Nov 2026 (completion run, worker A): compared against the
            // AccentStyle tokens, not hard-coded hexes — the old Zinnober hex
            // #D64B45 silently stopped matching here when the accent was
            // revised to #F0705F, which would have dropped Zinnober sessions
            // to the flat fallback gradient.
            pillarColor == AccentStyle.ZINNOBER.accent -> TrackTelemetryGrid(palette = palette)
            pillarColor == AccentStyle.LAGUNE.accent -> EnergyFlowBackdrop(palette = palette)
            pillarColor == AccentStyle.SAFRAN.accent -> PitchZonesBackdrop(palette = palette)
            else -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = Brush.verticalGradient(listOf(palette.canvasBg, palette.canvasBg.copy(alpha = 0.95f), palette.canvasBg)))
                    }
                }
            }
        }

        // Size-relative radial scrim (29 Nov 2026, G9): the old fixed
        // pixels — center Offset(300f, 180f), radius 600f — did not cover
        // wide/tablet stages. A Canvas draw scope supplies the stage size,
        // so the scrim now scales with the stage it covers. A plain
        // Modifier.background cannot see the size, hence the Canvas.
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, palette.canvasBg.copy(alpha = 0.15f), palette.canvasBg.copy(alpha = 0.35f)),
                    center = Offset(size.width * 0.5f, size.height * 0.22f),
                    radius = maxOf(size.width, size.height) * 0.75f
                )
            )
        }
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

// DynoGraphBackdrop deleted 29 Nov 2026 (worker W5): private to this file
// with zero call sites — the accent switch in SessionAmbientBackdrop only
// ever selected TrackTelemetryGrid / EnergyFlowBackdrop / PitchZonesBackdrop.
// See directive §4.1 (dead code is deleted, not left "for later").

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
/** Content-grounded check questions for an external media step (pilot listening/video). */
@Composable
private fun PilotMediaQuizCard(
    questions: List<MediaQuizQuestion>,
    pillarColor: Color,
    onFirstChoiceComplete: (Map<Int, Boolean>) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    val presentedQuestions = remember(questions) { questions.map { it.shuffledOptions() } }
    val selected = remember(questions) { mutableStateMapOf<Int, Int>() }
    // First tap per question is the comprehension evidence; later taps are practice.
    val firstChoice = remember(questions) { mutableStateMapOf<Int, Boolean>() }
    var firstChoiceReported by remember(questions) { mutableStateOf(false) }
    DsCard {
        Text("VERSTÄNDNIS-CHECK · AUS DEM GEPRÜFTEN INHALT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
        Text("Antworte aus dem Gehörten beziehungsweise Gesehenen. Die Fragen prüfen den von uns per Transkript geprüften Inhalt, keine Vermutungen.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        presentedQuestions.forEachIndexed { questionIndex, question ->
            // Feedback is a lesson, not a verdict (directive §3.5, 29 Nov
            // 2026): the explanation is framed as the WHY, the correct
            // form is named on a wrong pick, the learner's pick is marked
            // (letter prefixes), and a first-letter scaffold appears after
            // a wrong pick without revealing the answer.
            val picked = selected[questionIndex]
            val scaffold = if (picked != null && picked != question.correctIndex) {
                question.options.getOrNull(question.correctIndex)?.firstOrNull()?.let { first ->
                    "Tipp: Die richtige Antwort beginnt mit „$first“ — hör bzw. lies noch einmal und achte auf die Struktur."
                }
            } else null
            InteractiveExercise(
                prompt = question.question,
                options = question.options,
                correctIndex = question.correctIndex,
                selectedIndex = selected[questionIndex],
                explanation = question.explanation,
                subtitle = scaffold,
                lockAfterSelection = false,
                showLetterPrefixes = true,
                correctMessagePrefix = "Warum das stimmt · ",
                wrongMessagePrefix = "Nicht ganz · Richtig ist: „${question.options.getOrNull(question.correctIndex) ?: ""}“ · ",
                optionTestTagPrefix = "pilot_media_quiz_${questionIndex}_",
                onSelect = { optionIndex ->
                    selected[questionIndex] = optionIndex
                    if (questionIndex !in firstChoice) {
                        firstChoice[questionIndex] = (optionIndex == question.correctIndex)
                        if (!firstChoiceReported && firstChoice.size == presentedQuestions.size) {
                            firstChoiceReported = true
                            onFirstChoiceComplete(firstChoice.toMap())
                        }
                    }
                }
            )
        }
    }
}
