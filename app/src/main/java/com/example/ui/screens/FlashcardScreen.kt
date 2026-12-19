package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import com.example.domain.vocabulary.ConfirmedFlashcardReview
import com.example.domain.vocabulary.ConfirmedFlashcardReviewer
import com.example.domain.vocabulary.FlashcardStore
import com.example.domain.vocabulary.VocabCoverage
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HubAccent
import com.example.ui.ds.Immersive
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext

/** The vocabulary shelf and a review room whose result appears only after the scheduler confirms. */
private val OnDark = PaletteB.TextPrimary
private val Ember = AccentText
private val Soft = Color.White.copy(alpha = 0.84f)
private val Acc = HubAccent.Wortschatz

internal class FlashData(val deck: List<Flashcard>, val ranker: VocabularyFrequencyRanker?, val corpusTokens: List<String>, val byId: Map<String, com.example.domain.model.C1VocabCard>)

private data class FlashDeckRun(val onlyColloquial: Boolean, val schedule: Map<String, Long>)

private val CURVE_POINTS = listOf(100, 250, 500, 1000, 2000, 3000, 5000, 7500, 10000)

@Composable
fun FlashcardScreen(
    onBack: () -> Unit, modifier: Modifier = Modifier,
    onSaveReview: (suspend (com.example.domain.model.C1VocabCard, Int, String) -> Long)? = null,
    translation: com.example.ui.components.SentenceTranslationUiState = com.example.ui.components.SentenceTranslationUiState.Hidden,
    onTranslateSentence: ((String) -> Unit)? = null,
    onEnroll: (suspend (Set<String>, Int) -> Int)? = null
) {
    val context = LocalContext.current
    val store = remember(context) { FlashcardStore(context) }
    var reload by remember { mutableIntStateOf(0) }
    val sharedSchedule: Result<Map<String, Long>>? by remember(context, onEnroll != null, reload) {
        val schedules = if (onEnroll == null) flowOf(emptyMap<String, Long>()) else flow {
            emitAll(com.example.data.local.AppDatabase.getInstance(context).diagnosticDao().observeSrsStates()
                .map { rows -> rows.associate { it.cardId to it.nextReviewAt } })
        }
        schedules.map { Result.success(it) }.catch {
            if (it is CancellationException) throw it
            emit(Result.failure(it))
        }
    }.collectAsState(initial = null)
    var load by remember(context, reload) { mutableStateOf<Result<FlashData>?>(null) }
    LaunchedEffect(context, reload) {
        load = withContext(Dispatchers.IO) {
            try {
                val bundle = com.example.data.curriculum.RepoBundleLoader.load(context)
                val expansion = com.example.data.curriculum.YearExpansionLoader.load(context)
                // His own words first: every word saved from the reader, video or audio is a card.
                val mine = com.example.data.local.AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce()
                    .mapNotNull { FlashcardEngine.fromSavedWord(it.id, it.word, it.translation, it.contextSentence, it.exampleDe) }
                val libraryCards = bundle.repoVocabCards + expansion.extraVocabCards
                val deck = FlashcardEngine.mergeDecks(
                    mine,
                    FlashcardEngine.buildDeck(libraryCards) +
                        com.example.domain.registerladder.RegisterLadder.entries.map { FlashcardEngine.fromRegisterEntry(it.id, it.concept, it.colloquial, it.note) }
                )
                val ranker = runCatching {
                    VocabularyFrequencyRanker.fromAssetJson(context.assets.open("de_frequency_ranks.json").bufferedReader().use { it.readText() })
                }.getOrNull()
                Result.success(FlashData(deck, ranker, deck.flatMap { VocabCoverage.tokenize(it.exampleDe) }, libraryCards.associateBy { it.id }))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
        }
    }
    val now = System.currentTimeMillis()
    // Bug sweep 12 Dec 2026 (BA-09): the learner's local day, like the rest of the app. The UTC day flipped at
    // 01:00/02:00 in Germany, so late-evening reviews counted for the previous day.
    val today = com.example.domain.engine.ProgressSeries.epochDay(now, java.util.TimeZone.getDefault())
    var tool by rememberSaveable { mutableStateOf(VocabTool.None) }
    var session by remember { mutableStateOf<FlashDeckRun?>(null) }
    val active = session
    val pages = rememberSaveableStateHolder()
    var round by remember { mutableIntStateOf(0) }
    var roundChapter by remember(round) { mutableStateOf(.48f) }
    var toolChapter by remember(tool) { mutableStateOf(VocabToolChapter.PROMPT) }
    val focus = rememberSonareCinematicChapter(when {
        active != null -> roundChapter
        tool != VocabTool.None -> toolChapter.position
        load?.isSuccess != true || sharedSchedule?.isSuccess != true -> .12f
        else -> .29f
    })
    val compact = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f ||
        androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 650
    Box(modifier.fillMaxSize().background(Immersive.Base).statusBarsPadding()) {
        SonareCinematicBay(focus, if (active != null || compact) 178.dp else 260.dp,
            theatreAlpha = if (active != null || tool != VocabTool.None) .33f else .80f,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 48.dp))
        val d = load?.getOrNull()
        val schedule = sharedSchedule?.getOrNull()
        val finishRound: () -> Unit = { session = null; round++ }
        when {
            active != null && d != null -> androidx.compose.runtime.key(round) {
                FlashcardSession(
                    if (active.onlyColloquial) FlashData(d.deck.filter { it.slice != null }, d.ranker, d.corpusTokens, d.byId) else d,
                    store, today, onFinished = finishRound, onBack = finishRound, onSaveReview = onSaveReview,
                    translation = translation, onTranslateSentence = onTranslateSentence, sharedDueAt = active.schedule,
                    now = now, onChapter = { value -> roundChapter = value }
                )
            }
            d != null && tool != VocabTool.None -> {
                val library = remember(d) { d.deck.filter { !it.mine && it.id in d.byId } }
                val closeTool: () -> Unit = { tool = VocabTool.None; round++ }
                val enroll: suspend (Set<String>, Int) -> Int = { ids, days ->
                    // Local-only legacy history keeps its date; the shared DAO also refuses to replace a row.
                    requireNotNull(onEnroll)(ids - store.load().keys, days)
                }
                when (tool) {
                    VocabTool.Placement -> VocabPlacementScreen(library, d.ranker, enroll, closeTool, closeTool) { toolChapter = it }
                    VocabTool.Import -> VocabImportScreen(library, enroll, closeTool, closeTool) { toolChapter = it }
                    VocabTool.None -> Unit
                }
            }
            load?.isFailure == true || sharedSchedule?.isFailure == true -> FlashcardShelfStatus(
                if (load?.isFailure == true) "Karten konnten nicht geladen werden." else "Wiederholungstermine konnten nicht geladen werden.",
                "flashcards_load_error", onBack, onRetry = { reload++ }
            )
            d == null || schedule == null -> FlashcardShelfStatus("Karten werden vorbereitet", "flashcards_loading", onBack)
            d.deck.isEmpty() -> FlashcardShelfStatus("Noch keine Karten", "flashcards_empty", onBack)
            else -> pages.SaveableStateProvider("flashcards-shelf") {
                Overview(d, store, today, schedule, now, refreshKey = round, onStart = { onlyColloquial ->
                    if (session == null) session = FlashDeckRun(onlyColloquial, schedule)
                }, onBack = onBack, onTool = if (onEnroll != null) { chosen -> tool = chosen } else null)
            }
        }
    }
}

@Composable
private fun VocabOverviewBack(onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 6.dp)) {
        IconAction("flashcards_back", "Zurück", onBack, Icons.AutoMirrored.Rounded.ArrowBack)
    }
}

@Composable
private fun FlashcardShelfStatus(message: String, tag: String, onBack: () -> Unit, onRetry: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        VocabOverviewBack(onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(message, style = daylightSerif(30.sp), color = OnDark,
                modifier = Modifier.testTag(tag).semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite })
            if (onRetry != null) com.example.ui.ds.AppButton("Erneut laden", onRetry, tag = "flashcards_load_retry")
        }
    }
}

private enum class VocabTool { None, Placement, Import }

internal fun practicedVocabularyExpressions(deck: List<Flashcard>, states: Map<String, CardState>): List<String> =
    deck.filter { (states[it.id]?.box ?: 0) > 0 }.map { it.expression }

@Composable
private fun Overview(d: FlashData, store: FlashcardStore, today: Long, sharedDueAt: Map<String, Long>, now: Long, refreshKey: Int, onStart: (Boolean) -> Unit, onBack: () -> Unit, onTool: ((VocabTool) -> Unit)?) {
    val states = remember(store, refreshKey) { store.load() }
    val inTraining = d.deck.count { it.id in states || it.id in sharedDueAt }
    val sure = d.deck.count { (states[it.id]?.box ?: 0) >= 3 }
    val due = FlashcardEngine.dueCount(d.deck, states, today, sharedDueAt, now)
    val known = remember(states) { VocabCoverage.knownTokens(practicedVocabularyExpressions(d.deck, states)) }
    val sample = remember(known) { sampleText(d.deck, known, today) }
    val sampleCoverage = remember(known, sample) { VocabCoverage.knownCoverage(VocabCoverage.tokenize(sample), known) }
    val corpusCoverage = remember(known) { VocabCoverage.knownCoverage(d.corpusTokens, known) }
    val curve = remember(d) { d.ranker?.let { r -> VocabCoverage.curve(d.corpusTokens, r::rankOf, CURVE_POINTS) } }
    var slider by rememberSaveable { mutableStateOf(2000f) }
    // The coverage chart is a deep-dive: collapsed by default so the start button stays in reach.
    var showCurve by rememberSaveable { mutableStateOf(false) }
    val colloquial = d.deck.count { it.slice != null }

    val compact = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f ||
        androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 560
    Column(Modifier.fillMaxSize().navigationBarsPadding().testTag("flashcards_overview")) {
        VocabOverviewBack(onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
            SbeTitle("Wortschatz", size = if (compact) 34.sp else 46.sp)
            Spacer(Modifier.height(8.dp))
            // Editorial rebuild (12 Dec 2026): the word count is the cover, a giant outlined numeral over the
            // violet stage, like Profil's numbers. Same value, same tag.
            Box(Modifier.fillMaxWidth().heightIn(min = if (compact) 0.dp else 135.dp)) {
                Text(
                    "$inTraining",
                    style = daylightSerif(if (compact) 52.sp else 108.sp, lineHeightEm = 0.95f).copy(
                        drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f)
                    ),
                    color = OnDark,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.align(Alignment.CenterStart).testTag("flashcards_count")
                )
            }
            Text(if (inTraining == 1) "Wort im Training · $sure in höheren Stufen" else "Wörter und Wendungen im Training · $sure in höheren Stufen", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
            val mineCount = d.deck.count { it.mine }
            if (mineCount > 0) Text("${if (mineCount == 1) "1 Karte" else "$mineCount Karten"} aus deinen gespeicherten Wörtern, dazu die C1-Bibliothek", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Ember, modifier = Modifier.testTag("flashcards_mine"))
            else Text("Tippe in Artikeln, Videos und Podcasts auf ein Wort und speichere es: es kommt hier als Karte.", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft, modifier = Modifier.testTag("flashcards_mine_hint"))
            Spacer(Modifier.height(28.dp))

            EmberRule()
            Spacer(Modifier.height(20.dp))
            Text(highlighted(sample, known), style = daylightSerif(22.sp), color = OnDark, modifier = Modifier.testTag("flashcards_sample"))
            Spacer(Modifier.height(10.dp))
            Text("Karten in Wiederholungsstufe 1 oder höher decken ${pct(sampleCoverage)} der Wörter in diesem Beispiel ab.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
            Spacer(Modifier.height(28.dp))

            if (curve != null) {
                EmberRule()
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClickLabel = if (showCurve) "Diagramm einklappen" else "Diagramm ausklappen") { showCurve = !showCurve }
                        .semantics { stateDescription = if (showCurve) "ausgeklappt" else "eingeklappt" }
                        .testTag("flashcards_curve_toggle"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wortabdeckung in Beispielsätzen", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 16.sp), color = OnDark, modifier = Modifier.weight(1f))
                    Icon(if (showCurve) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = Soft, modifier = Modifier.size(24.dp))
                }
                Text("Geschätzt: ${pct(corpusCoverage)} der Wörter in den Beispielsätzen.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft, modifier = Modifier.padding(top = 2.dp))
                if (showCurve) {
                    Spacer(Modifier.height(16.dp))
                    Column(Modifier.fillMaxWidth().testTag("flashcards_curve")) {
                        val y = VocabCoverage.interpolate(curve, slider.toInt())
                        Text("${pct(y)}", style = daylightSerif(34.sp), color = OnDark)
                        Text("der Wörter in den Beispielen gehören zu den ${slider.toInt()} häufigsten Wörtern", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
                        Spacer(Modifier.height(10.dp))
                        // The numbers are in the text above, so the drawing is hidden from TalkBack.
                        CoverageChart(curve, slider.toInt(), Modifier.clearAndSetSemantics { })
                        Slider(
                            value = slider, onValueChange = { slider = it }, valueRange = 100f..10000f,
                            colors = SliderDefaults.colors(thumbColor = Ember, activeTrackColor = Ember, inactiveTrackColor = OnDark.copy(alpha = 0.12f)),
                            modifier = Modifier
                                .semantics {
                                    contentDescription = "Anzahl der häufigsten Wörter"
                                    stateDescription = "${slider.toInt()} Wörter"
                                }
                                .testTag("flashcards_slider")
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            if (colloquial > 0 && compact) {
                com.example.ui.ds.ImmersiveButton("Nur Umgangssprache · $colloquial", { onStart(true) }, "flashcards_start_colloquial", primary = false, accent = Acc)
                Spacer(Modifier.height(16.dp))
            }
            if (onTool != null) {
                com.example.ui.ds.ImmersiveButton("Wortschatz einstufen", { onTool(VocabTool.Placement) }, "flashcards_placement", primary = false, accent = Acc)
                Spacer(Modifier.height(12.dp))
                com.example.ui.ds.ImmersiveButton("Liste importieren", { onTool(VocabTool.Import) }, "flashcards_import", primary = false, accent = Acc)
                Spacer(Modifier.height(24.dp))
            }
        }
        // Sticky start bar: the one action of this screen never scrolls away.
        Column(
            Modifier.fillMaxWidth().background(Immersive.Base.copy(alpha = 0.96f))
                .drawBehind { drawRect(Color.White.copy(alpha = 0.08f), Offset.Zero, androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("flashcards_start_bar"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            com.example.ui.ds.ImmersiveButton(if (due > 0) "Üben · $due fällig" else "Üben", { onStart(false) }, "flashcards_start", accent = Acc)
            if (colloquial > 0 && !compact) {
                com.example.ui.ds.ImmersiveButton("Nur Umgangssprache · $colloquial", { onStart(true) }, "flashcards_start_colloquial", primary = false, accent = Acc)
            }
        }
    }
}


private fun pct(x: Double): String = "${Math.round(x * 100)}%"

private fun sampleText(deck: List<Flashcard>, known: Set<String>, today: Long): String {
    if (deck.isEmpty()) return ""
    val start = ((today % deck.size) + deck.size).toInt() % deck.size
    val rotated = deck.drop(start) + deck.take(start)
    val withKnown = rotated.filter { c -> VocabCoverage.tokenize(c.exampleDe).any { it in known } }
    val pool = if (withKnown.size >= 2) withKnown else rotated
    return pool.take(2).joinToString(" ") { it.exampleDe.trim() }
}

private fun highlighted(text: String, known: Set<String>) = buildAnnotatedString {
    var cursor = 0
    for (r in VocabCoverage.highlightSpans(text, known)) {
        append(text.substring(cursor, r.first))
        withStyle(SpanStyle(background = Ember.copy(alpha = 0.3f))) { append(text.substring(r.first, r.last + 1)) }
        cursor = r.last + 1
    }
    append(text.substring(cursor))
}

@Composable
private fun CoverageChart(curve: List<Pair<Int, Double>>, marker: Int, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width
        val h = size.height
        val maxX = curve.last().first.toFloat()
        fun px(x: Int) = w * x / maxX
        fun py(y: Double) = h - (h * y.toFloat())
        val line = Path().apply {
            curve.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(px(x), py(y)) else lineTo(px(x), py(y)) }
        }
        val fill = Path().apply {
            addPath(line); lineTo(px(curve.last().first), h); lineTo(px(curve.first().first), h); close()
        }
        drawPath(fill, Ember.copy(alpha = 0.18f))
        drawPath(line, OnDark, style = Stroke(width = 3.dp.toPx()))
        val mx = px(marker)
        val my = py(VocabCoverage.interpolate(curve, marker))
        drawLine(OnDark.copy(alpha = 0.25f), Offset(mx, 0f), Offset(mx, h), strokeWidth = 1.dp.toPx())
        drawCircle(Immersive.Violet, 7.dp.toPx(), Offset(mx, my))
        drawCircle(OnDark, 7.dp.toPx(), Offset(mx, my), style = Stroke(width = 2.dp.toPx()))
    }
}

private data class FlashReviewAttempt(val id: String, val position: Int, val grade: CardGrade, val selfRated: Boolean)

@Composable
internal fun FlashcardSession(
    d: FlashData, store: FlashcardStore, today: Long, onFinished: () -> Unit, onBack: () -> Unit,
    onSaveReview: (suspend (com.example.domain.model.C1VocabCard, Int, String) -> Long)?,
    translation: com.example.ui.components.SentenceTranslationUiState, onTranslateSentence: ((String) -> Unit)?,
    sharedDueAt: Map<String, Long>, now: Long, onChapter: (Float) -> Unit
) {
    val deck = d.deck
    val reviewer = remember(store, onSaveReview) { ConfirmedFlashcardReviewer(store, onSaveReview) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val states = remember(store) { store.load().toMutableMap() }
    val before = remember { VocabCoverage.knownCoverage(d.corpusTokens, VocabCoverage.knownTokens(practicedVocabularyExpressions(deck, states))) }
    val trainedBefore = remember { states.size }
    val queue = remember { mutableStateListOf<Flashcard>().also { it.addAll(FlashcardEngine.buildSession(deck, states, today, size = VOCAB_SESSION_SIZE, rankOf = d.ranker?.let { r -> { c: Flashcard -> r.rankOfExpression(c.expression) } }, sharedDueAt = sharedDueAt, now = now)) } }
    var position by remember { mutableIntStateOf(0) }
    var requeued by remember { mutableStateOf(setOf<String>()) }
    val startedAt = remember { System.currentTimeMillis() }
    // First grade per card: the base of the retention figure in the summary.
    val firstGrades = remember { mutableStateMapOf<String, CardGrade>() }
    var showQuit by remember { mutableStateOf(false) }
    val haptic = rememberResultHaptics()

    if (queue.isEmpty() || position >= queue.size) {
        BackHandler(onBack = onFinished)
        androidx.compose.runtime.SideEffect { onChapter(.96f) }
        val after = VocabCoverage.knownCoverage(d.corpusTokens, VocabCoverage.knownTokens(practicedVocabularyExpressions(deck, states)))
        val newWords = states.size - trainedBefore
        val elapsed = remember { System.currentTimeMillis() - startedAt }
        SessionSummary(
            queueWasEmpty = queue.isEmpty(), newWords = newWords, cards = firstGrades.size,
            retention = FlashcardSessionLogic.retentionPercent(firstGrades.values), elapsedMs = elapsed,
            before = pct(before), after = pct(after), onFinished = onFinished
        )
        return
    }

    val card = queue[position]
    var typed by remember(position) { mutableStateOf("") }
    var result by remember(position) { mutableStateOf<CardGrade?>(null) }
    var selfRated by remember(position) { mutableStateOf(false) }
    var receipt by remember(position) { mutableStateOf<ConfirmedFlashcardReview?>(null) }
    var saving by remember(position) { mutableStateOf(false) }
    var failed by remember(position) { mutableStateOf<FlashReviewAttempt?>(null) }
    var revealed by remember(position) { mutableStateOf(false) }
    var repeatInRound by remember(position) { mutableStateOf(false) }
    val answer = card.clozeAnswer ?: card.expression

    androidx.compose.runtime.SideEffect {
        val fraction = (position.toFloat() / queue.size.coerceAtLeast(1)).coerceIn(0f, 1f)
        onChapter(.36f + fraction * .23f + when {
            result != null -> .20f
            saving -> .16f
            failed != null -> .09f
            revealed -> .13f
            else -> 0f
        })
    }

    fun write(attempt: FlashReviewAttempt) {
        if (saving || result != null || attempt.position != position) return
        saving = true
        failed = null
        focusManager.clearFocus()
        val previous = states[card.id]
        scope.launch {
            try {
                val stored = withTimeout(10_000L) {
                    reviewer.save(card, attempt.grade, today, previous, d.byId, attempt.id)
                }
                if (attempt.position != position) return@launch
                receipt = stored
                result = attempt.grade
                selfRated = attempt.selfRated
                states[card.id] = stored.localState
                if (card.id !in firstGrades) firstGrades[card.id] = attempt.grade
                runCatching { haptic(if (attempt.grade == CardGrade.MISSED) ResultHaptic.TICK else ResultHaptic.CONFIRM) }
                if (attempt.grade == CardGrade.MISSED && card.id !in requeued) {
                    requeued = requeued + card.id
                    queue.add(card)
                    repeatInRound = true
                }
            } catch (_: TimeoutCancellationException) {
                if (position == attempt.position) failed = attempt
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (position == attempt.position) failed = attempt
            } finally {
                if (position == attempt.position) saving = false
            }
        }
    }
    fun finish(grade: CardGrade, self: Boolean = false) {
        if (saving || failed != null || result != null) return
        write(FlashReviewAttempt(java.util.UUID.randomUUID().toString(), position, grade, self))
    }
    fun check() = finish(FlashcardEngine.checkAnswer(typed, answer))
    fun requestQuit() {
        if (saving) return
        if (failed != null || FlashcardSessionLogic.shouldConfirmQuit(firstGrades.size)) showQuit = true else onBack()
    }
    BackHandler(enabled = !showQuit, onBack = ::requestQuit)
    // A correct typed answer can still submit itself, but readback waits for the actual write.
    LaunchedEffect(typed, position) {
        if (result == null && !revealed && typed.isNotBlank() && FlashcardEngine.checkAnswer(typed, answer) == CardGrade.KNEW) finish(CardGrade.KNEW)
    }
    Box(Modifier.fillMaxSize().imePadding()) {
        if (!saving && failed == null && !revealed && result == null) {
            val context = LocalContext.current
            val speech = com.example.audio.rememberGermanSpeechRecognizerController()
            var armed by remember(position) { mutableStateOf(false) }
            var micMessage by remember(position) { mutableStateOf<String?>(null) }
            var voiceAllowed by remember { mutableStateOf(false) }
            LaunchedEffect(context) {
                voiceAllowed = runCatching {
                    context.applicationContext.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] == true
                }.getOrDefault(false)
            }
            val permission = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) { allowed ->
                if (allowed) { armed = true; speech.startListening() }
                else micMessage = "Mikrofon nicht freigegeben. Du kannst weiter tippen."
            }
            LaunchedEffect(speech.finalTranscription, armed) {
                if (armed && speech.finalTranscription.isNotBlank()) {
                    typed = speech.finalTranscription.trim().take(120)
                    armed = false
                }
            }
            androidx.compose.runtime.DisposableEffect(position) { onDispose { speech.cancelListening() } }
            val metadata = d.byId[card.id]
            val otherExample = remember(card.id) { deck.firstOrNull { candidate ->
                candidate.id != card.id && candidate.expression.equals(card.expression, ignoreCase = true) &&
                    candidate.exampleDe.isNotBlank() && candidate.exampleDe != card.exampleDe &&
                    !Regex("(?<![\\p{L}])" + Regex.escape(answer) + "(?![\\p{L}])", RegexOption.IGNORE_CASE).containsMatchIn(candidate.exampleDe)
            }?.exampleDe }
            val activeTranslation = when (translation) {
                is com.example.ui.components.SentenceTranslationUiState.Ready -> translation.takeIf { it.sentence == card.exampleDe }
                is com.example.ui.components.SentenceTranslationUiState.Loading -> translation.takeIf { it.sentence == card.exampleDe }
                is com.example.ui.components.SentenceTranslationUiState.Failed -> translation.takeIf { it.sentence == card.exampleDe }
                else -> null
            } ?: com.example.ui.components.SentenceTranslationUiState.Hidden
            VocabClozeCard(
                content = VocabClozeContent(card.clozeSentence, answer, card.meaningEn, metadata?.grammarTag,
                    contextDe = otherExample, meaningFromSavedWord = card.mine),
                position = position + 1, total = queue.size, typed = typed, onTyped = { typed = it },
                onCheck = { if (typed.isNotBlank()) check() }, onLearn = { focusManager.clearFocus(); revealed = true }, onHome = ::requestQuit,
                onMic = {
                    when {
                        speech.isListening -> speech.stopListening()
                        !speech.isAvailable -> micMessage = "Spracherkennung nicht verfügbar. Du kannst weiter tippen."
                        !voiceAllowed -> micMessage = "Aktiviere Spracheingabe zuerst im Profil. Du kannst weiter tippen."
                        androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED -> {
                            armed = true; micMessage = null; speech.startListening()
                        }
                        else -> permission.launch(android.Manifest.permission.RECORD_AUDIO)
                    }
                }, micActive = speech.isListening, micMessage = micMessage ?: speech.errorMessage,
                sentenceTranslation = activeTranslation,
                onTranslate = onTranslateSentence?.takeIf { card.exampleDe.isNotBlank() }?.let { translate -> { translate(card.exampleDe) } },
                insideEditorialRoom = true
            )
        }
        if (revealed || saving || failed != null || result != null) {
            val retry = failed
            val g = result
            val stored = receipt
            val confirmed = g != null && stored != null
            val phaseScroll = androidx.compose.runtime.key(saving, confirmed, retry != null) { rememberScrollState() }
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                FlashcardRoundHeader(position + 1, queue.size, ::requestQuit, enabled = !saving)
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(phaseScroll).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when {
                        g != null && stored != null -> {
                            val nextDue = stored.sharedDueAt?.let {
                                FlashcardSessionLogic.confirmedDueLabelDe(it, System.currentTimeMillis(), java.util.TimeZone.getDefault())
                            } ?: FlashcardSessionLogic.intervalLabelDe(stored.localState.dueDay - today)
                            FlashcardResult(g, selfRated, answer, nextDue, mirrored = stored.mirrorSaved, repeatInRound = repeatInRound)
                        }
                        saving || retry != null -> {
                            Text(if (saving) "Wiederholung wird gespeichert …" else "Speichern nicht bestätigt.",
                                style = daylightSerif(31.sp), color = OnDark,
                                modifier = Modifier.testTag(if (saving) "flashcards_saving" else "flashcards_save_error")
                                    .semantics { heading(); liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite })
                            Text(answer, style = daylightSerif(26.sp), color = OnDark)
                            if (retry != null) Text("Beim erneuten Speichern bleibt deine Antwort gleich.", color = Soft)
                        }
                        else -> {
                            Text(answer, style = daylightSerif(38.sp), color = OnDark,
                                modifier = Modifier.testTag("flashcards_answer").semantics { heading() })
                            if (card.exampleDe.isNotBlank()) Text(card.exampleDe, style = daylightSerif(24.sp), color = OnDark)
                            Text("Wie gut wusstest du es?", style = DaylightLabel, color = Soft)
                            fun hint(sg: SelfGrade) = if (onSaveReview == null) FlashcardSessionLogic.hintFor(sg.grade, states[card.id], today) else ""
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val stack = maxWidth < 400.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
                                if (stack) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SelfGrade.entries.forEach { sg -> GradeButton(sg, hint(sg), { finish(sg.grade, self = true) }, Modifier.fillMaxWidth()) }
                                } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SelfGrade.entries.forEach { sg -> GradeButton(sg, hint(sg), { finish(sg.grade, self = true) }, Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
                if (saving || retry != null || confirmed) {
                    val reviewedIndex = position
                    Column(Modifier.fillMaxWidth().background(Immersive.Base).padding(horizontal = 20.dp, vertical = 8.dp)) {
                        when {
                            confirmed -> com.example.ui.ds.AppButton("Weiter", {
                                if (position == reviewedIndex) position++
                            }, tag = "flashcards_next")
                            retry != null -> com.example.ui.ds.AppButton("Erneut speichern", { write(retry) }, tag = "flashcards_save_retry")
                            else -> com.example.ui.ds.AppButton("Weiter", {}, enabled = false, tag = "flashcards_next_pending")
                        }
                    }
                }
            }
        }
        if (showQuit) {
            QuitDialog(onContinue = { showQuit = false }, onQuit = onBack, unsavedReview = failed != null)
        }
    }
}

/** One self-rating button: the grade as label, the scheduler's next interval underneath. */
@Composable
internal fun GradeButton(grade: SelfGrade, hint: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val primary = grade == SelfGrade.GOOD
    val shape = RoundedCornerShape(12.dp)
    val fill = if (primary) Immersive.Violet else Immersive.Surface2
    val label = if (primary) Immersive.OnViolet else OnDark
    Column(
        modifier.heightIn(min = 64.dp).clip(shape).background(fill)
            .then(if (primary) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), shape))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (hint.isBlank()) grade.labelDe else FlashcardSessionLogic.gradeDescriptionDe(grade, hint) }
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag(grade.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(grade.labelDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp, lineHeight = 22.sp), color = label, textAlign = TextAlign.Center)
        if (hint.isNotBlank()) Text(hint, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp), color = label.copy(alpha = 0.78f), textAlign = TextAlign.Center)
    }
}

/** End of a session: headline, retention ring and three numbers (cards, retained, time), then "Weiter". */
@Composable
internal fun SessionSummary(queueWasEmpty: Boolean, newWords: Int, cards: Int, retention: Int, elapsedMs: Long, before: String, after: String, onFinished: () -> Unit) {
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f ||
        androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp <= 360
    Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(FlashcardSessionLogic.headlineDe(queueWasEmpty, newWords), style = daylightSerif(40.sp), color = OnDark, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_done"))
        Spacer(Modifier.height(14.dp))
        EmberRule()
        Spacer(Modifier.height(18.dp))
        if (!queueWasEmpty && cards > 0) {
            ScoreRing(retention, "Erster Versuch", "flashcards_retention_ring", diameter = 132.dp, gold = ShadowingResultLogic.isMastery(retention))
            Spacer(Modifier.height(18.dp))
            val stats = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                contentDescription = FlashcardSessionLogic.summaryDescriptionDe(cards, retention, elapsedMs)
            }.testTag("flashcards_stats")
            val numbers: @Composable () -> Unit = {
                Stat("$cards", FlashcardSessionLogic.cardsLabelDe(cards), "flashcards_stat_cards")
                Stat("$retention %", "ohne Nochmal", "flashcards_stat_retention")
                Stat(FlashcardSessionLogic.formatElapsedDe(elapsedMs), "Zeit", "flashcards_stat_time")
            }
            if (large) Column(stats, verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { numbers() }
            else Row(stats, horizontalArrangement = Arrangement.SpaceEvenly) { numbers() }
        }
        Text("Geschätzte Wortabdeckung: $before → $after", style = DaylightLabel, color = OnDark, modifier = Modifier.testTag("flashcards_bump"))
        Spacer(Modifier.height(26.dp))
        com.example.ui.ds.ImmersiveButton("Weiter", onFinished, "flashcards_finish", accent = Acc, icon = Icons.AutoMirrored.Rounded.ArrowForward)
    }
}

@Composable
private fun Stat(value: String, label: String, tag: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.testTag(tag)) {
        Text(value, style = daylightSerif(28.sp), color = OnDark, textAlign = TextAlign.Center)
        Text(label, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 13.sp), color = Soft, textAlign = TextAlign.Center)
    }
}

/** Confirmation before leaving a running session. Answers so far are already saved per card. */
@Composable
internal fun QuitDialog(onContinue: () -> Unit, onQuit: () -> Unit, unsavedReview: Boolean = false) {
    Dialog(onDismissRequest = onContinue) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface2).verticalScroll(rememberScrollState()).padding(24.dp).testTag("flashcards_quit_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Sitzung beenden?", style = daylightSerif(24.sp), color = Color.White)
            Text(
                if (unsavedReview) "Für die aktuelle Antwort fehlt die Speicherbestätigung. Du kannst sie vor dem Beenden erneut speichern."
                else "Deine bisherigen Antworten sind gespeichert. Die übrigen Karten kommen beim nächsten Mal wieder.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                color = Color.White.copy(alpha = 0.8f)
            )
            com.example.ui.ds.ImmersiveButton("Weitermachen", onContinue, "flashcards_quit_continue", accent = Acc)
            com.example.ui.ds.ImmersiveButton("Beenden", onQuit, "flashcards_quit_confirm", primary = false, accent = Acc)
        }
    }
}

/** A confirmed grade is a receipt, never an advance or a prediction. */
@Composable
private fun FlashcardResult(grade: CardGrade, selfRated: Boolean, answer: String, nextDue: String, mirrored: Boolean, repeatInRound: Boolean) {
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().clip(shape)
        .background(Brush.verticalGradient(listOf(Immersive.Violet.copy(alpha = .22f), Immersive.Surface2)))
        .border(1.dp, Color.White.copy(alpha = .14f), shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("WIEDERHOLUNG", style = DaylightLabel, color = Ember)
        Text(FlashcardSessionLogic.resultHeadlineDe(grade, selfRated, repeatInRound), style = daylightSerif(32.sp), color = OnDark,
            modifier = Modifier.testTag("flashcards_result").semantics { heading(); liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite })
        Text(answer, style = daylightSerif(36.sp), color = OnDark, modifier = Modifier.testTag("flashcards_answer"))
        if (nextDue.isNotBlank()) Text("Wiederholen: $nextDue", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp),
            color = Soft, modifier = Modifier.testTag("flashcards_next_due"))
        if (!mirrored) Text("Termin gespeichert. Die Kartenübersicht ist noch nicht aktualisiert.", color = Soft)
    }
}

/** 48 dp icon action with a spoken name (Material icon, decorative for TalkBack). */
@Composable
private fun IconAction(tag: String, description: String, onClick: () -> Unit, icon: ImageVector) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.06f))
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description }.testTag(tag),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = OnDark.copy(alpha = 0.8f), modifier = Modifier.size(24.dp)) }
}

/** Drawn editorial accent: a short violet rule with a dimmer tick. */
@Composable
private fun EmberRule() {
    androidx.compose.foundation.Canvas(Modifier.width(34.dp).height(2.dp)) {
        drawRect(Immersive.Violet, size = androidx.compose.ui.geometry.Size(24.dp.toPx(), size.height))
        drawRect(Immersive.Violet.copy(alpha = 0.45f), topLeft = Offset(28.dp.toPx(), 0f), size = androidx.compose.ui.geometry.Size(6.dp.toPx(), size.height))
    }
}

/** The cloze blank glows in the accent inside the ivory sentence; while typing, the blank shows the typed letters. */
private fun emberBlanks(text: String, typed: String? = null) = buildAnnotatedString {
    var i = 0
    var blankFilled = false
    while (i < text.length) {
        if (text[i] == '_') {
            var j = i
            while (j < text.length && text[j] == '_') j++
            if (!blankFilled && typed != null && typed.isNotEmpty()) {
                blankFilled = true
                withStyle(SpanStyle(color = Ember, textDecoration = TextDecoration.Underline)) { append(typed) }
                val rest = (j - i) - typed.length
                if (rest > 0) withStyle(SpanStyle(color = Ember.copy(alpha = 0.4f))) { append("_".repeat(rest)) }
            } else {
                withStyle(SpanStyle(color = Ember)) { append(text.substring(i, j)) }
            }
            i = j
        } else {
            append(text[i]); i++
        }
    }
}
