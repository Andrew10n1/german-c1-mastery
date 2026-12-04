package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.first
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import com.example.domain.vocabulary.FlashcardStore
import com.example.domain.vocabulary.VocabCoverage
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.PaletteB
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Vokabelkarten (Lane M, 3 Dec 2026, Instinct). Lingvist mechanics in Sonare's look:
 * charcoal canvas 0B0C0E, ivory serif, ember accents. Full-bleed session: the sentence
 * is the hero, the cloze blank is a drawn ember underline that fills as you type,
 * icon actions only, and results land as full-screen wash moments. Overview is drawn
 * on the open canvas, not boxed. Real repo vocabulary only.
 */
private val StageBg = PaletteB.BgBase
private val OnDark = PaletteB.TextPrimary
private val Ember = PaletteB.AccentVioletLight
private val OnEmber = PaletteB.TextPrimary
private val Soft = PaletteB.TextSecondary.copy(alpha = 0.65f)

private class FlashData(val deck: List<Flashcard>, val ranker: VocabularyFrequencyRanker?, val corpusTokens: List<String>, val byId: Map<String, com.example.domain.model.C1VocabCard>, val newCardsAllowed: Boolean = true, val comeback: com.example.domain.engine.ComebackPolicy.ComebackState? = null)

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
                // Comeback mode (4 Dec 2026, Instinct): no new cards for the first days after a
                // break (3 days; 4 weeks after a long one). Any failure keeps new cards allowed.
                val comebackState = runCatching {
                    val days = com.example.data.local.AppDatabase.getInstance(context).diagnosticDao()
                        .observeDailyActivity().first().map { it.epochDay }
                    val now = System.currentTimeMillis()
                    val localDay = (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
                    com.example.domain.engine.ComebackPolicy.analyze(days, localDay)
                }.getOrNull()
                val newAllowed = comebackState?.newCardsAllowed ?: true
                FlashData(deck, ranker, deck.flatMap { VocabCoverage.tokenize(it.exampleDe) }, libraryCards.associateBy { it.id }, newAllowed, comebackState)
            }.getOrDefault(FlashData(emptyList(), null, emptyList(), emptyMap()))
        }
    }
    val today = remember { System.currentTimeMillis() / 86_400_000L }
    var running by remember { mutableStateOf(false) }
    var colloquialOnly by remember { mutableStateOf(false) }
    var collocationsOnly by remember { mutableStateOf(false) }
    var round by remember { mutableStateOf(0) }
    var catchUp by remember { mutableStateOf(false) }
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(PaletteB.BgTop, PaletteB.BgMid, StageBg))).statusBarsPadding()) {
        val d = data
        when {
            d == null -> Text("Karten werden vorbereitet", style = DaylightLabel, color = Soft, modifier = Modifier.align(Alignment.Center))
            d.deck.isEmpty() -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Noch keine Karten", style = daylightSerif(28.sp), color = OnDark)
                Spacer(Modifier.height(16.dp))
                DsButton("Zurück", onBack, tag = "flashcards_back")
            }
            running -> androidx.compose.runtime.key(round) { FlashcardSession(if (colloquialOnly) FlashData(d.deck.filter { it.slice != null }, d.ranker, d.corpusTokens, d.byId, d.newCardsAllowed, d.comeback) else if (collocationsOnly) FlashData(FlashcardEngine.collocationDeck(d.deck), d.ranker, d.corpusTokens, d.byId, d.newCardsAllowed, d.comeback) else d, store, today, sizeOverride = if (catchUp) com.example.domain.engine.ComebackPolicy.catchUpSessionSize(FlashcardEngine.dueCount(d.deck, store.load(), today)).takeIf { it > 0 } else null, onFinished = { running = false; round++ }, onBack = onBack, onRateCard = onRateCard) }
            else -> androidx.compose.runtime.key(round) { Overview(d, store, today, onStart = { onlyColloquial -> colloquialOnly = onlyColloquial; collocationsOnly = false; catchUp = false; running = true }, onStartCollocations = { colloquialOnly = false; collocationsOnly = true; catchUp = false; running = true }, onCatchUp = { colloquialOnly = false; collocationsOnly = false; catchUp = true; running = true }, onBack = onBack) }
        }
    }
}

private fun knownExpressions(deck: List<Flashcard>, states: Map<String, CardState>, minBox: Int): List<String> =
    deck.filter { (states[it.id]?.box ?: -1) >= minBox }.map { it.expression }

@Composable
private fun Overview(d: FlashData, store: FlashcardStore, today: Long, onStart: (Boolean) -> Unit, onStartCollocations: () -> Unit, onCatchUp: () -> Unit, onBack: () -> Unit) {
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp, vertical = 14.dp).testTag("flashcards_overview")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("WORTSCHATZ", style = DaylightLabel, color = Soft, modifier = Modifier.weight(1f))
            DsButton("Zurück", onBack, tone = DsButtonTone.Secondary, tag = "flashcards_back")
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(96.dp)) {
            // Faint ember aura behind the numeral (reference-style atmosphere, drawn, 3 Dec 2026).
            Box(Modifier.size(300.dp).align(Alignment.CenterStart).offset(x = (-90).dp).background(Brush.radialGradient(listOf(PaletteB.GlowLavender.copy(alpha = 0.16f), PaletteB.AccentViolet.copy(alpha = 0.06f), Color.Transparent))))
            Text("$inTraining", style = daylightSerif(72.sp), color = OnDark, modifier = Modifier.align(Alignment.CenterStart).testTag("flashcards_count"))
        }
        Text(if (inTraining == 1) "Wort im Training · $sure sicher" else "Wörter und Wendungen im Training · $sure sicher", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
        val mineCount = d.deck.count { it.mine }
        if (mineCount > 0) Text("$mineCount Karten aus deinen gespeicherten Wörtern, dazu die C1-Bibliothek", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Ember, modifier = Modifier.testTag("flashcards_mine"))
        else Text("Tippe in Artikeln, Videos und Podcasts auf ein Wort und speichere es: es kommt hier als Karte.", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft, modifier = Modifier.testTag("flashcards_mine_hint"))
        Spacer(Modifier.height(28.dp))

        // Comeback entry (4 Dec 2026, Instinct): calm du-form, flat text and one button, tokens only.
        val comebackState = d.comeback
        if (comebackState != null && com.example.domain.engine.ComebackPolicy.catchUpOffered(comebackState) && due > 0) {
            val perDay = com.example.domain.engine.ComebackPolicy.catchUpSessionSize(due)
            EmberRule()
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().testTag("flashcards_catchup")) {
                Text("Schön, dass du wieder da bist", style = daylightSerif(26.sp), color = OnDark)
                Spacer(Modifier.height(8.dp))
                Text("Der 2-Wochen-Aufholplan nimmt dir den Berg ab: $perDay Karten pro Tag, die am längsten fälligen zuerst, ohne neue Wörter obendrauf.", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
                Spacer(Modifier.height(12.dp))
                DsButton("Aufholplan starten · $perDay Karten", onCatchUp, tag = "flashcards_catchup_start")
            }
            Spacer(Modifier.height(28.dp))
        }

        EmberRule()
        Spacer(Modifier.height(20.dp))
        Text(highlighted(sample, known), style = daylightSerif(22.sp), color = OnDark, modifier = Modifier.testTag("flashcards_sample"))
        Spacer(Modifier.height(10.dp))
        Text("Du kennst ${pct(sampleCoverage)} der Wörter in diesem Text", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft)
        Spacer(Modifier.height(28.dp))

        if (curve != null) {
            EmberRule()
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().testTag("flashcards_curve")) {
                val y = VocabCoverage.interpolate(curve, slider.toInt())
                Text("${pct(y)}", style = daylightSerif(44.sp), color = OnDark)
                Text("der Wörter in C1-Sätzen verstehst du mit den ${slider.toInt()} häufigsten Wörtern", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft)
                Spacer(Modifier.height(10.dp))
                CoverageChart(curve, slider.toInt())
                Slider(
                    value = slider, onValueChange = { slider = it }, valueRange = 100f..10000f,
                    colors = SliderDefaults.colors(thumbColor = Ember, activeTrackColor = Ember, inactiveTrackColor = OnDark.copy(alpha = 0.12f)),
                    modifier = Modifier.testTag("flashcards_slider")
                )
                Text("Deine Karten decken heute ${pct(corpusCoverage)} dieser Sätze ab.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = OnDark)
            }
            Spacer(Modifier.height(28.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            DsButton(if (due > 0) "Üben · $due fällig" else "Üben", { onStart(false) }, tag = "flashcards_start")
        }
        val colloquial = d.deck.count { it.slice != null }
        if (colloquial > 0) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                DsButton("Nur Umgangssprache · $colloquial", { onStart(true) }, tone = DsButtonTone.Chip, tag = "flashcards_start_colloquial")
            }
        }
        val collocations = remember(d, states) { FlashcardEngine.collocationProgress(d.deck, states) }
        if (collocations.second > 0) {
            // Kollokationen (4 Dec 2026, Instinct): flat chip, same style as the colloquial one.
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                DsButton("Nur Kollokationen · ${collocations.first} von ${collocations.second} sicher", onStartCollocations, tone = DsButtonTone.Chip, tag = "flashcards_start_collocations")
            }
        }
        Spacer(Modifier.height(48.dp))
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
private fun FlashcardSession(d: FlashData, store: FlashcardStore, today: Long, sizeOverride: Int? = null, onFinished: () -> Unit, onBack: () -> Unit, onRateCard: (com.example.domain.model.C1VocabCard, Int) -> Unit) {
    val deck = d.deck
    val states = remember { store.load().toMutableMap() }
    val before = remember { VocabCoverage.knownCoverage(d.corpusTokens, VocabCoverage.knownTokens(knownExpressions(deck, states, 0))) }
    val trainedBefore = remember { states.size }
    val queue = remember { mutableStateListOf<Flashcard>().also { it.addAll(FlashcardEngine.buildSession(deck, states, today, size = sizeOverride ?: 12, maxNew = if (d.newCardsAllowed) 6 else 0, rankOf = d.ranker?.let { r -> { c: Flashcard -> r.rankOfExpression(c.expression) } })) } }
    var position by remember { mutableStateOf(0) }
    var knew by remember { mutableStateOf(0) }
    var requeued by remember { mutableStateOf(setOf<String>()) }

    if (queue.isEmpty() || position >= queue.size) {
        val after = VocabCoverage.knownCoverage(d.corpusTokens, VocabCoverage.knownTokens(knownExpressions(deck, states, 0)))
        val newWords = states.size - trainedBefore
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (queue.isEmpty()) "Heute ist alles wiederholt" else "+$newWords neue Wörter", style = daylightSerif(40.sp), color = OnDark, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_done"))
            Spacer(Modifier.height(14.dp))
            EmberRule()
            Spacer(Modifier.height(14.dp))
            if (queue.isNotEmpty()) Text("$knew von ${queue.size} gewusst", style = DaylightLabel, color = Soft)
            Text("Abdeckung ${pct(before)} → ${pct(after)}", style = DaylightLabel, color = OnDark, modifier = Modifier.testTag("flashcards_bump"))
            Spacer(Modifier.height(26.dp))
            DsButton("Weiter", onFinished, tag = "flashcards_finish", leadingIcon = { ArrowIcon(OnEmber) })
        }
        return
    }

    val card = queue[position]
    var typed by remember(position) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    var result by remember(position) { mutableStateOf<CardGrade?>(null) }
    var revealed by remember(position) { mutableStateOf(false) }
    var hint by remember(position) { mutableStateOf(false) }
    // Production share (4 Dec 2026, Instinct): a guaranteed share of the session is reviewed
    // with the meaning as cue and the learner types the German word.
    val productionIds = remember(queue.size) { FlashcardEngine.productionIds(queue.toList(), today) }
    val hasCloze = card.clozeAnswer != null && card.id !in productionIds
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

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 26.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(2.dp).background(OnDark.copy(alpha = 0.12f))) {
                    Box(Modifier.fillMaxWidth(position.toFloat() / queue.size).height(2.dp).background(Ember))
                }
                Text("${position + 1}/${queue.size}", style = DaylightLabel, color = Soft, modifier = Modifier.padding(start = 12.dp).testTag("flashcards_progress"))
                Box(Modifier.padding(start = 8.dp).size(44.dp).clickable(role = Role.Button, onClick = onBack).testTag("flashcards_back"), contentAlignment = Alignment.Center) { CloseIcon(OnDark.copy(alpha = 0.7f)) }
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                // Faint ember aura behind the sentence hero (reference-style atmosphere, drawn, 3 Dec 2026).
                Box(Modifier.size(460.dp).background(Brush.radialGradient(listOf(PaletteB.GlowLavender.copy(alpha = 0.16f), PaletteB.AccentViolet.copy(alpha = 0.06f), Color.Transparent))))
                Column(Modifier.fillMaxWidth().testTag("flashcards_card"), horizontalAlignment = Alignment.CenterHorizontally) {
                val prompt = if (hasCloze) card.clozeSentence!! else card.meaningEn
                val shown = if ((result != null || revealed) && hasCloze) card.exampleDe else prompt
                Text(
                    emberBlanks(shown, if (hasCloze && result == null && !revealed) typed else null),
                    style = daylightSerif(30.sp),
                    color = OnDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable { runCatching { focusRequester.requestFocus() } }.testTag("flashcards_prompt")
                )
                Spacer(Modifier.height(16.dp))
                if (hasCloze) Text(card.meaningEn, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Soft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                else Text("Welcher Ausdruck passt?", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Soft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                AnimatedVisibility(visible = hint && result == null, enter = fadeIn(), exit = fadeOut()) {
                    Text("Beginnt mit „${answer.take(1)}“", style = DaylightLabel.copy(letterSpacing = 0.sp), color = Ember, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                }
                }
            }
            Spacer(Modifier.weight(1f))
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
                            modifier = Modifier.size(1.dp).alpha(0f).focusRequester(focusRequester).testTag("flashcards_input")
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
                                    modifier = Modifier.fillMaxWidth().testTag("flashcards_input")
                                )
                                if (typed.isEmpty()) Text("hier tippen", style = daylightSerif(20.sp, italic = true), color = Soft.copy(alpha = 0.55f))
                            }
                            Box(Modifier.width(220.dp).height(2.dp).background(if (typed.isEmpty()) OnDark.copy(alpha = 0.3f) else Ember))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconAction("flashcards_hint", { hint = true }) { BulbIcon(OnDark.copy(alpha = 0.75f)) }
                        DsButton("Prüfen", { if (typed.isNotBlank()) check() }, tag = "flashcards_check", modifier = Modifier.padding(horizontal = 16.dp))
                        IconAction("flashcards_reveal", { revealed = true }) { EyeIcon(OnDark.copy(alpha = 0.75f)) }
                    }
                } else {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(answer, style = daylightSerif(40.sp), color = OnDark, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_answer"))
                        Spacer(Modifier.height(8.dp))
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DsButton("Nochmal", { finish(CardGrade.MISSED) }, tone = DsButtonTone.Chip, tag = "flashcards_again")
                            DsButton("Gewusst", { finish(CardGrade.KNEW) }, tag = "flashcards_knew")
                        }
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
        val g = result
        if (g != null) {
            ResultWash(g, answer) { position++ }
        }
    }
}

/** Full-screen result moment: an ember glow for a hit, a soft dim for a miss. Tap to continue. */
@Composable
private fun ResultWash(grade: CardGrade, answer: String, onContinue: () -> Unit) {
    val glow = when (grade) {
        CardGrade.KNEW -> Brush.radialGradient(listOf(Ember.copy(alpha = 0.32f), Color.Transparent), radius = 1100f)
        CardGrade.ALMOST -> Brush.radialGradient(listOf(Ember.copy(alpha = 0.14f), Color.Transparent), radius = 1100f)
        CardGrade.MISSED -> Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.3f)), radius = 1400f)
    }
    Box(
        Modifier.fillMaxSize()
            .background(StageBg.copy(alpha = 0.95f))
            .background(glow)
            .clickable(onClick = onContinue)
            .testTag("flashcards_next"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 28.dp)) {
            ResultMark(grade, 44.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                when (grade) { CardGrade.KNEW -> "Richtig"; CardGrade.ALMOST -> "Fast, achte auf die Schreibung"; CardGrade.MISSED -> "Kommt gleich nochmal" },
                style = daylightSerif(28.sp), color = OnDark, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_result")
            )
            Spacer(Modifier.height(10.dp))
            Text(answer, style = daylightSerif(44.sp), color = Ember, textAlign = TextAlign.Center, modifier = Modifier.testTag("flashcards_answer"))
            Spacer(Modifier.height(26.dp))
            Text("TIPPEN ZUM WEITERMACHEN", style = DaylightLabel, color = Soft)
        }
    }
}

/** Small circular icon action - the only secondary controls in a session. */
@Composable
private fun IconAction(tag: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        Modifier.size(46.dp).clip(RoundedCornerShape(23.dp)).background(Color.White.copy(alpha = 0.06f))
            .clickable(role = Role.Button, onClick = onClick).testTag(tag),
        contentAlignment = Alignment.Center
    ) { icon() }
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
private fun ResultMark(grade: CardGrade, size: Dp = 30.dp) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        val ring = if (grade == CardGrade.MISSED) OnDark.copy(alpha = 0.45f) else Ember
        drawCircle(ring, r, style = Stroke(width = 2.dp.toPx()))
        if (grade == CardGrade.KNEW) {
            val check = Path().apply {
                moveTo(r * 0.55f, r * 1.02f); lineTo(r * 0.9f, r * 1.38f); lineTo(r * 1.5f, r * 0.62f)
            }
            drawPath(check, Ember, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        } else {
            drawCircle(Ember, this.size.minDimension * 0.09f, Offset(r, r))
        }
    }
}

@Composable
private fun CloseIcon(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val w = 2.dp.toPx()
        drawLine(tint, Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = w, cap = StrokeCap.Round)
    }
}

@Composable
private fun BulbIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val w = 1.8.dp.toPx()
        val r = size.minDimension
        drawCircle(tint, radius = r * 0.28f, center = Offset(r / 2, r * 0.38f), style = Stroke(w))
        drawLine(tint, Offset(r * 0.38f, r * 0.72f), Offset(r * 0.62f, r * 0.72f), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, Offset(r * 0.41f, r * 0.84f), Offset(r * 0.59f, r * 0.84f), strokeWidth = w, cap = StrokeCap.Round)
    }
}

@Composable
private fun EyeIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val w = 1.8.dp.toPx()
        val p = Path().apply {
            moveTo(2.dp.toPx(), size.height / 2)
            quadraticBezierTo(size.width / 2, -size.height * 0.1f, size.width - 2.dp.toPx(), size.height / 2)
            quadraticBezierTo(size.width / 2, size.height * 1.1f, 2.dp.toPx(), size.height / 2)
        }
        drawPath(p, tint, style = Stroke(w))
        drawCircle(tint, radius = 2.6.dp.toPx(), center = Offset(size.width / 2, size.height / 2))
    }
}

@Composable
private fun ArrowIcon(tint: Color) {
    Canvas(Modifier.size(14.dp)) {
        val w = 2.dp.toPx()
        drawLine(tint, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = w, cap = StrokeCap.Round)
        val head = Path().apply {
            moveTo(size.width * 0.55f, size.height * 0.15f); lineTo(size.width, size.height / 2); lineTo(size.width * 0.55f, size.height * 0.85f)
        }
        drawPath(head, tint, style = Stroke(w, cap = StrokeCap.Round))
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
