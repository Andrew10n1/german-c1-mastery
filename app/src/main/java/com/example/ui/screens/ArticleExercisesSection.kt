package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseExtractor
import com.example.domain.engine.TextLevelEstimator
import androidx.compose.ui.graphics.Color
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.audio.feedsExercises
import org.json.JSONObject

/** Word-frequency ranks from the bundled list, parsed once per process and cached. */
internal object FrequencyRanks {
    @Volatile private var cached: Map<String, Int>? = null
    fun load(context: android.content.Context): Map<String, Int> = cached ?: runCatching {
        val json = JSONObject(context.assets.open("de_frequency_ranks.json").bufferedReader().use { it.readText() }).getJSONObject("ranks")
        buildMap { json.keys().forEach { k -> put(k, json.getInt(k)) } }
    }.getOrDefault(emptyMap()).also { if (it.isNotEmpty()) cached = it }
}

@Composable
internal fun rememberFrequencyRanks(): Map<String, Int> {
    val context = LocalContext.current
    return remember { FrequencyRanks.load(context.applicationContext) }
}

/**
 * "Niveau (Schätzung): C1.2" from [TextLevelEstimator]: rare-word share, sentence length and long words. The cut points are
 * priors, not fitted to learners, so the label always says "Schätzung". Renders nothing for texts under 40 words.
 */
@Composable
fun TextLevelLabel(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val ranks = rememberFrequencyRanks()
    val estimate = remember(text, ranks) { if (ranks.isEmpty()) null else TextLevelEstimator.estimate(text, ranks) } ?: return
    Text(
        "Niveau (Schätzung): ${estimate.band.labelDe}",
        fontSize = 13.sp, color = color,
        modifier = modifier.testTag("text_level_estimate")
    )
}

/**
 * "Übungen aus diesem Text" under a loaded article (8 Dec 2026): up to five gap exercises built by [ArticleExerciseExtractor] from the
 * article's own sentences. Collapsed until the learner asks for them. [onAnswered] gets the exercise, the picked word and whether it
 * was right, so the host can write wrong answers to the Fehler-Journal. Nothing here is AI-written; the label says so.
 */
@Composable
fun ArticleExercisesSection(
    paragraphs: List<String>,
    seedKey: String,
    modifier: Modifier = Modifier,
    /** Text colour for hosts on a dark surface (Originaltexte); Unspecified keeps the theme colour. */
    contentColor: Color = Color.Unspecified,
    title: String = "Übungen aus diesem Text",
    sourceNote: String = "Originalsätze aus dem Artikel.",
    onAnswered: ((ArticleExercise, String, Boolean) -> Unit)? = null
) {
    val ranks = rememberFrequencyRanks()
    val exercises = remember(paragraphs, ranks, seedKey) {
        // Items the learner flagged "Unklar" are not offered again (8 Dec 2026); ask for a few more so the round stays full.
        val headroom = minOf(com.example.domain.engine.ExerciseFeedbackStore.flaggedCount(), 10)
        ArticleExerciseExtractor.gapExercises(paragraphs, ranks, max = 5 + headroom, seed = seedKey.hashCode().toLong())
            .filterNot { com.example.domain.engine.ExerciseFeedbackStore.isFlagged(it.id) }
            .take(5)
    }
    if (exercises.isEmpty()) return
    // Learner-relative calibration (8 Dec 2026): count each exercise once per composition under the article's estimated band.
    val appContext = LocalContext.current.applicationContext
    val articleBand = remember(paragraphs, ranks) {
        if (ranks.isEmpty()) null else TextLevelEstimator.estimate(paragraphs.joinToString("\n"), ranks)?.band
    }
    val countedExercises = remember(seedKey) { mutableSetOf<Int>() }
    var started by rememberSaveable(seedKey) { mutableStateOf(false) }
    var index by rememberSaveable(seedKey) { mutableIntStateOf(0) }
    var picked by rememberSaveable(seedKey, index) { mutableIntStateOf(-1) }
    var correctCount by rememberSaveable(seedKey) { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxWidth().testTag("article_exercises"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, fontSize = 20.sp, color = contentColor, modifier = Modifier.testTag("article_exercises_title"))
        Text(
            "$sourceNote Lücke und Antworten sind regelbasiert gebildet, ohne KI; manchmal passt mehr als ein Wort.",
            fontSize = 13.sp, color = contentColor, modifier = Modifier.testTag("article_exercises_note")
        )
        if (!started) {
            AppButton(text = "${exercises.size} Übungen starten", onClick = { started = true }, tag = "article_exercises_start")
            return@Column
        }
        if (index >= exercises.size) {
            Text("Geschafft: $correctCount von ${exercises.size} richtig.", fontSize = 16.sp, color = contentColor, modifier = Modifier.testTag("article_exercises_done"))
            AppButton(text = "Nochmal", onClick = { index = 0; correctCount = 0; picked = -1 }, style = AppButtonStyle.Tertiary, tag = "article_exercises_again")
            return@Column
        }
        val e = exercises[index]
        Text("Übung ${index + 1} von ${exercises.size}", fontSize = 13.sp, color = contentColor)
        Text(e.gapSentence, fontSize = 17.sp, color = contentColor, modifier = Modifier.testTag("article_exercise_sentence"))
        e.options.forEachIndexed { i, option ->
            val answered = picked >= 0
            val label = when {
                !answered -> option
                i == e.answerIndex -> "✓ $option"
                i == picked -> "✗ $option"
                else -> option
            }
            AppButton(
                text = label,
                onClick = {
                    if (!answered) {
                        picked = i
                        val ok = i == e.answerIndex
                        if (ok) correctCount++
                        if (articleBand != null && countedExercises.add(index)) LevelCalibrationStore.record(appContext, articleBand, ok)
                        onAnswered?.invoke(e, option, ok)
                    }
                },
                style = AppButtonStyle.Secondary,
                enabled = !answered,
                tag = "article_exercise_option_$i"
            )
        }
        if (picked >= 0) {
            Text(e.sentence, fontSize = 15.sp, color = contentColor, modifier = Modifier.testTag("article_exercise_solution"))
            ExerciseFeedbackRow(itemId = e.id, band = articleBand, contentColor = contentColor)
            AppButton(text = if (index + 1 < exercises.size) "Weiter" else "Fertig", onClick = { index++ }, tag = "article_exercise_next")
        }
    }
}

/**
 * Rule-made gap exercises from a podcast episode's publisher transcript (8 Dec 2026), for [com.example.ui.components.PodcastPlayerCard]'s
 * transcript slot. The player never offers this slot for a local KI transcript.
 */
internal val podcastTranscriptExercises: @Composable (com.example.audio.PublishedTranscript) -> Unit = { t ->
  // Machine (Whisper) transcripts never feed the extractor or the question generator.
  if (t.feedsExercises()) {
    // 8 Dec 2026: model-drafted questions, explicit tap, labelled "modellgeschätzt" (owner rule 1).
    TranscriptQuestionsSection(transcriptText = t.text, seedKey = "transcript:" + t.sourceUrl)
    ArticleExercisesSection(
        paragraphs = listOf(t.cues.joinToString(" ") { it.text.trim() }),
        seedKey = "transcript:" + t.sourceUrl,
        modifier = Modifier.testTag("podcast_transcript_exercises"),
        title = "Übungen aus dieser Folge",
        sourceNote = "Originalsätze aus dem Transkript des Anbieters."
    )
  }
}
