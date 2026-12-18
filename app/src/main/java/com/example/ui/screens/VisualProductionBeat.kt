package com.example.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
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

// Moved unchanged out of VisualSessionBeat.kt (2 Dec 2026, Instinct): behaviour-preserving split.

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
    onSaveWritingSubmission: (String, String, String, String?, com.example.domain.model.WritingDiagnosticResult) -> Unit = { _, _, _, _, _ -> },
    editorialRoom: Boolean = false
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
        var showOutline by rememberSaveable(prompt.id) { mutableStateOf(!editorialRoom) }
        var initialResult by remember(prompt.id) { mutableStateOf<com.example.domain.model.WritingDiagnosticResult?>(null) }
        var revisionResult by remember(prompt.id) { mutableStateOf<com.example.domain.model.WritingDiagnosticResult?>(null) }
        /** Score of the round assessed immediately before the current one; the
         *  displayed delta compares against this, so round 3 is measured
         *  against round 2, not against the first draft. */
        var previousRoundScore by remember(prompt.id) { mutableStateOf<Int?>(null) }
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
            modifier = Modifier.fillMaxWidth().then(if (editorialRoom) Modifier else Modifier.beatStage(com.example.ui.ds.SkillAccent.Schreiben))
                .padding(horizontal = DsSpace.lg, vertical = DsSpace.lg),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            // §07 WRITE (29 Nov 2026): the document surface, not a stage
            // card — kicker, topic as the headline, the prompt as one deck
            // line, the word count as a quiet meta line. No Surface, no
            // border: the text is the interface.
            Text("SCHREIBZYKLUS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.SkillAccent.Schreiben.glow)
            Text(prompt.topic, style = BeatHeadlineStyle, color = Color.White, modifier = Modifier.testTag("writing_prompt_title"))
            Text(prompt.promptDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            // Live counter: quiet until the minimum is reached, then it lights up in the room accent.
            val minReached = wordCount >= prompt.minWords
            Text(
                "$wordCount / ${prompt.minWords} Wörter · ${prompt.requiredRegister}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (minReached) FontWeight.Bold else FontWeight.Medium),
                color = if (minReached) com.example.ui.ds.SkillAccent.Schreiben.glow else palette.textSecondary,
            )

            // Visual support stamped by the generator: the argument-structure
            // planner for this writing prompt (blocks, register note, rubric
            // checklist). The draft field and evaluation below are unchanged.
            if (beat.visualSupport == VisualSupportKind.ARGUMENT_MAP) {
                if (editorialRoom) {
                    com.example.ui.ds.AppButton(if (showOutline) "Aufbau ausblenden" else "Aufbau und Formulierungen",
                        { showOutline = !showOutline }, style = com.example.ui.ds.AppButtonStyle.Secondary,
                        tag = "writing_outline_toggle")
                }
                if (showOutline) WritingStructureCard(data = writingStructureFromPrompt(prompt))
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .testTag("writing_document_input")
                    // Premium transformation: a top-lit violet rim, so the page reads as a lit sheet.
                    .border(
                        1.dp,
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(com.example.ui.ds.SonareColor.Accent.copy(alpha = 0.55f), Color.White.copy(alpha = 0.04f))
                        ),
                        RoundedCornerShape(22.dp)
                    ),
                textStyle = com.example.ui.ds.daylightReading(18.sp),
                placeholder = { Text("Schreibe hier deinen Text …", style = com.example.ui.ds.daylightReading(18.sp), color = Color.White.copy(alpha = 0.60f)) },
                // 28 Nov 2026 (worker A): the field's default container is
                // transparent, so text sat bare over the stage
                // backdrop. An opaque cardSurface container puts them on
                // 6.48:1 (textSecondary) / 14.68:1 (textPrimary) instead.
                shape = RoundedCornerShape(22.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = com.example.ui.ds.Immersive.Glass,
                    unfocusedContainerColor = com.example.ui.ds.Immersive.Glass,
                    disabledContainerColor = com.example.ui.ds.Immersive.Glass,
                    errorContainerColor = com.example.ui.ds.Immersive.Glass,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent,
                    errorBorderColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color.White
                )
            )

            // Live word meter: fills toward the task's minimum and turns success-green when reached.
            run {
                val goal = prompt.minWords.coerceAtLeast(1)
                val frac by androidx.compose.animation.core.animateFloatAsState(
                    (wordCount.toFloat() / goal).coerceIn(0f, 1f),
                    androidx.compose.animation.core.tween(com.example.ui.ds.SonareMotion.LAYOUT_MS),
                    label = "wordMeter"
                )
                val reached = wordCount >= goal
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().testTag("writing_word_meter")) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(frac)
                                .fillMaxHeight()
                                .background(
                                    if (reached) androidx.compose.ui.graphics.SolidColor(com.example.ui.ds.SonareColor.SuccessText)
                                    else androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(com.example.ui.ds.SonareColor.AccentDeep, com.example.ui.ds.SonareColor.AccentText)
                                    )
                                )
                        )
                    }
                    Text(
                        "$wordCount / $goal",
                        style = com.example.ui.ds.DaylightLabel,
                        color = if (reached) com.example.ui.ds.SonareColor.SuccessText else com.example.ui.ds.SonareColor.TextSecondary,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }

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

            // 1 Dec 2026 (Instinct): honest round cap. The domain loop allows
            // DEFAULT_MAX_ROUNDS rounds; past that, revisionRound's require()
            // would surface as a generic error. Offer completion instead.
            val revisionSuccess = writingEvalState as? WritingEvalUiState.Success
            val atRoundCap = rewriteMode && revisionSuccess != null && revisionSuccess.isRevision &&
                revisionSuccess.roundNumber >= com.example.domain.engine.WritingRevisionLoop.DEFAULT_MAX_ROUNDS
            if (atRoundCap) {
                Text(
                    "Maximale Überarbeitungsrunden (${com.example.domain.engine.WritingRevisionLoop.DEFAULT_MAX_ROUNDS}) erreicht – schließe den Zyklus ab oder beginne später einen neuen Text.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm), modifier = Modifier.fillMaxWidth()) {
                if (!atRoundCap) {
                BeatPrimary(
                    text = if (rewriteMode) "Überarbeitung bewerten" else "Entwurf bewerten",
                    onClick = {
                        val textToEval = if (rewriteMode) revisedDraft else originalDraft
                        // 7 Dec 2026: the evaluator got only the bare topic; it now also sees the task, register and length.
                        val taskForEvaluator = prompt.topic + "\nAufgabe: " + prompt.promptDe +
                            "\nRegister: " + prompt.requiredRegister + "\nMindestens " + prompt.minWords + " Wörter."
                        onEvaluateWriting(textToEval, taskForEvaluator, rewriteMode, if (rewriteMode) originalDraft else null)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    mood = pillarMood(beat.targetPillar),
                    enabled = wordCount >= prompt.minWords && (!rewriteMode || !isUnchanged)
                )
                }
                // Secondary controls stay quiet: text-level, side by side, never competing with the one primary action.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    com.example.ui.ds.AppButton(
                        if (showModel) "Muster ausblenden" else "C1-Muster prüfen",
                        { showModel = !showModel },
                        Modifier.weight(1f),
                        com.example.ui.ds.AppButtonStyle.Tertiary
                    )
                    if (rewriteMode) {
                        com.example.ui.ds.AppButton(
                            "Zurück zu Entwurf",
                            { rewriteMode = false },
                            Modifier.weight(1f),
                            com.example.ui.ds.AppButtonStyle.Tertiary
                        )
                    }
                }
            }

            when (writingEvalState) {
                is WritingEvalUiState.Loading -> {
                    // Loading state (directive §5.3, 29 Nov 2026): skeleton
                    // lines with a plain-language label, not a spinner.
                    BeatPanel(contentPadding = com.example.ui.ds.DsSpace.xxl) {
                        Text(
                            "Entwurf wird bewertet …",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textSecondary
                        )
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
                        BeatGhost(
                            text = "Erneut bewerten",
                            onClick = { onRetryWriting?.invoke(retryTopic) },
                            background = palette.elevatedSurface
                        )
                    }
                }
                is WritingEvalUiState.Success -> {
                    val result = writingEvalState.result
                    val scoreBeforeThisRound = previousRoundScore
                    if (!rewriteMode) {
                        initialResult = result
                    } else {
                        revisionResult = result
                    }
                    previousRoundScore = result.c1Score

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
                            "ÜBERARBEITUNG · RUNDE ${writingEvalState.roundNumber}"
                        } else {
                            "STRUKTUR- UND FEHLERFEEDBACK"
                        }
                        val scoreLine = if (isRevision) {
                            // initialScore is non-null when isRevision holds,
                            // but it is a captured local (no smart cast
                            // through the boolean) — Elvis keeps this safe.
                            val delta = result.c1Score - (scoreBeforeThisRound ?: result.c1Score)
                            val deltaPrefix = if (delta >= 0) "+$delta" else "$delta"
                            "Bewertung (modellgeschätzt, kein Prüfungsurteil): ${result.c1Score}/100 ($deltaPrefix Pkt.)"
                        } else {
                            "Bewertung (modellgeschätzt, kein Prüfungsurteil): ${result.c1Score}/100"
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
                            BeatPrimary(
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
                            BeatPrimary(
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
                .beatStage(com.example.ui.ds.SkillAccent.Sprechen)
                .padding(horizontal = DsSpace.lg, vertical = DsSpace.lg),
            verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
        ) {
            // Visual prompt: flat on the stage, no nested card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
                color = Color.Transparent,
                border = null
            ) {
                Column(
                    modifier = Modifier.padding(DsSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text("FREIE PRODUKTION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                            Text(exercise.situationDe ?: "Sprich frei über...", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        }
                    }

                    // Visual speaking cue
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = null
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
                                color = Color.White
                            )
                        }
                    }

                    // Target structures visual chips
                    // Chips come from this exercise's own grammar patterns (a fixed list of four
                    // structures used to appear on every prompt, whatever it trained).
                    val structures = exercise.grammarPatterns.filter { it.isNotBlank() }.take(4)
                    if (structures.isNotEmpty()) FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        structures
                            .forEach { structure ->
                                Surface(
                                    shape = DsShape.pill,
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = null
                                ) {
                                    Text(
                                        text = structure,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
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
            val discussionTopic = beat.discussionTopic
            if (beat.visualSupport == VisualSupportKind.DISCUSSION_MAP &&
                discussionTopic != null
            ) {
                DiscussionMapCard(
                    data = discussionMapFromTopic(
                        topic = discussionTopic,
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
internal fun SituationAssessmentResult(
    state: SituationEvalUiState,
    pillarColor: Color,
    onComplete: () -> Unit
) {
    val result = (state as? SituationEvalUiState.Success)?.feedback ?: return
    val ivory = com.example.ui.ds.DaylightColors.Ivory
    val label = com.example.ui.ds.DaylightLabel
    val body = com.example.ui.ds.daylightSerif(18.sp, lineHeightEm = 1.25f)
    Column(
        verticalArrangement = Arrangement.spacedBy(DsSpace.md),
        modifier = Modifier
            .fillMaxWidth()
            .daylightGlassSurface(28.dp)
            .padding(DsSpace.lg)
    ) {
        Text("DEIN FEEDBACK", style = label, color = ivory.copy(alpha = 0.85f))
        Text(
            result.scorePercent.toString() + " / 100",
            style = com.example.ui.ds.daylightHero(56.sp),
            color = ivory
        )
        if (result.registerVerdict.isNotBlank()) Text(result.registerVerdict, style = body, color = ivory)
        if (result.dimensionScores.isNotEmpty()) {
            result.dimensionScores.forEach { (name, score) ->
                Text(name + ": " + score + " / 100", style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp), color = ivory.copy(alpha = 0.7f))
            }
        }
        if (result.strengthsDe.isNotBlank()) {
            Text("DAS GELANG DIR", style = label, color = ivory.copy(alpha = 0.85f))
            Text(result.strengthsDe, style = body, color = ivory)
        }
        if (result.upgradedResponseDe.isNotBlank()) {
            Text("C1-FORMULIERUNG", style = label, color = ivory.copy(alpha = 0.85f))
            Text(result.upgradedResponseDe, style = com.example.ui.ds.daylightSerif(18.sp, italic = true, lineHeightEm = 1.25f), color = ivory)
        }
        if (result.keyTakeawayDe.isNotBlank()) {
            Text("DAS NIMMST DU MIT", style = label, color = ivory.copy(alpha = 0.85f))
            Text(result.keyTakeawayDe, style = body, color = ivory)
        }
        BeatPrimary(text = "Weiter", onClick = onComplete, testTag = "situation_complete_btn")
    }
}
