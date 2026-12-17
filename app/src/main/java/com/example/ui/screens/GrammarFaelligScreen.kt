package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.font.FontWeight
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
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
    val journalSeeds = runCatching { GrammarDueQueue.seedsFromJournal(ErrorJournalStore.load(app.errorJournalDataStore)) }
        .getOrDefault(emptySet())
    // The learner's own list of recurring weaknesses (Feature.KNOWN_WEAKNESSES) seeds the queue next to the journal.
    val seeds = if (com.example.FeatureFlags.isEnabled(com.example.Feature.KNOWN_WEAKNESSES)) journalSeeds + GrammarDueQueue.SELF_REPORTED_SEEDS else journalSeeds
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
        showScene = false,
        title = "Grammatik fällig",
        onBack = onBack,
        modifier = modifier.testTag("grammar_faellig_screen"),
    ) {
        val r = round
        if (data == null) {
            InsightLoading(label = "Lädt …", tag = "grammar_faellig_loading")
        } else if (r != null) {
            GrammarRoundRunner(
                exercises = r,
                onFinished = { tally -> onRoundFinished(tally); round = null },
                onExit = { round = null }
            )
        } else if (data.items.isEmpty()) {
            InsightEmpty(
                title = "Die Satzsammlung fehlt.",
                body = "Die Sätze für die Grammatikrunden konnten nicht geladen werden. Starte die App neu, dann versucht sie es noch einmal.",
                tag = "grammar_faellig_unavailable",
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
    InsightLead(
        kicker = "Im Rhythmus deines Gedächtnisses",
        headline = if (due.isEmpty()) "Nichts fällig" else if (due.size == 1) "1 Muster fällig" else "${due.size} Muster fällig",
        support = if (due.isEmpty()) "Gerade ist kein Muster fällig." else "Muster aus echten Sätzen, die du jetzt wiederholen solltest.",
        headlineTag = "grammar_faellig_count",
    )
    if (due.isNotEmpty()) {
        AppButton(
            text = "Runde starten",
            onClick = { start(due.map { it.pattern }) },
            tag = "grammar_round_start"
        )
        InsightSection("Fällig") {
            due.forEach { d ->
                InsightRow(modifier = Modifier.testTag("grammar_pattern_row_${d.pattern.id}")) {
                    Text(d.pattern.nameDe, style = SonareType.title3, color = SonareColor.TextPrimary)
                    val guideUri = LocalUriHandler.current
                    d.pattern.publishedGuideId?.let { PublishedGrammarGuide(it) { url -> runCatching { guideUri.openUri(url) } } }
                        ?: d.pattern.hintDe.takeIf { it.isNotBlank() }?.let { Text(it, style = InsightBodyStyle, color = SonareColor.TextSecondary) }
                    if (d.pattern.publishedGuideId != null) AppButton(
                        text = "${d.pattern.nameDe} üben", onClick = { start(listOf(d.pattern)) },
                        style = AppButtonStyle.Tertiary, tag = "grammar_due_start_${d.pattern.id}", fullWidth = false,
                    )
                    if (d.isNew) {
                        Text(if (d.pattern.publishedGuideId != null) "Neu: auf deiner Liste häufiger Fehler." else "Neu: kommt aus deinem Fehler-Journal.", style = InsightCaptionStyle.copy(fontWeight = FontWeight.SemiBold), color = SonareColor.AccentText)
                    } else {
                        val pct = ((d.retrievability ?: 0f) * 100).toInt()
                        InsightBarRow(label = "Erinnerung", value = "$pct %", fraction = pct / 100f, labelWidth = 84.dp)
                    }
                }
            }
        }
    }
    val rest = GrammarPatternCatalog.all.filter { it.id in data.available && it.id !in dueIds }
    if (rest.isNotEmpty()) {
        InsightSection("Weitere Muster") {
            Column(Modifier.padding(top = SonareSpace.sm), verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)) {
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
    }
    InsightNote(
        "Vergleiche deine Wahl mit dem Original. Andere Formulierungen können ebenfalls richtig sein. Nur deine Selbsteinschätzung plant die Wiederholung.",
        modifier = Modifier.testTag("grammar_faellig_note")
    )
}

@Composable
private fun GrammarRoundRunner(
    exercises: List<GrammarRoundExercise>,
    onFinished: (Map<String, Pair<Int, Int>>) -> Unit,
    onExit: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var picked by remember(index) { mutableIntStateOf(-1) }
    var selfRated by remember(index) { mutableStateOf<Boolean?>(null) }
    val results = remember { mutableMapOf<String, Pair<Int, Int>>() }
    if (exercises.isEmpty()) {
        InsightEmpty(
            title = "Keine Sätze.",
            body = "Für dieses Muster gibt es gerade keine Sätze.",
            tag = "grammar_round_empty",
            action = { AppButton(text = "Zurück", onClick = onExit, style = AppButtonStyle.Tertiary, tag = "grammar_round_exit") },
        )
        return
    }
    if (index >= exercises.size) {
        InsightLead(
            kicker = "Runde beendet",
            headline = if (results.isEmpty()) "Runde ohne Selbsteinschätzung abgeschlossen." else "Selbsteinschätzung zur Wiederholung",
            headlineTag = "grammar_round_done",
        )
        InsightSection("Selbst eingeschätzt") {
            results.forEach { (id, ct) ->
                InsightBarRow(
                    label = GrammarPatternCatalog.byId(id)?.nameDe ?: id,
                    value = "${ct.first}/${ct.second}",
                    fraction = if (ct.second > 0) ct.first.toFloat() / ct.second else 0f,
                    labelWidth = 120.dp,
                )
            }
        }
        AppButton(text = "Fertig", onClick = { onFinished(results.toMap()) }, tag = "grammar_round_finish")
        return
    }
    val e = exercises[index]
    val pattern = GrammarPatternCatalog.byId(e.patternId)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SonareSpace.lg)) {
        InsightSteps(total = exercises.size, reached = index + 1)
        Text("Übung ${index + 1} von ${exercises.size}", style = InsightCaptionStyle, color = SonareColor.TextTertiary)
        pattern?.let { Text(it.nameDe, style = SonareType.kicker, color = SonareColor.AccentText, modifier = Modifier.testTag("grammar_round_pattern")) }
        Text("Welches Wort steht im Original?", style = InsightCaptionStyle, color = SonareColor.TextSecondary)
        Text(e.gapSentence, style = SonareType.readingLg, color = SonareColor.TextPrimary, modifier = Modifier.testTag("grammar_round_sentence"))
        e.options.forEachIndexed { i, option ->
            val answered = picked >= 0
            val label = when {
                !answered -> option
                i == e.answerIndex -> "Original: $option"
                i == picked -> "Deine Wahl: $option"
                else -> option
            }
            AppButton(
                text = label,
                onClick = { if (!answered) picked = i },
                style = AppButtonStyle.Secondary,
                enabled = !answered,
                tag = "grammar_round_option_$i"
            )
        }
        if (picked >= 0) {
            Text("Im Original steht:", style = InsightCaptionStyle, color = SonareColor.TextSecondary)
            Text(e.solutionSentence, style = SonareType.readingSm, color = SonareColor.TextPrimary, modifier = Modifier.testTag("grammar_round_solution"))
            val uri = LocalUriHandler.current
            GrammarExampleCredit(e.sourceLabel, e.author, e.licence, e.sourceUrl, e.licenceUrl,
                tag = "grammar_round_source", onOpenUrl = { runCatching { uri.openUri(it) } })
            ExerciseFeedbackRow(itemId = e.id, band = null, contentColor = SonareColor.TextPrimary)
            Text("Wie sicher bist du bei diesem Muster? (Selbsteinschätzung, freiwillig)", style = InsightCaptionStyle,
                color = SonareColor.TextSecondary)
            fun rate(known: Boolean) {
                if (selfRated != null) return
                selfRated = known
                val previous = results[e.patternId] ?: (0 to 0)
                results[e.patternId] = (previous.first + if (known) 1 else 0) to (previous.second + 1)
            }
            AppButton("Muster verstanden", { rate(true) }, style = AppButtonStyle.Secondary,
                enabled = selfRated == null, tag = "grammar_round_self_known")
            AppButton("Muster weiter üben", { rate(false) }, style = AppButtonStyle.Secondary,
                enabled = selfRated == null, tag = "grammar_round_self_repeat")
            AppButton(text = if (index + 1 < exercises.size) "Weiter" else "Ergebnis", onClick = { index++ }, tag = "grammar_round_next")
        }
    }
}
