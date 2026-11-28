package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.vocabulary.GermanWordTapTargets
import com.example.domain.vocabulary.ReadingHighlights
import com.example.ui.WordLookupUiState
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette

/**
 * Tap-a-word reading surface: serif body text where every German word is a
 * lookup target (GermanWordTapTargets owns tokenization; offsets are UTF-16).
 * [highlightedWords] marks the passage's curated key terms inline (single lime
 * accent, underlined as tappable); highlighting is additive only — the text,
 * offsets and tap/long-press behavior are unchanged, highlighted or not.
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
            detectTapGestures(
                onTap = { position ->
                    val offset = layoutResult?.getOffsetForPosition(position) ?: return@detectTapGestures
                    GermanWordTapTargets.at(text, offset)?.let { target ->
                        onWordTapped(target.word, GermanWordTapTargets.sentenceAt(text, offset))
                    }
                },
                onLongPress = { position ->
                    val offset = layoutResult?.getOffsetForPosition(position) ?: return@detectTapGestures
                    GermanWordTapTargets.phraseAround(text, offset)?.let { phrase ->
                        onWordTapped(phrase, GermanWordTapTargets.sentenceAt(text, offset))
                    }
                }
            )
        }
    )
}

/**
 * Editorial bottom sheet for a tapped word: model-assisted contextual gloss,
 * saved only via the explicit CTA (contract: never auto-save, never guess).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordMeaningSheet(
    state: WordLookupUiState,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    sentenceTranslationState: com.example.ui.SentenceTranslationUiState? = null,
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null
) {
    if (state == WordLookupUiState.Idle) return
    val palette = LocalVibePalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                is WordLookupUiState.Loading -> {
                    // Same editorial frame as the ready state, skeleton pulsing
                    val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
                    val alpha = if (reducedMotion) {
                        0.6f
                    } else {
                        val pulse = rememberInfiniteTransition(label = "sheet-loading")
                        pulse.animateFloat(
                            initialValue = 0.35f,
                            targetValue = 0.9f,
                            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                            label = "sheet-pulse"
                        ).value
                    }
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
                is WordLookupUiState.Failed -> {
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
                }
                is WordLookupUiState.Ready -> {
                    val meaning = state.meaning
                    // Editorial kicker, same motif as DsSectionHeader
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
                        if (meaning.registerDe.isNotBlank()) {
                            DsPill(text = meaning.registerDe, mood = DsMood.NEUTRAL)
                        }
                        if (meaning.provenance.isNotBlank()) {
                            DsPill(text = "KI-generiert", mood = DsMood.GOLD)
                        }
                    }
                    Text(
                        text = meaning.translation,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    Text(
                        text = meaning.meaningDe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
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
                            if (sentenceTranslationState != null && onTranslateSentence != null) {
                                when (val ts = sentenceTranslationState) {
                                    null -> Unit
                                    is com.example.ui.SentenceTranslationUiState.Hidden -> {
                                        Box(Modifier.clickable { onTranslateSentence() }) {
                                            DsPill(text = "Satz übersetzen", mood = DsMood.NEUTRAL)
                                        }
                                    }
                                    is com.example.ui.SentenceTranslationUiState.Loading -> {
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
                                    is com.example.ui.SentenceTranslationUiState.Ready -> Text(
                                        text = ts.translation,
                                        style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.9f),
                                        color = palette.accentFor(DsMood.PRIMARY)
                                    )
                                    is com.example.ui.SentenceTranslationUiState.Failed -> {
                                        Text(
                                            text = ts.messageDe,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary
                                        )
                                        Box(Modifier.clickable { onTranslateSentence() }) {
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
                        Box(Modifier.clickable { onSpeakWord(meaning.lemma) }) {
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
