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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.contentColorOnAccent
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
