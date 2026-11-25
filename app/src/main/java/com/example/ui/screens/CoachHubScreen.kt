package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.example.domain.model.SkillEvidenceSnapshot
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.LocalVibePalette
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

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsSpace.screenX),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        DsHeroCard(mood = DsMood.PRIMARY, topArt = heroArtFor(accentStyle),
            modifier = Modifier.particleDrift(color = palette.goldAccent, count = 12, seed = 77)) {
            Text("DEIN COACH", style = MaterialTheme.typography.labelSmall, color = palette.accentFor(DsMood.PRIMARY))
            Text("Deine Entwicklung. Deine nächsten Schritte.", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
        }

        // Icon-first section tabs (§47.2: less text, more glyphs).
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
        ) {
            sections.forEach { (label, target) ->
                val icon = when (target) {
                    CoachSection.RUECKBLICK -> com.example.ui.icons.AppIcon.REPO
                    CoachSection.PROFIL -> com.example.ui.icons.AppIcon.PROGRESS
                    CoachSection.PLAN -> com.example.ui.icons.AppIcon.COMMANDER
                    CoachSection.GESPRÄCH -> com.example.ui.icons.AppIcon.CONVERSATION
                }
                Box(modifier = Modifier.weight(1f).clickable { section = target }) {
                    DsPill(
                        text = label,
                        icon = icon,
                        mood = if (section == target) DsMood.PRIMARY else DsMood.NEUTRAL,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        when (section) {
            CoachSection.RUECKBLICK -> {
                DsCard {
                    DsSectionHeader(title = "KI-TRAINING")
                    Text(
                        "Übungen zu deinen Fehlern und direkte Antworten vom Coach.",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                    DsGlowButton(text = "KI-Training öffnen", onClick = onOpenAiTraining, mood = DsMood.PRIMARY)
                }
                DsCard {
                    DsSectionHeader(title = "RÜCKBLICK")
                    val debrief = adaptation?.coachDebrief
                    if (debrief != null) {
                        Text("Letzte Session", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                        Text(debrief.feedback.strength, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        debrief.feedback.weakness?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary) }
                        DsGhostAction(text = "Debrief öffnen", onClick = onOpenDebrief)
                    } else {
                        Text("Noch keine bewertete Session. Dein erster Debrief erscheint hier, sobald der Coach Evidenz hat.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
                if (decisionFeed.isNotEmpty()) {
                    DsCard {
                        DsSectionHeader(title = "WARUM DAS SO ENTSCHIEDEN WURDE")
                        decisionFeed.take(3).forEach { event ->
                            Text("• ${event.titleDe}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            if (event.detailDe.isNotBlank()) Text(event.detailDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }
            CoachSection.PROFIL -> {
                DsCard {
                    DsSectionHeader(title = "DEIN LERNPROFIL")
                    if (skillEvidence.isEmpty()) {
                        Text("Noch keine belastbaren Daten. Profil und Einschätzungen entstehen aus bewerteten Antworten.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    } else {
                        skillEvidence.forEach { skill ->
                            val score = skill.latestScorePercent
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(skill.skill.labelDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    score?.let {
                                        Text("$it%", style = MaterialTheme.typography.labelMedium,
                                            color = palette.accentFor(DsMood.PRIMARY))
                                    }
                                }
                                DsLinearProgress(
                                    progress = (score ?: 0) / 100f,
                                    mood = if ((score ?: 0) >= 70) DsMood.SUCCESS else DsMood.PRIMARY,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    DsGhostAction(text = "Fortschritt im Detail öffnen", onClick = onOpenProgress)
                }
                // Reusable content library (spec 6.5): validated authentic assets,
                // reused across sessions instead of disposable day content.
                contentLibrarySummary?.let { library ->
                    if (library.readyCount > 0) {
                        DsCard {
                            DsSectionHeader(title = "INHALTSBIBLIOTHEK")
                            Text(
                                "${library.readyCount} geprüfte ${if (library.readyCount == 1) "Quelle" else "Quellen"} werden in mehreren Sitzungen wiederverwendet.",
                                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                            )
                            library.assets.forEach { asset ->
                                Text(
                                    "• ${asset.title} — ${asset.sourceName} [${asset.origin.labelDe}] (Qualität ${asset.qualityScore}, ${asset.usageCount}× genutzt)",
                                    style = MaterialTheme.typography.bodySmall, color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
                // Longitudinal evidence answers (spec 25 Nov 2026): the coach's
                // seven questions, each with the evidence behind the claim.
                learnerEvidenceReport?.let { report ->
                    if (!report.insufficientData) {
                        DsCard {
                            DsSectionHeader(title = "WAS DIE EVIDENZ SAGT")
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
            CoachSection.PLAN -> {
                DsCard {
                    DsSectionHeader(title = "DEIN LERMPLAN")
                    val titles = adaptation?.nextStintPreviewTitles.orEmpty()
                    if (titles.isEmpty()) {
                        Text("Der Plan entsteht aus deinen letzten Ergebnissen. Starte eine Session, um Prioritäten zu sehen.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    } else {
                        titles.take(3).forEachIndexed { index, title ->
                            Text("${index + 1}. $title", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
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
                // Feature review #5: short completable workplace-themed paths.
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
                DsCard {
                    DsSectionHeader(title = "GESPRÄCH MIT DEINEM COACH")
                    if (currentPriorityDe.isNotBlank()) {
                        Text("AKTUELLE PRIORITÄT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accentFor(DsMood.PRIMARY))
                        Text(currentPriorityDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    }
                    DsGlowButton(text = "Mit meinem Coach sprechen", onClick = onTalkToCoach, mood = DsMood.PRIMARY)
                }
            }
        }

        DsGhostAction(text = "Zurück zu Heute", onClick = onBack)
    }
}

private enum class CoachSection { RUECKBLICK, PROFIL, PLAN, GESPRÄCH }
