package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.errorjournal.FehlerDrill
import com.example.domain.errorjournal.FehlerDrillItem
import com.example.domain.errorjournal.FehlerDrillKind
import com.example.domain.errorjournal.FehlerDrillVerdict
import com.example.domain.errorjournal.MASTERY_CONTEXTS
import com.example.domain.errorjournal.MistakeKind
import com.example.domain.errorjournal.MistakeRecord
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif

internal fun drillKindLabel(kind: FehlerDrillKind): String = when (kind) {
    FehlerDrillKind.OWN_SENTENCE -> "Dein Satz"
    FehlerDrillKind.REAL_SENTENCE -> "Echter Satz"
    FehlerDrillKind.NEW_SENTENCE -> "Neuer Satz"
}

internal fun drillInstruction(item: FehlerDrillItem): String = when (item.kind) {
    FehlerDrillKind.OWN_SENTENCE -> "Schreib deinen Satz richtig."
    FehlerDrillKind.REAL_SENTENCE -> "Setz die richtige Form in die Lücke."
    FehlerDrillKind.NEW_SENTENCE -> "Schreib einen neuen, eigenen Satz mit „${item.record.correctForm}“."
}

internal fun correctionViewOf(record: MistakeRecord): CorrectionView {
    val c = record.correction
    return CorrectionView(
        sentence = c?.sentence.orEmpty(), wrongSpan = record.wrongForm,
        correctSentence = c?.correctSentence.orEmpty(), rightSpan = record.correctForm,
        naturalSentence = c?.naturalSentence.orEmpty(), whyDe = c?.whyDe.orEmpty(),
        kind = c?.kind ?: MistakeKind.ERROR, category = record.category, aiMade = c?.aiMade == true,
    )
}

/**
 * Fehler-Drill (12 Dec 2026): typed practice of the learner's own corrected slips, one context per slip per round
 * ([FehlerDrill]). His sentence, then real sentences, then a new sentence of his own; each distinct context answered
 * correctly counts once, [MASTERY_CONTEXTS] master the slip. A repeat of the slip starts the contexts over.
 * [onProduced] and [onMissed] write through the journal store; the screen keeps no learner data itself.
 */
@Composable
fun FehlerDrillScreen(
    items: List<FehlerDrillItem>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onProduced: (key: String, contextId: String) -> Unit = { _, _ -> },
    onMissed: (key: String) -> Unit = {},
    onOpenWriting: (() -> Unit)? = null,
    openCount: Int = items.size,
) {
    val ac = SkillAccent.Schreiben
    var index by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    var mastered by rememberSaveable { mutableIntStateOf(0) }
    // The step is settled once it was answered right or the slip came back; then "Weiter" shows.
    var settled by rememberSaveable(index) { mutableStateOf(false) }
    val haptic = rememberResultHaptics()
    val body = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
    Box(modifier.fillMaxSize().testTag("fehler_drill")) {
        ImmersiveBackdrop(ac, decor = HeroDecor.Dots) {
            Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                ImmersiveTopBar(
                    "Fehler-Drill", (index + 1).coerceAtMost(items.size.coerceAtLeast(1)), items.size.coerceAtLeast(1), onBack, "fehler_drill",
                    accent = ac, showProgress = items.isNotEmpty() && index < items.size,
                )
                Spacer(Modifier.height(18.dp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when {
                        items.isEmpty() -> {
                            Text("Heute nichts fällig.", style = daylightSerif(32.sp), color = Color.White, modifier = Modifier.testTag("fehler_drill_empty"))
                            Text(
                                if (openCount == 0) "Sobald eine Korrektur deines eigenen Texts einen Fehler findet, übst du ihn hier: erst in deinem Satz, dann in echten Sätzen, dann in einem neuen eigenen Satz."
                                else "$openCount offene Fehler warten auf den nächsten Tag. Jeder Fehler gilt erst als gemeistert, wenn du die richtige Form in $MASTERY_CONTEXTS verschiedenen Sätzen an verschiedenen Tagen geschrieben hast.",
                                style = body, color = Color.White.copy(alpha = 0.85f),
                            )
                            onOpenWriting?.let { AppButton("Text schreiben und korrigieren lassen", it, tag = "fehler_drill_write") }
                        }
                        index >= items.size -> {
                            Text("Runde fertig.", style = daylightSerif(32.sp), color = Color.White, modifier = Modifier.testTag("fehler_drill_done"))
                            Text(
                                "$right von ${items.size} richtig geschrieben." + if (mastered > 0) " $mastered Fehler gemeistert." else "",
                                style = body.copy(fontSize = 17.sp), color = Color.White, modifier = Modifier.testTag("fehler_drill_summary"),
                            )
                            Text(
                                "Die nächsten Sätze kommen an einem anderen Tag: so zählt jede richtige Form als eigener Gebrauch.",
                                style = body, color = Color.White.copy(alpha = 0.8f),
                            )
                            AppButton("Fertig", onBack, tag = "fehler_drill_finish")
                        }
                        else -> androidx.compose.runtime.key(index) {
                            DrillStep(items[index], body) { verdict, contextId, counts ->
                                val item = items[index]
                                if (verdict != FehlerDrillVerdict.NOT_YET) settled = true
                                when (verdict) {
                                    FehlerDrillVerdict.CORRECT -> {
                                        haptic(ResultHaptic.CONFIRM)
                                        if (counts) {
                                            right++
                                            if (item.record.masteryContexts.size + 1 >= MASTERY_CONTEXTS && contextId !in item.record.masteryContexts) mastered++
                                            onProduced(item.record.key, contextId)
                                        }
                                    }
                                    FehlerDrillVerdict.SAME_MISTAKE -> { haptic(ResultHaptic.TICK); onMissed(item.record.key) }
                                    FehlerDrillVerdict.NOT_YET -> haptic(ResultHaptic.TICK)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
                if (settled && index < items.size) {
                    Spacer(Modifier.height(10.dp))
                    AppButton(if (index + 1 < items.size) "Weiter" else "Fertig", { index++ }, tag = "fehler_drill_next")
                }
            }
        }
    }
}

@Composable
private fun DrillStep(item: FehlerDrillItem, body: androidx.compose.ui.text.TextStyle, onVerdict: (FehlerDrillVerdict, String, Boolean) -> Unit) {
    val ac = SkillAccent.Schreiben
    val initial = if (item.kind == FehlerDrillKind.OWN_SENTENCE) item.promptDe else ""
    var answer by rememberSaveable(item.contextId, item.record.key) { mutableStateOf(initial) }
    var verdict by rememberSaveable(item.contextId, item.record.key) { mutableStateOf<FehlerDrillVerdict?>(null) }
    // After a miss the correction is on screen; a right answer copied from it is practice, not a new use.
    var helped by rememberSaveable(item.contextId, item.record.key) { mutableStateOf(false) }
    val settled = verdict == FehlerDrillVerdict.CORRECT || verdict == FehlerDrillVerdict.SAME_MISTAKE
    val record = item.record
    Text(
        (drillKindLabel(item.kind) + " · Kontext ${record.masteryContexts.size + 1} von $MASTERY_CONTEXTS").uppercase(),
        style = DaylightLabel.copy(letterSpacing = 0.6.sp, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
        color = ac.glow, modifier = Modifier.testTag("fehler_drill_kind"),
    )
    Text(drillInstruction(item), style = daylightSerif(26.sp).copy(lineHeight = 32.sp), color = Color.White, modifier = Modifier.testTag("fehler_drill_instruction"))
    when (item.kind) {
        FehlerDrillKind.OWN_SENTENCE -> Text(
            markSpan(item.promptDe, record.wrongForm, SpanStyle(color = Immersive.Bad, textDecoration = TextDecoration.Underline)),
            style = daylightSerif(19.sp).copy(lineHeight = 27.sp), color = Color.White.copy(alpha = 0.8f), modifier = Modifier.testTag("fehler_drill_prompt"),
        )
        FehlerDrillKind.REAL_SENTENCE -> {
            Text(item.promptDe, style = daylightSerif(21.sp).copy(lineHeight = 30.sp), color = Color.White, modifier = Modifier.testTag("fehler_drill_prompt"))
            Text("Echter Satz · ${item.sourceLabel}. Dein Fehler war „${record.wrongForm}“.", style = body.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f))
        }
        FehlerDrillKind.NEW_SENTENCE -> Text(
            "Dein Fehler war „${record.wrongForm}“. Nimm ein Thema aus deinem Alltag: Arbeit, Training, Wochenende.",
            style = body, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("fehler_drill_prompt"),
        )
    }
    BasicTextField(
        value = answer, onValueChange = { if (!settled) { answer = it; if (verdict == FehlerDrillVerdict.NOT_YET) verdict = null } },
        readOnly = settled,
        textStyle = body.copy(color = Color.White, fontSize = 18.sp, lineHeight = 26.sp), cursorBrush = SolidColor(ac.glow),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth().heightIn(min = if (item.kind == FehlerDrillKind.REAL_SENTENCE) 56.dp else 110.dp)
            .clip(RoundedCornerShape(16.dp)).background(Immersive.Ink.copy(alpha = 0.74f)).padding(16.dp)
            .semantics { contentDescription = "Deine Antwort" }.testTag("fehler_drill_input"),
        decorationBox = { inner ->
            Box {
                if (answer.isEmpty()) Text(if (item.kind == FehlerDrillKind.REAL_SENTENCE) "Fehlende Form …" else "Dein Satz …", style = body.copy(fontSize = 18.sp), color = Color.White.copy(alpha = 0.45f))
                inner()
            }
        },
    )
    when (verdict) {
        null -> AppButton(
            "Prüfen",
            {
                val v = FehlerDrill.check(item, answer)
                verdict = v
                if (v == FehlerDrillVerdict.NOT_YET && item.kind == FehlerDrillKind.OWN_SENTENCE) helped = true
                onVerdict(v, FehlerDrill.contextIdFor(item, answer), !helped)
            },
            enabled = answer.isNotBlank(), tag = "fehler_drill_check",
        )
        FehlerDrillVerdict.NOT_YET -> {
            Text(
                when (item.kind) {
                    FehlerDrillKind.OWN_SENTENCE -> "Noch nicht ganz: Vergleiche Wort für Wort mit der Korrektur unten."
                    FehlerDrillKind.REAL_SENTENCE -> "Noch nicht. Gesucht ist eine bestimmte Form, nicht nur ein passendes Wort."
                    FehlerDrillKind.NEW_SENTENCE -> "Noch nicht: Der Satz braucht mindestens ${FehlerDrill.MIN_NEW_SENTENCE_WORDS} Wörter, „${record.correctForm}“ und muss neu sein."
                },
                style = body, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("fehler_drill_not_yet"),
            )
            if (item.kind == FehlerDrillKind.OWN_SENTENCE) WritingCorrectionCard(correctionViewOf(record), "fehler_drill_hint")
        }
        FehlerDrillVerdict.CORRECT -> {
            Text(
                "Richtig. " + when {
                    helped -> "Mit der Korrektur vor Augen zählt das noch nicht. Der Satz kommt wieder."
                    record.masteryContexts.size + 1 >= MASTERY_CONTEXTS -> "Gemeistert: drei verschiedene Sätze."
                    else -> "Das zählt als Kontext ${record.masteryContexts.size + 1} von $MASTERY_CONTEXTS."
                },
                style = body.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold), color = Immersive.Good, modifier = Modifier.testTag("fehler_drill_correct"),
            )
            if (item.kind == FehlerDrillKind.REAL_SENTENCE) Text(item.solutionDe, style = daylightSerif(18.sp), color = Color.White.copy(alpha = 0.85f))
            if (item.kind == FehlerDrillKind.NEW_SENTENCE) Text(
                "Geprüft wird hier nur, ob „${record.correctForm}“ im Satz steht und der alte Fehler nicht. Den Rest des Satzes prüft niemand.",
                style = body.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("fehler_drill_new_note"),
            )
        }
        FehlerDrillVerdict.SAME_MISTAKE -> {
            Text(
                "Derselbe Fehler wie vorher. Die Zählung beginnt neu.",
                style = body.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold), color = Immersive.Bad, modifier = Modifier.testTag("fehler_drill_same_mistake"),
            )
            WritingCorrectionCard(correctionViewOf(record), "fehler_drill_correction")
        }
    }
}
