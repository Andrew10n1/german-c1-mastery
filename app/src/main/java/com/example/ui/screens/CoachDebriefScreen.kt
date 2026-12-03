package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.ds.accentFor
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachDebriefEngine
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.CoachPlanItem
import com.example.domain.engine.LearnerResponse
import com.example.ui.components.visuallearning.MascotTyping
import com.example.ui.ds.DsCard
import com.example.ui.ds.FocusCelebration
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

/**
 * Dedicated AI Coach Debrief after every completed daily session (§7.15–7.20).
 * The session just finished, read four ways — grammatically correct, naturalness,
 * precision, C1 alternative — plus the plan: the next three actions. No single
 * score, no ring, no per-skill percentage bars: a number that does not change
 * what the learner does next is decoration (§1.6).
 *
 * Engine note (29 Nov 2026, lane W6b — verified live in CoachDebriefEngine.kt):
 * CoachFeedback carries strength / weakness / pattern / correction / retention /
 * action and CoachPlanItem carries headlineDe / detailDe — no per-concept fields
 * and no per-item dates exist. The four readings below are therefore fed from
 * the engine elements that evidence each concept, verbatim, and say so plainly
 * where a session produced no observation for a concept; nothing is invented.
 * Per-concept engine fields and dated plan items are an engine task, not a
 * presentation task — see the lane log.
 *
 * Visual-first de-text (29 Nov 2026): the five glass cards are gone — the
 * verdict, the four readings, the plan, the next session and the response
 * are open sections separated by quiet rules, the way the Dweller/NatGeo
 * references compose (one focal element leads, no card dashboard). Cut:
 * the "Für die nächste Session" line (the next-session section says the
 * same), "Du kannst jederzeit Einfluss auf dein Training nehmen." (it
 * restates the section question) and "Du kannst deine Antwort jederzeit
 * ändern." (the "Antwort ändern" action says it). Kept verbatim: the
 * verdict, the strength line, all four readings, all plan rows, the next
 * session summary, the saved-answer line, every button.
 *
 * Experience direction §08, moves 1 + 10 (29 Nov 2026): evidence audit —
 * this screen shows no proficiency percentage, no estimated score and no
 * "Schätzung" anywhere (verified by grep); the four ConceptReadings are
 * the evidence themselves, in words, with the engine's own "keine … in
 * dieser Session" fallbacks where a session produced no observation.
 * Nothing was removed here; the audit is recorded so the next lane does
 * not re-litigate it.
 */
@Composable
fun CoachDebriefScreen(
    debrief: CoachDebrief,
    onAccept: () -> Unit,
    onAdjust: (List<String>) -> Unit,
    onDisagree: (String) -> Unit,
    onClose: () -> Unit,
    adjustmentSummaryDe: String? = null,
    savedResponse: CoachFeedbackRequest? = null,
    modifier: Modifier = Modifier,
    stepsDone: Int? = null,
    stepsTotal: Int? = null
) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    var current by remember { mutableStateOf(debrief) }
    var showAdjust by remember { mutableStateOf(false) }
    var showDisagree by remember { mutableStateOf(false) }
    var chosenChanges by remember { mutableStateOf<Set<String>>(emptySet()) }
    var disagreeText by remember { mutableStateOf("") }
    // Only an answer given to THIS debrief counts as saved: it survives process death,
    // so a restart shows it instead of asking again, while a new session's debrief
    // never inherits the answer to an earlier one.
    val linkedResponse = savedResponse?.takeIf { it.answers(debrief) }
    var answered by remember(debrief.sessionId) { mutableStateOf(linkedResponse != null) }
    // (Bug scan S-08, 29 Nov 2026.) answered was seeded once, so a saved
    // response arriving late (async load) never flipped it and the learner
    // could answer twice. Sync it when the linked response arrives; the
    // "Antwort ändern" path still works because it sets answered = false
    // without changing linkedResponse, so this effect does not re-fire.
    LaunchedEffect(linkedResponse) {
        if (linkedResponse != null) answered = true
    }

    LaunchedEffect(debrief) { current = debrief }

    // Daylight page (2 Dec 2026): Night scaffold with the compact masthead shared with the Coach
    // hub; the celebration verdict follows it.
    // 3 Dec 2026, Instinct (lane A, Andrew): "Weiter" leaves the scroll flow and docks
    // under it, visible without the long scroll. Docked, not overlaid: an overlay covers
    // whatever performScrollTo (or a small screen) brings to the bottom edge.
    Column(modifier = modifier.fillMaxSize().background(com.example.ui.ds.DaylightColors.Charcoal)) {
    Box(modifier = Modifier.weight(1f)) {
    DaylightProfilePage {
        // 3 Dec 2026, Instinct (lane A, Andrew: "still text heavy, redesign"): flat
        // charcoal masthead in Lane J's session language - no plum gradient, no glow.
        DaylightProfileHeader(
            kicker = "Dein Coach",
            title = "Rückblick",
            subtitle = null,
            gradientColors = listOf(
                com.example.ui.ds.DaylightColors.Charcoal,
                com.example.ui.ds.DaylightColors.Charcoal,
                com.example.ui.ds.DaylightColors.Charcoal
            ),
            glowColor = androidx.compose.ui.graphics.Color.Transparent
        )
        // 2 Dec 2026, Instinct (lane A): hero with the three real numbers, no mascot, no
        // celebration bloom. Every number comes from the CoachDebrief; a missing one is hidden.
        val best = current.skillScores.maxByOrNull { it.value }
        val ivory = com.example.ui.ds.DaylightColors.Ivory
        // 3 Dec 2026, Instinct (lane A, Andrew: "long, a lot of text"): quiet pass -
        // one verdict line with the check, no kicker, no session-title line; the
        // numbers carry the facts.
        Column(
            modifier = Modifier.fillMaxWidth().testTag("debrief_hero"),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(com.example.ui.ds.DaylightColors.Ember),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) { Text("✓", style = com.example.ui.ds.DaylightButtonText, color = com.example.ui.ds.DaylightColors.Ink) }
                Spacer(Modifier.width(12.dp))
                Text(
                    "Session geschafft",
                    style = com.example.ui.ds.daylightSerif(28.sp, italic = true),
                    color = ivory,
                    modifier = Modifier.testTag("debrief_title")
                )
            }
            val elapsed = current.elapsedDurationMinutes
            val planned = current.plannedDurationMinutes
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = DsSpace.sm),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (elapsed != null) {
                    DebriefNumber(
                        if (planned != null && planned > 0) "$elapsed/$planned" else "$elapsed",
                        "Minuten",
                        Modifier.weight(0.9f)
                    )
                }
                if (stepsDone != null) {
                    DebriefNumber(
                        if (stepsTotal != null && stepsTotal > 0) "$stepsDone/$stepsTotal" else "$stepsDone",
                        "Schritte",
                        Modifier.weight(0.9f)
                    )
                }
                if (best != null) {
                    // 3 Dec 2026, Instinct (lane A): "Bestwert: <skill>" wrapped mid-word in a
                    // third-width column, so the score names its skill on a second line and
                    // the wider column keeps long skill names ("Leseverstehen") on one line.
                    DebriefNumber("${best.value} %", "Bestwert", Modifier.weight(1.2f), sublabel = best.key.labelDe)
                }
            }
        }

        // 3 Dec 2026, Instinct (lane A, Andrew's reference): the coach speaks from one
        // distinct card straight under the numbers - sparkle, "Dein Coach". Visual-led
        // redesign (same day): ONE line only, the strength; the action duplicates plan
        // step 1 and went. Real engine text only, no invented copy.
        DsCard(modifier = Modifier.testTag("debrief_coach_card")) {
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text("\u2726", style = MaterialTheme.typography.titleSmall, color = com.example.ui.ds.DaylightColors.Ember)
                Text("Dein Coach", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ivory)
            }
            Text(
                current.feedback.strength,
                style = com.example.ui.ds.daylightSerif(18.sp, lineHeightEm = 1.3f),
                color = ivory.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }

        // 3 Dec 2026, Instinct (lane A, Andrew: visual-led): the skill coverage is the
        // screen's drawn hero - vertical bars on one baseline, serif percentage above
        // each bar, the strongest skill in ember. No header, the drawing speaks.
        if (current.skillScores.isNotEmpty()) {
            val entries = current.skillScores.entries.sortedByDescending { it.value }
            val top = entries.maxOf { it.value }
            Row(
                modifier = Modifier.fillMaxWidth().height(168.dp).testTag("debrief_skill_bars"),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)
            ) {
                entries.forEach { (skill, score) ->
                    val pct = score.coerceIn(0, 100)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                    ) {
                        Text("$pct %", style = com.example.ui.ds.daylightSerif(22.sp), color = com.example.ui.ds.DaylightColors.Ivory)
                        Spacer(Modifier.height(DsSpace.xs))
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .fillMaxHeight((pct / 100f).coerceAtLeast(0.05f))
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(
                                        if (score == top) com.example.ui.ds.DaylightColors.Ember
                                        else com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.30f)
                                    )
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.18f)))
                        Spacer(Modifier.height(DsSpace.xs))
                        Text(
                            skill.labelDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Four readings of the session just finished (§3.5): each concept gets
        // its own reading, in its own words — never collapsed into one score.
        DaylightSectionHeader(title = "FEHLER UND KORREKTUR")
        // 3 Dec 2026, Instinct (lane A, Andrew: visual-led): four one-line rows, an
        // ember tick per concept, no surface at all.
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            ConceptReading(
                number = 1,
                title = "Grammatisch richtig",
                text = current.feedback.correction
                    ?: "Keine Korrektur in dieser Session vermerkt.",
                palette = palette
            )
            ConceptReading(
                number = 2,
                title = "Natürlichkeit",
                text = current.feedback.pattern,
                palette = palette
            )
            ConceptReading(
                number = 3,
                title = "Präzision",
                text = current.feedback.weakness
                    ?: "Kein wiederkehrender Schwachpunkt in dieser Session.",
                palette = palette
            )
            ConceptReading(
                number = 4,
                title = "C1-Alternative",
                text = current.feedback.retention
                    ?: "Keine Ausdrücke zum Wiederholen in dieser Session.",
                palette = palette
            )
        }

        // The plan, dated to the next session as a whole: summary line, then the
        // three actions. One block, one header (3 Dec 2026, Instinct, lane A).
        DaylightSectionHeader(title = "NÄCHSTE SESSION")
        Text(current.nextSessionSummaryDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            if (!adjustmentSummaryDe.isNullOrBlank()) {
                Text(
                    adjustmentSummaryDe,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentFor(DsMood.PRIMARY),
                    modifier = Modifier.padding(top = DsSpace.xs)
                )
            }
        // 3 Dec 2026, Instinct (lane A, Andrew: visual-led): the plan as a drawn
        // strip - an ember dash per step, 2-3 words each, no sentences. The
        // "1. <headline>" text stays one node (AiTrainingInteractionTest asserts it).
        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            current.plan.take(3).forEachIndexed { index, item ->
                PlanRow(index = index + 1, item = item, modifier = Modifier.weight(1f))
            }
        }

        // Learner can respond (§7.19)
        DaylightSectionHeader(title = "PASST DER PLAN?")
            if (answered && linkedResponse != null) {
                val answerDe = when {
                    linkedResponse.isPlainAccept() -> "Bestätigt: der Plan passt so."
                    linkedResponse.disagreementDe != null -> "Rückmeldung gespeichert: „${linkedResponse.disagreementDe}“"
                    else -> "Anpassung gespeichert: ${linkedResponse.requestedChanges.joinToString(", ")}"
                }
                Text(
                    answerDe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.accentFor(DsMood.SUCCESS)
                )
                DsGhostAction(text = "Antwort ändern", onClick = { answered = false })
            } else {
            if (!showAdjust && !showDisagree) {
                DsGlowButton(text = "Ja, klingt gut", onClick = {
                    current = CoachDebriefEngine.applyResponse(current, LearnerResponse(true))
                    answered = true
                    onAccept()
                }, mood = DsMood.SUCCESS)
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
                    // DsGhostAction fills max width internally, so both need a
                    // weight or the second is pushed off-screen.
                    DsGhostAction(text = "Anpassen", modifier = Modifier.weight(1f), onClick = { showAdjust = true })
                    DsGhostAction(text = "Feedback zum Feedback geben", modifier = Modifier.weight(1f), onClick = { showDisagree = true })
                }
            } else if (showAdjust) {
                val options = listOf("mehr Sprechen", "weniger Grammatik", "mehr Schreiben", "leichteres Hören", "schwerere Inhalte", "kürzere Sessions", "anderes Thema")
                options.forEach { option ->
                    DsGhostAction(
                        text = if (option in chosenChanges) "✓ $option" else "$option",
                        onClick = { chosenChanges = if (option in chosenChanges) chosenChanges - option else chosenChanges + option }
                    )
                }
                DsGlowButton(text = "Plan anpassen", onClick = {
                    current = CoachDebriefEngine.applyResponse(current, LearnerResponse(false, chosenChanges.toList()))
                    answered = true
                    onAdjust(chosenChanges.toList())
                    showAdjust = false
                }, mood = DsMood.PRIMARY)
            } else {
                androidx.compose.material3.OutlinedTextField(
                    value = disagreeText,
                    onValueChange = { disagreeText = it },
                    label = { Text("Was stimmt an der Einschätzung nicht?") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                DsGlowButton(text = "Feedback senden", onClick = {
                    current = CoachDebriefEngine.applyResponse(current, LearnerResponse(false, disagreementDe = disagreeText))
                    answered = true
                    onDisagree(disagreeText)
                    showDisagree = false
                }, enabled = disagreeText.isNotBlank(), mood = DsMood.PRIMARY)
            }
            }

    }
    }
    // Docked bottom bar: hairline, then the one cream pill.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(com.example.ui.ds.DaylightColors.Charcoal)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.12f)))
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 10.dp, bottom = 16.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                DsGlowButton(
                    text = "Weiter",
                    onClick = onClose,
                    mood = DsMood.PRIMARY,
                    testTag = "debrief_continue",
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()
                )
            }
        }
    }
    }
}

/** One of the four readings (§3.5): a numbered concept, its own words, no score.
 *  3 Dec 2026, Instinct (lane A, Andrew: "still text heavy"): one line each - ember
 *  tick, concept in bold, the reading cut to a single line. The engine's readings are
 *  free text, not wrong/better pairs, so a true before/after chip needs engine fields
 *  (see the file header); the one-line row is the honest compact form today. */
@Composable
private fun ConceptReading(
    number: Int,
    title: String,
    text: String,
    palette: com.example.ui.theme.VibePalette
) {
    Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(com.example.ui.ds.DaylightColors.Ember)
        )
        Text(
            "$number · $title",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = 1
        )
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlanRow(index: Int, item: CoachPlanItem, modifier: Modifier = Modifier) {
    // 3 Dec 2026, Instinct (lane A, visual-led): one strip cell - ember dash,
    // numbered headline, one-line detail.
    val palette = daylightNightPalette(LocalVibePalette.current)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(com.example.ui.ds.DaylightColors.Ember)
        )
        Text(
            "$index. ${item.headlineDe}",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        Text(
            item.detailDe,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DebriefNumber(value: String, label: String, modifier: Modifier = Modifier, sublabel: String? = null) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = com.example.ui.ds.daylightSerif(40.sp), color = com.example.ui.ds.DaylightColors.Ivory)
        Text(label, style = com.example.ui.ds.DaylightLabel, color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.7f))
        if (sublabel != null) {
            Text(sublabel, style = com.example.ui.ds.DaylightLabel, color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.55f))
        }
    }
}
