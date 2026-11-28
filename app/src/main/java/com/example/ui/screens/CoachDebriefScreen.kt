package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.C1SkillDomain
import com.example.ui.ds.accentFor
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachDebriefEngine
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.CoachPlanItem
import com.example.domain.engine.LearnerResponse
import com.example.ui.ds.DsCard
import com.example.ui.ds.FocusCelebration
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsProgressRing
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

/**
 * Dedicated AI Coach Debrief after every completed daily session (§7.15–7.20).
 * Shows six evidence-based feedback elements, the visible "Mein Plan für dich",
 * and lets the learner accept, adjust, or disagree — without losing data.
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
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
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

    LaunchedEffect(debrief) { current = debrief }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsSpace.screenX),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        // Quiet Focus-Stage celebration header: one amber bloom + serif verdict
        // instead of the old ring-plus-particle-drift block. Reduced motion
        // keeps the verdict only.
        DsCard {
            Box {
                FocusCelebration(
                    headline = "Du hast Fortschritte gemacht.",
                    modifier = Modifier.matchParentSize(),
                    onFinished = { /* bloom is one-shot; the card remains */ }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DsProgressRing(
                        progress = 1f, size = 64.dp, mood = DsMood.SUCCESS,
                        center = {
                            com.example.ui.components.ThemeIcon(
                                icon = AppIcon.STREAK,
                                size = 28.dp,
                                tint = palette.accentFor(DsMood.SUCCESS)
                            )
                        }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                        Text("SESSION ABGESCHLOSSEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accentFor(DsMood.SUCCESS))
                        Text("Du hast Fortschritte gemacht.", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                            DsPill(text = "${current.durationMinutes} Min", mood = DsMood.SECONDARY, icon = AppIcon.TIMER)
                            DsPill(text = "${current.assessedSkills.size} Bereiche", mood = DsMood.PRIMARY, icon = AppIcon.PROGRESS)
                        }
                    }
                }
            }
        }

        // Six feedback elements, concise
        DsCard {
            DsSectionHeader(title = "DEIN COACH-FEEDBACK")
            FeedbackRow("DEIN STÄRKSTER MOMENT", current.feedback.strength, DsMood.SUCCESS, palette)
            current.feedback.weakness?.let { FeedbackRow("DARAN ARBEITEN WIR", it, DsMood.DANGER, palette) }
            FeedbackRow("MUSTER", current.feedback.pattern, DsMood.PRIMARY, palette)
            current.feedback.correction?.takeIf { it.isNotBlank() }?.let { FeedbackRow("KORREKTUR", it, DsMood.PRIMARY, palette) }
            current.feedback.retention?.takeIf { it.isNotBlank() }?.let { FeedbackRow("ZUM BEHALTEN", it, DsMood.GOLD, palette) }
            FeedbackRow("DEIN NÄCHSTER SCHRITT", current.feedback.action, DsMood.SECONDARY, palette)
        }

        // Visible adaptation plan
        DsCard {
            DsSectionHeader(title = "MEIN PLAN FÜR DICH")
            Text("Auf Basis deiner heutigen Leistung", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            current.plan.forEach { item ->
                PlanRow(item)
            }
        }

        // The emotional payoff (item 3): today's real per-skill numbers, animated
        // in when the debrief opens — progress is felt, not reported.
        if (current.assessedSkills.isNotEmpty()) {
            DsCard {
                DsSectionHeader(title = "HEUTE BEWIESEN")
                DebriefSkillBars(
                    scores = current.skillScores,
                    palette = palette
                )
            }
        }

        // Next session plan
        DsCard {
            DsSectionHeader(title = "NÄCHSTE SESSION")
            Text(current.nextSessionSummaryDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            if (!adjustmentSummaryDe.isNullOrBlank()) {
                Text(
                    adjustmentSummaryDe,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentFor(DsMood.PRIMARY),
                    modifier = Modifier.padding(top = DsSpace.xs)
                )
            }
            if (current.assessedSkills.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    current.assessedSkills.forEach { skill -> DsPill(text = skill.labelDe, mood = DsMood.SECONDARY) }
                }
            }
        }

        // Learner can respond (§7.19)
        DsCard {
            DsSectionHeader(title = "PASST DIESER PLAN FÜR DICH?")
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
                Text(
                    "Du kannst deine Antwort jederzeit ändern.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                DsGhostAction(text = "Antwort ändern", onClick = { answered = false })
            } else {
            Text("Du kannst jederzeit Einfluss auf dein Training nehmen.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            if (!showAdjust && !showDisagree) {
                DsGlowButton(text = "Ja, klingt gut", onClick = {
                    current = CoachDebriefEngine.applyResponse(current, LearnerResponse(true))
                    answered = true
                    onAccept()
                }, mood = DsMood.SUCCESS)
                DsGhostAction(text = "Anpassen", onClick = { showAdjust = true })
                DsGhostAction(text = "Feedback zum Feedback geben", onClick = { showDisagree = true })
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

        DsGlowButton(text = "Zurück zur Heute-Ansicht", onClick = onClose, mood = DsMood.NEUTRAL)
    }
}

@Composable
private fun FeedbackRow(kicker: String, text: String, mood: DsMood, palette: com.example.ui.theme.VibePalette) {
    val icon = when (kicker) {
        "DEIN STÄRKSTER MOMENT" -> AppIcon.STREAK
        "DARAN ARBEITEN WIR" -> AppIcon.ADAPTATION
        "MUSTER" -> AppIcon.REPO
        "KORREKTUR" -> AppIcon.WRITE
        "ZUM BEHALTEN" -> AppIcon.SRS
        else -> AppIcon.TRANSFER
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
        verticalAlignment = Alignment.Top
    ) {
        DsIconChip(icon = icon, mood = mood, size = 34.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(kicker, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accentFor(mood))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        }
    }
}

@Composable
private fun PlanRow(item: CoachPlanItem) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("• ${item.headlineDe}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
        Text(item.detailDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    }
}

/**
 * Item 3: the debrief's emotional payoff — today's real per-skill scores as
 * bars that sweep in from zero (staggered, motion-token durations, tabular
 * numerals). Under reduced motion the bars render at full width immediately.
 */
@Composable
private fun DebriefSkillBars(
    scores: Map<C1SkillDomain, Int>,
    palette: com.example.ui.theme.VibePalette
) {
    val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
    val appeared = remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared.value = true }
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        scores.forEach { (skill, score) ->
            val target = score.coerceIn(0, 100)
            val progress by animateFloatAsState(
                targetValue = if (appeared.value || reducedMotion) target / 100f else 0f,
                animationSpec = tween(
                    durationMillis = com.example.ui.theme.reducedDuration(reducedMotion, com.example.ui.theme.Motion.DRAMATIC_MS),
                    delayMillis = if (reducedMotion) 0 else 120,
                    easing = com.example.ui.theme.Motion.easeReveal
                ),
                label = "skillBar-${skill.name}"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    skill.labelDe,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.width(120.dp),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(palette.visualStyle.tinyRadiusDp.dp))
                        .background(palette.primaryAccent.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(6.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(palette.visualStyle.tinyRadiusDp.dp))
                            .background(palette.primaryAccent)
                    )
                }
                Text(
                    "$target%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.textPrimary
                )
            }
        }
    }
}
