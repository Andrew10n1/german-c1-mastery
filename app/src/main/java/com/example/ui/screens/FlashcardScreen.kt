package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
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
import com.example.domain.vocabulary.FlashcardReviewRepository
import com.example.domain.vocabulary.FlashcardStore
import com.example.domain.vocabulary.VocabCoverage
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HubAccent
import com.example.ui.ds.Immersive
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Vokabelkarten (Lane M, 3 Dec 2026, Instinct). Lingvist mechanics in Sonare's look:
 * full-bleed session, the sentence is the hero, the cloze blank is a drawn underline that fills
 * as you type, icon actions only, and results land as full-screen wash moments. Real repo
 * vocabulary only.
 *
 * Editorial pass (7 Dec 2026, UX audit B5): one accent (violet), Material icons with spoken names
 * instead of hand-drawn ones, self-rating buttons Nochmal / Schwer / Gut / Leicht with the scheduler's next
 * interval ([SelfGrade]), a sticky "Üben" bar on the overview with the
 * coverage chart collapsed, a quit confirmation once cards were answered, and a session summary
 * (cards, retention, time).
 */
private val OnDark = PaletteB.TextPrimary
private val Ember = AccentText
private val Soft = Color.White.copy(alpha = 0.84f)
private val Acc = HubAccent.Wortschatz

private class FlashData(val deck: List<Flashcard>, val ranker: VocabularyFrequencyRanker?, val corpusTokens: List<String>, val byId: Map<String, com.example.domain.model.C1VocabCard>)

private val CURVE_POINTS = listOf(100, 250, 500, 1000, 2000, 3000, 5000, 7500, 10000)

@Composable
fun FlashcardScreen(onBack: () -> Unit, modifier: Modifier = Modifier, onRateCard: (com.example.domain.model.C1VocabCard, Int) -> Unit = { _, _ -> }) {
    val context = LocalContext.current
    val store = remember { FlashcardStore(context) }
    var data by remember { mutableStateOf<FlashData?>(null) }
    LaunchedEffect(Unit) {
        data = withContext(Dispatchers.IO) {
            runCatching {
                val bundle = com.example.data.curriculum.RepoBundleLoader.load(context)
                val expansion = com.example.data.curriculum.YearExpansionLoader.load(context)
                // His own words first: every word saved from the reader, video or audio is a card.
                val mine = runCatching {
                    com.example.data.local.AppDatabase.getInstance(context).savedVocabularyDao().getAllOnce()
                        .mapNotNull { FlashcardEngine.fromSavedWord(it.id, it.word, it.translation, it.contextSentence, it.exampleDe) }
                }.getOrDefault(emptyList())
                val libraryCards = bundle.repoVocabCards + expansion.extraVocabCards
                val deck = FlashcardEngine.mergeDecks(
                    mine,
                    FlashcardEngine.buildDeck(libraryCards) +
                        com.example.domain.registerladder.RegisterLadder.entries.map { FlashcardEngine.fromRegisterEntry(it.id, it.concept, it.colloquial, it.note) }
                )
                val ranker = runCatching {
                    VocabularyFrequencyRanker.fromAssetJson(context.assets.open("de_frequency_ranks.json").bufferedReader().use { it.readText() })
                }.getOrNull()
                FlashData(deck, ranker, deck.flatMap { VocabCoverage.tokenize(it.exampleDe) }, libraryCards.associateBy { it.id })
            }.getOrDefault(FlashData(emptyList(), null, emptyList(), emptyMap()))
        }
    }
    val today = remember { System.currentTimeMillis() / 86_400_000L }
    var running by remember { mutableStateOf(false) }
    var tool by remember { mutableStateOf(VocabTool.None) }
    var colloquialOnly by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxSize().background(Immersive.Base).statusBarsPadding()) {
        com.example.ui.ds.ImmersiveBackdrop(accent = Acc, decor = com.example.ui.ds.HeroDecor.Dots) {}
        val d = data
        when {
            d == null -> Text("Karten werden vorbereitet", style = DaylightLabel, color = Soft, modifier = Modifier.align(Alignment.Center))
            d.deck.isEmpty() -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Noch keine Karten", style = daylightSerif(28.sp), color = OnDark)
                Spacer(Modifier.height(16.dp))
                com.example.ui.ds.ImmersiveButton("Zurück", onBack, "flashcards_back", accent = Acc)
            }
            running -> androidx.compose.runtime.key(round) { FlashcardSession(if (colloquialOnly) FlashData(d.deck.filter { it.slice != null }, d.ranker, d.corpusTokens, d.byId) else d, store, today, onFinished = { running = false; round++ }, onBack = onBack, onRateCard = onRateCard) }
            tool == VocabTool.Placement -> VocabPlacementScreen(d.deck, d.ranker, store, today, onDone = { tool = VocabTool.None; round++ }, onBack = { tool = VocabTool.None })
            tool == VocabTool.Import -> VocabImportScreen(d.deck, store, today, onDone = { tool = VocabTool.None; round++ }, onBack = { tool = VocabTool.None })
            tool == VocabTool.Studio -> VocabStudioSession(d.deck, d.ranker, d.byId, store, today, onRateCard = onRateCard, onClose = { tool = VocabTool.None; round++ })
            else -> androidx.compose.runtime.key(round) { Overview(d, store, today, onStart = { onlyColloquial -> colloquialOnly = onlyColloquial; running = true }, onBack = onBack, onTool = { tool = it }) }
        }
    }
}

/** Vocabulary tools opened from the overview (placement sweep, word-list import). */
private enum class VocabTool { None, Placement, Import, Studio }

private fun knownExpressions(deck: List<Flashcard>, states: Map<String, CardState>, minBox: Int): List<String> =
    deck.filter { (states[it.id]?.box ?: -1) >= minBox }.map { it.expression }

@Composable
private fun Overview(d: FlashData, store: FlashcardStore, today: Long, onStart: (Boolean) -> Unit, onBack: () -> Unit, onTool: (VocabTool) -> Unit) {
    val states = remember { store.load() }
    val inTraining = deck(d, states)
    val sure = d.deck.count { (states[it.id]?.box ?: 0) >= 3 }
    val due = FlashcardEngine.dueCount(d.deck, states, today)
    val known = remember(states) { VocabCoverage.knownTokens(knownExpressions(d.deck, states, 0)) }
    val sample = remember(known) { sampleText(d.deck, known, today) }
    val sampleCoverage = remember(known, sample) { VocabCoverage.knownCoverage(VocabCoverage.tokenize(sample), known) }
    val corpusCoverage = remember(known) { VocabCoverage.knownCoverage(d.corpusTokens, known) }
    val curve = remember(d) { d.ranker?.let { r -> VocabCoverage.curve(d.corpusTokens, r::rankOf, CURVE_POINTS) } }
    var slider by remember { mutableStateOf(2000f) }
    // The coverage chart is a deep-dive: collapsed by default so the start button stays in reach.
    var showCurve by rememberSaveable { mutableStateOf(false) }
    val colloquial = d.deck.count { it.slice != null }

    Column(Modifier.fillMaxSize().testTag("flashcards_overview")) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("WORTSCHATZ", style = DaylightLabel, color = Soft, modifier = Modifier.weight(1f))
                com.example.ui.ds.ImmersiveButton("Zurück", onBack, "flashcards_back", Modifier.width(120.dp).height(48.dp), primary = false, accent = Acc)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(104.dp)) {
                com.example.ui.ds.HubScene(com.example.ui.ds.HubSceneKind.Wortschatz, Acc, Modifier.align(Alignment.CenterEnd).size(96.dp))
                Text("$inTraining", style = daylightSerif(56.sp), color = OnDark, modifier = Modifier.align(Alignment.CenterStart).testTag("flashcards_count"))
            }
            Text(if (inTraining == 1) "Wort im Training · $sure sicher" else "Wörter und Wendungen im Training · $sure sicher", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
            val mineCount = d.deck.count { it.mine }
            if (mineCount > 0) Text("${if (mineCount == 1) "1 Karte" else "$mineCount Karten"} aus deinen gespeicherten Wörtern, dazu die C1-Bibliothek", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Ember, modifier = Modifier.testTag("flashcards_mine"))
            else Text("Tippe in Artikeln, Videos und Podcasts auf ein Wort und speichere es: es kommt hier als Karte.", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft, modifier = Modifier.testTag("flashcards_mine_hint"))
            Spacer(Modifier.height(28.dp))

            EmberRule()
            Spacer(Modifier.height(20.dp))
            Text(highlighted(sample, known), style = daylightSerif(22.sp), color = OnDark, modifier = Modifier.testTag("flashcards_sample"))
            Spacer(Modifier.height(10.dp))
            Text("Du kennst ${pct(sampleCoverage)} der Wörter in diesem Text", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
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
                    Text("Wie viele Sätze verstehst du schon?", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 16.sp), color = OnDark, modifier = Modifier.weight(1f))
                    Icon(if (showCurve) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = Soft, modifier = Modifier.size(24.dp))
                }
                Text("Deine Karten decken heute ${pct(corpusCoverage)} der C1-Sätze ab.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft, modifier = Modifier.padding(top = 2.dp))
                if (showCurve) {
                    Spacer(Modifier.height(16.dp))
                    Column(Modifier.fillMaxWidth().testTag("flashcards_curve")) {
                        val y = VocabCoverage.interpolate(curve, slider.toInt())
                        Text("${pct(y)}", style = daylightSerif(34.sp), color = OnDark)
                        Text("der Wörter in C1-Sätzen verstehst du mit den ${slider.toInt()} häufigsten Wörtern", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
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
            Spacer(Modifier.height(4.dp))
            com.example.ui.ds.ImmersiveButton("Wortschatz einstufen", { onTool(VocabTool.Placement) }, "flashcards_placement", primary = false, accent = Acc)
            Spacer(Modifier.height(12.dp))
            com.example.ui.ds.ImmersiveButton("Liste importieren", { onTool(VocabTool.Import) }, "flashcards_import", primary = false, accent = Acc)
            Spacer(Modifier.height(12.dp))
            com.example.ui.ds.ImmersiveButton("Neue Ansicht ausprobieren", { onTool(VocabTool.Studio) }, "flashcards_studio", primary = false, accent = Acc)
            Spacer(Modifier.height(24.dp))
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
            if (colloquial > 0) {
                com.example.ui.ds.ImmersiveButton("Nur Umgangssprache · $colloquial", { onStart(true) }, "flashcards_start_colloquial", primary = false, accent = Acc)
            }
        }
    }
}

private fun deck(d: FlashData, states: Map<String, CardState>): Int = d.deck.count { it.id in states }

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

@Composable
private fun FlashcardSession(d: FlashData, store: FlashcardStore, today: Long, onFinished: () -> Unit, onBack: () -> Unit, onRateCard: (com.example.domain.model.C1VocabCard, Int) -> Unit) {
    val deck = d.deck
    // TRACK C (6 Dec 2026): both review writes (Leitner + shared SRS/FSRS) go through
    // the one repository; the session keeps the returned Leitner state for its queue.
    val reviewRepository = remember { FlashcardReviewRepository(store, onRateCard) }
    val states = remember { reviewRepository.load().toMutableMap() }
    val before = remember { VocabCoverage.knownCoverage(d.corpusTokens, VocabCoverage.knownTokens(knownExpressions(deck, states, 0))) }
    val trainedBefore = remember { states.size }
    val queue = remember { mutableStateListOf<Flashcard>().also { it.addAll(FlashcardEngine.buildSession(deck, states, today, rankOf = d.ranker?.let { r -> { c: Flashcard -> r.rankOfExpression(c.expression) } })) } }
    var position by remember { mutableIntStateOf(0) }
    var requeued by remember { mutableStateOf(setOf<String>()) }
    val startedAt = remember { System.currentTimeMillis() }
    // First grade per card: the base of the retention figure in the summary.
    val firstGrades = remember { mutableStateMapOf<String, CardGrade>() }
    var showQuit by remember { mutableStateOf(false) }
    val haptic = rememberResultHaptics()

    if (queue.isEmpty() || position >= queue.size) {
        val after = VocabCoverage.knownCoverage(d.corpusTokens, VocabCoverage.knownTokens(knownExpressions(deck, states, 0)))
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
    val focusRequester = remember { FocusRequester() }
    var result by remember(position) { mutableStateOf<CardGrade?>(null) }
    var selfRated by remember(position) { mutableStateOf(false) }
    var nextDue by remember(position) { mutableStateOf("") }
    var revealed by remember(position) { mutableStateOf(false) }
    var hint by remember(position) { mutableStateOf(false) }
    val hasCloze = card.clozeAnswer != null
    val answer = if (hasCloze) card.clozeAnswer!! else card.expression

    fun finish(grade: CardGrade, self: Boolean = false) {
        result = grade
        selfRated = self
        // One repository call writes both models (TRACK C): the Leitner state and the
        // shared SRS/FSRS mirror, so Fortschritt, the Heute due badge and the
        // SRS-Prognose keep counting flashcard work.
        val ns = reviewRepository.recordReview(card, grade, today, states, d.byId)
        states[card.id] = ns
        nextDue = FlashcardSessionLogic.intervalLabelDe(ns.dueDay - today)
        if (card.id !in firstGrades) firstGrades[card.id] = grade
        haptic(if (grade == CardGrade.MISSED) ResultHaptic.TICK else ResultHaptic.CONFIRM)
        if (grade == CardGrade.MISSED && card.id !in requeued) {
            requeued = requeued + card.id
            queue.add(card)
        }
    }
    fun check() = finish(FlashcardEngine.checkAnswer(typed, answer))
    fun requestQuit() {
        if (FlashcardSessionLogic.shouldConfirmQuit(firstGrades.size)) showQuit = true else onBack()
    }
    // System Back asks first once there is progress; before the first answer it leaves as before.
    BackHandler(enabled = FlashcardSessionLogic.shouldConfirmQuit(firstGrades.size) && !showQuit) { showQuit = true }
    // Fast pacing: a correctly typed word completes the card by itself, and a
    // correct answer moves on by itself.
    LaunchedEffect(typed, position) {
        if (result == null && !revealed && typed.isNotBlank() && FlashcardEngine.checkAnswer(typed, answer) == CardGrade.KNEW) finish(CardGrade.KNEW)
    }
    LaunchedEffect(result) { if (result == CardGrade.KNEW || result == CardGrade.EASY) { delay(550); position++ } }
    LaunchedEffect(position) { if (hasCloze) runCatching { focusRequester.requestFocus() } }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 26.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(2.dp).background(OnDark.copy(alpha = 0.12f))) {
                    Box(Modifier.fillMaxWidth(position.toFloat() / queue.size).height(2.dp).background(Immersive.Violet))
                }
                Text("${position + 1}/${queue.size}", style = DaylightLabel, color = Soft, modifier = Modifier.padding(start = 12.dp).testTag("flashcards_progress"))
                Box(
                    Modifier.padding(start = 8.dp).size(48.dp).clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = { requestQuit() })
                        .semantics { contentDescription = "Sitzung beenden" }
                        .testTag("flashcards_back"),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Close, contentDescription = null, tint = OnDark.copy(alpha = 0.75f), modifier = Modifier.size(24.dp)) }
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(Modifier.fillMaxWidth().testTag("flashcards_card"), horizontalAlignment = Alignment.CenterHorizontally) {
                val prompt = if (hasCloze) card.clozeSentence!! else card.meaningEn
                val shown = if ((result != null || revealed) && hasCloze) card.exampleDe else prompt
                Text(
                    emberBlanks(shown, if (hasCloze && result == null && !revealed) typed else null),
                    style = daylightSerif(30.sp),
                    color = OnDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable(onClickLabel = if (hasCloze) "Fehlendes Wort eintippen" else null) { runCatching { focusRequester.requestFocus() } }.testTag("flashcards_prompt")
                )
                Spacer(Modifier.height(16.dp))
                if (hasCloze) Text(card.meaningEn, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                else Text("Welcher Ausdruck passt?", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                AnimatedVisibility(visible = hint && result == null, enter = fadeIn(), exit = fadeOut()) {
                    Text("Beginnt mit „${answer.take(1)}“", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Ember, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                }
                }
            }
            Spacer(Modifier.weight(if (revealed && result == null) 0.12f else 1f))
            if (result == null) {
                if (!revealed) {
                    // Persistent input label (audit, 3 Dec 2026): a placeholder is not a
                    // label, so the caption stays on screen while typing.
                    Text(
                        if (hasCloze) "FEHLENDES WORT EINTIPPEN" else "AUSDRUCK EINTIPPEN",
                        style = DaylightLabel, color = Soft, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).testTag("flashcards_input_label")
                    )
                    if (hasCloze) {
                        // Inline typing: the hidden field captures the keys, the blank in the
                        // sentence fills with what is typed (Lingvist feel, 3 Dec 2026).
                        BasicTextField(
                            value = typed, onValueChange = { typed = it }, singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank()) check() }),
                            modifier = Modifier.size(1.dp).alpha(0f).focusRequester(focusRequester)
                                .semantics { contentDescription = "Fehlendes Wort eintippen"; stateDescription = if (typed.isBlank()) "leer" else typed }
                                .testTag("flashcards_input")
                        )
                    } else {
                        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                BasicTextField(
                                    value = typed, onValueChange = { typed = it }, singleLine = true,
                                    textStyle = daylightSerif(24.sp).copy(color = OnDark, textAlign = TextAlign.Center),
                                    cursorBrush = SolidColor(Ember),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank()) check() }),
                                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Ausdruck eintippen" }.testTag("flashcards_input")
                                )
                                if (typed.isEmpty()) Text("hier tippen", style = daylightSerif(20.sp, italic = true), color = Soft.copy(alpha = 0.7f))
                            }
                            Box(Modifier.width(220.dp).height(2.dp).background(if (typed.isEmpty()) OnDark.copy(alpha = 0.3f) else Immersive.Violet))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconAction("flashcards_hint", "Hinweis zeigen", { hint = true }, Icons.Rounded.Lightbulb)
                        Box(Modifier.weight(1f).padding(horizontal = 16.dp)) { com.example.ui.ds.ImmersiveButton("Prüfen", { if (typed.isNotBlank()) check() }, "flashcards_check", Modifier.height(52.dp), accent = Acc) }
                        IconAction("flashcards_reveal", "Lösung zeigen", { revealed = true }, Icons.Rounded.Visibility)
                    }
                } else {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(answer, style = daylightSerif(40.sp), color = OnDark, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_answer"))
                        Spacer(Modifier.height(8.dp))
                        Text("Wie gut wusstest du es?", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        // Self-rating with the scheduler's real next interval under each label.
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelfGrade.entries.forEach { sg ->
                                GradeButton(
                                    sg, FlashcardSessionLogic.hintFor(sg.grade, states[card.id], today),
                                    { finish(sg.grade, self = true) }, Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
        val g = result
        if (g != null) {
            ResultWash(g, selfRated, answer, nextDue) { position++ }
        }
        if (showQuit) {
            QuitDialog(onContinue = { showQuit = false }, onQuit = onBack)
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
            .semantics { contentDescription = FlashcardSessionLogic.gradeDescriptionDe(grade, hint) }
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag(grade.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(grade.labelDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp, lineHeight = 22.sp), color = label, textAlign = TextAlign.Center)
        Text(hint, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp), color = label.copy(alpha = 0.78f), textAlign = TextAlign.Center)
    }
}

/** End of a session: headline, retention ring and three numbers (cards, retained, time), then "Weiter". */
@Composable
internal fun SessionSummary(queueWasEmpty: Boolean, newWords: Int, cards: Int, retention: Int, elapsedMs: Long, before: String, after: String, onFinished: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(FlashcardSessionLogic.headlineDe(queueWasEmpty, newWords), style = daylightSerif(40.sp), color = OnDark, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_done"))
        Spacer(Modifier.height(14.dp))
        EmberRule()
        Spacer(Modifier.height(18.dp))
        if (!queueWasEmpty && cards > 0) {
            ScoreRing(retention, "Behalten", "flashcards_retention_ring", diameter = 132.dp, gold = ShadowingResultLogic.isMastery(retention))
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = FlashcardSessionLogic.summaryDescriptionDe(cards, retention, elapsedMs) }.testTag("flashcards_stats"),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Stat("$cards", FlashcardSessionLogic.cardsLabelDe(cards), "flashcards_stat_cards")
                Stat("$retention %", "behalten", "flashcards_stat_retention")
                Stat(FlashcardSessionLogic.formatElapsedDe(elapsedMs), "Zeit", "flashcards_stat_time")
            }
            Spacer(Modifier.height(18.dp))
        }
        Text("Abdeckung $before → $after", style = DaylightLabel, color = OnDark, modifier = Modifier.testTag("flashcards_bump"))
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
internal fun QuitDialog(onContinue: () -> Unit, onQuit: () -> Unit) {
    Dialog(onDismissRequest = onContinue) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface2).padding(24.dp).testTag("flashcards_quit_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Sitzung beenden?", style = daylightSerif(24.sp), color = Color.White)
            Text(
                "Deine bisherigen Antworten sind gespeichert. Die übrigen Karten kommen beim nächsten Mal wieder.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                color = Color.White.copy(alpha = 0.8f)
            )
            com.example.ui.ds.ImmersiveButton("Weitermachen", onContinue, "flashcards_quit_continue", accent = Acc)
            com.example.ui.ds.ImmersiveButton("Beenden", onQuit, "flashcards_quit_confirm", primary = false, accent = Acc)
        }
    }
}

/** Full-screen result moment: a violet glow for a hit, a soft dim for a miss. Tap to continue. */
@Composable
private fun ResultWash(grade: CardGrade, selfRated: Boolean, answer: String, nextDue: String, onContinue: () -> Unit) {
    val glow = when (grade) {
        CardGrade.EASY, CardGrade.KNEW -> Brush.radialGradient(listOf(Immersive.Violet.copy(alpha = 0.16f), Color.Transparent), radius = 1100f)
        CardGrade.ALMOST -> Brush.radialGradient(listOf(Immersive.Violet.copy(alpha = 0.08f), Color.Transparent), radius = 1100f)
        CardGrade.MISSED -> Brush.radialGradient(listOf(Color.White.copy(alpha = 0.05f), Color.Transparent), radius = 1300f)
    }
    val headline = when (grade) {
        CardGrade.EASY -> "Leicht gemerkt"
        CardGrade.KNEW -> if (selfRated) "Gut gemerkt" else "Richtig"
        CardGrade.ALMOST -> if (selfRated) "Schwer, kommt bald wieder" else "Fast, achte auf die Schreibung"
        CardGrade.MISSED -> "Kommt gleich nochmal"
    }
    val icon: ImageVector = if (grade == CardGrade.MISSED) Icons.Rounded.Replay else Icons.Rounded.Check
    Box(
        Modifier.fillMaxSize()
            .background(Immersive.Base.copy(alpha = 0.97f))
            .background(glow)
            .clickable(onClick = onContinue)
            .testTag("flashcards_next"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 28.dp)) {
            Icon(icon, contentDescription = null, tint = if (grade == CardGrade.MISSED) OnDark.copy(alpha = 0.7f) else Ember, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(18.dp))
            Text(headline, style = daylightSerif(34.sp), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_result"))
            Spacer(Modifier.height(10.dp))
            Text(answer, style = daylightSerif(48.sp), color = if (grade == CardGrade.MISSED) Color.White else Ember, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_answer"))
            if (nextDue.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text("Nächste Wiederholung: $nextDue", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp), color = Soft, modifier = Modifier.testTag("flashcards_next_due"))
            }
            Spacer(Modifier.height(26.dp))
            Text("TIPPEN ZUM WEITERMACHEN", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp), color = Color.White.copy(alpha = 0.85f))
        }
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
