package com.example.ui.screens

import com.example.ui.ds.sonareGlow
import com.example.ui.ds.sonareSettle
import com.example.ui.ds.rememberSonareFill
import com.example.ui.ds.GlassPanel
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.ds.accentFor
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachFeedbackPolicy
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.CoachPlanItem
import com.example.ui.CoachResponseWriteState
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.PaletteB
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.launch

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
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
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
    replyHistoryReady: Boolean = true,
    replyHistoryFailed: Boolean = false,
    onReloadResponses: () -> Unit = {},
    writeState: CoachResponseWriteState = CoachResponseWriteState.Idle,
    onRetryResponse: () -> Unit = {}
) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    val current = debrief
    val linkedResponse = savedResponse?.takeIf { it.answers(debrief) }
    val writing = (writeState as? CoachResponseWriteState.Saving)?.request?.takeIf { it.answers(debrief) }
    val failed = (writeState as? CoachResponseWriteState.Failed)?.request?.takeIf { it.answers(debrief) }
    var editing by rememberSaveable(debrief.sessionId) { mutableStateOf(false) }
    var form by rememberSaveable(debrief.sessionId) { mutableStateOf(1) }
    var chosenChanges by rememberSaveable(debrief.sessionId) { mutableStateOf(arrayListOf<String>()) }
    var disagreeText by rememberSaveable(debrief.sessionId) { mutableStateOf("") }
    LaunchedEffect(linkedResponse) {
        if (linkedResponse != null) {
            editing = false
            form = 1
        }
    }

    val step = when {
        replyHistoryFailed -> 8
        !replyHistoryReady -> 4
        debrief.sessionId.isBlank() -> 5
        writing != null -> 6
        failed != null && !editing -> 7
        linkedResponse != null && !editing -> 0
        else -> form
    }
    val chapter = when (step) { 0 -> .92f; 2 -> .61f; 3 -> .75f; 6 -> .82f; 7 -> .51f; else -> .34f }
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
    val move = com.example.ui.ds.LocalSonareReveal.current && !com.example.ui.theme.renderAnimationsStatic
    val planAnchor = remember(debrief.sessionId) { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    EditorialCoachStudio(modifier, chapter, "debrief_back", onClose, depthOnScroll = true, useSoundMark = true,
        fixedSideControl = {
            com.example.ui.ds.AppButton("Zum Plan", { scope.launch { planAnchor.bringIntoView() } },
                style = com.example.ui.ds.AppButtonStyle.Secondary, tag = "debrief_jump_plan", fullWidth = false)
        }) {
        SbeKicker("Dein Coach")
        SbeTitle("Rückblick", size = if (large) 36.sp else 46.sp)
        val ivory = DaylightColors.Ivory
        val best = current.skillScores.maxByOrNull { it.value }

        // The reward moment: the best score large in serif over one flat bar (no ring, spec).
        Column(
            modifier = Modifier.fillMaxWidth().sonareSettle().testTag("debrief_hero"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            if (best != null && current.scoredTaskCount != 0) {
                ScoreRing(
                    fraction = best.value.coerceIn(0, 100) / 100f,
                    centerText = "${best.value} %",
                    caption = if (current.scoredTaskCount == 1) "Eine bewertete Aufgabe" else "Bewertete Antworten"
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text("✓", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), color = PaletteB.AccentVioletLight)
                Text(
                    if (current.scoredTaskCount == 0) "Sitzung beendet" else "Sitzung geschafft",
                    style = com.example.ui.ds.daylightSerif(20.sp, italic = true),
                    color = ivory,
                    modifier = Modifier.testTag("debrief_title")
                )
            }
            if (current.scoredTaskCount == 0) {
                Text("Keine bewertete Aufgabe in diesem Rückblick.", color = palette.textSecondary,
                    style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("debrief_no_scored_tasks"))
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
                if (stepsDone != null) add(if (stepsTotal != null && stepsTotal > 0) "$stepsDone von $stepsTotal Schritten bearbeitet" else "$stepsDone Schritte bearbeitet")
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

        // Without assessed work, the score-free notice above is the whole evidence section.
        if (current.scoredTaskCount != 0) {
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
                )
            }

            // Skill coverage as flat bars - one per skill, no header.
            if ((current.scoredTaskCount ?: 0) > 1 && current.skillScores.isNotEmpty()) {
                val entries = current.skillScores.entries.sortedByDescending { it.value }
                val top = entries.maxOf { it.value }
                val width = if (large) 2 else 3
                Column(Modifier.fillMaxWidth().testTag("debrief_skill_bars"), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    entries.chunked(width).forEachIndexed { row, set ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            set.forEachIndexed { i, (skill, score) ->
                                SkillArc(
                                    fraction = rememberSonareFill(score.coerceIn(0, 100) / 100f,
                                        delayMs = 450 + (row * width + i) * 90, durationMs = 600),
                                    label = "$score %", skillDe = skill.labelDe, highlight = score == top,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Four readings of the session just finished (§3.5): visual chips, each with
            // a drawn glyph, the concept in 1-2 words, the reading cut to one line.
            DaylightSectionHeader(title = "FEHLER UND KORREKTUR")
            val readings = listOf(
                Triple(1, "Korrektur", current.feedback.correction ?: "Keine Korrektur vermerkt."),
                Triple(2, "Muster", current.feedback.pattern),
                Triple(3, "Ansatzpunkt", current.feedback.weakness ?: "Kein Schwachpunkt vermerkt."),
                Triple(4, "Wiederholung", current.feedback.retention ?: "Nichts zu wiederholen.")
            )
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                if (large) {
                    readings.forEach { (number, title, text) -> ErrorChip(number, title, text, Modifier.fillMaxWidth()) }
                } else {
                    readings.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            pair.forEach { (number, title, text) ->
                                ErrorChip(number, title, text, Modifier.weight(1f).sonareSettle(delayMs = 560 + number * 60))
                            }
                        }
                    }
                }
            }
        }

        // The plan: summary line, then a drawn timeline of the next steps.
        Box(Modifier.bringIntoViewRequester(planAnchor).testTag("debrief_plan_anchor")) {
            DaylightSectionHeader(title = "NÄCHSTE SESSION")
        }
        val chosenNext = when {
            resolvedNextLessonTitle != null -> "Als Nächstes: $resolvedNextLessonTitle"
            currentNextLessonPending -> "Dein nächster Schritt wird vorbereitet."
            else -> null
        }
        if (chosenNext != null) {
            Text(chosenNext, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary,
                modifier = Modifier.testTag(if (resolvedNextLessonTitle != null) "debrief_next_current" else "debrief_next_pending"))
        }
        val advice = current.nextSessionSummaryDe.removePrefix("Als Nächstes: ").takeIf { it.isNotBlank() }
        // The controller's earlier preview is advice, not a second next-step promise.
        if (chosenNext == null && advice != null) {
            Text("Coach-Vorschlag: $advice", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary,
                modifier = Modifier.testTag("debrief_next_advice"))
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
            PlanTimeline(plan = current.plan)
        }

        fun editResponse() {
            chosenChanges = ArrayList(failed?.requestedChanges ?: linkedResponse?.requestedChanges.orEmpty())
            disagreeText = failed?.disagreementDe ?: linkedResponse?.disagreementDe.orEmpty()
            form = when {
                failed == null -> 1
                chosenChanges.isNotEmpty() -> 2
                disagreeText.isNotBlank() -> 3
                else -> 1
            }
            editing = true
        }

        androidx.compose.animation.AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (move) com.example.ui.ds.sonareStepFade()
                else androidx.compose.animation.ContentTransform(androidx.compose.animation.EnterTransition.None, androidx.compose.animation.ExitTransition.None)
            },
            label = "debriefStep"
        ) { page ->
            Column(Modifier.fillMaxWidth().testTag("debrief_response_phase"), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                when (page) {
                    0 -> if (linkedResponse != null) {
                        val answer = when {
                            linkedResponse.isPlainAccept() -> "Bestätigt: der Plan passt so."
                            linkedResponse.disagreementDe != null -> "Notiz auf diesem Gerät gespeichert: „${linkedResponse.disagreementDe}“"
                            else -> "Anpassung gespeichert: ${linkedResponse.requestedChanges.joinToString(", ")}"
                        }
                        Text(answer, style = MaterialTheme.typography.bodyMedium,
                            color = palette.accentFor(DsMood.SUCCESS), modifier = Modifier.testTag("debrief_response_saved")
                                .semantics { liveRegion = LiveRegionMode.Polite })
                        com.example.ui.ds.ImmersiveButton("Antwort ändern", ::editResponse, "debrief_change_answer", primary = false)
                    }
                    1 -> {
                        DsGlowButton(text = "Ja, klingt gut", onClick = { editing = false; onAccept() }, mood = DsMood.SUCCESS,
                            testTag = "debrief_accept")
                        val adjust: @Composable (Modifier) -> Unit = { mod ->
                            com.example.ui.ds.ImmersiveButton("Anpassen", { form = 2; editing = true }, "debrief_adjust", modifier = mod, primary = false)
                        }
                        val note: @Composable (Modifier) -> Unit = { mod ->
                            com.example.ui.ds.ImmersiveButton("Feedback", { form = 3; editing = true }, "debrief_feedback", modifier = mod, primary = false)
                        }
                        if (large) { adjust(Modifier.fillMaxWidth()); note(Modifier.fillMaxWidth()) }
                        else Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)) { adjust(Modifier.weight(1f)); note(Modifier.weight(1f)) }
                    }
                    2 -> {
                        CoachFeedbackPolicy.offeredChanges.forEach { option ->
                            com.example.ui.ds.GlassChoiceChip(
                                label = option, selected = option in chosenChanges, modifier = Modifier.fillMaxWidth(),
                                onClick = { chosenChanges = ArrayList(if (option in chosenChanges) chosenChanges - option else chosenChanges + option) }
                            )
                        }
                        DsGlowButton(text = "Plan anpassen", onClick = { editing = false; onAdjust(chosenChanges.toList()) },
                            enabled = chosenChanges.isNotEmpty(), mood = DsMood.PRIMARY, testTag = "debrief_save_adjustments")
                        com.example.ui.ds.ImmersiveButton("Zur Auswahl", { form = 1 }, "debrief_answer_choices", primary = false)
                    }
                    3 -> {
                        Text("Die Notiz bleibt auf diesem Gerät. Planänderungen wählst du unter Anpassen.",
                            color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                        com.example.ui.ds.GlassTextField(value = disagreeText, onValueChange = { disagreeText = it },
                            placeholder = "Was stimmt an der Einschätzung nicht?", maxLines = 4)
                        DsGlowButton(text = "Notiz speichern", onClick = { editing = false; onDisagree(disagreeText.trim()) },
                            enabled = disagreeText.isNotBlank(), mood = DsMood.PRIMARY, testTag = "debrief_save_note")
                        com.example.ui.ds.ImmersiveButton("Zur Auswahl", { form = 1 }, "debrief_answer_choices", primary = false)
                    }
                    4 -> Text("Gespeicherte Antworten werden geladen …", color = palette.textSecondary)
                    5 -> Text("Dieser ältere Rückblick lässt sich nur ansehen.", color = palette.textSecondary)
                    6 -> Text("Antwort wird auf diesem Gerät gespeichert …", color = palette.textSecondary,
                        modifier = Modifier.testTag("debrief_response_saving").semantics { liveRegion = LiveRegionMode.Polite })
                    8 -> GlassPanel {
                        Text("Gespeicherte Antworten lassen sich gerade nicht öffnen.", color = palette.textPrimary)
                        DsGlowButton(text = "Antworten erneut laden", onClick = onReloadResponses,
                            mood = DsMood.PRIMARY, testTag = "debrief_reload_responses")
                    }
                    7 -> GlassPanel {
                        Text("Die Antwort wurde nicht gespeichert.", color = palette.textPrimary,
                            modifier = Modifier.testTag("debrief_response_error").semantics { liveRegion = LiveRegionMode.Polite })
                        DsGlowButton(text = "Erneut speichern", onClick = onRetryResponse, mood = DsMood.PRIMARY, testTag = "debrief_response_retry")
                        com.example.ui.ds.ImmersiveButton("Antwort bearbeiten", ::editResponse, "debrief_response_edit_failed", primary = false)
                    }
                }
            }
        }

        // The retry stays the primary action when a save fails.
        if (failed != null || writing != null) {
            com.example.ui.ds.ImmersiveButton("Weiter", onClose, "debrief_continue", primary = false)
        } else {
            DsGlowButton("Weiter", onClose, mood = DsMood.PRIMARY, testTag = "debrief_continue")
        }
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
                color = palette.textPrimary,
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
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
    val palette = daylightNightPalette(LocalVibePalette.current)
    Column(Modifier.fillMaxWidth().testTag("debrief_plan_timeline"), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        plan.forEachIndexed { index, item ->
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                Box(Modifier.padding(top = 9.dp).size(5.dp).background(PaletteB.PrimaryFill, CircleShape))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    Text("${index + 1}. ${item.headlineDe}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text(item.detailDe, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }
        }
    }
}

@Composable
fun CoachDebriefUnavailable(ready: Boolean, failed: Boolean, onReload: () -> Unit, onClose: () -> Unit) {
    EditorialCoachStudio(Modifier, .25f, "debrief_back", onClose, useSoundMark = true) {
        SbeKicker("Dein Coach")
        SbeTitle("Rückblick")
        val message = when {
            failed -> "Der gespeicherte Rückblick lässt sich gerade nicht öffnen."
            ready -> "Für diese Sitzung ist kein Rückblick gespeichert."
            else -> "Rückblick wird geladen …"
        }
        Text(message, color = DaylightColors.Ivory, modifier = Modifier.testTag("debrief_unavailable"))
        if (failed) DsGlowButton(text = "Erneut laden", onClick = onReload, mood = DsMood.PRIMARY, testTag = "debrief_reload_responses")
    }
}
