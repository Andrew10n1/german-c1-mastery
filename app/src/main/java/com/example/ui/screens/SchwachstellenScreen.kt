package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.SessionExercisePicker
import com.example.domain.errorjournal.WeakSpot
import com.example.domain.errorjournal.WeakSpotGroup
import com.example.domain.errorjournal.WeakSpotQueue
import com.example.domain.errorjournal.WeakSpotRound
import com.example.domain.errorjournal.WeakSpotRoundItem
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DsSpace
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.daylightSerif

/** Number of weak spots a round practises. */
internal const val WEAK_SPOT_ROUND_SIZE = 5

/** One step of a round: the learner's own pair, or a rule-made gap exercise from a real text. */
internal sealed interface WeakSpotStep {
    val spot: WeakSpot
    data class Pair(override val spot: WeakSpot) : WeakSpotStep
    data class Gap(override val spot: WeakSpot, val exercise: ArticleExercise) : WeakSpotStep
}

internal fun weakSpotSteps(items: List<WeakSpotRoundItem>): List<WeakSpotStep> =
    items.flatMap { item ->
        listOfNotNull(WeakSpotStep.Pair(item.spot), item.exercise?.let { WeakSpotStep.Gap(item.spot, it) })
    }

/**
 * "Schwachstellen" (8 Dec 2026): the learner's repeated, recent journal mistakes ranked by [WeakSpotQueue], with a short "Üben"
 * round. A round shows the learner's own wrong/right pair from the Fehler-Journal and, where one of the supplied real [texts] has
 * a sentence containing the form, a rule-made gap exercise from that sentence (no model, no invented German); otherwise the
 * pair is simply repeated. [onMastered] writes through the existing journal API; [onCorrectForm] reports a correct pair pick.
 */
@Composable
fun SchwachstellenScreen(
    groups: List<WeakSpotGroup>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    texts: List<String> = emptyList(),
    picker: SessionExercisePicker? = null,
    onMastered: (key: String) -> Unit = {},
    onCorrectForm: (correctForm: String) -> Unit = {},
) {
    var hidden by rememberSaveable { mutableStateOf(setOf<String>()) }
    var round by remember { mutableStateOf<List<WeakSpotStep>?>(null) }
    val visibleGroups = remember(groups, hidden) {
        groups.map { g -> g.copy(spots = g.spots.filter { it.record.key !in hidden }) }.filter { it.spots.isNotEmpty() }
    }
    LaneHDaylightScreen(
        kicker = "Schwachstellen",
        hero = LaneHHero.JOURNAL,
        title = "Das übst du jetzt.",
        subtitle = "Deine eigenen wiederkehrenden Fehler aus dem Fehler-Journal.",
        onBack = onBack,
        modifier = modifier.testTag("weakspot_screen"),
    ) {
        val current = round
        if (current != null) {
            WeakSpotRoundView(current, onCorrectForm = onCorrectForm, onMastered = { hidden = hidden + it; onMastered(it) }, onClose = { round = null })
        } else if (visibleGroups.isEmpty()) {
            GlassPanel(modifier = Modifier.testTag("weakspot_empty")) {
                Text("Noch keine wiederkehrenden Fehler", style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory)
                Text(
                    "Sobald dir derselbe Fehler mindestens zweimal passiert, erscheint er hier. Es wird nichts erfunden.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaylightColors.Ivory.copy(alpha = 0.92f),
                )
            }
        } else {
            AppButton(
                text = "Üben",
                onClick = {
                    val top = WeakSpotQueue.top(visibleGroups, WEAK_SPOT_ROUND_SIZE)
                    round = weakSpotSteps(WeakSpotRound.build(top, texts, picker))
                },
                tag = "weakspot_start",
            )
            var index = 0
            visibleGroups.forEach { group ->
                Text(group.labelDe.uppercase(), style = MaterialTheme.typography.labelSmall, color = DaylightColors.Cream)
                group.spots.forEach { spot ->
                    val i = index++
                    GlassPanel(modifier = Modifier.testTag("weakspot_card_$i")) {
                        Text(
                            "„${spot.record.wrongForm}“ → „${spot.record.correctForm}“",
                            style = daylightSerif(20.sp), color = DaylightColors.Ivory,
                        )
                        Text(
                            spot.reasonDe,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = DaylightColors.Ivory.copy(alpha = 0.92f),
                            modifier = Modifier.testTag("weakspot_reason_$i"),
                        )
                        AppButton(
                            text = "Gemeistert",
                            onClick = { hidden = hidden + spot.record.key; onMastered(spot.record.key) },
                            style = AppButtonStyle.Tertiary,
                            tag = "weakspot_mastered_$i",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeakSpotRoundView(
    steps: List<WeakSpotStep>,
    onCorrectForm: (String) -> Unit,
    onMastered: (String) -> Unit,
    onClose: () -> Unit,
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable(index) { mutableIntStateOf(-1) }
    var correctCount by rememberSaveable { mutableIntStateOf(0) }
    val haptic = rememberResultHaptics()
    if (steps.isEmpty() || index >= steps.size) {
        GlassPanel(modifier = Modifier.testTag("weakspot_done")) {
            Text(
                if (steps.isEmpty()) "Nichts zu üben." else "Geschafft: $correctCount von ${steps.size} richtig.",
                style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory,
            )
            AppButton(text = "Zurück zur Liste", onClick = onClose, tag = "weakspot_close")
        }
        return
    }
    val step = steps[index]
    val spot = step.spot
    GlassPanel(modifier = Modifier.testTag("weakspot_step")) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text("Schritt ${index + 1} von ${steps.size} · ${spot.reasonDe}", style = MaterialTheme.typography.labelMedium, color = DaylightColors.Cream)
            when (step) {
                is WeakSpotStep.Pair -> {
                    Text("Welche Form ist richtig?", style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory)
                    if (spot.record.exampleContext.isNotBlank()) {
                        Text("Dein Satz: ${spot.record.exampleContext}", style = MaterialTheme.typography.bodySmall, color = DaylightColors.Ivory.copy(alpha = 0.92f))
                    }
                    val options = if (spot.record.key.hashCode() % 2 == 0) listOf(spot.record.wrongForm, spot.record.correctForm)
                    else listOf(spot.record.correctForm, spot.record.wrongForm)
                    options.forEachIndexed { i, option ->
                        val answered = picked >= 0
                        val isRight = option == spot.record.correctForm
                        AppButton(
                            text = when {
                                !answered -> option
                                isRight -> "✓ $option"
                                i == picked -> "✗ $option"
                                else -> option
                            },
                            onClick = {
                                if (!answered) {
                                    picked = i
                                    haptic(if (isRight) ResultHaptic.CONFIRM else ResultHaptic.TICK)
                                    if (isRight) { correctCount++; onCorrectForm(spot.record.correctForm) }
                                }
                            },
                            style = AppButtonStyle.Secondary, enabled = !answered, tag = "weakspot_pair_option_$i",
                        )
                    }
                }
                is WeakSpotStep.Gap -> {
                    val e = step.exercise
                    Text(
                        "Aus einem echten Text, Lücke regelbasiert gebildet (ohne KI):",
                        style = MaterialTheme.typography.bodySmall, color = DaylightColors.Ivory.copy(alpha = 0.92f),
                    )
                    Text(e.gapSentence, style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory, modifier = Modifier.testTag("weakspot_gap_sentence"))
                    e.options.forEachIndexed { i, option ->
                        val answered = picked >= 0
                        AppButton(
                            text = when {
                                !answered -> option
                                i == e.answerIndex -> "✓ $option"
                                i == picked -> "✗ $option"
                                else -> option
                            },
                            onClick = { if (!answered) { picked = i; haptic(if (i == e.answerIndex) ResultHaptic.CONFIRM else ResultHaptic.TICK); if (i == e.answerIndex) correctCount++ } },
                            style = AppButtonStyle.Secondary, enabled = !answered, tag = "weakspot_ex_option_$i",
                        )
                    }
                    if (picked >= 0) Text(e.sentence, style = MaterialTheme.typography.bodySmall, color = DaylightColors.Ivory, modifier = Modifier.testTag("weakspot_gap_solution"))
                }
            }
            if (picked >= 0) {
                AppButton(text = if (index + 1 < steps.size) "Weiter" else "Fertig", onClick = { index++ }, tag = "weakspot_next")
                AppButton(text = "Gemeistert", onClick = { onMastered(spot.record.key) }, style = AppButtonStyle.Tertiary, tag = "weakspot_round_mastered")
            }
        }
    }
}
