package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.Immersive
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import kotlinx.coroutines.CancellationException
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
    val nowMs: Long,
    val scheduleAvailable: Boolean = true,
) {
    val available: Set<String> get() = GrammarRoundBuilder.availablePatterns(items)
    val due: List<DueGrammarPattern> get() = GrammarDueQueue.due(states, seeds, nowMs, available = available)
}

/** Reads examples and scheduling inputs independently; unavailable history is not an empty history. */
internal suspend fun loadGrammarFaelligData(context: android.content.Context): GrammarFaelligData = withContext(Dispatchers.IO) {
    val app = context.applicationContext
    val items = runCatching { GrammarClozeLoader.load(app) }.getOrDefault(emptyList())
    val states = runCatching { GrammarPatternStore(File(app.filesDir, "fsrs")).load() }
    val journal = try {
        Result.success(GrammarDueQueue.seedsFromJournal(ErrorJournalStore.load(app.errorJournalDataStore)))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
    val journalSeeds = journal.getOrDefault(emptySet())
    // The learner's own list of recurring weaknesses (Feature.KNOWN_WEAKNESSES) seeds the queue next to the journal.
    val seeds = if (com.example.FeatureFlags.isEnabled(com.example.Feature.KNOWN_WEAKNESSES)) journalSeeds + GrammarDueQueue.SELF_REPORTED_SEEDS else journalSeeds
    GrammarFaelligData(items, states.getOrDefault(emptyMap()), seeds, System.currentTimeMillis(),
        scheduleAvailable = states.isSuccess && journal.isSuccess)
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
    val data by produceState<GrammarFaelligData?>(null, context, reload) { value = null; value = loadGrammarFaelligData(context) }
    GrammarFaelligScreen(
        data = data,
        onBack = onBack,
        onRoundFinished = {},
        onRetryLoad = { reload++ },
        persist = { tally ->
            withContext(Dispatchers.IO) {
                val dir = File(context.applicationContext.filesDir, "fsrs")
                val fsrs = FsrsPersonalizationStore(dir)
                val weights = runCatching { fsrs.currentWeights() }.getOrDefault(FsrsWeights.DEFAULT)
                GrammarPatternStore(dir) { id, time, grade -> fsrs.appendReview(id, time, grade) }
                    .recordRoundBatch(tally, System.currentTimeMillis(), targetRetention, weights)
            }
            reload++
        },
    )
}

private enum class RoundSave { Ready, Saving, Failed, Saved }

private class GrammarRoundRun(val exercises: List<GrammarRoundExercise>) {
    var step by mutableIntStateOf(0)
        private set
    var picked by mutableIntStateOf(-1)
        private set
    var save by mutableStateOf(RoundSave.Ready)
    private val results = linkedMapOf<String, Pair<Int, Int>>()
    fun tally(): Map<String, Pair<Int, Int>> = results.toMap()

    fun answer(expected: Int, option: Int) {
        if (step != expected || picked >= 0) return
        val exercise = exercises.getOrNull(expected) ?: return
        if (option !in exercise.options.indices) return
        picked = option
        val previous = results[exercise.patternId] ?: (0 to 0)
        results[exercise.patternId] = (previous.first + if (option == exercise.answerIndex) 1 else 0) to (previous.second + 1)
    }

    fun advance(expected: Int) {
        if (step != expected || picked < 0) return
        picked = -1
        step++
    }
}

@Composable
internal fun GrammarFaelligScreen(
    data: GrammarFaelligData?,
    onBack: () -> Unit,
    onRoundFinished: (Map<String, Pair<Int, Int>>) -> Unit,
    modifier: Modifier = Modifier,
    onRetryLoad: (() -> Unit)? = null,
    persist: (suspend (Map<String, Pair<Int, Int>>) -> Unit)? = null,
) {
    var round by remember { mutableStateOf<GrammarRoundRun?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val run = round
    val step = run?.step ?: -1
    val chapter = rememberSonareCinematicChapter(when {
        run == null -> .24f
        step >= run.exercises.size -> when (run.save) {
            RoundSave.Ready -> .83f
            RoundSave.Saving -> .88f
            RoundSave.Failed -> .83f
            RoundSave.Saved -> .96f
        }
        else -> .42f + .34f * step / run.exercises.size.coerceAtLeast(1) + (if (run.picked >= 0) .07f else 0f)
    })
    val compact = LocalDensity.current.fontScale > 1.2f
    val finish: () -> Unit = {
        if (run != null && round === run && run.exercises.isNotEmpty() && run.step >= run.exercises.size &&
            (run.save == RoundSave.Ready || run.save == RoundSave.Failed)) {
            val tally = run.tally()
            run.save = RoundSave.Saving
            scope.launch {
                try {
                    if (persist != null) persist(tally) else onRoundFinished(tally)
                    run.save = RoundSave.Saved
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    run.save = RoundSave.Failed
                }
            }
        }
    }
    val leave = {
        when {
            run == null -> onBack()
            run.save == RoundSave.Saving -> Unit
            run.save == RoundSave.Saved || (run.step == 0 && run.picked < 0) -> round = null
            else -> confirmDiscard = true
        }
    }
    BackHandler(enabled = run != null, onBack = leave)
    Box(modifier.fillMaxSize().testTag("grammar_faellig_screen")) {
        EditorialPinnedPracticeRoom("laneh-back", leave, backVisible = run?.save != RoundSave.Saving, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 160.dp else 231.dp, if (compact) .50f else .75f,
                    modifier = Modifier.padding(top = 48.dp, start = 14.dp, end = 14.dp), photoRes = null,
                    surfaceTag = "grammar-faellig-scene", textLegibilityFade = .85f)
            }
        }) {
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                key(run, step) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp).padding(top = 9.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (run == null) {
                            Text("GRAMMATIK", style = DaylightLabel, color = DaylightColors.Cream)
                            Text("Grammatik fällig", style = daylightSerif(40.sp), color = DaylightColors.Ivory,
                                modifier = Modifier.semantics { heading() })
                        }
                        when {
                            run != null -> GrammarRoundBody(run)
                            data == null -> InsightLoading(label = "Lädt …", tag = "grammar_faellig_loading")
                            data.items.isEmpty() -> InsightEmpty(
                                title = "Die Satzsammlung fehlt.",
                                body = "Die Sätze für die Grammatikrunden konnten nicht geladen werden.",
                                tag = "grammar_faellig_unavailable",
                                action = onRetryLoad?.let { retry -> { AppButton("Erneut laden", retry, tag = "grammar_faellig_retry") } },
                            )
                            !data.scheduleAvailable -> InsightEmpty(
                                title = "Grammatiktermine nicht verfügbar.",
                                body = "Was fällig ist, konnte nicht geprüft werden.",
                                tag = "grammar_faellig_schedule_error",
                                action = onRetryLoad?.let { retry -> { AppButton("Erneut laden", retry, tag = "grammar_faellig_retry") } },
                            )
                            else -> GrammarOverview(data) { patterns -> round = GrammarRoundRun(buildRound(data, patterns)) }
                        }
                    }
                }
                if (run != null) GrammarRoundActions(run, onFinished = finish, onExit = { round = null })
            }
        }
    }
    if (confirmDiscard) {
        com.example.ui.ds.ImmersiveDialog("Runde verlassen?", { confirmDiscard = false }, "grammar_round_discard_dialog",
            accent = com.example.ui.ds.HubAccent.Grammatik, scrollBody = true) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                com.example.ui.ds.DialogText(if (run?.save == RoundSave.Failed) "Das Speichern wurde nicht bestätigt. Du kannst es vor dem Verlassen erneut versuchen."
                    else "Die Antworten dieser Runde wurden noch nicht gespeichert.")
                AppButton("Weiter üben", { confirmDiscard = false }, tag = "grammar_round_stay")
                AppButton("Runde verlassen", { confirmDiscard = false; round = null },
                    style = AppButtonStyle.Secondary, tag = "grammar_round_discard")
            }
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
                        GrammarPatternMetric("Erinnerung: $pct %", pct / 100f)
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
        "Die Sätze stammen aus echten Quellen, darunter amtliche Texte. Lücken und Antwortoptionen sind regelbasiert gebildet; die Quelle steht bei der Lösung.",
        modifier = Modifier.testTag("grammar_faellig_note")
    )
}

@Composable
private fun GrammarRoundBody(run: GrammarRoundRun) {
    val exercises = run.exercises
    val index = run.step
    val picked = run.picked
    val results = run.tally()
    if (exercises.isEmpty()) {
        InsightEmpty(
            title = "Keine Sätze.",
            body = "Für dieses Muster gibt es gerade keine Sätze.",
            tag = "grammar_round_empty",
            action = null,
        )
        return
    }
    if (index >= exercises.size) {
        val right = results.values.sumOf { it.first }
        InsightLead(
            kicker = "ERGEBNIS DIESER RUNDE",
            headline = "$right von ${exercises.size} richtig.",
            headlineTag = "grammar_round_done",
        )
        InsightSection("Nach Muster") {
            results.forEach { (id, ct) ->
                val name = GrammarPatternCatalog.byId(id)?.nameDe ?: id
                GrammarPatternMetric("$name: ${ct.first} von ${ct.second} richtig", ct.first.toFloat() / ct.second)
            }
        }
        return
    }
    val e = exercises[index]
    val pattern = GrammarPatternCatalog.byId(e.patternId)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SonareSpace.lg)) {
        InsightSteps(total = exercises.size, reached = index + 1)
        Text("Übung ${index + 1} von ${exercises.size}", style = InsightCaptionStyle, color = SonareColor.TextTertiary)
        pattern?.let { Text(it.nameDe, style = SonareType.kicker, color = SonareColor.AccentText, modifier = Modifier.testTag("grammar_round_pattern")) }
        Text("Welches Wort stand im Originalsatz?", style = MaterialTheme.typography.bodyMedium, color = SonareColor.TextSecondary)
        GlassPanel {
            Text(e.gapSentence, style = daylightSerif(34.sp), color = SonareColor.TextPrimary,
                modifier = Modifier.testTag("grammar_round_sentence").semantics { heading() })
        }
        if (picked < 0) e.options.forEachIndexed { i, option ->
            AppButton(option, { run.answer(index, i) }, style = AppButtonStyle.Secondary, tag = "grammar_round_option_$i")
        }
        if (picked >= 0) {
            GlassPanel {
                val chosen = e.options[picked]
                Text(if (picked == e.answerIndex) "Richtig: $chosen" else "Deine Wahl: $chosen", style = MaterialTheme.typography.titleMedium,
                    color = SonareColor.TextPrimary, modifier = Modifier.testTag("grammar_round_choice")
                        .semantics { liveRegion = LiveRegionMode.Polite })
                Text(e.solutionSentence, style = SonareType.readingSm, color = SonareColor.TextPrimary,
                    modifier = Modifier.testTag("grammar_round_solution"))
            }
            val uri = LocalUriHandler.current
            GrammarExampleCredit(e.sourceLabel, e.author, e.licence, e.sourceUrl, e.licenceUrl,
                tag = "grammar_round_source", onOpenUrl = { runCatching { uri.openUri(it) } })
            ExerciseFeedbackRow(itemId = e.id, band = null, contentColor = SonareColor.TextPrimary)
        }
    }
}

@Composable
private fun GrammarRoundActions(run: GrammarRoundRun, onFinished: () -> Unit, onExit: () -> Unit) {
    val index = run.step
    if (index < run.exercises.size && run.picked < 0) return
    Column(Modifier.fillMaxWidth().background(Immersive.Base).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when {
            run.exercises.isEmpty() -> AppButton("Zurück", onExit, style = AppButtonStyle.Secondary, tag = "grammar_round_exit")
            index < run.exercises.size -> AppButton(if (index + 1 < run.exercises.size) "Weiter" else "Ergebnis",
                { run.advance(index) }, tag = "grammar_round_next")
            else -> when (run.save) {
                RoundSave.Ready -> AppButton("Runde speichern", onFinished, tag = "grammar_round_finish")
                RoundSave.Saving -> AppButton("Wird gespeichert …", {}, enabled = false, tag = "grammar_round_saving",
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                RoundSave.Failed -> {
                    Text("Speichern nicht bestätigt.", style = MaterialTheme.typography.bodyMedium, color = SonareColor.TextPrimary,
                        modifier = Modifier.testTag("grammar_round_save_error").semantics { liveRegion = LiveRegionMode.Polite })
                    AppButton("Erneut speichern", onFinished, tag = "grammar_round_finish")
                }
                RoundSave.Saved -> {
                    Text("Runde gespeichert.", style = MaterialTheme.typography.bodyMedium, color = SonareColor.TextPrimary,
                        modifier = Modifier.testTag("grammar_round_saved").semantics { liveRegion = LiveRegionMode.Polite })
                    AppButton("Zur Übersicht", onExit, tag = "grammar_round_overview")
                }
            }
        }
    }
}

@Composable
private fun GrammarPatternMetric(label: String, fraction: Float) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SonareColor.TextPrimary,
            modifier = Modifier.testTag("grammar_pattern_metric"))
        LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(),
            color = SonareColor.Accent, trackColor = SonareColor.Surface2)
    }
}
