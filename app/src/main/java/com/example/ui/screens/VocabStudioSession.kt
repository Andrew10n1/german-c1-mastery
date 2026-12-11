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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.C1VocabCard
import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardEngine
import com.example.domain.vocabulary.FlashcardReviewRepository
import com.example.domain.vocabulary.FlashcardStore
import com.example.domain.vocabulary.VocabularyFrequencyRanker
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HubAccent
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.delay

/**
 * Second vocabulary session layout (11 Dec 2026): a single centred card, a row of progress
 * segments, and self-rating chips that appear only after the answer is revealed. Same review
 * logic as the classic session (FlashcardReviewRepository, FlashcardEngine, FlashcardSessionLogic).
 */
private val StudioText = PaletteB.TextPrimary
private val StudioSoft = Color.White.copy(alpha = 0.84f)
private val StudioPanel = Color.White.copy(alpha = 0.06f)
private val StudioRim = Immersive.Violet.copy(alpha = 0.35f)
private val StudioAcc = HubAccent.Wortschatz

@Composable
internal fun VocabStudioSession(
    deck: List<Flashcard>,
    ranker: VocabularyFrequencyRanker?,
    byId: Map<String, C1VocabCard>,
    store: FlashcardStore,
    today: Long,
    onRateCard: (C1VocabCard, Int) -> Unit,
    onClose: () -> Unit
) {
    val repo = remember { FlashcardReviewRepository(store, onRateCard) }
    val states = remember { repo.load().toMutableMap() }
    val queue = remember {
        mutableStateListOf<Flashcard>().also {
            it.addAll(FlashcardEngine.buildSession(deck, states, today, rankOf = ranker?.let { r -> { c: Flashcard -> r.rankOfExpression(c.expression) } }))
        }
    }
    val firstGrades = remember { mutableStateMapOf<String, CardGrade>() }
    val requeued = remember { mutableStateMapOf<String, Boolean>() }
    var position by remember { mutableIntStateOf(0) }

    if (queue.isEmpty() || position >= queue.size) {
        Column(
            Modifier.fillMaxSize().padding(24.dp).testTag("vocab_studio_done"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(if (queue.isEmpty()) "Heute ist nichts fällig." else "Fertig.", style = daylightSerif(30.sp), color = StudioText)
            Spacer(Modifier.height(10.dp))
            Text(
                "${firstGrades.size} Karten · ${FlashcardSessionLogic.retentionPercent(firstGrades.values)} % auf Anhieb behalten",
                style = DaylightLabel.copy(letterSpacing = 0.sp), color = StudioSoft
            )
            Spacer(Modifier.height(24.dp))
            ImmersiveButton("Schließen", onClose, "vocab_studio_close", accent = StudioAcc)
        }
        return
    }

    val card = queue[position]
    val hasCloze = card.clozeAnswer != null
    val answer = card.clozeAnswer ?: card.expression
    var typed by remember(position) { mutableStateOf("") }
    var result by remember(position) { mutableStateOf<CardGrade?>(null) }
    var revealed by remember(position) { mutableStateOf(false) }
    val focus = remember { FocusRequester() }

    fun finish(grade: CardGrade) {
        result = grade
        val next = repo.recordReview(card, grade, today, states, byId)
        states[card.id] = next
        if (card.id !in firstGrades) firstGrades[card.id] = grade
        if (grade == CardGrade.MISSED && card.id !in requeued) {
            requeued[card.id] = true
            queue.add(card)
        }
    }

    // A correct typed answer completes the card by itself; a correct answer moves on after a short pause.
    LaunchedEffect(typed, position) {
        if (result == null && !revealed && typed.isNotBlank() && FlashcardEngine.checkAnswer(typed, answer) == CardGrade.KNEW) finish(CardGrade.KNEW)
    }
    LaunchedEffect(result) {
        if (result == CardGrade.KNEW || result == CardGrade.EASY) {
            delay(600)
            position++
        }
    }
    LaunchedEffect(position) { if (hasCloze) runCatching { focus.requestFocus() } }

    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp).testTag("vocab_studio")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${position + 1} / ${queue.size}", style = DaylightLabel.copy(letterSpacing = 0.sp), color = StudioSoft,
                modifier = Modifier.weight(1f).testTag("vocab_studio_count")
            )
            ImmersiveButton("Schließen", onClose, "vocab_studio_close_top", primary = false, accent = StudioAcc)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            queue.indices.forEach { i ->
                val fill = when {
                    i < position -> Immersive.Violet
                    i == position -> Immersive.Violet.copy(alpha = 0.6f)
                    else -> Color.White.copy(alpha = 0.12f)
                }
                Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(fill))
            }
        }
        Spacer(Modifier.height(24.dp))

        Column(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(28.dp)).background(StudioPanel)
                .border(1.dp, StudioRim, RoundedCornerShape(28.dp)).padding(24.dp).testTag("vocab_studio_card"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(card.meaningEn, style = DaylightLabel.copy(letterSpacing = 0.sp), color = StudioSoft, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            if (hasCloze) {
                Text(
                    card.clozeSentence ?: card.exampleDe,
                    style = daylightSerif(22.sp), color = StudioText, textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("vocab_studio_sentence")
                )
                Spacer(Modifier.height(20.dp))
                BasicTextField(
                    value = typed,
                    onValueChange = { if (result == null) typed = it },
                    singleLine = true,
                    textStyle = daylightSerif(22.sp).copy(color = StudioText, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(com.example.ui.screens.AccentText),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank() && result == null) finish(FlashcardEngine.checkAnswer(typed, answer)) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                        .semantics { contentDescription = "Fehlendes Wort eintippen" }.testTag("vocab_studio_input")
                )
                Box(Modifier.width(200.dp).height(2.dp).background(Immersive.Violet))
            } else {
                Text(card.expression, style = daylightSerif(30.sp), color = StudioText, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(card.exampleDe, style = daylightSerif(18.sp), color = StudioSoft, textAlign = TextAlign.Center)
            }
            if (revealed || result != null) {
                Spacer(Modifier.height(20.dp))
                Text(answer, style = daylightSerif(24.sp), color = com.example.ui.screens.AccentText, textAlign = TextAlign.Center, modifier = Modifier.testTag("vocab_studio_answer"))
                if (hasCloze) {
                    Spacer(Modifier.height(8.dp))
                    Text(card.exampleDe, style = DaylightLabel.copy(letterSpacing = 0.sp), color = StudioSoft, textAlign = TextAlign.Center)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        when {
            result != null -> if (result != CardGrade.KNEW && result != CardGrade.EASY) {
                ImmersiveButton("Weiter", { position++ }, "vocab_studio_next", accent = StudioAcc)
            }
            revealed -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelfGrade.values().forEach { g ->
                    val hint = FlashcardSessionLogic.hintFor(g.grade, states[card.id], today)
                    Column(
                        Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(StudioPanel)
                            .border(1.dp, StudioRim, RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button, onClickLabel = FlashcardSessionLogic.gradeDescriptionDe(g, hint)) { finish(g.grade) }
                            .padding(vertical = 10.dp).testTag(g.tag),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(g.labelDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp), color = StudioText)
                        Text(hint, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 11.sp), color = StudioSoft)
                    }
                }
            }
            hasCloze -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ImmersiveButton("Prüfen", { finish(FlashcardEngine.checkAnswer(typed, answer)) }, "vocab_studio_check", accent = StudioAcc)
                ImmersiveButton("Aufdecken", { revealed = true }, "vocab_studio_reveal", primary = false, accent = StudioAcc)
            }
            else -> ImmersiveButton("Antwort zeigen", { revealed = true }, "vocab_studio_reveal", accent = StudioAcc)
        }
    }
}
