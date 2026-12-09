package com.example.ui.screens

import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.VisualSupportKind
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1Pillar
import com.example.domain.model.ComprehensionProbe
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
import com.example.ui.components.WordLookupUiState
import com.example.audio.HybridC1AudioController
import com.example.audio.DialogueTtsController
import com.example.audio.PodcastEpisodeItem
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.components.PublisherMediaPage
import com.example.ui.components.WordMeaningSheet
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.components.VisualMemoryCard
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
import com.example.ui.components.visuallearning.DiscussionMapCard
import com.example.ui.components.visuallearning.GrammarVisualChoice
import com.example.ui.components.visuallearning.KonnektorenArgumentMap
import com.example.ui.components.visuallearning.ListeningSupportCard
import com.example.ui.components.visuallearning.SpeakingScaffoldCard
import com.example.ui.components.visuallearning.TextStructure
import com.example.ui.components.visuallearning.WritingAnnotatedDraft
import com.example.ui.components.visuallearning.WritingStructureCard
import com.example.ui.components.visuallearning.argumentMapForPassage
import com.example.ui.components.visuallearning.discussionMapFromTopic
import com.example.ui.components.visuallearning.enrichTextStructure
import com.example.ui.components.visuallearning.listeningSupportFromMission
import com.example.ui.components.visuallearning.paragraphsFromText
import com.example.ui.components.visuallearning.selectGrammarVisual
import com.example.ui.components.visuallearning.speakingScaffoldFromExercise
import com.example.ui.components.visuallearning.speakingScaffoldFromPrompt
import com.example.ui.components.visuallearning.writingStructureFromProductionPrompt
import com.example.ui.components.visuallearning.writingStructureFromPrompt
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsSkeletonLine
import com.example.ui.ds.DsSpace
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlinx.coroutines.launch
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.settings.DraftPrefs
import com.example.data.settings.draftsDataStore
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.aspectRatio
import com.example.ui.components.TopicImageWithCredit
import com.example.ui.components.SourceGenreVisualCard
import com.example.ui.components.sourceGenreFor
import com.example.audio.speedLabel
import androidx.compose.ui.graphics.Path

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
    onListeningFreeResponse: (String, String, String) -> Unit = { _, _, _ -> },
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
    // 6 Dec 2026 (worker 3, owner bug "daily sessions have no action"): wired by the session
    // player with its own skip path; a beat without payload offers one primary advance action
    // instead of a dead card. Null keeps the card action-free for direct renders (tests).
    onSkipStep: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val queue = controlState.dailySessionQueue
    // One signal accent: amber. Pillar identity lives in label + icon, not hue.
    // Lane J (3 Dec 2026 Berlin, Instinct): amber/signal is banned; the signal accent is PaletteB violet.
    val pillarColor = com.example.ui.ds.PaletteB.AccentVioletLight

    // Visual beat type mapping
    val visualBeatType = resolveVisualBeatType(beat)

    Box(modifier = modifier.fillMaxSize()) {
        // Theme ambient backdrop
        // 4 Dec 2026 (redesign worker 1): immersive accent backdrop per beat type replaces the flat ambient gradient.
        val (beatAccent, beatScene) = beatLook(visualBeatType)
        com.example.ui.ds.ImmersiveBackdrop(accent = beatAccent, decor = com.example.ui.ds.HeroDecor.Dots) {}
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
                BeatHeader(beat = beat, accent = beatAccent, scene = beatScene)
                // Text des Tages (8 Dec 2026): collapsed card on the one beat the plan attached it to; absent offline / empty pool.
                beat.realText?.let { realText ->
                    RealTextAttachmentCard(realText, modifier = Modifier.padding(horizontal = DsSpace.lg, vertical = DsSpace.md))
                }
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
                    VisualBeatEmptyCard(beat = beat, pillarColor = pillarColor, onSkipStep = onSkipStep)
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
                        renderVisualLessonBeat(beat, module, pillarColor, onWordTapped, onRecordReadingResult, audioController, onRecordRepoStep, pilotInitialStage, pilotResumeStage, onPilotStageAdvanced, onPilotMediaQuizResult, onListeningFreeResponse, onPilotPuzzleFirstWrong, onPilotPuzzleSolved, onPilotRecallFirstChoice, onPilotContextFirstChoice, onSlideCheckpoint, onOpenLessonArticle, onRateSrsCard) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                    VisualBeatType.VISUAL_STORY -> {
                        renderVisualStoryBeat(beat, pillarColor, onRecordReadingResult) {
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
                        renderVisualMediaBeat(beat, pillarColor, onRecordMediaMission, onWordTapped, audioController, controlState.savedVocabularyWords, onListeningFreeResponse) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                    VisualBeatType.VISUAL_TRANSFER -> {
                        renderVisualTransferBeat(beat, pillarColor) {
                            onBeatCompleted(beat.id, beat.beatType.name)
                        }
                    }
                    VisualBeatType.UNKNOWN -> {
                        // TRACK B (6 Dec 2026, worker 3): a beat type this build does not
                        // recognize gets the honest unknown card — never a guessed
                        // renderer. Its advance is the session's skip path = Viewed only.
                        VisualBeatUnknownCard(beat = beat, pillarColor = pillarColor, onSkipStep = onSkipStep)
                    }
                }

                // Authentic lesson stage: response + assessed advancement.
                // Advancement happens ONLY on assessment success — never via
                // the generic continue below.
                val authLessonId = beat.authenticLessonId
                val authStageId = beat.authenticLessonStageId
                if (authLessonId != null && authStageId != null) {
                    AuthenticStageResponseCard(
                        beat = beat,
                        assessmentState = authenticAssessmentState,
                        pillarColor = pillarColor,
                        onSubmit = { response ->
                            onSubmitAuthenticStage(
                                authLessonId,
                                authStageId,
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

            // Bottom continue button — only for beats that do not own their
            // completion (assessed stages and the TRANSFER recall do).
            val authenticStagePassed =
                (authenticAssessmentState as? AuthenticAssessmentUiState.Success)
                    ?.takeIf { it.stageId == beat.authenticLessonStageId } != null
            if (showGenericContinue(beat, authenticStagePassed)) {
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
// Visual beat type resolution and the empty-beat card live in
// VisualBeatTypes.kt (split out 1 Dec 2026).

// ============================================================
// Top Bar
// ============================================================

// ============================================================
// Bottom Action
// ============================================================

@Composable
internal fun VisualBeatBottomAction(
    beat: DailySessionBeat,
    pillarColor: Color,
    onContinue: () -> Unit
) {
    val palette = LocalVibePalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, com.example.ui.ds.Immersive.Base.copy(alpha = 0.85f))))
            .padding(horizontal = DsSpace.screenX, vertical = DsSpace.md)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            BeatPrimary(text = "Weiter zum nächsten Schritt", onClick = onContinue, testTag = "beat_continue_btn")
            // 6 Dec 2026 (worker 3, owner directive P0.1): the generic continue is
            // Viewed-only (P0.1a: it records no practice evidence). A passive beat
            // says so under the button; an interactive beat earns Practised/
            // Assessed through its own interaction, which carries its own state.
            if (!beatHasPracticeInteraction(beat)) {
                Text(
                    "Zählt als angesehen, nicht als geübt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.testTag("beat_continue_viewed_note")
                )
            }
        }
    }
}

/** Accent and vector scene per beat type, so every step has its own look. */
private fun beatLook(type: VisualBeatType): Pair<com.example.ui.ds.SkillAccent, com.example.ui.ds.SceneKind> = when (type) {
    VisualBeatType.VISUAL_LESSON -> com.example.ui.ds.SkillAccent.Lesen to com.example.ui.ds.SceneKind.Lesen
    VisualBeatType.VISUAL_STORY -> com.example.ui.ds.SkillAccent.Lesen to com.example.ui.ds.SceneKind.Lesen
    VisualBeatType.VISUAL_MEMORY -> com.example.ui.ds.SkillAccent.Pruefung to com.example.ui.ds.SceneKind.Kompass
    VisualBeatType.VISUAL_PRODUCTION -> com.example.ui.ds.SkillAccent.Schreiben to com.example.ui.ds.SceneKind.Schreiben
    VisualBeatType.VISUAL_SITUATION -> com.example.ui.ds.SkillAccent.Sprechen to com.example.ui.ds.SceneKind.Sprechen
    VisualBeatType.VISUAL_MEDIA -> com.example.ui.ds.SkillAccent.Hoeren to com.example.ui.ds.SceneKind.Hoeren
    VisualBeatType.VISUAL_TRANSFER -> com.example.ui.ds.SkillAccent.Pruefung to com.example.ui.ds.SceneKind.Kompass
    VisualBeatType.UNKNOWN -> com.example.ui.ds.SkillAccent.Pruefung to com.example.ui.ds.SceneKind.Kompass
}

/**
 * Compact step header: kicker + big title on the left, a 84dp vector scene mark on the right.
 * Kept short on purpose so the first interaction of every beat stays above the fold.
 */
@Composable
private fun BeatHeader(beat: DailySessionBeat, accent: com.example.ui.ds.SkillAccent, scene: com.example.ui.ds.SceneKind) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg).padding(top = DsSpace.sm, bottom = DsSpace.xs).testTag("beat_header"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                beat.targetPillar.shortLabel.uppercase(),
                style = com.example.ui.ds.DaylightLabel,
                color = accent.glow
            )
            Text(
                beat.title,
                style = androidx.compose.ui.text.TextStyle(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
                color = Color.White,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        com.example.ui.ds.SkillScene(scene, accent, Modifier.size(52.dp).alpha(0.75f))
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
    onListeningFreeResponse: (String, String, String) -> Unit = { _, _, _ -> },
    onPilotPuzzleFirstWrong: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onPilotPuzzleSolved: (String) -> Unit = {},
    onPilotRecallFirstChoice: (String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onPilotContextFirstChoice: (String, String, String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSlideCheckpoint: (C1Pillar, Int, Boolean) -> Unit = { _, _, _ -> },
    onOpenLessonArticle: (String) -> Unit = {},
    onRateSrsCard: (C1VocabCard, Int) -> Unit = { _, _ -> },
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
        Column(Modifier.fillMaxWidth().beatStage(com.example.ui.ds.SkillAccent.Lesen).padding(horizontal = DsSpace.lg, vertical = DsSpace.lg).testTag("unit_visual_deck"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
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
                BeatPrimary(text = "Weiter zum Wortschatz", onClick = { advanceTo(1) })
                BeatGhost(text = "Zurück zur Erklärung", onClick = { showPuzzle = false })
            }
        }
        }
        pilotStageDeckPuzzle()
        return
    }
    if (unit != null && pilotStage == 1) {
        @Composable
        fun pilotStageVocab() {
        Column(Modifier.fillMaxWidth().beatStage(com.example.ui.ds.SkillAccent.Lesen).padding(horizontal = DsSpace.lg, vertical = DsSpace.lg).testTag("pilot_vocab_step"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            val vocabWords = remember(unit) {
                unit.content.expressions.map { vocabWordFrom(it, "Wortschatz") } +
                    unit.listeningEpisode?.keyTerms.orEmpty().map { vocabWordFrom(it, "Podcast") } +
                    unit.video?.keyTerms.orEmpty().map { vocabWordFrom(it, "Video") }
            }
            // 6 Dec 2026 (worker 3, owner directive interaction-first): self-ratings feed
            // the SRS through the same path VisualMemoryBeat uses — but only for words that
            // ARE real curriculum cards (exact normalized phrase match). Unit frames without
            // a card stay self-check; no rating is invented for them.
            val vocabContext = androidx.compose.ui.platform.LocalContext.current
            val vocabCards = remember(unit) {
                C1CurriculumRepository.getInstance(
                    vocabContext.applicationContext
                ).getAllVocabCards()
            }
            val vocabWordsWithIds = remember(unit, vocabCards) {
                vocabWords.map { it.copy(cardId = matchVocabCardId(it.phrase, vocabCards)) }
            }
            val vocabCardsById = remember(vocabCards) { vocabCards.associateBy { it.id } }
            Text("Wörter zu „${unit.title}“", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            VocabWordCards(
                words = vocabWordsWithIds,
                onSpeak = { audioController?.speakPhrase(it) },
                onRate = forwardSrsRating(vocabCardsById, onRateSrsCard)
            )
            BeatPrimary(text = "Weiter zum Hören", onClick = { advanceTo(2) })
        }
        }
        pilotStageVocab()
        return
    }
    if (unit != null && pilotStage == 2) {
        @Composable
        fun pilotListeningEpisodeCard(episode: ListeningEpisodeInfo?, playableEpisode: PodcastEpisodeItem?) {
            IvoryCard {
                val palette = LocalVibePalette.current
                Text("HÖREN · GLEICHES THEMA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                ListeningDrawing()
                if (episode != null) {
                    Text(episode.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = com.example.ui.ds.InstrumentSerifFamily, fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text(episode.task, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    // One short source line. Whether the audio plays in the app is visible from the player itself.
                    Text(
                        "Quelle: ${episode.sourceLabel ?: hostOf(episode.url)} · " +
                            (if (episode.review == "metadata_only") "nur Quellseite geprüft" else "Transkript geprüft") +
                            (if (episode.optionalWarmup) " · Warm-up, optional" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                } else {
                    Text("Für diese Einheit ist noch kein Hörbeitrag kuratiert.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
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
                IvoryCard {
                    val palette = LocalVibePalette.current
                    Text(
                        "DIALOG DER EINHEIT · MITLESEN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("unit_listening_dialogue")
                    )
                    Text(
                        "Synthetische Stimme",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("unit_listening_voice_label")
                    )
                    val speakers = remember(unit.id) { unit.content.listening.lines().map { it.substringBefore(": ", "") }.filter { it.isNotBlank() }.distinct().take(4) }
                    val signal = com.example.ui.ds.PaletteB.AccentVioletLight
                    val ivoryC = com.example.ui.ds.DaylightColors.Ivory
                    @Composable
                    fun Avatar(name: String, size: androidx.compose.ui.unit.Dp, ring: Boolean) {
                        Box(
                            Modifier.size(size).clip(androidx.compose.foundation.shape.CircleShape)
                                .background(ivoryC.copy(alpha = 0.10f))
                                .border(if (ring) 2.dp else 1.dp, if (ring) signal else ivoryC.copy(alpha = 0.3f), androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(name.take(1).uppercase(), style = androidx.compose.ui.text.TextStyle(fontFamily = com.example.ui.ds.InstrumentSerifFamily, fontSize = (size.value * 0.46f).sp, color = ivoryC))
                        }
                    }
                    Row(Modifier.fillMaxWidth().testTag("dialogue_avatar_strip"), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        speakers.forEachIndexed { i, name ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Avatar(name, 52.dp, ring = i == 0)
                                Text(name.take(10), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                            }
                        }
                    }
                    unit.content.listening.lines().forEach { line ->
                        if (line.isBlank()) return@forEach
                        val speaker = line.substringBefore(": ", missingDelimiterValue = "")
                        if (speaker.isBlank() || speaker == line) {
                            Text(line, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        } else {
                            val right = speakers.indexOf(speaker) % 2 == 1
                            val bubble: @Composable () -> Unit = {
                                Box(
                                    Modifier.widthIn(max = 270.dp)
                                        .background(if (right) signal.copy(alpha = 0.2f) else ivoryC.copy(alpha = 0.10f), androidx.compose.foundation.shape.RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (right) 18.dp else 4.dp, bottomEnd = if (right) 4.dp else 18.dp))
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        buildAnnotatedString {
                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = signal)) { append("$speaker: ") }
                                            append(line.substringAfter(": "))
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (right) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
                                if (!right) { Avatar(speaker, 30.dp, false); Spacer(Modifier.width(8.dp)) }
                                bubble()
                                if (right) { Spacer(Modifier.width(8.dp)); Avatar(speaker, 30.dp, false) }
                            }
                        }
                    }
                    BeatGhost(
                        text = if (dialogueTts.isSpeaking) "Vorlesen … (Stoppen)" else "Vorlesen",
                        onClick = {
                            if (dialogueTts.isSpeaking) dialogueTts.stop() else dialogueTts.speak(unit.content.listening)
                        },
                        testTag = "dialogue_play"
                    )
                    BeatGhost(
                        text = "Wiederholen",
                        onClick = { dialogueTts.replay() },
                        testTag = "dialogue_replay"
                    )
                    BeatGhost(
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
                IvoryCard {
                    val palette = LocalVibePalette.current
                    Text(
                        "SPRECHEN · LAUT AUSSPRECHEN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("unit_speaking_task")
                    )
                    Text(
                        "Sprich die Aufgabe laut aus, bevor du weiterliest.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        speakingTask,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    BeatGhost(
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
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(
                        "SCHRITT 5/6 · INTERAKTION · ZU ZWEIT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("unit_interaction_task")
                    )
                    Text(
                        "Spiele die Situation zu zweit oder allein in beiden Rollen.",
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
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(
                        "SCHRITT 6/6 · TRANSFER · NEUE SITUATION",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary,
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

        @Composable
        fun pilotStageListening() {
        val episode = unit.listeningEpisode
        val playableEpisode = if (episode?.audioUrl != null && audioController != null) {
            PodcastEpisodeItem(
                feedId = "curated_lesson",
                sourceName = hostOf(episode.url),
                title = episode.title,
                audioUrl = episode.audioUrl.orEmpty(),
                pubDate = "",
                durationLabel = "Episoden-Audio",
                summaryDe = episode.task,
                sourceUrl = episode.url
            )
        } else {
            null
        }
        Column(Modifier.fillMaxWidth().beatStage(com.example.ui.ds.SkillAccent.Hoeren).padding(horizontal = DsSpace.lg, vertical = DsSpace.lg).testTag("pilot_listening_step"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            pilotListeningEpisodeCard(episode, playableEpisode)
            pilotListeningDialogueSpeakingCards()
            pilotListeningInteractionTransferCards()
            if (episode != null && playableEpisode == null) {
                Text(
                    if (episode.audioUrl.isNullOrBlank()) {
                        // 6 Dec 2026 (worker 3): no verification claim ("geprüft") without a real check.
                        "Die Publisher-Seite ist eingebettet; ohne Audiodatei ist keine Transkription verfügbar."
                    } else {
                        "Die Publisher-Seite ist eingebettet; In-App-Audio ist hier nicht verfügbar."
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
                androidx.compose.runtime.CompositionLocalProvider(LocalVibePalette provides com.example.ui.ds.daylightIvoryCardPalette(LocalVibePalette.current)) {
                androidx.compose.material3.MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = com.example.ui.ds.PaletteB.AccentVioletLight)) {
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
                    scrollableContent = false,
                    onWorkflowQuizResult = { firstChoice ->
                        unit?.id?.let {
                            onPilotMediaQuizResult(
                                it,
                                PilotSessionRetention.MEDIA_KIND_LISTENING,
                                firstChoice,
                                episode.quiz.size
                            )
                        }
                    },
                    onFreeResponse = onListeningFreeResponse
                )
                }
                }
            }
            BeatPrimary(text = "Weiter zum Video", onClick = { advanceTo(3) })
        }
        }
        pilotStageListening()
        return
    }
    if (unit != null && pilotStage == 3) {
        @Composable
        fun pilotStageVideo() {
        val video = unit.video
        Column(Modifier.fillMaxWidth().beatStage(com.example.ui.ds.SkillAccent.Hoeren).padding(horizontal = DsSpace.lg, vertical = DsSpace.lg).testTag("pilot_video_step"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                Text("SCHRITT 4/6 · VIDEO · GLEICHES THEMA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                if (video != null) {
                    Text(video.title, style = com.example.ui.ds.daylightSerif(26.sp), color = palette.textPrimary)
                    Text("Aufgabe: ${video.task}", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text(
                        "Externer Link (${hostOf(video.url)}). " + if (video.review == "reviewed_transcript") "Inhalt von uns per Transkript geprüft." else "Von uns bisher nur die Seite geprüft, nicht der Inhalt.",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                    BeatGhost(text = "Video öffnen", onClick = { uriHandler.openUri(video.url) })
                } else {
                    Text("Für diese Einheit ist noch kein Video kuratiert.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }
            video?.let {
                DaylightNightScope {
                com.example.ui.components.VideoLearningPlayer(
                    resourceUrl = it.url,
                    title = it.title,
                    onWordTapped = { word, sentence ->
                        onWordTapped(word, sentence, it.title, it.url)
                    },
                    onOpenOriginal = { uriHandler.openUri(it.url) },
                    modifier = Modifier.fillMaxWidth(),
                    showSourcePill = false,
                    showOpenLink = false
                )
                }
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
            BeatPrimary(text = "Weiter zum Text", onClick = { advanceTo(4) }, mood = pillarMood(beat.targetPillar))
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
        Column(Modifier.fillMaxWidth().beatStage(com.example.ui.ds.SkillAccent.Pruefung).padding(horizontal = DsSpace.lg, vertical = DsSpace.lg).testTag("pilot_recall_step"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            // Lane J (3 Dec 2026 Berlin, Instinct): flat, no card around the recall prompt.
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                Text("SCHRITT 6/6 · RÜCKBLICK OHNE HILFE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                Text("Schreib Kernideen und Redemittel aus dem Gedächtnis auf. Danach deckst du die Musterlösung auf.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                androidx.compose.material3.TextField(
                    value = retrievalText,
                    onValueChange = { retrievalText = it },
                    enabled = !solutionRevealed,
                    minLines = 3,
                    placeholder = { Text("Dein Abruf aus dem Gedächtnis …") },
                    shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                    colors = androidx.compose.material3.TextFieldDefaults.colors(
                        focusedContainerColor = palette.cardSurface,
                        unfocusedContainerColor = palette.cardSurface,
                        disabledContainerColor = palette.cardSurface,
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        disabledTextColor = palette.textSecondary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("pilot_recall_input")
                )
                if (!solutionRevealed) {
                    BeatGhost(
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
            BeatPrimary(text = "Einheit abschließen", onClick = {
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
                    Column {
                        InteractiveExercise(
                            kicker = "ABRUFFRAGE ${taskIndex + 1}/${passage.comprehensionTasks.size} · ${currentTask.type}",
                            kickerColor = palette.textSecondary,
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
                                    BeatPrimary(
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
        val lessonAppContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
        val anchor = remember(unit?.id) {
            unit?.id?.let {
                C1CurriculumRepository.getInstance(
                    lessonAppContext
                ).getAuthenticAnchor(it)
            }
        }
        val readingFooterExtra: @Composable ColumnScope.() -> Unit = {
            if (!retrievalMode || showText) {
                if (glosses.isNotEmpty()) {
                    Text("MARKANTE WÖRTER · IM TEXT MARKIERT, HIER ERKLÄRT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                    glosses.forEachIndexed { glossIndex, gloss ->
                        val glossOpen = openGloss == glossIndex
                        Surface(
                            shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                            color = if (glossOpen) com.example.ui.ds.Immersive.Glass else androidx.compose.ui.graphics.Color.Transparent,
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
                if (!retrievalMode) BeatPrimary(
                    text = "Abruffragen starten",
                    onClick = { retrievalMode = true; showText = false },
                    mood = pillarMood(beat.targetPillar)
                ) else BeatGhost(
                    text = "Text wieder ausblenden",
                    onClick = { showText = false }
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Der Text ist versteckt. Antworte aus dem Gedächtnis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                BeatGhost(
                    text = "Text zum Nachprüfen öffnen",
                    onClick = { showText = true }
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().beatStage(com.example.ui.ds.SkillAccent.Lesen).padding(horizontal = DsSpace.lg, vertical = DsSpace.lg),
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
                kickerColor = palette.textSecondary,
                wrapInStageSurface = false,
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
    onRecordReadingResult: (String, C1Pillar, Map<Int, Boolean>, Int) -> Unit,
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

    // 6 Dec 2026 (worker 3, owner directive interaction-first): watching the scenes is
    // Viewed. The module's close button no longer completes the beat; it reveals one
    // comprehension question whose FIRST answer is the Practised evidence
    // (recordReadingCardResult, first-choice-only). A story without an authored probe
    // stays passive and advances via the generic continue as Viewed.
    val probe = exercise.comprehensionTasks.firstOrNull()
    var scenesDone by rememberSaveable(beat.id) { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        VisualStoryModule(
            sceneType = sceneType,
            title = exercise.situationDe ?: "Situation",
            visualMetaphor = metaphor,
            keyInsight = exercise.learningObjective,
            pillarColor = pillarColor,
            onSceneComplete = { scenesDone = true }
        )
        if (scenesDone && probe != null) {
            StoryComprehensionQuestion(
                probe = probe,
                exerciseId = exercise.id,
                pillar = beat.targetPillar,
                pillarColor = pillarColor,
                onRecordReadingResult = onRecordReadingResult,
                onComplete = onComplete
            )
        }
    }
}

/**
 * The one comprehension question that turns a story beat from Viewed into Practised
 * (6 Dec 2026, worker 3). Only the first tap is evidence; later taps re-pick locally
 * without rewriting it. Internal for the behavioural test.
 */
@Composable
internal fun StoryComprehensionQuestion(
    probe: ComprehensionProbe,
    exerciseId: String,
    pillar: C1Pillar,
    pillarColor: Color,
    onRecordReadingResult: (String, C1Pillar, Map<Int, Boolean>, Int) -> Unit,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current
    var selected by rememberSaveable(exerciseId) { mutableStateOf<Int?>(null) }
    var practisedRecorded by rememberSaveable(exerciseId) { mutableStateOf(false) }
    InteractiveExercise(
        kicker = "VERSTÄNDNIS-FRAGE · ZÄHLT ALS GEÜBT",
        kickerColor = palette.textSecondary,
        prompt = probe.question,
        options = probe.options,
        correctIndex = probe.correctIndex,
        selectedIndex = selected,
        explanation = probe.acceptableInterpretations.firstOrNull()?.takeIf { it.isNotBlank() },
        subtitle = if (selected != null && selected != probe.correctIndex) {
            probe.options.getOrNull(probe.correctIndex)?.firstOrNull()?.let { first ->
                "Tipp: Die richtige Antwort beginnt mit „$first“."
            }
        } else null,
        lockAfterSelection = false,
        showLetterPrefixes = true,
        correctMessagePrefix = "Warum das stimmt · ",
        wrongMessagePrefix = "Nicht ganz · Richtig ist: „${probe.options.getOrNull(probe.correctIndex) ?: ""}“ · ",
        optionTestTagPrefix = "story_quiz_",
        onSelect = { index ->
            if (!practisedRecorded) {
                practisedRecorded = true
                onRecordReadingResult(exerciseId, pillar, mapOf(0 to (index == probe.correctIndex)), 1)
            }
            selected = index
        },
        footer = {
            if (selected != null) {
                BeatPrimary(
                    text = "Schritt abschließen",
                    onClick = onComplete,
                    mood = pillarMood(pillar),
                    testTag = "story_quiz_complete"
                )
            }
        }
    )
}

/** Canonical teaching diagram per pillar for the no-image practice fallback. */
internal fun practiceDiagramFor(pillar: C1Pillar): Triple<VisualDiagramType, String, String> = when (pillar) {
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
                border = null,
                modifier = Modifier.clip(DsShape.pill).clickable { onPhaseSelected(index) }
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
            border = null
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
                // 7 Dec 2026: this used to be a "record" button that recorded nothing yet wrote a 100 %
                // listening observation. Honest version: speak aloud, nothing is stored or scored.
                Text(
                    "Sprich deine Antwort laut. Sie wird nicht aufgenommen und nicht bewertet.",
                    modifier = Modifier.testTag("media_beat_speak_reply"),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
            }
        }
}

@Composable
internal fun RealVideoAttachmentCard(video: com.example.domain.engine.RealVideoAttachment) {
    val palette = LocalVibePalette.current
    var open by rememberSaveable(video.id) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().testTag("session_real_video"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Text("ORIGINALVIDEO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
        Text(video.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        Text(
            "Quelle: ${video.sourceName} · kommt beim Abspielen direkt vom Sender, nichts davon ist gespeichert",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        if (open && video.youTubeId != null) {
            com.example.ui.components.YouTubeLearningPlayer(
                videoId = video.youTubeId.orEmpty(),
                title = video.title,
                sourceName = video.sourceName,
                modifier = Modifier.fillMaxWidth().testTag("session_real_video_player")
            )
        } else if (open) {
            com.example.ui.components.VideoLearningPlayer(
                resourceUrl = video.pageUrl,
                title = video.title,
                directVideoUrl = video.videoUrl,
                showSourcePill = false,
                showOpenLink = false,
                modifier = Modifier.fillMaxWidth().testTag("session_real_video_player")
            )
        }
        DsGhostAction(
            text = if (open) "Video ausblenden" else "Originalvideo einblenden",
            onClick = { open = !open },
            testTag = "session_real_video_toggle"
        )
    }
}

@Composable
internal fun renderVisualMediaBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onRecordMission: (String, Boolean) -> Unit,
    onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    audioController: HybridC1AudioController? = null,
    savedVocabularyWords: List<String> = emptyList(),
    onListeningFreeResponse: (String, String, String) -> Unit = { _, _, _ -> },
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
            // Lane J (3 Dec 2026 Berlin, Instinct): flat listening header, no box, neutral labels.
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = DsSpace.sm), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(if (mission.authenticityVerified && mission.audioUrl.isNotBlank()) "ECHTES HÖRVERSTEHEN" else "HÖRVERSTEHEN (externer Feed)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                    Text(mission.title, style = com.example.ui.ds.daylightSerif(26.sp), color = palette.textPrimary)
                    Text("${mission.sourceName} · ${if (mission.authenticityVerified) "Authentizität geprüft" else "Externe Quelle, nicht unabhängig verifiziert"}${if (mission.audioUrl.isBlank()) " · kein eingebettetes Audio" else ""}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Text(mission.listeningConditions, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text(mission.listeningMissionDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
            sourceGenreFor(mission.sourceName, mission.title, mission.podcastFeedId)?.let { genre ->
                SourceGenreVisualCard(genre)
            }
            // Real media (8 Dec 2026): a publisher video next to the audio mission, only when the plan carried one
            // (online, listening day). Collapsed until asked for, so nothing loads or plays on its own.
            beat.realVideo?.let { video -> RealVideoAttachmentCard(video) }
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
                border = null
            ) {
                Column(
                    modifier = Modifier.padding(DsSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                    scrollableContent = false,
                    segmentStartSec = mission.segmentStartSec,
                    segmentEndSec = mission.segmentEndSec,
                    highlightedWords = savedVocabularyWords,
                    onFreeResponse = onListeningFreeResponse
                )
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
    // Lane J (3 Dec 2026 Berlin, Instinct): flat quiz, no card, neutral kicker.
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        Text("VERSTÄNDNIS-CHECK · AUS DEM GEPRÜFTEN INHALT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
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
