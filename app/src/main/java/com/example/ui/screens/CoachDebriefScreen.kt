package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

    Column(modifier = modifier.fillMaxSize().background(DaylightColors.Charcoal)) {
    Box(modifier = Modifier.weight(1f)) {
    DaylightProfilePage {
        DaylightProfileHeader(
            kicker = "Dein Coach",
            title = "Rückblick",
            subtitle = null,
            gradientColors = listOf(DaylightColors.Charcoal, DaylightColors.Charcoal, DaylightColors.Charcoal),
            glowColor = androidx.compose.ui.graphics.Color.Transparent,
            // Andrew's call (3 Dec 2026): wordmark stays, block ~40% shorter.
            titleSize = 48.dp,
            height = 84.dp,
            contentTopPadding = 18.dp
        )

        val ivory = DaylightColors.Ivory
        val best = current.skillScores.maxByOrNull { it.value }

        // The reward moment: one big drawn ring, the best score inside.
        Column(
            modifier = Modifier.fillMaxWidth().testTag("debrief_hero"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            if (best != null) {
                ScoreRing(
                    fraction = best.value.coerceIn(0, 100) / 100f,
                    centerText = "${best.value} %",
                    caption = "Bestwert"
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(PaletteB.PrimaryFill),
                    contentAlignment = Alignment.Center
                ) { Text("✓", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PaletteB.TextPrimary) }
                Text(
                    "Session geschafft",
                    style = com.example.ui.ds.daylightSerif(20.sp, italic = true),
                    color = ivory,
                    maxLines = 1,
                    modifier = Modifier.testTag("debrief_title")
                )
            }
            val elapsed = current.elapsedDurationMinutes
            val planned = current.plannedDurationMinutes
            val stats = buildList {
                // Lane O S3 (3 Dec 2026): "17/20 Min" reads as a score; "17 von 20 Min" is
                // unambiguous - 17 elapsed of 20 planned minutes (binding verified correct).
                if (elapsed != null) add(if (planned != null && planned > 0) "$elapsed von $planned Min" else "$elapsed Min")
                if (stepsDone != null) add(if (stepsTotal != null && stepsTotal > 0) "$stepsDone/$stepsTotal Schritte" else "$stepsDone Schritte")
            }.joinToString(" · ")
            if (stats.isNotEmpty()) {
                Text(
                    stats,
                    style = MaterialTheme.typography.labelMedium,
                    color = ivory.copy(alpha = 0.6f),
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }

        // The coach speaks from one distinct card (Andrew's reference element):
        // sparkle, "Dein Coach", ONE line. Flat ivory veil on charcoal, zero purple.
        DsCard(
            modifier = Modifier.testTag("debrief_coach_card"),
            surfaceColors = listOf(ivory.copy(alpha = 0.05f), ivory.copy(alpha = 0.05f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text("✦", style = MaterialTheme.typography.titleSmall, color = PaletteB.PrimaryFill)
                Text("Dein Coach", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ivory)
            }
            Text(
                current.feedback.strength,
                style = com.example.ui.ds.daylightSerif(18.sp, lineHeightEm = 1.3f),
                color = ivory.copy(alpha = 0.92f)
            )
        }

        // Skill coverage as three drawn arcs - no bars, no header.
        if (current.skillScores.isNotEmpty()) {
            val entries = current.skillScores.entries.sortedByDescending { it.value }
            val top = entries.maxOf { it.value }
            Row(
                modifier = Modifier.fillMaxWidth().testTag("debrief_skill_bars"),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)
            ) {
                entries.forEach { (skill, score) ->
                    SkillArc(
                        fraction = score.coerceIn(0, 100) / 100f,
                        label = "$score %",
                        skillDe = skill.labelDe,
                        highlight = score == top,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Four readings of the session just finished (§3.5). Debrief layout
        // rebuild (3 Dec 2026, Instinct, lane A — user direction via Main: no
        // cut-off text anywhere, one focused item per section, stacked
        // full-width rows instead of two-column chips): the correction is the
        // hero reading in large wrapping serif; the other readings are
        // full-width rows whose text always wraps, never ellipsizes.
        DaylightSectionHeader(title = "FEHLER UND KORREKTUR")
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            ReadingHero(
                number = 1,
                title = "Grammatisch richtig",
                text = current.feedback.correction ?: "Keine Korrektur vermerkt."
            )
            ReadingRow(number = 2, title = "Natürlichkeit", text = current.feedback.pattern)
            ReadingRow(number = 3, title = "Präzision", text = current.feedback.weakness ?: "Kein Schwachpunkt vermerkt.")
            ReadingRow(number = 4, title = "C1-Alternative", text = current.feedback.retention ?: "Nichts zu wiederholen.")
        }

        // The plan: summary line, then a drawn timeline of the next steps.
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
        PlanSteps(plan = current.plan.take(3))

        // Learner can respond (§7.19). Andrew's call (3 Dec 2026): no section
        // header - the actions speak for themselves.
            if (answered && linkedResponse != null) {
                val answerDe = when {
                    linkedResponse.isPlainAccept() -> "Bestätigt: der Plan passt so."
                    linkedResponse.disagreementDe != null -> "Rückmeldung gespeichert: „${linkedResponse.disagreementDe}“"
                    else -> "Anpassung gespeichert: ${linkedResponse.requestedChanges.joinToString(", ")}"
                }
                Text(
                    answerDe,
                    style = MaterialTheme.typography.bodyMedium,
                    // 3 Dec 2026, Instinct (lane A): gold/amber banned everywhere;
                    // accentFor(SUCCESS) maps to Ember, so the confirmation reads violet.
                    color = PaletteB.AccentVioletLight
                )
                DsButton(text = "Antwort ändern", tone = DsButtonTone.Secondary, modifier = Modifier.fillMaxWidth(), onClick = { answered = false })
            } else {
            if (!showAdjust && !showDisagree) {
                DsGlowButton(text = "Ja, klingt gut", onClick = {
                    current = CoachDebriefEngine.applyResponse(current, LearnerResponse(true))
                    answered = true
                    onAccept()
                }, mood = DsMood.PRIMARY)
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
                    // 3 Dec 2026, Instinct (lane A): ghost actions are filled DsButton Secondary
                    // now (owner decision via Main); weights keep them side by side.
                    DsButton(text = "Anpassen", tone = DsButtonTone.Secondary, modifier = Modifier.weight(1f), onClick = { showAdjust = true })
                    DsButton(text = "Feedback", tone = DsButtonTone.Secondary, modifier = Modifier.weight(1f), onClick = { showDisagree = true })
                }
            } else if (showAdjust) {
                val options = listOf("mehr Sprechen", "weniger Grammatik", "mehr Schreiben", "leichteres Hören", "schwerere Inhalte", "kürzere Sessions", "anderes Thema")
                options.forEach { option ->
                    DsButton(
                        text = if (option in chosenChanges) "✓ $option" else "$option",
                        tone = DsButtonTone.Secondary,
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
            .background(DaylightColors.Charcoal)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DaylightColors.Ivory.copy(alpha = 0.12f)))
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 10.dp, bottom = 16.dp),
                contentAlignment = Alignment.Center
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

/** The reward ring: violet sweep on a quiet ivory track, the score in serif inside.
 *  [fraction] is a plain float so a motion pass can animate the sweep in place. */
@Composable
private fun ScoreRing(fraction: Float, centerText: String, caption: String) {
    val track = DaylightColors.Ivory.copy(alpha = 0.10f)
    val sweep = PaletteB.PrimaryFill  // 3 Dec 2026, Instinct (lane A): ember banned, PaletteB violet
    Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(184.dp)) {
            val stroke = 13.dp.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            val style = Stroke(width = stroke, cap = StrokeCap.Round)
            drawArc(track, -90f, 360f, false, topLeft, arcSize, style = style)
            drawArc(sweep, -90f, 360f * fraction, false, topLeft, arcSize, style = style)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerText, style = com.example.ui.ds.daylightSerif(38.sp), color = DaylightColors.Ivory)
            Text(
                caption.uppercase(),
                style = com.example.ui.ds.DaylightLabel,
                color = DaylightColors.Ivory.copy(alpha = 0.55f),
                maxLines = 1
            )
        }
    }
}

/** One skill as a small drawn arc with its score inside and the skill name under. */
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
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(72.dp)) {
                val stroke = 6.dp.toPx()
                val diameter = size.minDimension - stroke
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)
                val style = Stroke(width = stroke, cap = StrokeCap.Round)
                drawArc(track, -90f, 360f, false, topLeft, arcSize, style = style)
                drawArc(fill, -90f, 360f * fraction, false, topLeft, arcSize, style = style)
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = DaylightColors.Ivory,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(DsSpace.xs))
        Text(
            skillDe,
            style = MaterialTheme.typography.bodySmall,
            color = DaylightColors.Ivory.copy(alpha = 0.65f),
            maxLines = 2,
            textAlign = TextAlign.Center
        )
    }
}

/** The focused reading (the correction): glyph + quiet label, then the text in
 *  large wrapping serif — the one element the learner should actually read. */
@Composable
private fun ReadingHero(number: Int, title: String, text: String) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DaylightColors.Ivory.copy(alpha = 0.05f))
            .padding(DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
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
            style = com.example.ui.ds.daylightSerif(17.sp, lineHeightEm = 1.35f),
            color = palette.textPrimary
        )
    }
}

/** One secondary reading as a full-width row: glyph + label, text wraps below. */
@Composable
private fun ReadingRow(number: Int, title: String, text: String) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.xs),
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
            style = MaterialTheme.typography.bodyMedium,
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

/** The next steps as stacked full-width rows: violet node, numbered headline
 *  ("1. <headline>" keeps AiTrainingInteractionTest green), detail wrapped
 *  underneath. No timeline truncation — every step gets its full row. */
@Composable
private fun PlanSteps(plan: List<CoachPlanItem>) {
    if (plan.isEmpty()) return
    val palette = daylightNightPalette(LocalVibePalette.current)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = DsSpace.xs),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        plan.forEachIndexed { index, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(PaletteB.PrimaryFill)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        // 3 Dec 2026, Instinct (lane A): bank plan names may carry their
                        // own enumeration ("2 Ausdrücke ..."); strip it so the row number
                        // reads once (owner decision via Main, 3 Dec 2026).
                        "${index + 1}. " + item.headlineDe.replace(Regex("^\\d+[.)]?\\s+"), ""),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        item.detailDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}
