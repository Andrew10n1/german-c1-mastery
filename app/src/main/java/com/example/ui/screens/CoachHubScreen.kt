package com.example.ui.screens

import com.example.ui.ds.GlassPanel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.ContentAssetPipeline
import com.example.domain.engine.ControllerDecisionEvent
import com.example.domain.engine.LearnerEvidenceEngine
import com.example.domain.engine.SessionPriorityPlanner
import com.example.domain.model.SkillEvidenceSnapshot
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SegmentedPillMenu

/**
 * Coach — a person-shaped reflective surface (directive §3.6), not a dashboard.
 * Four sections: Rückblick, Dein Lernprofil, Lernplan and Gespräch mit deinem Coach.
 * Dominant element: the Rückblick editorial summary — what improved, in words,
 * with one example. Every number on this screen must answer one of three
 * questions (where am I, what changed, what do I do next?) or it is deleted
 * (§1.6). Uses only real evidence; skills without data are named, not zero-filled.
 *
 * 29 Nov 2026 (lane W6b): the Rückblick is now an editorial summary instead of a
 * promo card + strength snippet; the content-library count card is gone (a count
 * of sources answers none of the three questions — the library lives in
 * Entdecken). `contentLibrarySummary` stays in the signature for call-site
 * stability and is intentionally not rendered here.
 */
@Composable
fun CoachHubScreen(
    skillEvidence: List<SkillEvidenceSnapshot> = emptyList(),
    learnerEvidenceReport: LearnerEvidenceEngine.LearnerEvidenceReport? = null,
    contentLibrarySummary: ContentAssetPipeline.ContentAssetLibrarySummary? = null,
    decisionFeed: List<ControllerDecisionEvent> = emptyList(),
    adaptation: PostSessionAdaptationSummary? = null,
    // Lane 4 (29 Nov 2026): the debrief must stay reachable from Coach after a
    // new session starts. postSessionAdaptation is cleared by
    // prepareNewSession()/advanceStintCycle(), but lastCoachDebrief persists
    // (in-memory + DataStore) — so it is the fallback, not a second source.
    lastCoachDebrief: CoachDebrief? = null,
    currentPriorityDe: String = "",
    onOpenDebrief: () -> Unit = {},
    onOpenProgress: () -> Unit = {},
    onOpenAiTraining: () -> Unit = {},
    onOpenPlacement: () -> Unit = {},
    onTalkToCoach: () -> Unit = {},
    onBack: () -> Unit = {},
    completedUnitIds: Set<String> = emptySet(),
    completedStoryIds: Set<String> = emptySet(),
    finishDateEstimate: com.example.domain.engine.FinishDateEstimate = com.example.domain.engine.FinishDateEstimate.InsufficientData,
    onStartMiniPathDay: (com.example.domain.engine.MiniPathDay) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    var section by remember { mutableStateOf(CoachSection.RUECKBLICK) }
    val sections = listOf(
        "Rückblick" to CoachSection.RUECKBLICK,
        "Lernprofil" to CoachSection.PROFIL,
        "Lernplan" to CoachSection.PLAN,
        "Gespräch" to CoachSection.GESPRÄCH
    )
    var showDecisionEvidence by remember { mutableStateOf(false) }
    var showLearnerEvidence by remember { mutableStateOf(false) }

    // 4 Dec 2026 redesign worker 2: indigo skill backdrop, compass-path scene, glass back button.
    com.example.ui.ds.ImmersiveHubFrame(accent = com.example.ui.ds.HubAccent.Coach, modifier = modifier) {
        com.example.ui.ds.ImmersiveHubHeader(
            kicker = "Dein Coach",
            title = "Coach",
            subtitle = "Dein nächster Schritt.",
            scene = com.example.ui.ds.HubSceneKind.Coach,
            accent = com.example.ui.ds.HubAccent.Coach,
            onBack = onBack,
            backTag = "coach_back",
            showScene = false,
        )

        com.example.ui.ds.GlassSegmentedMenu(
            options = sections.map { it.first },
            selectedIndex = sections.indexOfFirst { it.second == section }.coerceAtLeast(0),
            onSelect = { section = sections[it].second },
            tagPrefix = "coach_section"
        )

        when (section) {
            CoachSection.RUECKBLICK -> {
                // Editorial summary of the period: what improved, in words, with
                // one example — the debrief's strongest observed moment. No
                // promo card, no numbers table.
                val debrief = adaptation?.coachDebrief ?: lastCoachDebrief
                val improvements = learnerEvidenceReport?.improvements.orEmpty()
                if (debrief == null && improvements.isEmpty()) {
                    com.example.ui.ds.GlassPanel(modifier = Modifier.testTag("coach_empty_rueckblick"), contentPadding = 0.dp) {
                        // 6 Dec 2026 (worker 3, main's call): the drawn dashed-path scene is out;
                        // the empty state is words and one action (audit D8), nothing decorative.
                        // rc-3: 16dp rhythm so the action never touches the sentence above it.
                        Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                "Noch kein Rückblick",
                                style = com.example.ui.ds.daylightSerif(28.sp),
                                color = androidx.compose.ui.graphics.Color.White
                            )
                            Text(
                                "Dein erster Rückblick kommt nach einer bewerteten Sitzung.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f)
                            )
                            com.example.ui.ds.ImmersiveButton(
                                text = "Mit dem Coach sprechen",
                                onClick = onTalkToCoach,
                                tag = "coach_talk_btn",
                                accent = com.example.ui.ds.HubAccent.Coach
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        Text(
                            "RÜCKBLICK",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = com.example.ui.ds.HubAccent.Coach.glow
                        )
                        // 11 Dec 2026: the first improvement is the editorial lede (serif), the rest is body.
                        improvements.take(2).forEachIndexed { index, improvement ->
                            Text(
                                improvement.answerDe,
                                style = if (index == 0) com.example.ui.ds.daylightSerif(24.sp) else MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                        }
                        debrief?.let {
                            Text(
                                it.feedback.strength,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            com.example.ui.ds.ImmersiveButton(text = "Debrief öffnen", onClick = onOpenDebrief, tag = "coach_open_debrief", primary = false)
                        }
                    }
                }
                com.example.ui.ds.SonareIndexRow(
                    label = "KI-Training öffnen",
                    purpose = "KI-Übungen, Fragen an den Coach, Quiz-Arena",
                    tag = "coach_ai_training_btn",
                    onClick = onOpenAiTraining
                )
                if (decisionFeed.isNotEmpty()) {
                    GlassPanel(
                        onClick = { showDecisionEvidence = !showDecisionEvidence },
                        contentPadding = DsSpace.md
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            DsIconChip(icon = AppIcon.PROGRESS, mood = DsMood.SECONDARY, size = 36.dp)
                            Text(
                                "Warum dein Plan?",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            DsIconChip(
                                icon = if (showDecisionEvidence) AppIcon.CHEVRON_UP else AppIcon.CHEVRON_DOWN,
                                mood = DsMood.NEUTRAL,
                                size = 30.dp
                            )
                        }
                        if (showDecisionEvidence) {
                            decisionFeed.take(3).forEach { event ->
                                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                                    Text(
                                        event.titleDe,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    if (event.detailDe.isNotBlank()) {
                                        Text(
                                            event.detailDe,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            maxLines = 2,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            CoachSection.PROFIL -> {
                CoachSectionBlock(title = "DEIN LERNPROFIL") {
                    // summarize() always returns one row per skill, so an empty list is rare;
                    // a fresh learner is "no assessed skill yet", not nine empty bars.
                    if (skillEvidence.isEmpty() || skillEvidence.none { it.assessmentCount > 0 }) {
                        // First-run state belongs to the screen's identity: icon grammar,
                        // one sentence of orientation, one action — not a bare paragraph.
                        DsStateView(
                            kind = DsStateKind.EMPTY,
                            title = "Dein Profil entsteht",
                            body = "Sobald du Antworten bewertest, zeigt der Coach hier Stärken, Belege und Sicherheit je Fertigkeit.",
                            // 6 Dec 2026 (worker 3): the placeholder radar (six fake 0.3 values) is
                            // removed. An empty state draws no invented chart; the default glyph leads.
                            // Item 5: words plus one action - the placement test produces the first
                            // assessed skills, so it is this empty state's next step (audit D8).
                            // Distinct from coach_placement_btn ("Einstufungstest starten") below
                            // (worker 3 flag, 6 Dec 2026): same target, different words.
                            actionLabel = "Niveau jetzt einschätzen",
                            onAction = onOpenPlacement
                        )
                    } else {
                        // §47.7: what the coach knows → evidence → confidence → what is being trained.
                        // 29 Nov 2026 (experience direction §08, moves 1 + 10): no
                        // proficiency percentage and no percentage bar here. The
                        // score was a synthesised verdict from a handful of
                        // assessments; what the learner sees now is the evidence
                        // itself — how many assessments, when last, and what is
                        // being trained — in words, via evidenceLineDe /
                        // trainingLineDe. The standing labels from the mockup
                        // (Stark / Fortgeschritten / In Entwicklung) are concept
                        // copy and do not exist in the repo, so no label is
                        // invented; the evidence lines carry the standing.
                        skillEvidence.forEach { skill ->
                            val rated = skill.assessmentCount > 0 && skill.latestScorePercent != null
                            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(skill.skill.labelDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    if (!rated) {
                                        Text("noch keine Daten", style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary)
                                    }
                                }
                                Text(
                                    SessionPriorityPlanner.evidenceLineDe(skill),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                val training = SessionPriorityPlanner.trainingLineDe(skill)
                                if (training.isNotEmpty()) {
                                    Text(
                                        training,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                    // 6 Dec 2026 (worker 2): quiet tertiary instead of a ghost outline (reference spec).
                    com.example.ui.ds.AppButton(text = "Fortschritt im Detail öffnen", onClick = onOpenProgress, style = com.example.ui.ds.AppButtonStyle.Tertiary, fullWidth = false)
                }
                // Longitudinal evidence answers (spec 25 Nov 2026): the coach's
                // seven questions, each with the evidence behind the claim.
                learnerEvidenceReport?.let { report ->
                    if (!report.insufficientData) {
                        GlassPanel(
                            onClick = { showLearnerEvidence = !showLearnerEvidence },
                            contentPadding = DsSpace.md
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                DsIconChip(icon = AppIcon.PROGRESS, mood = DsMood.PRIMARY, size = 36.dp)
                                Text(
                                    "Was die Evidenz sagt",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                DsIconChip(
                                    icon = if (showLearnerEvidence) AppIcon.CHEVRON_UP else AppIcon.CHEVRON_DOWN,
                                    mood = DsMood.NEUTRAL,
                                    size = 30.dp
                                )
                            }
                            if (showLearnerEvidence) {
                                if (report.struggles.isNotEmpty()) {
                                    Text("Womit du kämpfst", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    report.struggles.take(2).forEach {
                                        Text("• ${it.answerDe}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                        Text(it.basisDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                    }
                                }
                                report.diagnosis?.let {
                                    Text("Wissenslücke oder Abruf?", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Text(it.answerDe, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                    Text(it.basisDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                                if (report.recurringMistakes.isNotEmpty()) {
                                    Text("Wiederkehrende Fehler", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    report.recurringMistakes.forEach {
                                        Text("• ${it.answerDe}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                        Text(it.basisDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                    }
                                }
                                if (report.improvements.isNotEmpty()) {
                                    Text("Letzte 30 Tage besser geworden", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    report.improvements.take(2).forEach {
                                        Text("• ${it.answerDe}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                    }
                                }
                                report.stopPracticing?.let {
                                    Text("Weniger üben", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Text(it.answerDe, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                    Text(it.basisDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
            CoachSection.PLAN -> {
                // §47.7: transparent adaptive priorities for the next 3 sessions.
                CoachSectionBlock(title = "NÄCHSTE 3 SESSIONS", modifier = Modifier.testTag("next_sessions_card")) {
                    val priorities = com.example.domain.engine.SessionPriorityPlanner.nextThree(
                        evidence = skillEvidence,
                        currentPriorityDe = currentPriorityDe,
                        upcomingTitles = adaptation?.nextStintPreviewTitles.orEmpty()
                    )
                    priorities.forEachIndexed { index, priority ->
                        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                            Text(
                                "${index + 1}. ${priority.titleDe}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                priority.whyDe,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Text("Das sind Prioritäten, keine festen Termine – du kannst den Plan jederzeit anpassen.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                // Later item 1: honest completion estimate (never a C1 promise).
                // 29 Nov 2026 (experience direction §08, moves 1 + 10): this
                // estimate STAYS — it is not a proficiency percentage. It is a
                // tempo-based projection shown only with its stated basis
                // (basisDe), and the insufficient-data branch says so honestly
                // instead of showing a date. If the basis ever stops being
                // shown, this card goes with it.
                CoachSectionBlock(title = "WANN BIST DU FERTIG?", modifier = Modifier.testTag("finish_date_estimate_card")) {
                    when (val estimate = finishDateEstimate) {
                        com.example.domain.engine.FinishDateEstimate.InsufficientData -> {
                            com.example.ui.ds.DaylightEmptyVisual(com.example.ui.ds.EmptyVisualKind.CURVE)
                            Text(
                                "Noch zu wenig Tempo-Daten für eine Schätzung.",
                                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                            )
                        }
                        is com.example.domain.engine.FinishDateEstimate.Estimated -> {
                            Text(
                                "Voraussichtlich fertig am ${com.example.domain.engine.FinishDateEstimator.formatTarget(estimate.targetEpochDay)}.",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = com.example.ui.ds.HubAccent.Coach.glow
                            )
                            Text(estimate.basisDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
                // Feature review #5: short completable workplace-themed paths — they run beside
                // the 3-session plan above, so they are labelled as paths, not as the plan.
                CoachSectionBlock(title = "THEMENPFADE", modifier = Modifier.testTag("themenpfade_card")) {
                    Text(
                        "Fünf-Tage-Pfade zu einem Thema, neben deinem Plan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                com.example.domain.engine.ThemedMiniPathCatalog.paths.forEach { path ->
                    com.example.ui.components.MiniPathCard(
                        path = path,
                        completedUnitIds = completedUnitIds,
                        completedStoryIds = completedStoryIds,
                        onStartDay = onStartMiniPathDay
                    )
                }
            }
            CoachSection.GESPRÄCH -> {
                // §47.7: the coach home shows the current priority with a "Warum das wichtig ist" reason.
                val priority = com.example.domain.engine.SessionPriorityPlanner.currentPriority(
                    evidence = skillEvidence,
                    currentPriorityDe = currentPriorityDe,
                    upcomingTitles = adaptation?.nextStintPreviewTitles.orEmpty()
                )
                CoachSectionBlock(title = "GESPRÄCH MIT DEINEM COACH", modifier = Modifier.testTag("coach_priority_card")) {
                    if (priority != null) {
                        Text("AKTUELLE PRIORITÄT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.HubAccent.Coach.glow)
                        Text(priority.titleDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Text("WARUM DAS WICHTIG IST", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.HubAccent.Coach.glow)
                        Text(priority.whyDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    } else {
                        // 6 Dec 2026 (worker 3, item 5): no priority yet - say so in words; the
                        // conversation action below stays the next step (audit D8).
                        Text(
                            "Sobald der Coach genug über dich weiß, steht hier deine aktuelle Priorität.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    com.example.ui.ds.ImmersiveButton(text = "Mit meinem Coach sprechen", onClick = onTalkToCoach, tag = "coach_talk_lernplan", accent = com.example.ui.ds.HubAccent.Coach)
                }
            }
        }

        // Bug-scan fix E-P1-2 (29 Nov 2026): the placement quiz was registered
        // but reachable from nowhere in the app — this row opens it.
        com.example.ui.ds.SonareIndexRow(
            label = "Einstufungstest starten",
            purpose = "Kurz prüfen, wo du gerade stehst",
            tag = "coach_placement_btn",
            onClick = onOpenPlacement
        )
    }
}

private enum class CoachSection { RUECKBLICK, PROFIL, PLAN, GESPRÄCH }

/**
 * 11 Dec 2026: a Coach section is an editorial block (caps header with hairline rule, then
 * content on the page), not a boxed card. Cards stay for true objects (toggles, priorities).
 */
@Composable
private fun CoachSectionBlock(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        DaylightSectionHeader(title = title)
        content()
    }
}
