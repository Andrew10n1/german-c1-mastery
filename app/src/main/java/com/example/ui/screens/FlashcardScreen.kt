package com.example.ui.screens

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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import com.example.domain.vocabulary.FlashcardStore
import com.example.ui.ds.DaylightButtonText
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGlass
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Vokabelkarten (Lane M, 3 Dec 2026, Instinct): Lingvist-style sentence-in-context
 * cards with typed answers and Leitner scheduling. Cards come from the repo's own
 * vocabulary (real example sentences only).
 */
@Composable
fun FlashcardScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { FlashcardStore(context) }
    var deck by remember { mutableStateOf<List<Flashcard>?>(null) }
    LaunchedEffect(Unit) {
        deck = withContext(Dispatchers.IO) {
            runCatching {
                val bundle = com.example.data.curriculum.RepoBundleLoader.load(context)
                val expansion = com.example.data.curriculum.YearExpansionLoader.load(context)
                FlashcardEngine.buildDeck(bundle.repoVocabCards + expansion.extraVocabCards)
            }.getOrDefault(emptyList())
        }
    }
    val today = remember { System.currentTimeMillis() / 86_400_000L }
    Box(modifier.fillMaxSize().background(DaylightColors.Night).statusBarsPadding()) {
        val d = deck
        when {
            d == null -> Text("Karten werden vorbereitet", style = DaylightLabel, color = DaylightColors.Ivory, modifier = Modifier.align(Alignment.Center))
            d.isEmpty() -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Noch keine Karten", style = daylightSerif(28.sp), color = DaylightColors.Ivory)
                Spacer(Modifier.height(16.dp))
                PillButton("Zurück", "flashcards_back", onBack)
            }
            else -> FlashcardSession(d, store, today, onBack)
        }
    }
}

@Composable
private fun FlashcardSession(deck: List<Flashcard>, store: FlashcardStore, today: Long, onBack: () -> Unit) {
    val states = remember { store.load().toMutableMap() }
    val queue = remember { mutableStateListOf<Flashcard>().also { it.addAll(FlashcardEngine.buildSession(deck, states, today)) } }
    var position by remember { mutableStateOf(0) }
    var knew by remember { mutableStateOf(0) }
    var requeued by remember { mutableStateOf(setOf<String>()) }

    if (queue.isEmpty() || position >= queue.size) {
        val dueLater = deck.size - FlashcardEngine.dueCount(deck, states, today)
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (queue.isEmpty()) "Heute ist alles wiederholt" else "Runde geschafft", style = daylightSerif(34.sp), color = DaylightColors.Ivory, modifier = Modifier.testTag("flashcards_done"))
            Spacer(Modifier.height(10.dp))
            if (queue.isNotEmpty()) Text("$knew von ${queue.size} gewusst", style = DaylightLabel, color = DaylightColors.Ivory.copy(alpha = 0.75f))
            Text("${states.size} Karten im Training · $dueLater später fällig", style = DaylightLabel, color = DaylightColors.Ivory.copy(alpha = 0.75f))
            Spacer(Modifier.height(24.dp))
            PillButton("Fertig", "flashcards_finish", onBack)
        }
        return
    }

    val card = queue[position]
    var typed by remember(position) { mutableStateOf("") }
    var result by remember(position) { mutableStateOf<CardGrade?>(null) }
    var revealed by remember(position) { mutableStateOf(false) }
    val hasCloze = card.clozeAnswer != null

    fun finish(grade: CardGrade) {
        result = grade
        val ns = FlashcardEngine.nextState(states[card.id], grade, today)
        states[card.id] = ns
        store.save(card.id, ns)
        if (grade == CardGrade.KNEW) knew++
        if (grade == CardGrade.MISSED && card.id !in requeued) {
            requeued = requeued + card.id
            queue.add(card)
        }
    }
    fun check() {
        val answer = if (hasCloze) card.clozeAnswer!! else card.expression
        finish(FlashcardEngine.checkAnswer(typed, answer))
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("VOKABELKARTEN", style = DaylightLabel, color = DaylightColors.Ivory.copy(alpha = 0.8f), modifier = Modifier.weight(1f))
            Text("${position + 1} / ${queue.size}", style = DaylightLabel, color = DaylightColors.Ivory.copy(alpha = 0.8f), modifier = Modifier.testTag("flashcards_progress"))
            Text("  Beenden", style = DaylightLabel, color = DaylightColors.Ember, modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onBack).testTag("flashcards_back").padding(vertical = 14.dp))
        }
        Spacer(Modifier.height(18.dp))
        DaylightGlass(radius = 28.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp).testTag("flashcards_card")) {
                val prompt = if (hasCloze) card.clozeSentence!! else card.meaningEn
                val shown = if (result != null && hasCloze) card.exampleDe else prompt
                Text(shown, style = daylightSerif(26.sp), color = DaylightColors.Ivory, modifier = Modifier.testTag("flashcards_prompt"))
                Spacer(Modifier.height(12.dp))
                if (hasCloze) Text(card.meaningEn, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = DaylightColors.Ivory.copy(alpha = 0.75f))
                else Text("Welcher Ausdruck passt?", style = DaylightLabel.copy(letterSpacing = 0.sp), color = DaylightColors.Ivory.copy(alpha = 0.75f))
            }
        }
        Spacer(Modifier.height(18.dp))
        if (result == null) {
            if (!revealed) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, DaylightColors.Ivory.copy(alpha = 0.4f), RoundedCornerShape(16.dp)).padding(16.dp)) {
                    BasicTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        singleLine = true,
                        textStyle = daylightSerif(22.sp).copy(color = DaylightColors.Ivory),
                        cursorBrush = SolidColor(DaylightColors.Ember),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank()) check() }),
                        modifier = Modifier.fillMaxWidth().testTag("flashcards_input")
                    )
                    if (typed.isEmpty()) Text(if (hasCloze) "Fehlenden Teil eintippen" else "Ausdruck eintippen", style = DaylightLabel, color = DaylightColors.Ivory.copy(alpha = 0.5f))
                }
                Spacer(Modifier.height(14.dp))
                PillButton("Prüfen", "flashcards_check") { if (typed.isNotBlank()) check() }
                Spacer(Modifier.height(4.dp))
                Text("Antwort zeigen", style = DaylightLabel, color = DaylightColors.Ember, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { revealed = true }.testTag("flashcards_reveal").padding(vertical = 14.dp))
            } else {
                Text(if (hasCloze) card.clozeAnswer!! else card.expression, style = daylightSerif(28.sp), color = DaylightColors.Ivory, modifier = Modifier.testTag("flashcards_answer"))
                Spacer(Modifier.height(6.dp))
                Text(card.exampleDe, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = DaylightColors.Ivory.copy(alpha = 0.75f))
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
                style = daylightSerif(24.sp), color = DaylightColors.Ivory, modifier = Modifier.testTag("flashcards_result")
            )
            Spacer(Modifier.height(6.dp))
            Text(if (hasCloze) card.clozeAnswer!! else card.expression, style = DaylightLabel.copy(fontSize = 16.sp), color = DaylightColors.Ember)
            Spacer(Modifier.height(18.dp))
            PillButton("Weiter", "flashcards_next") { position++ }
        }
        Spacer(Modifier.height(60.dp))
    }
}

@Composable
private fun PillButton(text: String, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp))
            .background(DaylightColors.Ember).clickable(role = Role.Button, onClick = onClick).testTag(tag),
        contentAlignment = Alignment.Center
    ) { Text(text, style = DaylightButtonText, color = DaylightColors.Night) }
}
