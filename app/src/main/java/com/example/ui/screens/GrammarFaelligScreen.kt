package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.GrammarClozeItem
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.curriculum.GrammarRoundBuilder
import com.example.data.curriculum.GrammarRoundExercise
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.domain.engine.DueGrammarPattern
import com.example.domain.engine.ExerciseFeedbackStore
import com.example.domain.engine.FsrsPersonalizationStore
import com.example.domain.engine.FsrsWeights
import com.example.domain.engine.GrammarCardState
import com.example.domain.engine.GrammarDueQueue
import com.example.domain.engine.GrammarPattern
import com.example.domain.engine.GrammarPatternCatalog
import com.example.domain.engine.GrammarPatternStore
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.GlassPanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Max patterns and sentences per pattern in one round, so a round stays short (about 5 minutes). */
internal const val GRAMMAR_ROUND_MAX_PATTERNS = 3
internal const val GRAMMAR_ROUND_PER_PATTERN = 3

/** Loaded data for the screen, so the route can hand it over in one piece. */
internal data class GrammarFaelligData(
    val items: List<GrammarClozeItem>,
    val states: Map<String, GrammarCardState>,
    val seeds: Set<String>,
    val nowMs: Long
) {
    val available: Set<String> get() = GrammarRoundBuilder.availablePatterns(items)
    val due: List<DueGrammarPattern> get() = GrammarDueQueue.due(states, seeds, nowMs, available = available)
}

/** Reads the cloze bank, the card states and the Fehler-Journal off the main thread. Never throws: failures give empty data. */
internal suspend fun loadGrammarFaelligData(context: android.content.Context): GrammarFaelligData = withContext(Dispatchers.IO) {
    val app = context.applicationContext
    val items = runCatching { GrammarClozeLoader.load(app) }.getOrDefault(emptyList())
    val states = runCatching { GrammarPatternStore(File(app.filesDir, "fsrs")).load() }.getOrDefault(emptyMap())
    val seeds = runCatching { GrammarDueQueue.seedsFromJournal(ErrorJournalStore.load(app.errorJournalDataStore)) }
        .getOrDefault(emptySet())
    GrammarFaelligData(items, states, seeds, System.currentTimeMillis())
}

/**
 * Number of grammar patterns due now (the "Grammatik fällig" count). Same queue other screens can call;
 * 0 on any failure.
 */
internal suspend fun grammarDueCount(context: android.content.Context): Int =
    runCatching { loadGrammarFaelligData(context).due.size }.getOrDefault(0)

/** Route: loads data, records finished rounds through [GrammarPatternStore] and the shared FSRS observation stream. */
@Composable
fun GrammarFaelligRoute(targetRetention: Float, onBack: () -> Unit) {
    val context = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }
    val data by produceState<GrammarFaelligData?>(null, reload) { value = loadGrammarFaelligData(context) }
    val scope = rememberCoroutineScope()
    val d = data
    GrammarFaelligScreen(
        data = d,
        onBack = onBack,
        onRoundFinished = { tally ->
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.applicationContext.filesDir, "fsrs")
                    val fsrs = FsrsPersonalizationStore(dir)
                    val weights = runCatching { fsrs.currentWeights() }.getOrDefault(FsrsWeights.DEFAULT)
                    val store = GrammarPatternStore(dir) { id, t, g -> fsrs.appendReview(id, t, g) }
                    val now = System.currentTimeMillis()
                    tally.forEach { (patternId, ct) ->
                        store.recordRound(patternId, ct.first, ct.second, now, targetRetention, weights)
                    }
                }
                reload++
            }
        }
    )
}

@Composable
internal fun GrammarFaelligScreen(
    data: GrammarFaelligData?,
    onBack: () -> Unit,
    onRoundFinished: (Map<String, Pair<Int, Int>>) -> Unit,
    modifier: Modifier = Modifier
) {
    var round by remember { mutableStateOf<List<GrammarRoundExercise>?>(null) }
    LaneHDaylightScreen(
        kicker = "Grammatik",
        hero = LaneHHero.JOURNAL,
        title = "Grammatik fällig",
        subtitle = "Muster aus echten Sätzen, im Rhythmus deines Gedächtnisses.",
        onBack = onBack,
        modifier = modifier.testTag("grammar_faellig_screen"),
    ) {
        val r = round
        if (data == null) {
            Text("Lädt …", color = DaylightColors.Ivory, modifier = Modifier.testTag("grammar_faellig_loading"))
        } else if (r != null) {
            GrammarRoundRunner(
                exercises = r,
                onFinished = { tally -> onRoundFinished(tally); round = null },
                onExit = { round = null }
            )
        } else {
            GrammarOverview(data) { patterns -> round = buildRound(data, patterns) }
        }
    }
}

private fun buildRound(data: GrammarFaelligData, patterns: List<GrammarPattern>): List<GrammarRoundExercise> {
    val seed = data.nowMs / 3_600_000L
    return patterns.take(GRAMMAR_ROUND_MAX_PATTERNS).flatMap { p ->
        GrammarRoundBuilder.build(
            data.items, p, GRAMMAR_ROUND_PER_PATTERN, seed + p.id.hashCode(),
            exclude = { ExerciseFeedbackStore.isFlagged(it) }
        )
    }
}

@Composable
private fun GrammarOverview(data: GrammarFaelligData, start: (List<GrammarPattern>) -> Unit) {
    val due = data.due
    val dueIds = due.map { it.pattern.id }.toSet()
    GlassPanel {
        Text(
            if (due.isEmpty()) "Gerade ist kein Muster fällig." else if (due.size == 1) "1 Muster fällig" else "${due.size} Muster fällig",
            style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory,
            modifier = Modifier.testTag("grammar_faellig_count")
        )
        Text(
            "Die Sätze stammen aus echten Texten (Wikipedia, Wikinews, Tatoeba); Lücke und Antworten sind regelbasiert gebildet, ohne KI.",
            style = MaterialTheme.typography.bodySmall, color = DaylightColors.Ivory.copy(alpha = 0.92f),
            modifier = Modifier.testTag("grammar_faellig_note")
        )
    }
    due.forEach { d ->
        GlassPanel(modifier = Modifier.testTag("grammar_pattern_row_${d.pattern.id}")) {
            Text(d.pattern.nameDe, style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory)
            Text(d.pattern.hintDe, style = MaterialTheme.typography.bodySmall, color = DaylightColors.Ivory.copy(alpha = 0.92f))
            Text(
                if (d.isNew) "Neu: kommt aus deinem Fehler-Journal."
                else "Erinnerung ca. ${((d.retrievability ?: 0f) * 100).toInt()} %",
                style = MaterialTheme.typography.labelSmall, color = DaylightColors.Cream
            )
        }
    }
    if (due.isNotEmpty()) {
        AppButton(
            text = "Runde starten",
            onClick = { start(due.map { it.pattern }) },
            tag = "grammar_round_start"
        )
    }
    val rest = GrammarPatternCatalog.all.filter { it.id in data.available && it.id !in dueIds }
    if (rest.isNotEmpty()) {
        Text("Weitere Muster", style = MaterialTheme.typography.titleSmall, color = DaylightColors.Ivory)
        rest.forEach { p ->
            AppButton(
                text = "${p.nameDe} üben",
                onClick = { start(listOf(p)) },
                style = AppButtonStyle.Secondary,
                tag = "grammar_pattern_start_${p.id}"
            )
        }
    }
}

@Composable
private fun GrammarRoundRunner(
    exercises: List<GrammarRoundExercise>,
    onFinished: (Map<String, Pair<Int, Int>>) -> Unit,
    onExit: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var picked by remember(index) { mutableIntStateOf(-1) }
    val results = remember { mutableMapOf<String, Pair<Int, Int>>() }
    if (exercises.isEmpty()) {
        Text("Für dieses Muster gibt es gerade keine Sätze.", color = DaylightColors.Ivory, modifier = Modifier.testTag("grammar_round_empty"))
        AppButton(text = "Zurück", onClick = onExit, style = AppButtonStyle.Tertiary, tag = "grammar_round_exit")
        return
    }
    if (index >= exercises.size) {
        val right = results.values.sumOf { it.first }
        Text(
            "Geschafft: $right von ${exercises.size} richtig.",
            style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory,
            modifier = Modifier.testTag("grammar_round_done")
        )
        results.forEach { (id, ct) ->
            Text(
                "${GrammarPatternCatalog.byId(id)?.nameDe ?: id}: ${ct.first} von ${ct.second}",
                color = DaylightColors.Ivory.copy(alpha = 0.92f), fontSize = 14.sp
            )
        }
        AppButton(text = "Fertig", onClick = { onFinished(results.toMap()) }, tag = "grammar_round_finish")
        return
    }
    val e = exercises[index]
    val pattern = GrammarPatternCatalog.byId(e.patternId)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Übung ${index + 1} von ${exercises.size}", fontSize = 13.sp, color = DaylightColors.Cream)
        pattern?.let { Text(it.nameDe, fontSize = 13.sp, color = DaylightColors.Cream, modifier = Modifier.testTag("grammar_round_pattern")) }
        Text(e.gapSentence, fontSize = 17.sp, color = DaylightColors.Ivory, modifier = Modifier.testTag("grammar_round_sentence"))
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
                        val prev = results[e.patternId] ?: (0 to 0)
                        results[e.patternId] = (prev.first + if (ok) 1 else 0) to (prev.second + 1)
                    }
                },
                style = AppButtonStyle.Secondary,
                enabled = !answered,
                tag = "grammar_round_option_$i"
            )
        }
        if (picked >= 0) {
            Text(e.solutionSentence, fontSize = 15.sp, color = DaylightColors.Ivory, modifier = Modifier.testTag("grammar_round_solution"))
            Text("Quelle: ${e.sourceLabel}", fontSize = 12.sp, color = DaylightColors.Cream, modifier = Modifier.testTag("grammar_round_source"))
            ExerciseFeedbackRow(itemId = e.id, band = null, contentColor = DaylightColors.Ivory)
            AppButton(text = if (index + 1 < exercises.size) "Weiter" else "Ergebnis", onClick = { index++ }, tag = "grammar_round_next")
        }
    }
}
