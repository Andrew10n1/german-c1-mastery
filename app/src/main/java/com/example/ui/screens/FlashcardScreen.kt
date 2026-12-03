package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import com.example.domain.vocabulary.FlashcardStore
import com.example.domain.vocabulary.VocabCoverage
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import com.example.ui.ds.DaylightButtonText
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Vokabelkarten (Lane M, 3 Dec 2026, Instinct). Lingvist mechanics in Sonare's look:
 * dark night stage, ivory serif text, ember accent. Overview with word count, a frequency coverage
 * curve with slider, real sentences with known words marked; then a fast cloze session
 * (correct answers advance by themselves). Real repo vocabulary only.
 */
private val StageBg = DaylightColors.Night
private val OnDark = DaylightColors.Ivory
private val Ember = DaylightColors.Ember
private val OnEmber = DaylightColors.Ink
private val Soft = DaylightColors.Ivory.copy(alpha = 0.6f)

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
    var colloquialOnly by remember { mutableStateOf(false) }
    var round by remember { mutableStateOf(0) }
    Box(modifier.fillMaxSize().background(StageBg).statusBarsPadding()) {
        val d = data
        when {
            d == null -> Text("Karten werden vorbereitet", style = DaylightLabel, color = Soft, modifier = Modifier.align(Alignment.Center))
            d.deck.isEmpty() -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Noch keine Karten", style = daylightSerif(28.sp), color = OnDark)
                Spacer(Modifier.height(16.dp))
                PrimaryButton("Zurück", "flashcards_back", onClick = onBack)
            }
            running -> androidx.compose.runtime.key(round) { FlashcardSession(if (colloquialOnly) FlashData(d.deck.filter { it.slice != null }, d.ranker, d.corpusTokens, d.byId) else d, store, today, onFinished = { running = false; round++ }, onBack = onBack, onRateCard = onRateCard) }
            else -> androidx.compose.runtime.key(round) { Overview(d, store, today, onStart = { onlyColloquial -> colloquialOnly = onlyColloquial; running = true }, onBack = onBack) }
        }
    }
}

private fun knownExpressions(deck: List<Flashcard>, states: Map<String, CardState>, minBox: Int): List<String> =
    deck.filter { (states[it.id]?.box ?: -1) >= minBox }.map { it.expression }

@Composable
private fun Overview(d: FlashData, store: FlashcardStore, today: Long, onStart: (Boolean) -> Unit, onBack: () -> Unit) {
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp).testTag("flashcards_overview")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("WORTSCHATZ", style = DaylightLabel, color = Soft, modifier = Modifier.weight(1f))
            Text("Zurück", style = DaylightLabel, color = Ember, modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onBack).testTag("flashcards_back").padding(vertical = 14.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text("$inTraining", style = daylightSerif(72.sp), color = OnDark, modifier = Modifier.testTag("flashcards_count"))
        Text(if (inTraining == 1) "Wort im Training · $sure sicher" else "Wörter und Wendungen im Training · $sure sicher", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
        Text("Dein Wortschatz an einem Ort: was du speicherst, wird hier trainiert.", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft, modifier = Modifier.testTag("flashcards_home"))
        val mineCount = d.deck.count { it.mine }
        if (mineCount > 0) Text("$mineCount Karten aus deinen gespeicherten Wörtern, dazu die C1-Bibliothek", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Ember, modifier = Modifier.testTag("flashcards_mine"))
        else Text("Tippe in Artikeln, Videos und Podcasts auf ein Wort und speichere es: es kommt hier als Karte.", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft, modifier = Modifier.testTag("flashcards_mine_hint"))
        Spacer(Modifier.height(18.dp))

        Column(Modifier.fillMaxWidth().daylightGlassSurface(22.dp).padding(18.dp).testTag("flashcards_sample")) {
            Text(highlighted(sample, known), style = daylightSerif(21.sp), color = OnDark)
            Spacer(Modifier.height(10.dp))
            Text("Du kennst ${pct(sampleCoverage)} der Wörter in diesem Text", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
        }
        Spacer(Modifier.height(14.dp))

        if (curve != null) {
            Column(Modifier.fillMaxWidth().daylightGlassSurface(22.dp).padding(18.dp).testTag("flashcards_curve")) {
                val y = VocabCoverage.interpolate(curve, slider.toInt())
                Text("${pct(y)}", style = daylightSerif(44.sp), color = OnDark)
                Text("der Wörter in C1-Sätzen verstehst du mit den ${slider.toInt()} häufigsten Wörtern", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
                Spacer(Modifier.height(10.dp))
                CoverageChart(curve, slider.toInt())
                Slider(
                    value = slider, onValueChange = { slider = it }, valueRange = 100f..10000f,
                    colors = SliderDefaults.colors(thumbColor = Ember, activeTrackColor = Ember, inactiveTrackColor = OnDark.copy(alpha = 0.15f)),
                    modifier = Modifier.testTag("flashcards_slider")
                )
                Text("Deine Karten decken heute ${pct(corpusCoverage)} dieser Sätze ab.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = OnDark)
            }
            Spacer(Modifier.height(14.dp))
        }
        PrimaryButton(if (due > 0) "Üben · $due fällig" else "Üben", "flashcards_start") { onStart(false) }
        val colloquial = d.deck.count { it.slice != null }
        if (colloquial > 0) {
            Spacer(Modifier.height(4.dp))
            GhostButton("Nur Umgangssprache · $colloquial", "flashcards_start_colloquial", Modifier.fillMaxWidth()) { onStart(true) }
        }
        Spacer(Modifier.height(60.dp))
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
        withStyle(SpanStyle(background = Ember.copy(alpha = 0.4f))) { append(text.substring(r.first, r.last + 1)) }
        cursor = r.last + 1
    }
    append(text.substring(cursor))
}

@Composable
private fun CoverageChart(curve: List<Pair<Int, Double>>, marker: Int) {
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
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
        drawCircle(Ember, 7.dp.toPx(), Offset(mx, my))
        drawCircle(OnDark, 7.dp.toPx(), Offset(mx, my), style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
private fun FlashcardSession(d: FlashData, store: FlashcardStore, today: Long, onFinished: () -> Unit, onBack: () -> Unit, onRateCard: (com.example.domain.model.C1VocabCard, Int) -> Unit) {
    val deck = d.deck
    val states = remember { store.load().toMutableMap() }
    val before = remember { VocabCoverage.knownCoverage(d.corpusTokens, VocabCoverage.knownTokens(knownExpressions(deck, states, 0))) }
    val trainedBefore = remember { states.size }
    val queue = remember { mutableStateListOf<Flashcard>().also { it.addAll(FlashcardEngine.buildSession(deck, states, today, rankOf = d.ranker?.let { r -> { c: Flashcard -> r.rankOfExpression(c.expression) } })) } }
    var position by remember { mutableStateOf(0) }
    var knew by remember { mutableStateOf(0) }
    var requeued by remember { mutableStateOf(setOf<String>()) }

    if (queue.isEmpty() || position >= queue.size) {
        val after = VocabCoverage.knownCoverage(d.corpusTokens, VocabCoverage.knownTokens(knownExpressions(deck, states, 0)))
        val newWords = states.size - trainedBefore
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (queue.isEmpty()) "Heute ist alles wiederholt" else "+$newWords neue Wörter", style = daylightSerif(40.sp), color = OnDark, modifier = Modifier.testTag("flashcards_done"))
            Spacer(Modifier.height(14.dp))
            EmberRule()
            Spacer(Modifier.height(14.dp))
            if (queue.isNotEmpty()) Text("$knew von ${queue.size} gewusst", style = DaylightLabel, color = Soft)
            Text("Abdeckung ${pct(before)} → ${pct(after)}", style = DaylightLabel, color = OnDark, modifier = Modifier.testTag("flashcards_bump"))
            Spacer(Modifier.height(24.dp))
            PrimaryButton("Weiter", "flashcards_finish", onClick = onFinished)
        }
        return
    }

    val card = queue[position]
    var typed by remember(position) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    var result by remember(position) { mutableStateOf<CardGrade?>(null) }
    var revealed by remember(position) { mutableStateOf(false) }
    var hint by remember(position) { mutableStateOf(false) }
    val hasCloze = card.clozeAnswer != null
    val answer = if (hasCloze) card.clozeAnswer!! else card.expression

    fun finish(grade: CardGrade) {
        result = grade
        val ns = FlashcardEngine.nextState(states[card.id], grade, today)
        states[card.id] = ns
        store.save(card.id, ns)
        // Lane P audit: grades also flow into the shared SRS/mastery path, so
        // Fortschritt, the Heute due badge and the SRS-Prognose count flashcard work.
        onRateCard(FlashcardEngine.srsCardFor(card, d.byId), FlashcardEngine.srsQuality(grade))
        if (grade == CardGrade.KNEW) knew++
        if (grade == CardGrade.MISSED && card.id !in requeued) {
            requeued = requeued + card.id
            queue.add(card)
        }
    }
    fun check() = finish(FlashcardEngine.checkAnswer(typed, answer))
    // Fast pacing: a correctly typed word completes the card by itself, and a
    // correct answer moves on by itself.
    LaunchedEffect(typed, position) {
        if (result == null && !revealed && typed.isNotBlank() && FlashcardEngine.checkAnswer(typed, answer) == CardGrade.KNEW) finish(CardGrade.KNEW)
    }
    LaunchedEffect(result) { if (result == CardGrade.KNEW) { delay(550); position++ } }
    LaunchedEffect(position) { if (hasCloze) runCatching { focusRequester.requestFocus() } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(OnDark.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(position.toFloat() / queue.size).height(4.dp).background(Ember))
            }
            Text("${position + 1}/${queue.size}", style = DaylightLabel, color = Soft, modifier = Modifier.padding(start = 12.dp).testTag("flashcards_progress"))
            GhostButton("Beenden", "flashcards_back", Modifier.padding(start = 12.dp), onBack)
        }
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().daylightGlassSurface(26.dp).clickable { runCatching { focusRequester.requestFocus() } }.padding(22.dp).testTag("flashcards_card")) {
            EmberRule()
            Spacer(Modifier.height(14.dp))
            val prompt = if (hasCloze) card.clozeSentence!! else card.meaningEn
            val shown = if (result != null && hasCloze) card.exampleDe else prompt
            Text(emberBlanks(shown, if (hasCloze && result == null && !revealed) typed else null), style = daylightSerif(26.sp), color = OnDark, modifier = Modifier.testTag("flashcards_prompt"))
            Spacer(Modifier.height(12.dp))
            if (hasCloze) Text(card.meaningEn, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
            else Text("Welcher Ausdruck passt?", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
            if (hint && result == null) Text("Beginnt mit „${answer.take(1)}“", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Ember, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(18.dp))
        if (result == null) {
            if (!revealed) {
                if (hasCloze) {
                    // Inline typing: the hidden field captures the keys, the blank in the
                    // sentence fills with what is typed (Lingvist feel, 3 Dec 2026).
                    BasicTextField(
                        value = typed, onValueChange = { typed = it }, singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank()) check() }),
                        modifier = Modifier.size(1.dp).alpha(0f).focusRequester(focusRequester).testTag("flashcards_input")
                    )
                    Text("FEHLENDES WORT EINTIPPEN", style = DaylightLabel, color = Soft, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                } else {
                    Column(Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            BasicTextField(
                                value = typed, onValueChange = { typed = it }, singleLine = true,
                                textStyle = daylightSerif(24.sp).copy(color = OnDark, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                cursorBrush = SolidColor(Ember),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank()) check() }),
                                modifier = Modifier.fillMaxWidth().testTag("flashcards_input")
                            )
                            if (typed.isEmpty()) Text("Ausdruck eintippen", style = daylightSerif(20.sp, italic = true), color = Soft)
                        }
                        Box(Modifier.fillMaxWidth().height(2.dp).background(if (typed.isEmpty()) OnDark.copy(alpha = 0.3f) else Ember))
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton("Prüfen", "flashcards_check") { if (typed.isNotBlank()) check() }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GhostButton("Hinweis", "flashcards_hint", Modifier.weight(1f)) { hint = true }
                    GhostButton("Antwort zeigen", "flashcards_reveal", Modifier.weight(1f)) { revealed = true }
                }
            } else {
                EmberRule()
                Spacer(Modifier.height(14.dp))
                Text(answer, style = daylightSerif(40.sp), color = OnDark, modifier = Modifier.testTag("flashcards_answer"))
                Spacer(Modifier.height(8.dp))
                Text(card.exampleDe, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GhostButton("Nochmal", "flashcards_again", Modifier.weight(1f)) { finish(CardGrade.MISSED) }
                    PrimaryButton("Gewusst", "flashcards_knew", Modifier.weight(1f)) { finish(CardGrade.KNEW) }
                }
            }
        } else {
            val g = result!!
            Row(verticalAlignment = Alignment.CenterVertically) {
                ResultMark(g)
                Spacer(Modifier.width(14.dp))
                Text(
                    when (g) { CardGrade.KNEW -> "Richtig"; CardGrade.ALMOST -> "Fast, achte auf die Schreibung"; CardGrade.MISSED -> "Kommt gleich nochmal" },
                    style = daylightSerif(28.sp), color = OnDark, modifier = Modifier.testTag("flashcards_result")
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(answer, style = daylightSerif(20.sp), color = Ember)
            if (g != CardGrade.KNEW) {
                Spacer(Modifier.height(18.dp))
                PrimaryButton("Weiter", "flashcards_next") { position++ }
            }
        }
        Spacer(Modifier.height(60.dp))
    }
}

/** Refined primary action: the one ember fill on a screen, quiet radius, dark label. */
@Composable
private fun PrimaryButton(text: String, tag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(14.dp))
            .background(Ember).clickable(role = Role.Button, onClick = onClick).testTag(tag),
        contentAlignment = Alignment.Center
    ) { Text(text, style = DaylightButtonText, color = OnEmber) }
}

/** Secondary action: thin ivory outline, no fill. */
@Composable
private fun GhostButton(text: String, tag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
            .border(1.dp, OnDark.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick).testTag(tag)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, style = DaylightLabel, color = OnDark) }
}

/** Drawn editorial accent: a short ember rule with a dimmer tick. */
@Composable
private fun EmberRule() {
    Canvas(Modifier.width(34.dp).height(3.dp)) {
        drawRect(Ember, size = androidx.compose.ui.geometry.Size(24.dp.toPx(), size.height))
        drawRect(Ember.copy(alpha = 0.45f), topLeft = Offset(28.dp.toPx(), 0f), size = androidx.compose.ui.geometry.Size(6.dp.toPx(), size.height))
    }
}

/** Drawn result mark: an ember check ring for known, a ring with a dot otherwise. */
@Composable
private fun ResultMark(grade: CardGrade) {
    Canvas(Modifier.size(30.dp)) {
        val r = size.minDimension / 2
        val ring = if (grade == CardGrade.MISSED) OnDark.copy(alpha = 0.4f) else Ember
        drawCircle(ring, r, style = Stroke(width = 2.dp.toPx()))
        if (grade == CardGrade.KNEW) {
            val check = Path().apply {
                moveTo(r * 0.55f, r * 1.02f); lineTo(r * 0.9f, r * 1.38f); lineTo(r * 1.5f, r * 0.62f)
            }
            drawPath(check, Ember, style = Stroke(width = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
        } else {
            drawCircle(Ember, 2.6.dp.toPx(), Offset(r, r))
        }
    }
}

/** The cloze blank glows ember inside the ivory sentence; while typing, the blank shows the typed letters. */
private fun emberBlanks(text: String, typed: String? = null) = buildAnnotatedString {
    var i = 0
    var blankFilled = false
    while (i < text.length) {
        if (text[i] == '_') {
            var j = i
            while (j < text.length && text[j] == '_') j++
            if (!blankFilled && typed != null && typed.isNotEmpty()) {
                blankFilled = true
                withStyle(SpanStyle(color = Ember)) { append(typed) }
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
