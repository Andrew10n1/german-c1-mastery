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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.clip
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
                PillButton("Zurück", "flashcards_back", onBack)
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
        PillButton(if (due > 0) "Üben · $due fällig" else "Üben", "flashcards_start") { onStart(false) }
        val colloquial = d.deck.count { it.slice != null }
        if (colloquial > 0) {
            Spacer(Modifier.height(4.dp))
            Text("Nur Umgangssprache · $colloquial", style = DaylightLabel, color = Ember, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { onStart(true) }.testTag("flashcards_start_colloquial").padding(vertical = 14.dp))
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
            Spacer(Modifier.height(10.dp))
            if (queue.isNotEmpty()) Text("$knew von ${queue.size} gewusst", style = DaylightLabel, color = Soft)
            Text("Abdeckung ${pct(before)} → ${pct(after)}", style = DaylightLabel, color = OnDark, modifier = Modifier.testTag("flashcards_bump"))
            Spacer(Modifier.height(24.dp))
            PillButton("Weiter", "flashcards_finish", onFinished)
        }
        return
    }

    val card = queue[position]
    var typed by remember(position) { mutableStateOf("") }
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
    // Fast pacing: a correct answer moves on by itself.
    LaunchedEffect(result) { if (result == CardGrade.KNEW) { delay(550); position++ } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(OnDark.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(position.toFloat() / queue.size).height(4.dp).background(Ember))
            }
            Text("${position + 1}/${queue.size}", style = DaylightLabel, color = Soft, modifier = Modifier.padding(start = 12.dp).testTag("flashcards_progress"))
            Text("Beenden", style = DaylightLabel, color = Ember, modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onBack).testTag("flashcards_back").padding(start = 12.dp, top = 14.dp, bottom = 14.dp))
        }
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().daylightGlassSurface(26.dp).padding(22.dp).testTag("flashcards_card")) {
            val prompt = if (hasCloze) card.clozeSentence!! else card.meaningEn
            val shown = if (result != null && hasCloze) card.exampleDe else prompt
            Text(shown, style = daylightSerif(26.sp), color = OnDark, modifier = Modifier.testTag("flashcards_prompt"))
            Spacer(Modifier.height(12.dp))
            if (hasCloze) Text(card.meaningEn, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
            else Text("Welcher Ausdruck passt?", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
            if (hint && result == null) Text("Beginnt mit „${answer.take(1)}“", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Ember, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(18.dp))
        if (result == null) {
            if (!revealed) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.5.dp, OnDark.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(16.dp)) {
                    BasicTextField(
                        value = typed, onValueChange = { typed = it }, singleLine = true,
                        textStyle = daylightSerif(22.sp).copy(color = OnDark),
                        cursorBrush = SolidColor(Ember),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank()) check() }),
                        modifier = Modifier.fillMaxWidth().testTag("flashcards_input")
                    )
                    if (typed.isEmpty()) Text(if (hasCloze) "Fehlenden Teil eintippen" else "Ausdruck eintippen", style = DaylightLabel, color = Soft)
                }
                Spacer(Modifier.height(14.dp))
                PillButton("Prüfen", "flashcards_check") { if (typed.isNotBlank()) check() }
                Row(Modifier.fillMaxWidth()) {
                    Text("Hinweis", style = DaylightLabel, color = Ember, modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button) { hint = true }.testTag("flashcards_hint").padding(vertical = 14.dp))
                    Text("Antwort zeigen", style = DaylightLabel, color = Ember, modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { revealed = true }.testTag("flashcards_reveal").padding(vertical = 14.dp))
                }
            } else {
                Text(answer, style = daylightSerif(28.sp), color = OnDark, modifier = Modifier.testTag("flashcards_answer"))
                Spacer(Modifier.height(6.dp))
                Text(card.exampleDe, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) { PillButton("Nochmal", "flashcards_again") { finish(CardGrade.MISSED) } }
                    Box(Modifier.weight(1f)) { PillButton("Gewusst", "flashcards_knew") { finish(CardGrade.KNEW) } }
                }
            }
        } else {
            val g = result!!
            Text(
                when (g) { CardGrade.KNEW -> "Richtig"; CardGrade.ALMOST -> "Fast, achte auf die Schreibung"; CardGrade.MISSED -> "Kommt gleich nochmal" },
                style = daylightSerif(24.sp), color = OnDark, modifier = Modifier.testTag("flashcards_result")
            )
            Spacer(Modifier.height(6.dp))
            Text(answer, style = DaylightLabel.copy(fontSize = 16.sp), color = Ember)
            if (g != CardGrade.KNEW) {
                Spacer(Modifier.height(18.dp))
                PillButton("Weiter", "flashcards_next") { position++ }
            }
        }
        Spacer(Modifier.height(60.dp))
    }
}

@Composable
private fun PillButton(text: String, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp))
            .background(Ember).clickable(role = Role.Button, onClick = onClick).testTag(tag),
        contentAlignment = Alignment.Center
    ) { Text(text, style = DaylightButtonText, color = OnEmber) }
}
