package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.audio.feedsExercises
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ArticleExerciseExtractor
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle

/** The real sentence with [word] in bold (first case-sensitive hit; plain text when the word is not found). */
internal fun sentenceWithWordBold(sentence: String, word: String): AnnotatedString {
    val at = sentence.indexOf(word)
    if (at < 0) return AnnotatedString(sentence)
    return buildAnnotatedString {
        append(sentence.substring(0, at))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(word) }
        append(sentence.substring(at + word.length))
    }
}

/**
 * "Wörter aus diesem Text" (8 Dec 2026): up to six rarer words picked by [ArticleExerciseExtractor.rareWords] (frequency rank, no AI),
 * each shown with the sentence it stands in. No definition is written here: "Bedeutung nachschlagen" hands the word and sentence to
 * the host's existing lookup ([onLookup], e.g. MainViewModel.lookupTappedWord), whose word sheet offers the save into the
 * learner's vocabulary. Collapsed until the learner opens it; renders nothing when no word qualifies.
 */
@Composable
fun ArticleWordsSection(
    paragraphs: List<String>,
    seedKey: String,
    onLookup: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    /** Text colour for hosts on a dark surface (Originaltexte); Unspecified keeps the theme colour. */
    contentColor: Color = Color.Unspecified,
    title: String = "Wörter aus diesem Text"
) {
    val ranks = rememberFrequencyRanks()
    val words = remember(paragraphs, ranks) { ArticleExerciseExtractor.rareWords(paragraphs, ranks, max = 6) }
    if (words.isEmpty()) return
    var open by rememberSaveable(seedKey) { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth().testTag("article_words"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, fontSize = 20.sp, color = contentColor, modifier = Modifier.testTag("article_words_title"))
        Text(
            "Aus dem Text gewählt, regelbasiert.",
            fontSize = 13.sp, color = contentColor, modifier = Modifier.testTag("article_words_note")
        )
        if (!open) {
            AppButton(text = "${words.size} Wörter ansehen", onClick = { open = true }, tag = "article_words_open")
            return@Column
        }
        words.forEachIndexed { i, w ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().testTag("article_word_$i")) {
                Text(w.word, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = contentColor, modifier = Modifier.testTag("article_word_text_$i"))
                Text(sentenceWithWordBold(w.sentence, w.word), fontSize = 15.sp, color = contentColor, modifier = Modifier.testTag("article_word_sentence_$i"))
                AppButton(
                    text = "Bedeutung nachschlagen",
                    onClick = { onLookup(w.word, w.sentence) },
                    style = AppButtonStyle.Secondary,
                    tag = "article_word_lookup_$i"
                )
            }
        }
        AppButton(text = "Einklappen", onClick = { open = false }, style = AppButtonStyle.Tertiary, tag = "article_words_close")
    }
}

/**
 * Podcast transcript slot (publisher transcripts only): the gap exercises plus the word list, so both Explore sheets and the
 * Podcasts screen share one definition. [onLookup] is the host's word lookup with the episode's title and link already bound.
 */
internal fun podcastTranscriptExtras(
    onLookup: (word: String, sentence: String) -> Unit
): @Composable (com.example.audio.PublishedTranscript) -> Unit = { t ->
    // Second guard (the player card already withholds this slot): machine transcripts never feed exercises/words.
    if (t.feedsExercises()) Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        podcastTranscriptExercises(t)
        ArticleWordsSection(
            paragraphs = listOf(t.cues.joinToString(" ") { it.text.trim() }),
            seedKey = "transcript-words:" + t.sourceUrl,
            onLookup = onLookup,
            modifier = Modifier.testTag("podcast_transcript_words")
        )
    }
}
