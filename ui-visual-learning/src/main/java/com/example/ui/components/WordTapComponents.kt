package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.curriculum.YearExpansionLoader
import com.example.ui.components.visuallearning.SemanticMapNode
import com.example.ui.components.visuallearning.SemanticRelation
import com.example.ui.components.visuallearning.collocationCardsFor
import com.example.ui.components.visuallearning.parseSynonymAntonymBank
import com.example.ui.components.visuallearning.synonymAntonymFor
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.theme.guardedAnimateFloat

/**
 * Display label for a meaning's provenance code: known `AI_*` codes are
 * model-assisted glosses and say "KI-generiert"; anything else is shown
 * verbatim, so a future dictionary/verified source is never mislabelled
 * as AI-generated (P2-18).
 */
fun wordMeaningProvenanceLabel(provenance: String): String =
    if (provenance.startsWith("AI_")) "KI-generiert" else provenance

/**
 * Bank-attested collocations for [lemma] (experience direction §03,
 * further move 4 — the WORTVERBINDUNGEN part of the SPRACHENTDECKUNG
 * layer). The lookup is the same pure function the vocabulary maps use
 * ([collocationCardsFor]) over the same bank (`c1_collocations_bank.json`,
 * 750 entries, via `YearExpansionLoader.load().extraVocabCards`) — no
 * collocation is invented, and a word the bank holds nothing for gets an
 * empty list, never a fabricated line.
 *
 * The load runs on Dispatchers.IO and is cached by the loader itself
 * (one parse for the whole year expansion, then memory), so the first
 * tapped word pays the parse off the main thread and later taps are a
 * filter over the cached cards. The sheet shows the section only once
 * the lookup returns non-empty; while it loads, nothing renders — the
 * section must never appear with invented content while waiting.
 */
@Composable
fun rememberCollocationsFor(lemma: String): List<String> {
    val appContext = LocalContext.current.applicationContext
    val collocations by produceState(initialValue = emptyList<String>(), key1 = lemma) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val cards = YearExpansionLoader.load(appContext).extraVocabCards
                collocationCardsFor(lemma, cards).take(3).map { it.expression }
            }.getOrDefault(emptyList())
        }
    }
    return collocations
}

/**
 * Bank-attested usage traps for [lemma] (2 Dec 2026, Instinct): the
 * `trapWarning` of the collocation bank entries that contain the word
 * (for example "Nicht Kritik machen, immer üben."). Empty when the bank
 * holds no warning for the word; nothing is invented.
 */
@Composable
fun rememberTrapWarningsFor(lemma: String): List<String> {
    val appContext = LocalContext.current.applicationContext
    val warnings by produceState(initialValue = emptyList<String>(), key1 = lemma) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val cards = YearExpansionLoader.load(appContext).extraVocabCards
                collocationCardsFor(lemma, cards)
                    .map { it.trapWarning.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(2)
            }.getOrDefault(emptyList())
        }
    }
    return warnings
}

/**
 * Synonyms and antonyms for [lemma] from the curated bank
 * (`c1_synonym_antonym_bank.json`, 30 entries, AI-curated, review
 * pending). Empty for every word the bank does not hold.
 */
@Composable
fun rememberSynonymsFor(lemma: String): List<SemanticMapNode> {
    val appContext = LocalContext.current.applicationContext
    val nodes by produceState(initialValue = emptyList<SemanticMapNode>(), key1 = lemma) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val text = appContext.assets.open("c1_synonym_antonym_bank.json")
                    .bufferedReader().use { it.readText() }
                synonymAntonymFor(lemma, parseSynonymAntonymBank(text)).take(4)
            }.getOrDefault(emptyList())
        }
    }
    return nodes
}

/** SYNONYME / GEGENTEILE lines and "Achtung" usage traps for the tapped word. */
@Composable
fun RelatedWordsSection(nodes: List<SemanticMapNode>, traps: List<String>) {
    if (nodes.isEmpty() && traps.isEmpty()) return
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        if (nodes.isNotEmpty()) {
            Text(
                text = "SYNONYME UND GEGENTEILE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            nodes.forEach { node ->
                val kind = if (node.relation == SemanticRelation.ANTONYM) "Gegenteil" else "Synonym"
                Text(
                    text = "· ${node.word} ($kind)",
                    style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.9f),
                    color = palette.textPrimary
                )
            }
        }
        traps.forEach { warning ->
            Text(
                text = "Achtung: $warning",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

/**
 * The level note of the §03 layer (SPRACHNIVEAU in the doc): the register
 * the lookup actually carries (`registerDe`, e.g. "Alltagssprache"). The
 * doc's richer note ("präziser als verstehen; abstrakte und
 * argumentative Zusammenhänge") has no data behind it in the app — no
 * field on the meaning carries a comparative or contextual note — so the
 * register is shown as it is, under the repo's existing "Register" label
 * (`VisualLearning` semantic-relation label), and nothing is invented
 * around it. Renders nothing when the register is blank.
 */
@Composable
fun RegisterNoteSection(registerDe: String) {
    if (registerDe.isBlank()) return
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Text(
            text = "REGISTER",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textSecondary
        )
        Text(
            text = registerDe,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary
        )
    }
}

/**
 * The WORTVERBINDUNGEN part of the §03 layer: the bank-attested
 * collocations for the tapped word, one per line. The label reuses the
 * repo's existing word "Kollokationen" (vocabulary-maps empty state:
 * "Keine Kollokationen hinterlegt."); the doc's heading
 * "WORTVERBINDUNGEN" does not exist as a string in the repo. Renders
 * nothing when the bank holds nothing for the word — the honest empty
 * state, never an invented collocation.
 */
@Composable
fun CollocationListSection(expressions: List<String>) {
    if (expressions.isEmpty()) return
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Text(
            text = "KOLLOKATIONEN",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textSecondary
        )
        expressions.forEach { expression ->
            Text(
                text = "· $expression",
                style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.9f),
                color = palette.textPrimary
            )
        }
    }
}

/**
 * Editorial bottom sheet for a tapped word: model-assisted contextual gloss,
 * saved only via the explicit CTA (contract: never auto-save, never guess).
 * [onRetry] re-runs the lookup for the failed word when provided; without
 * it the Failed state has no retry action.
 *
 * (Experience direction §03, further move 4, 29 Nov 2026.) The Ready state
 * is the SPRACHENTDECKUNG layer: word, meaning, meaning in this context,
 * level note (the register), bank-attested collocations, save to
 * vocabulary — one layer, no dictionary pop-up chrome. The doc's headings
 * are concept labels, not repo strings, so the sheet keeps the repo's own
 * labels ("WORTERKLÄRUNG", "BEISPIELSATZ", "AUS DEINEM TEXT", "Register",
 * "Kollokationen"); see the section comments for the mapping.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WordMeaningLoadingContent(
    state: WordLookupUiState.Loading,
    palette: VibePalette
) {
                    // Same editorial frame as the ready state, skeleton pulsing
                    // The transition is created unconditionally and only the
                    // animated value is gated: a remember below the
                    // reduced-motion branch would shift slots if the flag
                    // ever flipped at runtime (P2-5).
                    val pulse = rememberInfiniteTransition(label = "sheet-loading")
                    val pulseAlpha by pulse.guardedAnimateFloat(
                        initialValue = 0.35f,
                        targetValue = 0.9f,
                        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                        label = "sheet-pulse"
                    )
                    val alpha = pulseAlpha
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                                .background(palette.accentFor(DsMood.PRIMARY))
                        )
                        Text(
                            text = "WORTERKLÄRUNG",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textSecondary
                        )
                    }
                    SheetSkeletonBar(fraction = 0.55f, height = 30.dp, alpha = alpha)
                    SheetSkeletonBar(fraction = 0.35f, height = 16.dp, alpha = alpha)
                    SheetSkeletonBar(fraction = 1f, height = 12.dp, alpha = alpha)
                    SheetSkeletonBar(fraction = 0.92f, height = 12.dp, alpha = alpha)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                            .background(palette.elevatedSurface.copy(alpha = alpha))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = palette.accentFor(DsMood.PRIMARY),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "„${state.word}“ wird erklärt …",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
}

@Composable
private fun WordMeaningFailedContent(
    state: WordLookupUiState.Failed,
    onRetry: (() -> Unit)?,
    palette: VibePalette
) {
                    Text(
                        text = state.word,
                        style = DsArticleTitle,
                        color = palette.textPrimary
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    // Retry re-runs the lookup for the failed word; the
                    // call site supplies it (P2-18). Without a retry
                    // callback the sheet offers none — dismissing and
                    // re-tapping the word is the only way back.
                    onRetry?.let { retry ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { retry() },
                            contentAlignment = Alignment.Center
                        ) {
                            DsPill(text = "Erneut versuchen", mood = DsMood.NEUTRAL)
                        }
                    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun WordMeaningReadyContent(
    state: WordLookupUiState.Ready,
    onSave: () -> Unit,
    sentenceTranslationState: SentenceTranslationUiState?,
    onTranslateSentence: (() -> Unit)?,
    onSpeakWord: ((String) -> Unit)?,
    palette: VibePalette
) {
                    val meaning = state.meaning
                    // Editorial kicker, same motif as DsSectionHeader.
                    // "WORTERKLÄRUNG" is the repo's existing kicker for
                    // this layer; the doc's "SPRACHENTDECKUNG" does not
                    // exist as a string in the repo.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                                .background(palette.accentFor(DsMood.PRIMARY))
                        )
                        Text(
                            text = "WORTERKLÄRUNG",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textSecondary
                        )
                    }
                    Text(
                        text = meaning.lemma,
                        style = DsArticleTitle,
                        color = palette.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        // The register is NOT a pill here any more: it is the
                        // level note of the §03 layer and has its own
                        // REGISTER section below (RegisterNoteSection), so
                        // the pill would duplicate it. The provenance pill
                        // stays: it is the honest source label, not a level.
                        // The provenance is a code ("AI_CONTEXTUAL_GLOSS_V1",
                        // "AI_NATURALNESS_COACH_V1", ...): known AI codes say
                        // "KI-generiert", anything else is shown verbatim so
                        // a future dictionary/verified source is never
                        // mislabelled as AI-generated (P2-18).
                        if (meaning.provenance.isNotBlank()) {
                            val aiProvenance = meaning.provenance.startsWith("AI_")
                            DsPill(
                                text = wordMeaningProvenanceLabel(meaning.provenance),
                                mood = if (aiProvenance) DsMood.GOLD else DsMood.NEUTRAL
                            )
                        }
                    }
                    Text(
                        text = meaning.translation,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    // The meaning in this context: the German gloss the
                    // lookup produced for this sentence (meaningDe). It
                    // stays unlabeled, directly under the translation —
                    // no section label for a German meaning exists in the
                    // repo (the doc's "IN DIESEM KONTEXT" is a concept
                    // label, not a repo string), and the "AUS DEINEM TEXT"
                    // quote below anchors it to the sentence it came from.
                    Text(
                        text = meaning.meaningDe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    // SPRACHNIVEAU in the doc's §03 pattern: the level note
                    // is the register the lookup carries (RegisterNoteSection).
                    RegisterNoteSection(meaning.registerDe)
                    if (meaning.exampleDe.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                            Text(
                                text = "BEISPIELSATZ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary
                            )
                            Text(
                                text = meaning.exampleDe,
                                style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.9f),
                                color = palette.textPrimary
                            )
                        }
                    }
                    // WORTVERBINDUNGEN in the doc's §03 pattern: collocations
                    // attested for this lemma in the curated bank
                    // (rememberCollocationsFor). Nothing renders while the
                    // lookup loads or when the bank holds nothing for the
                    // word — never an invented collocation.
                    CollocationListSection(rememberCollocationsFor(meaning.lemma))
                    RelatedWordsSection(rememberSynonymsFor(meaning.lemma), rememberTrapWarningsFor(meaning.lemma))
                    // Pull-quote: the sentence the word came from
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                            .background(palette.elevatedSurface)
                            .padding(DsSpace.md)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                            Text(
                                text = "AUS DEINEM TEXT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary
                            )
                            Text(
                                text = meaning.contextSentence,
                                style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.9f),
                                color = palette.textPrimary
                            )
                            // "Satz verstehen": whole-sentence translation under the
                            // source sentence, on demand (never auto-fetched).
                            // Hoisted out of the when subject: `when (val ts =
                            // sentenceTranslationState)` defeats the null-check
                            // smart cast on the parameter, so the compiler saw
                            // a nullable subject and demanded a 'null' branch
                            // (compile error 9, 29 Nov 2026). A local val
                            // smart-casts normally, and the when over the
                            // non-null state is exhaustive over the four
                            // SentenceTranslationUiState subtypes — no dead
                            // null/else branch needed.
                            val ts = sentenceTranslationState
                            if (ts != null && onTranslateSentence != null) {
                                when (ts) {
                                    is SentenceTranslationUiState.Hidden -> {
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable { onTranslateSentence() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            DsPill(text = "Satz übersetzen", mood = DsMood.NEUTRAL)
                                        }
                                    }
                                    is SentenceTranslationUiState.Loading -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                color = palette.accentFor(DsMood.PRIMARY),
                                                strokeWidth = 2.dp
                                            )
                                            Text(
                                                text = "Wird übersetzt …",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                    is SentenceTranslationUiState.Ready -> Text(
                                        text = ts.translation,
                                        style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.9f),
                                        color = palette.accentFor(DsMood.PRIMARY)
                                    )
                                    is SentenceTranslationUiState.Failed -> {
                                        Text(
                                            text = ts.messageDe,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable { onTranslateSentence() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            DsPill(text = "Erneut versuchen", mood = DsMood.NEUTRAL)
                                        }
                                    }
                                }
                            }
                            if (meaning.sourceTitle.isNotBlank()) {
                                Text(
                                    text = meaning.sourceTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                    // Hear the word: German TTS, same controller family as the dialogues
                    if (onSpeakWord != null) {
                        com.example.ui.ds.AppButton(
                            text = "Wort anhören",
                            onClick = { onSpeakWord(meaning.lemma) },
                            style = com.example.ui.ds.AppButtonStyle.Tertiary,
                            fullWidth = false
                        )
                    }
                    val saveStatus = remember { BringIntoViewRequester() }
                    LaunchedEffect(state.saved, state.saveError) {
                        if (state.saved || state.saveError != null) saveStatus.bringIntoView()
                    }
                    Column(Modifier.fillMaxWidth().bringIntoViewRequester(saveStatus).semantics { liveRegion = LiveRegionMode.Polite },
                        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        if (state.saved) {
                            WordSaveReceipt()
                        } else {
                            state.saveError?.let { error ->
                                Text(error, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary,
                                    modifier = Modifier.testTag("word_save_error"))
                            }
                            DsGlowButton(
                                text = when {
                                    state.saving -> "Wort wird gespeichert …"
                                    state.saveError != null -> "Erneut speichern"
                                    else -> "Zu meinem Wortschatz"
                                },
                                onClick = onSave,
                                enabled = !state.saving,
                                testTag = "word_save_action"
                            )
                        }
                    }
}

/** The complete confirmation stays readable when system text no longer fits a single pill line. */
@Composable
fun WordSaveReceipt() {
    val palette = LocalVibePalette.current
    Text("In deinem Wortschatz ✓",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = palette.textPrimary,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(palette.elevatedSurface)
            .padding(horizontal = 12.dp, vertical = 8.dp).testTag("word_save_receipt"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordMeaningSheet(
    state: WordLookupUiState,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    sentenceTranslationState: SentenceTranslationUiState? = null,
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    onRetry: (() -> Unit)? = null
) {
    if (state == WordLookupUiState.Idle) return
    val palette = LocalVibePalette.current
    // Immersive shell (4 Dec 2026, worker 4, UNCOMPILED): dark sheet colour, 34dp top radius, slim white handle.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = LocalDensity.current.fontScale > 1.2f),
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 6.dp).width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f)))
        },
        containerColor = com.example.ui.ds.Immersive.Sheet,
        contentColor = androidx.compose.ui.graphics.Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            when (state) {
                is WordLookupUiState.Loading -> WordMeaningLoadingContent(state, palette)
                is WordLookupUiState.Failed -> WordMeaningFailedContent(
                    state = state,
                    onRetry = onRetry,
                    palette = palette
                )
                is WordLookupUiState.Ready -> WordMeaningReadyContent(
                    state = state,
                    onSave = onSave,
                    sentenceTranslationState = sentenceTranslationState,
                    onTranslateSentence = onTranslateSentence,
                    onSpeakWord = onSpeakWord,
                    palette = palette
                )
                WordLookupUiState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun SheetSkeletonBar(fraction: Float, height: androidx.compose.ui.unit.Dp, alpha: Float) {
    val palette = LocalVibePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(palette.elevatedSurface.copy(alpha = alpha))
    )
}
