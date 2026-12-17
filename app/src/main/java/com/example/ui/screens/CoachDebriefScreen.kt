package com.example.ui.screens

import com.example.ui.ds.sonareGlow
import com.example.ui.ds.sonareSettle
import com.example.ui.ds.rememberSonareFill
import com.example.ui.ds.GlassPanel
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.ds.accentFor
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachDebriefEngine
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.CoachPlanItem
import com.example.domain.engine.LearnerResponse
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsButton
import com.example.ui.ds.PaletteB
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

/**
 * Dedicated AI Coach Debrief after every completed daily session (§7.15–7.20).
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
 * Reward-screen rebuild (3 Dec 2026, Instinct; Andrew: full redesign ownership,
 * "must feel like a premium reward screen, not a list"): charcoal canvas, one big
 * drawn score ring (best skill), the skill coverage as three drawn arcs, the four
 * readings as visual chips with drawn glyphs, the plan as a drawn timeline. Almost
 * no sentences; every drawn fraction is a plain float so a later motion pass can
 * animate the sweeps without restructuring. Asserted strings and test tags are
 * unchanged ("FEHLER UND KORREKTUR", "1. <headline>" plan labels, the response
 * strings; debrief_hero / debrief_title / debrief_coach_card /
 * debrief_skill_bars / debrief_continue).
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
    stepsTotal: Int? = null,
    resolvedNextLessonTitle: String? = null,
    currentNextLessonPending: Boolean = false,
    closeLabel: String = "Zurück"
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

    com.example.ui.ds.ImmersiveHubFrame(accent = com.example.ui.ds.HubAccent.Coach, modifier = modifier) {
        com.example.ui.ds.ImmersiveHubHeader(
            kicker = "Dein Coach",
            title = "Rückblick",
            scene = com.example.ui.ds.HubSceneKind.Coach,
            accent = com.example.ui.ds.HubAccent.Coach,
            onBack = onClose,
            backTag = "debrief_back",
            height = 220,
            // 6 Dec 2026 (worker 3, rc-2 critique): plain header like the Coach hub - no drawn
            // scene behind the title.
            showScene = false
        )

        val ivory = DaylightColors.Ivory
        val best = current.skillScores.maxByOrNull { it.value }

        // The reward moment: the best score large in serif over one flat bar (no ring, spec).
        Column(
            modifier = Modifier.fillMaxWidth().sonareSettle().testTag("debrief_hero"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            if (best != null) {
                if (current.scoredTaskCount == 1) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.testTag("debrief_single_task_result")
                    ) {
                        Text("${best.value} %", style = MaterialTheme.typography.titleMedium, color = ivory)
                        Text(
                            "EINE BEWERTETE AUFGABE",
                            style = MaterialTheme.typography.labelMedium,
                            color = ivory.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    ScoreRing(
                        fraction = best.value.coerceIn(0, 100) / 100f,
                        centerText = "${best.value} %",
                        caption = "Bewertete Antworten"
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text("✓", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), color = PaletteB.AccentVioletLight)
                Text(
                    "Sitzung geschafft",
                    style = com.example.ui.ds.daylightSerif(20.sp, italic = true),
                    color = ivory,
                    modifier = Modifier.testTag("debrief_title")
                )
            }
            val elapsed = current.elapsedDurationMinutes
            val planned = current.plannedDurationMinutes
            val stats = buildList {
                // Lane O S3 (3 Dec 2026): "17/20 Min" reads as a score; "17 von 20 Min" is
                // unambiguous - 17 elapsed of 20 planned minutes (binding verified correct).
                if (elapsed != null) add(when {
                    elapsed == 0 -> "Unter 1 Min."
                    planned != null && planned > 0 -> "$elapsed von $planned Min"
                    else -> "$elapsed Min"
                })
                if (stepsDone != null) add(if (stepsTotal != null && stepsTotal > 0) "$stepsDone/$stepsTotal Schritte" else "$stepsDone Schritte")
            }.joinToString(" · ")
            if (stats.isNotEmpty()) {
                Text(
                    stats,
                    style = MaterialTheme.typography.labelMedium,
                    color = ivory.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // The coach uses the shared glass panel with one short takeaway.
        GlassPanel(
            modifier = Modifier.sonareSettle(delayMs = 320).testTag("debrief_coach_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text("✦", style = MaterialTheme.typography.titleSmall, color = PaletteB.AccentVioletLight)
                Text("Dein Coach", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ivory)
            }
            Text(
                current.feedback.strength,
                style = com.example.ui.ds.daylightSerif(18.sp, lineHeightEm = 1.3f),
                color = ivory.copy(alpha = 0.92f),
                modifier = Modifier.testTag("debrief_coach_takeaway")
            )
        }

        // Skill coverage as flat bars - one per skill, no header.
        if ((current.scoredTaskCount ?: 0) > 1 && current.skillScores.isNotEmpty()) {
            val entries = current.skillScores.entries.sortedByDescending { it.value }
            val top = entries.maxOf { it.value }
            Row(
                modifier = Modifier.fillMaxWidth().testTag("debrief_skill_bars"),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)
            ) {
                entries.forEachIndexed { i, (skill, score) ->
                    SkillArc(
                        fraction = rememberSonareFill(score.coerceIn(0, 100) / 100f, delayMs = 450 + i * 90, durationMs = 600),
                        label = "$score %",
                        skillDe = skill.labelDe,
                        highlight = score == top,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // A single scored answer gets its real takeaway above, not a set of skill readings.
        // Never manufacture a reading merely to fill a slot on this screen.
        if ((current.scoredTaskCount ?: 2) > 1) {
            val readings = listOfNotNull(
                current.feedback.correction?.takeIf { it.isNotBlank() }?.let { Triple(1, "Korrekturhinweis", it) },
                current.feedback.weakness?.takeIf { it.isNotBlank() }?.let { Triple(3, "Übungsschwerpunkt", it) },
                current.feedback.retention?.takeIf { it.isNotBlank() }?.let { Triple(4, "Wiederholen", it) }
            )
            if (readings.isNotEmpty()) {
                DaylightSectionHeader(title = "FEHLER UND KORREKTUR")
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    readings.forEach { (number, title, text) ->
                        ErrorChip(number, title, text, Modifier.fillMaxWidth().sonareSettle(delayMs = 560 + number * 60))
                    }
                }
            }
        }

        // The plan: summary line, then a drawn timeline of the next steps.
        DaylightSectionHeader(title = "NÄCHSTE SESSION")
        val chosenNext = when {
            resolvedNextLessonTitle != null -> "Als Nächstes: $resolvedNextLessonTitle"
            currentNextLessonPending -> "Dein nächster Schritt wird vorbereitet."
            else -> null
        }
        if (chosenNext != null) {
            Text(chosenNext, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        }
        val advice = current.nextSessionSummaryDe.removePrefix("Als Nächstes: ").takeIf { it.isNotBlank() }
        // The controller's earlier preview is advice, not a second next-step promise.
        if (chosenNext == null && advice != null) {
            Text("Coach-Vorschlag: $advice", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        }
        if (linkedResponse != null && !adjustmentSummaryDe.isNullOrBlank() && !linkedResponse.isPlainAccept()) {
            Text(
                adjustmentSummaryDe,
                style = MaterialTheme.typography.bodySmall,
                color = com.example.ui.ds.HubAccent.Coach.glow,
                modifier = Modifier.padding(top = DsSpace.xs)
            )
        }
        if (current.plan.isNotEmpty()) {
            DaylightSectionHeader(title = "COACH-VORSCHLÄGE")
            PlanTimeline(plan = current.plan.take(3))
        }

        // Learner can respond (§7.19). Andrew's call (3 Dec 2026): no section
        // header - the actions speak for themselves.
        // Step change (11 Dec 2026, motion pass): answer, adjust and feedback cross-fade (no travel).
        val step = when {
            answered && linkedResponse != null -> 0
            showAdjust -> 2
            showDisagree -> 3
            else -> 1
        }
        androidx.compose.animation.AnimatedContent(
            targetState = step,
            transitionSpec = { com.example.ui.ds.sonareStepFade() },
            label = "debriefStep"
        ) { s ->
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (s == 0 && linkedResponse != null) {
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
                com.example.ui.ds.ImmersiveButton(text = "Antwort ändern", onClick = { answered = false }, tag = "debrief_change_answer", primary = false)
            } else {
            if (s == 1) {
                DsGlowButton(text = "Ja, klingt gut", onClick = {
                    current = CoachDebriefEngine.applyResponse(current, LearnerResponse(true))
                    answered = true
                    onAccept()
                }, mood = DsMood.SUCCESS)
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
                    // 3 Dec 2026, Instinct (lane A): ghost actions are filled DsButton Secondary
                    // now (owner decision via Main); weights keep them side by side.
                    com.example.ui.ds.ImmersiveButton(text = "Anpassen", onClick = { showAdjust = true }, tag = "debrief_adjust", modifier = Modifier.weight(1f), primary = false)
                    com.example.ui.ds.ImmersiveButton(text = "Feedback", onClick = { showDisagree = true }, tag = "debrief_feedback", modifier = Modifier.weight(1f), primary = false)
                }
            } else if (s == 2) {
                val options = listOf("mehr Sprechen", "weniger Grammatik", "mehr Schreiben", "leichteres Hören", "schwerere Inhalte", "kürzere Sessions", "anderes Thema")
                options.forEach { option ->
                    com.example.ui.ds.GlassChoiceChip(
                        label = if (option in chosenChanges) "✓ $option" else "$option",
                        selected = option in chosenChanges,
                        modifier = Modifier.fillMaxWidth(),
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
                com.example.ui.ds.GlassTextField(
                    value = disagreeText,
                    onValueChange = { disagreeText = it },
                    placeholder = "Was stimmt an der Einschätzung nicht?",
                    maxLines = 4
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

        // Leaving does not accept the recommendation. Keep it available, but secondary
        // while there is still a plan response to make.
        com.example.ui.ds.ImmersiveButton(
            text = closeLabel,
            onClick = onClose,
            tag = "debrief_continue",
            modifier = Modifier.fillMaxWidth(),
            primary = answered && linkedResponse != null,
        )
    }
}

/** The reward figure: the best score in large serif over one flat progress bar.
 *  6 Dec 2026 (worker 3): the drawn ring is gone (reference spec: no rings or arcs;
 *  Fortschritt deleted MiniRing under the same rule). [fraction] stays a plain float. */
@Composable
private fun ScoreRing(fraction: Float, centerText: String, caption: String) {
    val track = DaylightColors.Ivory.copy(alpha = 0.10f)
    val sweep = PaletteB.PrimaryFill  // 3 Dec 2026, Instinct (lane A): ember banned, PaletteB violet
    // Premium redesign (11 Dec 2026): the reward lands. The bar fills from empty over ~1 s and a violet
    // bloom rises behind the score, so finishing a session feels like an arrival, not a table.
    val shown = rememberSonareFill(fraction, delayMs = 250, durationMs = 1000)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.sonareGlow(color = com.example.ui.ds.SonareColor.Accent, alpha = 0.30f, centerX = 0.5f, centerY = 0.30f, radiusFraction = 0.5f)
    ) {
        Text(centerText, style = com.example.ui.ds.daylightSerif(56.sp), color = DaylightColors.Ivory)
        Text(
            caption.uppercase(),
            style = com.example.ui.ds.DaylightLabel,
            color = DaylightColors.Ivory.copy(alpha = 0.72f),
            maxLines = 1
        )
        Spacer(Modifier.height(DsSpace.sm))
        Box(
            Modifier.width(184.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(track)
        ) {
            Box(
                Modifier.fillMaxWidth(shown).fillMaxHeight().background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(sweep, com.example.ui.ds.SonareColor.AccentText))
                )
            )
        }
    }
}

/** One skill as a flat bar: score above, bar in the middle, skill name under.
 *  6 Dec 2026 (worker 3): the drawn arc is gone (reference spec: no rings or arcs). */
@Composable
private fun SkillArc(
    fraction: Float,
    label: String,
    skillDe: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val track = DaylightColors.Ivory.copy(alpha = 0.10f)
    val fill = if (highlight) PaletteB.PrimaryFill else DaylightColors.Ivory.copy(alpha = 0.55f)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = DaylightColors.Ivory,
            maxLines = 1
        )
        Spacer(Modifier.height(DsSpace.xs))
        Box(
            Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(track)
        ) {
            Box(
                Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(fill)
            )
        }
        Spacer(Modifier.height(DsSpace.xs))
        Text(
            skillDe,
            style = MaterialTheme.typography.bodySmall,
            color = DaylightColors.Ivory.copy(alpha = 0.65f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/** One reading as a visual chip: drawn glyph, concept in 1-2 words, one-line text. */
@Composable
private fun ErrorChip(number: Int, title: String, text: String, modifier: Modifier = Modifier) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DaylightColors.Ivory.copy(alpha = 0.05f))
            .padding(DsSpace.sm),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
        ) {
            ChipGlyph(number)
            Text(
                title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    }
}

/** A distinct drawn glyph per concept: circle, diamond, triangle, square. */
@Composable
private fun ChipGlyph(number: Int) {
    val sweep = PaletteB.PrimaryFill  // 3 Dec 2026, Instinct (lane A): ember banned, PaletteB violet
    Canvas(modifier = Modifier.size(10.dp)) {
        when (number) {
            1 -> drawCircle(sweep)
            2 -> {
                val path = Path().apply {
                    moveTo(size.width / 2f, 0f); lineTo(size.width, size.height / 2f)
                    lineTo(size.width / 2f, size.height); lineTo(0f, size.height / 2f); close()
                }
                drawPath(path, sweep)
            }
            3 -> {
                val path = Path().apply {
                    moveTo(size.width / 2f, 0f); lineTo(size.width, size.height)
                    lineTo(0f, size.height); close()
                }
                drawPath(path, sweep)
            }
            else -> drawRect(sweep)
        }
    }
}

/** The next steps as a drawn timeline: violet nodes on one hairline, each with its
 *  numbered label (the "1. <headline>" node keeps AiTrainingInteractionTest green). */
@Composable
private fun PlanTimeline(plan: List<CoachPlanItem>) {
    if (plan.isEmpty()) return
    val palette = daylightNightPalette(LocalVibePalette.current)
    Box(modifier = Modifier.fillMaxWidth().padding(top = DsSpace.xs)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 44.dp)
                .padding(top = 6.dp)
                .height(1.5.dp)
                .background(DaylightColors.Ivory.copy(alpha = 0.14f))
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            plan.forEachIndexed { index, item ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .background(PaletteB.PrimaryFill)
                    )
                    Spacer(Modifier.height(DsSpace.xs))
                    Text(
                        "${index + 1}. ${item.headlineDe}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        item.detailDe,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
