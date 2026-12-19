package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseExtractor
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.ExerciseTypeSelector
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
 * "Übungen aus diesem Text" under a loaded article (8 Dec 2026): up to five exercises built by [ArticleExerciseExtractor] from the
 * article's own sentences. Kinds: gap (content word), connector, preposition (all multiple choice) and word order (tap the clause
 * chunks in order, with undo). [kinds] null = chosen by [ExerciseTypeSelector] from the Fehler-Journal and the learner's recent
 * accuracy per kind (read once, only before the round starts; no data = gap only); pass a set to force kinds. The first exercise
 * stays a gap exercise when one exists. Collapsed until the learner asks for them. [onAnswered] gets the exercise, the answer (the
 * picked word, or the tapped chunks as a sentence) and whether it was right; the host journals wrong answers under
 * `exercise.mistakeCategory`. Nothing here is AI-written; the label says so.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun ArticleExercisesSection(
    paragraphs: List<String>,
    seedKey: String,
    modifier: Modifier = Modifier,
    /** Text colour for hosts on a dark surface (Originaltexte); Unspecified keeps the theme colour. */
    contentColor: Color = Color.Unspecified,
    title: String = "Übungen aus diesem Text",
    sourceNote: String = "Originalsätze aus dem Artikel.",
    kinds: Set<ArticleExerciseKind>? = null,
    /** Short private texts can have no suitable original sentences. */
    explainEmpty: Boolean = false,
    onAnswered: ((ArticleExercise, String, Boolean) -> Unit)? = null
) {
    val ranks = rememberFrequencyRanks()
    val appContext = LocalContext.current.applicationContext
    // Only rule kinds and compact exercise identities go into saved UI state, never excerpts.
    var plan by rememberSaveable(seedKey) { mutableStateOf("") }
    var autoKinds by remember(seedKey) { mutableStateOf(setOf(ArticleExerciseKind.GAP)) }
    LaunchedEffect(seedKey, kinds, plan.isEmpty()) {
        if (kinds != null || plan.isNotEmpty()) return@LaunchedEffect
        val picked = withContext(Dispatchers.IO) {
            runCatching {
                val records = ErrorJournalStore.load(appContext.errorJournalDataStore)
                ExerciseTypeSelector.pick(ExerciseTypeSelector.categoryCounts(records), ExerciseKindStatsStore.accuracies(appContext))
            }.getOrDefault(listOf(ArticleExerciseKind.GAP))
        }
        if (plan.isEmpty()) autoKinds = picked.toCollection(LinkedHashSet())
    }
    val plannedKinds = remember(plan) {
        plan.substringBefore('/').split(',').mapNotNull { value -> ArticleExerciseKind.entries.firstOrNull { it.name == value } }
            .toCollection(LinkedHashSet())
    }
    val effectiveKinds = plannedKinds.takeIf { it.isNotEmpty() } ?: kinds ?: autoKinds
    val pool = remember(paragraphs, ranks, seedKey, effectiveKinds) {
        ArticleExerciseExtractor.extract(paragraphs, ranks, effectiveKinds, max = 15, seed = seedKey.hashCode().toLong())
    }
    val exercises = remember(plan, pool) {
        if (plan.isNotEmpty()) {
            // An already started set survives a changed learner profile, flag, rotation and resume.
            val byIdentity = pool.associateBy(::articleExerciseIdentity)
            val expected = plan.substringAfter('/').split(',')
            expected.mapNotNull(byIdentity::get).takeIf { expected.size == it.size }.orEmpty()
        } else {
            val available = pool.filterNot { com.example.domain.engine.ExerciseFeedbackStore.isFlagged(it.id) }.take(5)
            val firstGap = available.indexOfFirst { it.kind == ArticleExerciseKind.GAP }
            if (firstGap > 0) listOf(available[firstGap]) + available.filterIndexed { i, _ -> i != firstGap } else available
        }
    }
    if (exercises.isEmpty() && plan.isEmpty() && !explainEmpty) return
    // Learner-relative calibration (8 Dec 2026): count each gap exercise once per composition under the article's estimated band.
    val articleBand = remember(paragraphs, ranks) {
        if (ranks.isEmpty()) null else TextLevelEstimator.estimate(paragraphs.joinToString("\n"), ranks)?.band
    }
    val countedExercises = remember(seedKey) { mutableSetOf<Int>() }
    var index by rememberSaveable(seedKey) { mutableIntStateOf(0) }
    var picked by rememberSaveable(seedKey, index) { mutableIntStateOf(-1) }
    var tappedChunks by rememberSaveable(seedKey, index) { mutableStateOf("") }
    var correctCount by rememberSaveable(seedKey) { mutableIntStateOf(0) }
    val haptic = rememberResultHaptics()
    val roundHeading = remember(seedKey) { BringIntoViewRequester() }
    // Only explicit round navigation moves the parent reader. Returning to a
    // restored answer, browsing the source or picking a chunk must not steal scroll.
    var jumpToHeading by remember(seedKey) { mutableStateOf(false) }
    LaunchedEffect(jumpToHeading, plan, index) {
        if (jumpToHeading) {
            roundHeading.bringIntoView()
            jumpToHeading = false
        }
    }

    fun report(e: ArticleExercise, answer: String, ok: Boolean) {
        if (ok) correctCount++
        haptic(if (ok) ResultHaptic.CONFIRM else ResultHaptic.TICK)
        if (e.kind == ArticleExerciseKind.GAP && articleBand != null && countedExercises.add(index)) {
            LevelCalibrationStore.record(appContext, articleBand, ok)
        }
        ExerciseKindStatsStore.record(appContext, e.kind, ok)
        onAnswered?.invoke(e, answer, ok)
    }

    Column(modifier = modifier.fillMaxWidth().testTag("article_exercises"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (plan.isEmpty() || exercises.isEmpty()) {
            Column(Modifier.bringIntoViewRequester(roundHeading), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = contentColor,
                    modifier = Modifier.semantics { heading() }.testTag("article_exercises_title"))
                Text("$sourceNote Ohne KI, nach festen Regeln erstellt. Gesucht ist jeweils die Form aus der Quelle.",
                    fontSize = 13.sp, color = contentColor, modifier = Modifier.testTag("article_exercises_note"))
            }
        }
        if (exercises.isEmpty()) {
            Text(if (plan.isEmpty()) "Für diesen Text sind gerade keine passenden regelbasierten Übungen verfügbar."
                else "Diese Übungen lassen sich nicht sicher fortsetzen. Starte eine neue Runde, wenn du weiterüben möchtest.",
                fontSize = 15.sp, color = contentColor, modifier = Modifier.testTag("article_exercises_unavailable"))
            if (plan.isNotEmpty()) AppButton(text = "Neue Runde", onClick = {
                index = 0; picked = -1; tappedChunks = ""; correctCount = 0; countedExercises.clear(); plan = ""
                jumpToHeading = true
            }, tag = "article_exercises_reset")
            return@Column
        }
        if (plan.isEmpty()) {
            AppButton(text = "${exercises.size} Übungen starten", onClick = {
                if (plan.isEmpty()) {
                    plan = effectiveKinds.joinToString(",") { it.name } + "/" + exercises.joinToString(",", transform = ::articleExerciseIdentity)
                    jumpToHeading = true
                }
            }, tag = "article_exercises_start")
            return@Column
        }
        if (index >= exercises.size) {
            Text("$correctCount von ${exercises.size} wie in der Quelle", style = MaterialTheme.typography.headlineSmall,
                color = contentColor, modifier = Modifier.bringIntoViewRequester(roundHeading).semantics { heading() }.testTag("article_exercises_done"))
            AppButton(
                text = "Neue Runde",
                onClick = {
                    if (index >= exercises.size) {
                        index = 0; correctCount = 0; picked = -1; tappedChunks = ""; countedExercises.clear(); plan = ""
                        jumpToHeading = true
                    }
                },
                style = AppButtonStyle.Tertiary, tag = "article_exercises_again"
            )
            return@Column
        }
        val visibleIndex = index
        val e = exercises[visibleIndex]
        val answered = picked >= 0
        val wordOrder = e.kind == ArticleExerciseKind.WORD_ORDER
        fun currentOrder() = tappedChunks.split(",").mapNotNull { it.toIntOrNull()?.takeIf(e.options.indices::contains) }.distinct()
        val order = if (wordOrder) currentOrder() else emptyList()
        val built = order.joinToString(" ") { e.options[it] }
        val instruction = when (e.kind) {
            ArticleExerciseKind.WORD_ORDER -> "Setze den Satz wie in der Quelle zusammen. Tippe die Satzteile der Reihe nach an."
            ArticleExerciseKind.CONNECTOR -> "Welches Bindewort steht in der Quelle?"
            ArticleExerciseKind.PREPOSITION -> "Welche Präposition steht in der Quelle?"
            ArticleExerciseKind.GAP -> "Welches Wort steht in der Quelle?"
        }
        val lineColor = if (contentColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else contentColor
        Column(Modifier.bringIntoViewRequester(roundHeading).testTag("article_exercise_prompt_head"),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth(.25f).height(1.dp).background(lineColor.copy(alpha = .45f)))
            Text("ÜBUNG ${index + 1} / ${exercises.size}", style = MaterialTheme.typography.labelMedium,
                color = contentColor, modifier = Modifier.semantics { heading() }.testTag("article_exercise_number"))
            Text(instruction, fontSize = 13.sp, color = contentColor, modifier = Modifier.testTag("article_exercise_kind_label"))
            if (!wordOrder) Text(e.gapSentence, style = MaterialTheme.typography.titleLarge, color = contentColor,
                modifier = Modifier.testTag("article_exercise_sentence"))
        }
        when (e.kind) {
            ArticleExerciseKind.WORD_ORDER -> {
                Text(
                    when {
                        order.isEmpty() -> "…"
                        answered && built == e.sentence -> "Die Reihenfolge stimmt mit der Quelle überein."
                        answered -> "Deine Reihenfolge: $built"
                        else -> built
                    },
                    fontSize = 17.sp, color = contentColor, modifier = Modifier.testTag("article_exercise_built")
                )
                if (!answered) e.options.forEachIndexed { i, chunk ->
                    AppButton(
                        text = chunk,
                        onClick = {
                            val latestOrder = currentOrder()
                            if (index == visibleIndex && picked < 0 && i !in latestOrder) {
                                val next = latestOrder + i
                                tappedChunks = next.joinToString(",")
                                if (next.size == e.options.size) {
                                    val sentence = next.joinToString(" ") { e.options[it] }
                                    val ok = sentence == e.sentence
                                    picked = if (ok) 1 else 0
                                    report(e, sentence, ok)
                                }
                            }
                        },
                        style = AppButtonStyle.Secondary,
                        enabled = !answered && i !in order,
                        tag = "article_exercise_chunk_$i"
                    )
                }
                if (!answered) {
                    AppButton(
                        text = "Rückgängig",
                        onClick = { if (index == visibleIndex && picked < 0) tappedChunks = currentOrder().dropLast(1).joinToString(",") },
                        style = AppButtonStyle.Tertiary,
                        enabled = order.isNotEmpty(),
                        tag = "article_exercise_undo"
                    )
                }
            }
            else -> {
                e.options.forEachIndexed { i, option ->
                    val label = when {
                        !answered -> option
                        i == e.answerIndex -> "✓ $option"
                        i == picked -> "✗ $option"
                        else -> option
                    }
                    AppButton(
                        text = label,
                        onClick = {
                            if (index == visibleIndex && picked < 0) {
                                picked = i
                                report(e, option, i == e.answerIndex)
                            }
                        },
                        style = AppButtonStyle.Secondary,
                        enabled = !answered,
                        tag = "article_exercise_option_$i"
                    )
                }
            }
        }
        if (answered) {
            Text("IN DER QUELLE", style = MaterialTheme.typography.labelMedium, color = contentColor)
            Text(e.sentence, style = MaterialTheme.typography.bodyLarge, color = contentColor,
                modifier = Modifier.testTag("article_exercise_solution"))
            ExerciseFeedbackRow(itemId = e.id, band = articleBand, contentColor = contentColor)
            AppButton(
                text = if (index + 1 < exercises.size) "Weiter" else "Fertig",
                onClick = {
                    if (index == visibleIndex && picked >= 0) {
                        picked = -1; tappedChunks = ""; index++
                        jumpToHeading = true
                    }
                }, tag = "article_exercise_next"
            )
        }
    }
}

/** The extractor's ID names the gap; this also fixes the displayed option order for restoration. */
private fun articleExerciseIdentity(exercise: ArticleExercise): String {
    val signature = listOf(exercise.sentence, exercise.gapSentence, exercise.options, exercise.answer,
        exercise.answerIndex, exercise.correctOrder).hashCode().toUInt().toString(16)
    return "${exercise.id}:$signature"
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
