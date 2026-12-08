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
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import org.json.JSONObject

/** Word-frequency ranks from the bundled list, parsed once per composition host. */
@Composable
private fun rememberFrequencyRanks(): Map<String, Int> {
    val context = LocalContext.current
    return remember {
        runCatching {
            val json = JSONObject(context.assets.open("de_frequency_ranks.json").bufferedReader().use { it.readText() }).getJSONObject("ranks")
            buildMap { json.keys().forEach { k -> put(k, json.getInt(k)) } }
        }.getOrDefault(emptyMap())
    }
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
    onAnswered: ((ArticleExercise, String, Boolean) -> Unit)? = null
) {
    val ranks = rememberFrequencyRanks()
    val exercises = remember(paragraphs, ranks, seedKey) {
        ArticleExerciseExtractor.gapExercises(paragraphs, ranks, max = 5, seed = seedKey.hashCode().toLong())
    }
    if (exercises.isEmpty()) return
    var started by rememberSaveable(seedKey) { mutableStateOf(false) }
    var index by rememberSaveable(seedKey) { mutableIntStateOf(0) }
    var picked by rememberSaveable(seedKey, index) { mutableIntStateOf(-1) }
    var correctCount by rememberSaveable(seedKey) { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxWidth().testTag("article_exercises"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Übungen aus diesem Text", fontSize = 20.sp, modifier = Modifier.testTag("article_exercises_title"))
        Text(
            "Originalsätze aus dem Artikel. Lücke und Antworten sind regelbasiert gebildet, ohne KI; manchmal passt mehr als ein Wort.",
            fontSize = 13.sp, modifier = Modifier.testTag("article_exercises_note")
        )
        if (!started) {
            AppButton(text = "${exercises.size} Übungen starten", onClick = { started = true }, tag = "article_exercises_start")
            return@Column
        }
        if (index >= exercises.size) {
            Text("Geschafft: $correctCount von ${exercises.size} richtig.", fontSize = 16.sp, modifier = Modifier.testTag("article_exercises_done"))
            AppButton(text = "Nochmal", onClick = { index = 0; correctCount = 0; picked = -1 }, style = AppButtonStyle.Tertiary, tag = "article_exercises_again")
            return@Column
        }
        val e = exercises[index]
        Text("Übung ${index + 1} von ${exercises.size}", fontSize = 13.sp)
        Text(e.gapSentence, fontSize = 17.sp, modifier = Modifier.testTag("article_exercise_sentence"))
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
                        onAnswered?.invoke(e, option, ok)
                    }
                },
                style = AppButtonStyle.Secondary,
                enabled = !answered,
                tag = "article_exercise_option_$i"
            )
        }
        if (picked >= 0) {
            Text(e.sentence, fontSize = 15.sp, modifier = Modifier.testTag("article_exercise_solution"))
            AppButton(text = if (index + 1 < exercises.size) "Weiter" else "Fertig", onClick = { index++ }, tag = "article_exercise_next")
        }
    }
}
