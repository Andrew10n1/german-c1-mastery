package com.example.ui.components

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import com.example.domain.vocabulary.GermanWordTapTargets
import com.example.domain.vocabulary.ReadingHighlights
import com.example.domain.vocabulary.WordTapTarget
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.withTimeoutOrNull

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
    highlightedWords: List<String> = emptyList(),
    /**
     * Known-word mode: UTF-16 (start, endExclusive) ranges of words the learner does not know yet. Drawn as underline plus a
     * faint tint (never colour alone). Additive like [highlightedWords]; tap behaviour is unchanged.
     */
    unknownRanges: List<Pair<Int, Int>> = emptyList(),
    /**
     * Editorial initial (12 Dec 2026): when set, the first letter (see [com.example.ui.ds.dropCapIndex]) gets this
     * span, e.g. a raised serif initial in the room ink. Character offsets are unchanged, so taps still map to words.
     */
    initialStyle: SpanStyle? = null
) {
    // Tap = single word; long-press = auto-extended collocation (governing
    // phrase around the tapped token, per GermanWordTapTargets.phraseAround).
    // Lane J (3 Dec 2026 Berlin, Instinct): key-word tint comes from PaletteB (violet), no brown/gold.
    val highlightAccent = com.example.ui.ds.PaletteB.AccentVioletLight
    // The pointerInput block restarts only when `text` changes, so the
    // callback must always read the latest lambda (P2-17).
    val currentOnWordTapped by rememberUpdatedState(onWordTapped)
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val body = remember(text, highlightedWords, highlightAccent, unknownRanges, initialStyle) {
        if (highlightedWords.isEmpty() && unknownRanges.isEmpty() && initialStyle == null) AnnotatedString(text) else buildAnnotatedString {
            append(text)
            if (initialStyle != null) {
                val at = com.example.ui.ds.dropCapIndex(text)
                if (at >= 0) addStyle(initialStyle, at, at + 1)
            }
            unknownRanges.forEach { (s, e) ->
                if (s in 0 until e && e <= text.length) addStyle(
                    SpanStyle(
                        background = highlightAccent.copy(alpha = 0.10f),
                        textDecoration = TextDecoration.Underline
                    ),
                    s, e
                )
            }
            ReadingHighlights.spans(text, highlightedWords).forEach { span ->
                addStyle(
                    SpanStyle(
                        background = highlightAccent.copy(alpha = 0.24f),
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
 * component worked in the flat article-reader layout). The final detector
 * observes down/up in the `Main` pass at the leaf and does not reject consumed
 * events. A drag past touch slop remains a scroll, never a tap, and a hold past
 * the long-press timeout opens the governing phrase. Contract unchanged: tap
 * = single word,
 * long-press = auto-extended collocation.
 *
 * G1 follow-up (29 Nov 2026, HEAD `fe65fe90`): the earlier `Initial`-pass
 * attempt did NOT fix the transcript tap — `PodcastTranscriptPlayerDeviceTest`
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
