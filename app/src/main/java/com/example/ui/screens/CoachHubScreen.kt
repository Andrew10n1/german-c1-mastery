package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.ContentAssetPipeline
import com.example.domain.engine.ControllerDecisionEvent
import com.example.domain.engine.LearnerEvidenceEngine
import com.example.domain.engine.SessionPriorityPlanner
import com.example.domain.model.SkillEvidenceSnapshot
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SegmentedPillMenu
import com.example.ui.theme.heroArtFor
import com.example.ui.theme.particleDrift

/**
 * Coach — adaptive intelligence center (MASTER-SPEC §47.7). Four sections:
 * Rückblick, Dein Lernprofil, Lernplan and Gespräch mit deinem Coach.
 * Uses only real evidence; skills without data are named, not zero-filled.
 */
@Composable
fun CoachHubScreen(
    skillEvidence: List<SkillEvidenceSnapshot> = emptyList(),
    learnerEvidenceReport: LearnerEvidenceEngine.LearnerEvidenceReport? = null,
    contentLibrarySummary: ContentAssetPipeline.ContentAssetLibrarySummary? = null,
    decisionFeed: List<ControllerDecisionEvent> = emptyList(),
    adaptation: PostSessionAdaptationSummary? = null,
    currentPriorityDe: String = "",
    onOpenDebrief: () -> Unit = {},
    onOpenProgress: () -> Unit = {},
    onOpenAiTraining: () -> Unit = {},
    onTalkToCoach: () -> Unit = {},
    onBack: () -> Unit = {},
    accentStyle: AccentStyle = AccentStyle.DEFAULT,
    completedUnitIds: Set<String> = emptySet(),
    completedStoryIds: Set<String> = emptySet(),
    finishDateEstimate: com.example.domain.engine.FinishDateEstimate = com.example.domain.engine.FinishDateEstimate.InsufficientData,
    onStartMiniPathDay: (com.example.domain.engine.MiniPathDay) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var section by remember { mutableStateOf(CoachSection.RUECKBLICK) }
    val sections = listOf(
        "Rückblick" to CoachSection.RUECKBLICK,
        "Lernprofil" to CoachSection.PROFIL,
        "Lernplan" to CoachSection.PLAN,
        "Gespräch" to CoachSection.GESPRÄCH
    )
    var showDecisionEvidence by remember { mutableStateOf(false) }
    var showSourceDetails by remember { mutableStateOf(false) }
    var showLearnerEvidence by remember { mutableStateOf(false) }

    DsScreen(modifier = modifier) {
        // Redesign 26 Nov 2026 (Instinct): compact header replaces the art hero.
        com.example.ui.ds.DsScreenHeader(
            kicker = "Dein Coach",
            title = "Dein nächster Schritt."
        )

        SegmentedPillMenu(
            options = sections.map { it.first },
            selectedIndex = sections.indexOfFirst { it.second == section }.coerceAtLeast(0),
            onSelect = { section = sections[it].second },
            testTagPrefix = "coach_section"
        )

        when (section) {
            CoachSection.RUECKBLICK -> {
                DsCard(
                    onClick = onOpenAiTraining,
                    modifier = Modifier.testTag("coach_ai_training_btn"),
                    contentPadding = DsSpace.md
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        DsIconChip(icon = AppIcon.ADAPTATION, mood = DsMood.PRIMARY, size = 42.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                            Text("KI-Training", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            Text("Dein Wissen gezielt stärken", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        DsIconChip(icon = AppIcon.PLAY, mood = DsMood.NEUTRAL, size = 32.dp)
                    }
                }
                DsCard {
                    DsSectionHeader(title = "LETZTE SESSION")
                    val debrief = adaptation?.coachDebrief
                    if (debrief != null) {
                        Text(
                            debrief.feedback.strength,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        DsGhostAction(text = "Debrief öffnen", onClick = onOpenDebrief)
                    } else {
                        DsStateView(
                            kind = DsStateKind.EMPTY,
                            title = "Noch kein Rückblick",
                            body = "Dein erster Rückblick erscheint nach einer bewerteten Session. Starte sie unter Heute; bis dahin kannst du dem Coach direkt eine Frage stellen.",
                            actionLabel = "Mit dem Coach sprechen",
                            onAction = onTalkToCoach
                        )
                    }
                }
                if (decisionFeed.isNotEmpty()) {
                    DsCard(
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
                            DsPill(text = "${decisionFeed.size}", mood = DsMood.NEUTRAL)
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
                DsCard {
                    DsSectionHeader(title = "DEIN LERNPROFIL")
                    // summarize() always returns one row per skill, so an empty list is rare;
                    // a fresh learner is "no assessed skill yet", not nine empty bars.
                    if (skillEvidence.isEmpty() || skillEvidence.none { it.assessmentCount > 0 }) {
                        // First-run state belongs to the screen's identity: icon grammar,
                        // one sentence of orientation, one action — not a bare paragraph.
                        DsStateView(
                            kind = DsStateKind.EMPTY,
                            title = "Dein Profil entsteht",
                            body = "Sobald du Antworten bewertest, zeigt der Coach hier Stärken, Belege und Sicherheit je Fertigkeit."
                        )
                    } else {
                        // §47.7: what the coach knows → evidence → confidence → what is being trained.
                        skillEvidence.forEach { skill ->
                            val score = skill.latestScorePercent
                            val rated = skill.assessmentCount > 0 && score != null
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(skill.skill.labelDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    if (rated) {
                                        Text("$score%", style = MaterialTheme.typography.labelMedium,
                                            color = palette.accentFor(DsMood.PRIMARY))
                                    } else {
                                        Text("noch keine Daten", style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary)
                                    }
                                }
                                if (rated) {
                                    DsLinearProgress(
                                        progress = (score ?: 0) / 100f,
                                        mood = if ((score ?: 0) >= 70) DsMood.SUCCESS else DsMood.PRIMARY,
                                        modifier = Modifier.fillMaxWidth()
                                    )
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
                    DsGhostAction(text = "Fortschritt im Detail öffnen", onClick = onOpenProgress)
                }
                // Reusable content library (spec 6.5): validated authentic assets,
                // reused across sessions instead of disposable day content.
                contentLibrarySummary?.let { library ->
                    if (library.readyCount > 0) {
                        DsCard(
                            onClick = { showSourceDetails = !showSourceDetails },
                            contentPadding = DsSpace.md
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                DsIconChip(icon = AppIcon.REPO, mood = DsMood.SECONDARY, size = 36.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                                    Text("Inhaltsbibliothek", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Text(
                                        "${library.readyCount} geprüfte Quellen",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                DsIconChip(
                                    icon = if (showSourceDetails) AppIcon.CHEVRON_UP else AppIcon.CHEVRON_DOWN,
                                    mood = DsMood.NEUTRAL,
                                    size = 30.dp
                                )
                            }
                            if (showSourceDetails) {
                                library.assets.forEach { asset ->
                                    Text(
                                        "${asset.title} · ${asset.sourceName} · ${asset.usageCount}×",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                // Longitudinal evidence answers (spec 25 Nov 2026): the coach's
                // seven questions, each with the evidence behind the claim.
                learnerEvidenceReport?.let { report ->
                    if (!report.insufficientData) {
                        DsCard(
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
                DsCard(modifier = Modifier.testTag("next_sessions_card")) {
                    DsSectionHeader(title = "NÄCHSTE 3 SESSIONS")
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
                DsCard(modifier = Modifier.testTag("finish_date_estimate_card")) {
                    DsSectionHeader(title = "WANN BIST DU FERTIG?")
                    when (val estimate = finishDateEstimate) {
                        com.example.domain.engine.FinishDateEstimate.InsufficientData -> {
                            Text(
                                "Noch zu wenig Tempo-Daten. Sobald du an mehreren Tagen Schritte abgeschlossen hast, erscheint hier eine Schätzung.",
                                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                            )
                        }
                        is com.example.domain.engine.FinishDateEstimate.Estimated -> {
                            Text(
                                "Voraussichtlich am ${com.example.domain.engine.FinishDateEstimator.formatTarget(estimate.targetEpochDay)} mit den aktuellen Einheiten fertig.",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryAccent
                            )
                            Text(estimate.basisDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
                // Feature review #5: short completable workplace-themed paths — they run beside
                // the 3-session plan above, so they are labelled as paths, not as the plan.
                DsCard(modifier = Modifier.testTag("themenpfade_card")) {
                    DsSectionHeader(title = "THEMENPFADE")
                    Text(
                        "Fünf-Tage-Pfade zu einem Thema. Sie laufen neben deinem Plan und ändern seine Prioritäten nicht.",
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
                DsCard(modifier = Modifier.testTag("coach_priority_card")) {
                    DsSectionHeader(title = "GESPRÄCH MIT DEINEM COACH")
                    if (priority != null) {
                        Text("AKTUELLE PRIORITÄT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accentFor(DsMood.PRIMARY))
                        Text(priority.titleDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Text("WARUM DAS WICHTIG IST", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accentFor(DsMood.PRIMARY))
                        Text(priority.whyDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    DsGlowButton(text = "Mit meinem Coach sprechen", onClick = onTalkToCoach, mood = DsMood.PRIMARY)
                }
            }
        }

        DsGhostAction(text = "Zurück zu Heute", onClick = onBack)
    }
}

private enum class CoachSection { RUECKBLICK, PROFIL, PLAN, GESPRÄCH }
