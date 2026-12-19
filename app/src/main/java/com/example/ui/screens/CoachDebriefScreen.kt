package com.example.ui.screens

import com.example.ui.ds.rememberSonareFill
import com.example.ui.ds.GlassPanel
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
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

/** Debrief evidence and plan suggestions come from the finished session; edits go through the saved-response callbacks. */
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
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f ||
        androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 360
    val editingForm = step == 2 || step == 3 || (step == 1 && editing)
    val leaveForm: () -> Unit = { form = 1; editing = false }
    BackHandler(enabled = editingForm, onBack = leaveForm)
    val planAnchor = remember(debrief.sessionId) { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    EditorialCoachStudio(modifier, chapter, "debrief_back", if (editingForm) leaveForm else onClose,
        depthOnScroll = true, useSoundMark = true,
        fixedSideControl = {
            com.example.ui.ds.AppButton("Zum Plan", { scope.launch { planAnchor.bringIntoView() } },
                style = com.example.ui.ds.AppButtonStyle.Secondary, tag = "debrief_jump_plan", fullWidth = false)
        }) {
        SbeKicker("Dein Coach")
        SbeTitle("Rückblick", size = if (large) 31.sp else 46.sp)
        val ivory = DaylightColors.Ivory
        val best = current.skillScores.maxByOrNull { it.value }

        val paper = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier.fillMaxWidth().clip(paper).background(com.example.ui.ds.Immersive.Glass)
                .progressFolio(PaletteB.AccentVioletLight).border(1.dp, ivory.copy(alpha = .14f), paper)
                .padding(16.dp).testTag("debrief_hero"),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            Text(
                if (current.scoredTaskCount == 0) "Sitzung beendet" else "Sitzung geschafft",
                style = com.example.ui.ds.daylightSerif(22.sp, italic = true),
                color = ivory, modifier = Modifier.testTag("debrief_title").semantics { heading() }
            )
            if (best != null && current.scoredTaskCount != 0) {
                DebriefScore(
                    fraction = best.value.coerceIn(0, 100) / 100f,
                    score = "${best.value} %",
                    caption = "${best.key.labelDe} · bester Fertigkeitswert"
                )
                current.scoredTaskCount?.let { count ->
                    Text(if (count == 1) "Eine bewertete Aufgabe" else "$count bewertete Aufgaben",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            } else if (current.scoredTaskCount == 0) {
                Text("Keine bewertete Aufgabe in diesem Rückblick.", color = palette.textSecondary,
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("debrief_no_scored_tasks"))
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
                    color = ivory.copy(alpha = 0.75f)
                )
            }
        }

        // Without assessed work, the score-free notice above is the whole evidence section.
        if (current.scoredTaskCount != 0) {
            // The coach uses the shared glass panel with one short takeaway.
            GlassPanel(
                modifier = Modifier.testTag("debrief_coach_card")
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
                val width = if (large) 1 else 3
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

            // Keep the full correction, even when it wraps on a narrow device.
            DaylightSectionHeader(title = "FEHLER UND KORREKTUR")
            val readings = listOf(
                Triple(1, "Korrektur", current.feedback.correction ?: "Keine Korrektur vermerkt."),
                Triple(2, "Muster", current.feedback.pattern),
                Triple(3, "Ansatzpunkt", current.feedback.weakness ?: "Kein Schwachpunkt vermerkt."),
                Triple(4, "Wiederholung", current.feedback.retention ?: "Kein Hinweis zur Wiederholung erfasst.")
            )
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                if (large) {
                    readings.forEach { (number, title, text) -> ErrorChip(number, title, text, Modifier.fillMaxWidth()) }
                } else {
                    readings.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            pair.forEach { (number, title, text) ->
                                ErrorChip(number, title, text, Modifier.weight(1f))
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
        val (chosenNext, nextTag) = when {
            resolvedNextLessonTitle != null -> "Als Nächstes: $resolvedNextLessonTitle" to "debrief_next_current"
            currentNextLessonPending && replyHistoryFailed -> "Dein nächster Schritt ist gerade nicht verfügbar." to "debrief_next_unavailable"
            currentNextLessonPending -> "Dein nächster Schritt wird vorbereitet." to "debrief_next_pending"
            else -> null to ""
        }
        if (chosenNext != null) {
            Text(chosenNext, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary,
                modifier = Modifier.testTag(nextTag))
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

        // The room can change depth, but there is always exactly one set of response controls.
        // Do not keep the outgoing form in the semantics or hit-test tree during a transition.
        Column(Modifier.fillMaxWidth().testTag("debrief_response_phase"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (step) {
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

        // The retry stays the primary action when a save fails.
        if (failed != null || writing != null) {
            com.example.ui.ds.ImmersiveButton("Weiter", onClose, "debrief_continue", primary = false)
        } else {
            DsGlowButton("Weiter", onClose, mood = DsMood.PRIMARY, testTag = "debrief_continue")
        }
    }
}

/** A measured answer score, not an overall proficiency grade. */
@Composable
private fun DebriefScore(fraction: Float, score: String, caption: String) {
    val shown = rememberSonareFill(fraction, delayMs = 150, durationMs = 650)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(caption, style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory.copy(alpha = .82f),
            modifier = Modifier.testTag("debrief_score_source"))
        Text(score, style = com.example.ui.ds.daylightSerif(46.sp), color = DaylightColors.Ivory,
            modifier = Modifier.testTag("debrief_score_value"))
        InsightBar(shown)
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

/** One reading with a decorative index mark and a fully wrapping explanation. */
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
            Row(Modifier.fillMaxWidth().drawBehind {
                val x = 3.dp.toPx()
                val y = 10.dp.toPx()
                val rail = PaletteB.AccentVioletLight.copy(alpha = .45f)
                if (index > 0) drawLine(rail, Offset(x, -DsSpace.md.toPx()), Offset(x, y), strokeWidth = 1.dp.toPx())
                if (index < plan.lastIndex) drawLine(rail, Offset(x, y), Offset(x, size.height), strokeWidth = 1.dp.toPx())
            }, horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                Box(Modifier.padding(top = 7.dp).size(6.dp).background(PaletteB.PrimaryFill, CircleShape))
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
        SbeTitle("Rückblick", size = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f) 31.sp else 46.sp)
        val message = when {
            failed -> "Der gespeicherte Rückblick lässt sich gerade nicht öffnen."
            ready -> "Für diese Sitzung ist kein Rückblick gespeichert."
            else -> "Rückblick wird geladen …"
        }
        val shape = RoundedCornerShape(24.dp)
        Column(Modifier.fillMaxWidth().clip(shape).background(com.example.ui.ds.Immersive.Glass)
            .progressFolio(PaletteB.AccentVioletLight).border(1.dp, DaylightColors.Ivory.copy(alpha = .14f), shape)
            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            Text(message, color = DaylightColors.Ivory, modifier = Modifier.testTag("debrief_unavailable")
                .semantics { liveRegion = LiveRegionMode.Polite })
            if (failed) DsGlowButton(text = "Erneut laden", onClick = onReload, mood = DsMood.PRIMARY, testTag = "debrief_reload_responses")
        }
    }
}
