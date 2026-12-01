package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.vocabulary.GermanWordTapTargets
import com.example.domain.vocabulary.WordTapTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.example.data.curriculum.YearExpansionLoader
import com.example.domain.vocabulary.ReadingHighlights
import com.example.ui.components.visuallearning.collocationCardsFor
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette

/**
 * Tap-a-word reading surface: serif body text where every German word is a
 * lookup target (GermanWordTapTargets owns tokenization; offsets are UTF-16).
 * [highlightedWords] marks the passage's curated key terms inline (single Antique Gold
 * accent, underlined as tappable); highlighting is additive only — the text,
 * offsets and tap/long-press behavior are unchanged, highlighted or not.
 * (29 Nov 2026: was "lime" — corrected to the shipped Antique Gold accent
 * #D2A452; the highlight renders primaryAccent. Comment only.)
 */
@Composable
fun TappableGermanText(
    text: String,
    onWordTapped: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = DsReadingBody,
    color: Color = LocalVibePalette.current.textPrimary,
    highlightedWords: List<String> = emptyList()
) {
    // Tap = single word; long-press = auto-extended collocation (governing
    // phrase around the tapped token, per GermanWordTapTargets.phraseAround).
    val highlightAccent = LocalVibePalette.current.primaryAccent
    // The pointerInput block restarts only when `text` changes, so the
    // callback must always read the latest lambda (P2-17).
    val currentOnWordTapped by rememberUpdatedState(onWordTapped)
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val body = remember(text, highlightedWords, highlightAccent) {
        if (highlightedWords.isEmpty()) AnnotatedString(text) else buildAnnotatedString {
            append(text)
            ReadingHighlights.spans(text, highlightedWords).forEach { span ->
                addStyle(
                    SpanStyle(
                        background = highlightAccent.copy(alpha = 0.18f),
                        textDecoration = TextDecoration.Underline
                    ),
                    span.start, span.endExclusive
                )
            }
        }
    }
    Text(
        text = body,
        style = style.copy(color = color),
        onTextLayout = { layoutResult = it },
        modifier = modifier.pointerInput(text) {
            detectWordTapGestures(
                text = text,
                layoutResult = { layoutResult },
                onWordTapped = { word, sentence -> currentOnWordTapped(word, sentence) }
            )
        }
    )
}

/**
 * Consumption-independent tap/long-press detection for [TappableGermanText].
 *
 * The previous implementation used `detectTapGestures`, whose `awaitFirstDown`
 * ignores down events an ancestor already consumed (`requireUnconsumed = true`)
 * and whose `waitForUpOrCancellation` drops a tap whose up event was consumed.
 * A cue [Text] nested in a `LazyColumn` inside the player card's vertically
 * scrolling root sits under two scroll containers plus the card surface, and
 * on device the tap never reached `onTap` at all — `onWordTapped` stayed
 * silent (G1, `PodcastTranscriptPlayerDeviceTest`, both devices; the same
 * component worked in the flat article-reader layout). This detector observes
 * the raw stream in the `Initial` pass and ignores consumption, so a tap is a
 * tap in every container; a drag past touch slop is still a scroll, never a
 * tap, and a hold past the long-press timeout still opens the governing
 * phrase, exactly as before. Contract unchanged: tap = single word,
 * long-press = auto-extended collocation.
 *
 * G1 follow-up (29 Nov 2026, HEAD `fe65fe90`): the `Initial`-pass observation
 * above did NOT fix the transcript tap — `PodcastTranscriptPlayerDeviceTest`
 * stayed red (`tappedWord` null on both devices). Root cause: in the `Initial`
 * pass the event flows root → leaf, so the two scroll containers observe the
 * up before this leaf does, and this detector then abandoned the tap on a
 * consumed up (the `changedToUpIgnoreConsumed() && isConsumed` guard below)
 * — the same failure mode `detectTapGestures` had, re-introduced one line
 * lower. The fix observes the up in the `Main` pass (leaf → root, as
 * `awaitFirstDown` and every Compose tap detector do): the leaf sees the up
 * before any ancestor can consume it, so a tap is a tap. The consumed-up
 * guard is deleted, not moved: a scroll is still excluded by the touch-slop
 * check, and a long press by `longPressFired`. Article-reader taps are
 * unaffected (flat layout, no ancestor consumes anything either way).
 */
private suspend fun PointerInputScope.detectWordTapGestures(
    text: String,
    layoutResult: () -> TextLayoutResult?,
    onWordTapped: (word: String, sentence: String) -> Unit
) {
    val touchSlop = viewConfiguration.touchSlop
    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
    awaitPointerEventScope {
        while (true) {
            val down = awaitFirstDown(requireUnconsumed = false)
            val downId = down.id
            val downPosition = down.position
            val deadlineMs = down.uptimeMillis + longPressTimeout
            var lastEventTimeMs = down.uptimeMillis
            var upPosition: Offset? = null
            var longPressFired = false
            var movedBeyondSlop = false
            var cancelled = false
            while (upPosition == null && !cancelled) {
                val waitMs = if (longPressFired) null
                    else (deadlineMs - lastEventTimeMs).coerceAtLeast(0L)
                val event = if (waitMs == null) {
                    awaitPointerEvent(PointerEventPass.Main)
                } else {
                    withTimeoutOrNull(waitMs) {
                        awaitPointerEvent(PointerEventPass.Main)
                    }
                }
                if (event == null) {
                    // Held still past the long-press deadline: open the
                    // governing phrase at the press position, then keep
                    // waiting for the lift so no tap fires afterwards.
                    if (!movedBeyondSlop) {
                        longPressFired = true
                        fireWordPress(
                            text = text,
                            position = downPosition,
                            layoutResult = layoutResult,
                            phrase = true,
                            onWordTapped = onWordTapped
                        )
                    }
                    continue
                }
                val change = event.changes.firstOrNull { it.id == downId } ?: continue
                lastEventTimeMs = change.uptimeMillis
                // G1 (29 Nov 2026): no consumed-up abandonment here any
                // more. In the Main pass this leaf observes the up before
                // any ancestor can consume it, so a consumed up cannot
                // arrive — and abandoning on one was the defect: it dropped
                // transcript taps exactly when a scroll container had seen
                // the up first. Scrolls are still excluded by the slop
                // check below, long presses by longPressFired.
                if ((change.position - downPosition).getDistance() > touchSlop) {
                    movedBeyondSlop = true
                }
                if (change.changedToUp()) {
                    upPosition = change.position
                    continue
                }
                if (movedBeyondSlop) {
                    // Drag/scroll: abandon this gesture, never a tap.
                    cancelled = true
                    continue
                }
                if (!longPressFired && change.uptimeMillis >= deadlineMs) {
                    longPressFired = true
                    fireWordPress(
                        text = text,
                        position = change.position,
                        layoutResult = layoutResult,
                        phrase = true,
                        onWordTapped = onWordTapped
                    )
                }
            }
            if (upPosition != null && !longPressFired &&
                (upPosition - downPosition).getDistance() <= touchSlop
            ) {
                fireWordPress(
                    text = text,
                    position = upPosition,
                    layoutResult = layoutResult,
                    phrase = false,
                    onWordTapped = onWordTapped
                )
            }
        }
    }
}

/**
 * Resolves one press at [position] to a word (or its governing phrase when
 * [phrase] is true) and forwards it. A tap that lands a hair off a word —
 * on the gap between two words or a word edge — resolves to the nearest
 * token within two characters, so a forgiving tap still opens the word the
 * reader meant; a tap on blank space resolves to nothing and stays silent.
 */
private fun fireWordPress(
    text: String,
    position: Offset,
    layoutResult: () -> TextLayoutResult?,
    phrase: Boolean,
    onWordTapped: (word: String, sentence: String) -> Unit
) {
    val offset = layoutResult()?.getOffsetForPosition(position) ?: return
    // Parse the token list once per press and reuse it: `at` and
    // `nearestTapTarget` used to re-parse the whole text on every tap (P2-17).
    val targets = GermanWordTapTargets.inText(text)
    val atTarget = targets.firstOrNull { offset >= it.start && offset < it.endExclusive }
    if (phrase) {
        // Long-press: governing phrase when one extends, else the single
        // word itself (GermanWordTapTargets documents this fallback; the
        // old handler stayed silent when nothing extended).
        val found = GermanWordTapTargets.phraseAround(text, offset)
            ?: atTarget?.word
            ?: nearestTapTarget(targets, offset)?.word
        found?.let { onWordTapped(it, GermanWordTapTargets.sentenceAt(text, offset)) }
        return
    }
    val target = atTarget
        ?: nearestTapTarget(targets, offset)
    target?.let { onWordTapped(it.word, GermanWordTapTargets.sentenceAt(text, offset)) }
}

/**
 * Nearest tap target within two characters of [offset], or null when no token
 * is near. `GermanWordTapTargets.at` already covers offsets inside a token;
 * this only rescues the hairline gaps at word edges. Takes the token list
 * parsed once per press instead of re-parsing the whole text (P2-17).
 */
private fun nearestTapTarget(
    targets: List<WordTapTarget>,
    offset: Int,
    radius: Int = 2
): WordTapTarget? {
    if (targets.isEmpty()) return null
    return targets.minByOrNull { target ->
        minOf(
            kotlin.math.abs(offset - target.start),
            kotlin.math.abs(offset - target.endExclusive)
        )
    }?.takeIf { target ->
        minOf(
            kotlin.math.abs(offset - target.start),
            kotlin.math.abs(offset - target.endExclusive)
        ) <= radius
    }
}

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
                    val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
                    // The transition is created unconditionally and only the
                    // animated value is gated: a remember below the
                    // reduced-motion branch would shift slots if the flag
                    // ever flipped at runtime (P2-5).
                    val pulse = rememberInfiniteTransition(label = "sheet-loading")
                    val pulseAlpha by pulse.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 0.9f,
                        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                        label = "sheet-pulse"
                    )
                    val alpha = if (reducedMotion) 0.6f else pulseAlpha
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

@OptIn(ExperimentalLayoutApi::class)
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
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onSpeakWord(meaning.lemma) },
                            contentAlignment = Alignment.Center
                        ) {
                            DsPill(text = "🔊 Wort anhören", mood = DsMood.NEUTRAL)
                        }
                    }
                    if (state.saved) {
                        DsPill(text = "In deinem Wortschatz ✓", mood = DsMood.SUCCESS)
                    } else {
                        DsGlowButton(
                            text = "Zu meinem Wortschatz",
                            onClick = onSave,
                            icon = null,
                            mood = DsMood.PRIMARY
                        )
                    }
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = palette.cardSurface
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
