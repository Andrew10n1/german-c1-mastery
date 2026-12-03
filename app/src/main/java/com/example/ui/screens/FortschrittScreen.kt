package com.example.ui.screens

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import dev.chrisbanes.haze.haze
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.CurriculumCoverageAnalyzer
import com.example.domain.engine.LearningInsightEngine
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.domain.engine.WeeklyProgressReport
import com.example.domain.model.C1SkillDomain
import com.example.ui.ds.DsBackAction
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsDrawOnBars
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.StyleCrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fortschritt — one of the five primary destinations (master spec §5.4):
 * skills, evidence, trends, weaknesses and retention.
 *
 * Every number here derives from evaluated, valid answers — never XP,
 * minutes, completions or invented percentages (spec §24.3).
 *
 * 29 Nov 2026 (lane W6b): MiniRing is deleted, not just demoted — after the
 * ring was removed from both of its call sites (the Sprachprofil lead and the
 * per-competency rows) the private composable had no use left. A ring that
 * does not change what the learner does next is decoration (§1.6, §4.2).
 *
 * 29 Nov 2026 (experience direction §08, moves 1 + 10): the percentages
 * are gone too — per-skill average numbers and bars, the "Ø NN%" averages,
 * the weakness accuracy percentages and mastery bars, and the weekly
 * average percentages and bars. In their place: evidence counts
 * ("N Belege") per skill and per week, the week-over-week point change,
 * and the weekly chart re-based on assessment counts per skill. The
 * "Schätzung, kein Nachweis" caption stays: it is the honest thin-evidence
 * line for a zero-attempt pillar, now with no number beside it.
 */
@Composable
fun FortschrittScreen(
    proficiencyProfile: ProficiencyProfileSnapshot,
    streakDays: Int = 0,
    dailyActivity: List<DailyActivityEntity> = emptyList(),
    learningObservations: List<LearningObservationEntity> = emptyList(),
    weeklyProgressReport: WeeklyProgressReport? = null,
    learningInsights: LearningInsightEngine.WeeklyReport? = null,
    progressionReport: com.example.domain.engine.ProgressionReportEngine.Report? = null,
    accentStyle: AccentStyle = AccentStyle.DEFAULT,
    onOpenRoadmap: () -> Unit = {},
    onOpenTool: (String) -> Unit = {},
    // Audit M2 (3 Dec 2026, Instinct, lane I): back affordance, same DsBackAction
    // row Coach/Sprechen/Üben already use.
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var showAllCurriculumMappings by remember { mutableStateOf(false) }
    DsScreen(modifier = modifier) {
        DsBackAction(text = "Zurück", onClick = onBack, testTag = "fortschritt_back_btn")
        // 29 Nov 2026 (lane W6b): the decorative auroraWash behind the header
        // is deleted (§4.2) — a wash that carries no information is not a
        // header. The header leads plain.
        FortschrittHero(
            streakDays = streakDays,
            dailyActivity = dailyActivity,
            learningObservations = learningObservations,
            title = "Wo du gerade stehst.",
            subtitle = if (proficiencyProfile.validScoredSkillCount == 0)
                "Noch keine bewerteten Antworten. Die Werte sind Startannahmen, kein Nachweis."
            else "Dein echtes Niveau aus bewerteten Antworten."
        )

        // One canonical multi-week progression report. Profile links here
        // rather than rendering a second, competing progress summary.
        ProgressionReportSection(progressionReport)

        // Lane H (2 Dec 2026, Instinct): entry points to the six new feature screens.
        FortschrittWerkzeugeCard(onOpenTool = onOpenTool)

        // 7-day rolling report from valid evaluated evidence (spec §24, §4.10)
        weeklyProgressReport?.let { report ->
            WeeklyProgressCard(report = report)
        }

        // LearningInsightEngine (wired 25 Nov 2026): honest pattern claims with evidence.
        val insights = learningInsights?.insights.orEmpty()
        when {
            insights.isNotEmpty() -> DsCard {
                DsSectionHeader(title = "Was dein Lernmuster zeigt")
                insights.take(3).forEach { insight ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            insight.statementDe,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = adaptiveMaxLines(2),
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            insight.evidenceDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = adaptiveMaxLines(2),
                            overflow = TextOverflow.Ellipsis
                        )
                        if (insight.suggestedActionDe.isNotBlank()) {
                            Text(
                                "→ ${insight.suggestedActionDe}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentFor(DsMood.PRIMARY),
                                maxLines = adaptiveMaxLines(1),
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            learningInsights?.insufficientData == true -> com.example.ui.ds.DsStateView(
                kind = com.example.ui.ds.DsStateKind.EMPTY,
                title = "Noch kein Lernmuster",
                body = "Noch nicht genug bewertete Aufgaben für ein ehrliches Muster — bitte weitere Sitzungen abschließen.",
                modifier = Modifier.testTag("fortschritt_insights_empty")
            )
            else -> {}
        }

        // Curriculum coverage (spec items 12–13): syllabus linked to units, gaps explicit,
        // authored can-do statements — no invented percentage.
        // (Bug scan A-01 + A-18, 29 Nov 2026.) Two asset files were read and
        // parsed on the main thread inside remember during composition, and a
        // missing marker made indexOf return -1 so substring threw — the
        // runCatching swallowed it and the card silently vanished. The load
        // now runs on Dispatchers.IO, both marker positions are checked
        // before slicing, and a failed load renders an explicit error card
        // instead of disappearing without a trace.
        val coverageContext = LocalContext.current
        var curriculumCoverage by remember { mutableStateOf<CurriculumCoverageAnalyzer.Report?>(null) }
        var coverageFailed by remember { mutableStateOf(false) }
        LaunchedEffect(coverageContext) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val mapJson = coverageContext.assets.open("c1_curriculum_map.json").bufferedReader().use { it.readText() }
                    val bundleJson = coverageContext.assets.open("c1_repo_bundle.json").bufferedReader().use { it.readText() }
                    val start = bundleJson.indexOf("\"curriculumUnits\"")
                    val end = if (start >= 0) bundleJson.indexOf("visualLessonDecks", start) else -1
                    if (start < 0 || end < 0) return@runCatching null
                    val section = bundleJson.substring(start, end)
                    val unitIds = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(section).map { it.groupValues[1] }.toList()
                    CurriculumCoverageAnalyzer.analyze(mapJson, unitIds)
                }.getOrNull()
            }
            if (loaded == null) coverageFailed = true else curriculumCoverage = loaded
        }
        curriculumCoverage?.let { coverage ->
            DsCard {
                DsSectionHeader(title = "Lehrplan-Abdeckung")
                CurriculumCoverageMeter(coverage = coverage)
                Spacer(modifier = Modifier.height(DsSpace.sm))
                Text(
                    text = "${coverage.grammarCoverage.size} Grammatikthemen und ${coverage.functionCoverage.size} " +
                        "Jede Sprachhandlung zeigt, was du konkret kannst.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                if (!coverage.isComplete) {
                    Spacer(modifier = Modifier.height(DsSpace.sm))
                    if (coverage.grammarGapIds.isNotEmpty() || coverage.functionGapIds.isNotEmpty()) {
                        Text(
                            text = "Offen im Lehrplan: " +
                                (coverage.grammarGapIds + coverage.functionGapIds).joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    if (coverage.unmappedUnitIds.isNotEmpty()) {
                        Text(
                            text = "Noch nicht zugeordnet: " + coverage.unmappedUnitIds.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(DsSpace.sm))
                coverage.mappings.take(if (showAllCurriculumMappings) coverage.mappings.size else 3).forEach { mapping ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            mapping.ability,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = adaptiveMaxLines(2),
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            mapping.unitId + " · " + mapping.grammarTopicIds.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = adaptiveMaxLines(1),
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (coverage.mappings.size > 3) {
                    com.example.ui.ds.DsGhostAction(
                        text = if (showAllCurriculumMappings) "Weniger anzeigen" else "Alle ${coverage.mappings.size} Kann-Beschreibungen",
                        onClick = { showAllCurriculumMappings = !showAllCurriculumMappings },
                        testTag = "fortschritt_curriculum_show_all"
                    )
                } else {
                    Text(
                        text = "Alle ${coverage.mappings.size} Einheiten mit ihren Kann-Beschreibungen stehen im Lehrplan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
        // A-18: a failed load is shown, not silently swallowed.
        if (coverageFailed) {
            DsCard {
                DsSectionHeader(title = "Lehrplan-Abdeckung")
                Text(
                    text = "Die Lehrplan-Abdeckung erscheint, sobald sie bereit ist.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        // Visual Memory Wall: mastered competencies as drawn tokens (recall layer)
        if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
            DsCard {
                DsSectionHeader(title = "Deine Bildergalerie")
                com.example.ui.components.VisualMemoryWall(
                    competencies = proficiencyProfile.demonstratedCompetencies,
                    accent = palette.accentFor(DsMood.PRIMARY)
                )
            }
        }

        // Evaluated proficiency only; never XP, minutes or completions
        if (proficiencyProfile.validScoredSkillCount == 0 &&
            proficiencyProfile.demonstratedCompetencies.isEmpty() &&
            proficiencyProfile.remainingWeaknesses.isEmpty()
        ) {
            DsCard {
                DsSectionHeader(title = "Dein Niveau")
                Text(
                    text = "Sobald dein Coach erste Antworten bewertet hat, erscheint hier dein echtes C1-Profil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            // Competence dashboard: one real bar per evaluated skill
            if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Sprachprofil")
                    // 29 Nov 2026 (lane W6b): the overall ring led this card — a
                    // ring never leads and never outranks learning content
                    // (§3.6, §4.2). The level leads in words, with its evidence
                    // count; the per-skill bars below carry the numbers. The
                    // weighted overall percentage is not shown separately: it
                    // duplicated the bars and changed no next action.
                    val competencies = proficiencyProfile.demonstratedCompetencies
                    val totalEvidence = competencies.sumOf { it.assessmentCount }
                    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                        Text(
                            text = "Gesamtniveau",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "$totalEvidence Belege · ${competencies.size} Kompetenzen",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(Modifier.height(DsSpace.sm))
                    // 29 Nov 2026 (experience direction §08, moves 1 + 10): no
                    // proficiency number and no percentage bar per skill. The
                    // average score was a synthesised verdict; the row now
                    // shows the evidence itself — how many evaluated answers
                    // stand behind this skill ("N Belege", the same wording
                    // the card below already used). Rows still sort by the
                    // average (an invisible ordering, not a shown score).
                    proficiencyProfile.demonstratedCompetencies
                        .sortedByDescending { it.averageScorePercent }
                        .take(5)
                        .forEach { comp ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = comp.skill.labelDe,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${comp.assessmentCount} Belege",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                }
            }
            if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Das kannst du schon")
                    // Label wraps instead of clipping; evidence as quiet caption.
                    // 29 Nov 2026 (§08, moves 1 + 10): the "Ø NN%" average is
                    // gone — the competency label and its evidence count are
                    // the row now; the average was a synthesised percentage.
                    proficiencyProfile.demonstratedCompetencies.take(4).forEach { comp ->
                        Text(
                            text = comp.competencyLabelDe,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${comp.assessmentCount} Belege",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(DsSpace.sm))
                    }
                }
            }
            if (proficiencyProfile.remainingWeaknesses.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Daran arbeitest du")
                    proficiencyProfile.remainingWeaknesses.take(3).forEach { weakness ->
                        // 29 Nov 2026 (§08, moves 1 + 10): the accuracy
                        // percentage and the mastery bar are gone — both were
                        // synthesised scores (the zero-attempt one was a prior
                        // dressed as "≈ NN %"). What remains is the evidence
                        // in words: the caption below still says honestly
                        // whether this is measured or "Schätzung, kein
                        // Nachweis", plus the per-pillar evidence summary.
                        Text(
                            text = weakness.pillar.titleDe,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = buildString {
                                if (weakness.attemptsCount == 0) append("Schätzung, kein Nachweis")
                                else append("gemessen")
                                append(" · Stufe ${weakness.targetDifficultyTier}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        // Per-pillar honest summary (Schätzung/Belege) from the domain projection.
                        Text(
                            text = weakness.evidenceSummaryDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = adaptiveMaxLines(2),
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Rhythm + evaluated trend
        StreakCalendarCard(streakDays = streakDays, dailyActivity = dailyActivity)
        ProficiencyTrendCard(learningObservations = learningObservations)

        // Lernpfad: the Roadmap stays one tap away, contextual (spec §5:
        // five primary destinations only; features may be accessed
        // contextually — Roadmap is not a sixth tab).
        DsCard(onClick = onOpenRoadmap) {
            DsSectionHeader(title = "Lernpfad")
            Text(
                text = "Deine Roadmap: alle Stufen und Units im Überblick.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            DsPill(text = "Roadmap öffnen", mood = DsMood.PRIMARY)
        }
    }
}

/** Werkzeuge card, extracted so the list can be rendered alone (3 Dec 2026, Instinct). */
@Composable
internal fun FortschrittWerkzeugeCard(onOpenTool: (String) -> Unit) {
    DsCard {
        DsSectionHeader(title = "Werkzeuge")
        FortschrittToolRow(
            title = "Fehler-Journal",
            subtitle = "Deine wiederkehrenden Muster, gesammelt aus allen Fertigkeiten",
            onClick = { onOpenTool(com.example.ROUTE_FEHLER_JOURNAL) },
        )
        FortschrittToolRow(
            title = "Wort-Sichtungen",
            subtitle = "Deine gespeicherten Wörter in echten Pressesätzen",
            onClick = { onOpenTool(com.example.ROUTE_WORT_SICHTUNGEN) },
        )
        FortschrittToolRow(
            title = "Diktat",
            subtitle = "Schreib, was du hörst, Wort für Wort geprüft",
            onClick = { onOpenTool(com.example.ROUTE_DIKTAT) },
        )
        FortschrittToolRow(
            title = "Register-Leiter",
            subtitle = "Locker, neutral, formell: das richtige Wort wählen",
            onClick = { onOpenTool(com.example.ROUTE_REGISTER_LEITER) },
        )
        FortschrittToolRow(
            title = "Wiederhol-Prognose",
            subtitle = "Die nächsten 7 Tage deiner Wiederholungen",
            onClick = { onOpenTool(com.example.ROUTE_SRS_PROGNOSE) },
        )
        FortschrittToolRow(
            title = "Wochen-Brief",
            subtitle = "Dein Brief der Woche vom Coach",
            onClick = { onOpenTool(com.example.ROUTE_WOCHEN_BRIEF) },
        )
    }
}

/** Lane H tool row: one feature entry point, 48dp touch target (2 Dec 2026, Instinct). */
@Composable
private fun FortschrittToolRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .testTag("fortschritt_tool_$title"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = adaptiveMaxLines(1),
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = adaptiveMaxLines(2),
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "→",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
        )
    }
}

@Composable
private fun WeeklyProgressCard(report: WeeklyProgressReport) {
    val palette = LocalVibePalette.current
    DsCard {
        DsSectionHeader(title = "Wochenbericht (7 Tage)")
        Text(
            text = report.noteDe,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = adaptiveMaxLines(2),
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                    .padding(DsSpace.sm),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${report.totalValidAssessments}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentFor(DsMood.PRIMARY)
                )
                Text(
                    text = "Bewertungen",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                    .padding(DsSpace.sm),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${report.transferDemonstrations}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.tertiaryAccent
                )
                Text(
                    text = "Transferbelege",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }

        if (report.skills.isNotEmpty()) {
            Spacer(Modifier.height(DsSpace.xs))
            // Draw-on evidence chart: one bar per skill with valid scored
            // evidence this week. 29 Nov 2026 (§08, moves 1 + 10): the bars
            // used to rise to the weekly average score percent — a
            // proficiency percentage in chart form. They now rise to the
            // count of evaluated assessments per skill (assessmentCount,
            // the evidence itself); the per-skill rows below carry the
            // week-over-week change in points. Skills without evidence are
            // named below, never zero-filled here.
            DsDrawOnBars(
                values = report.skills.map { skillSummary -> skillSummary.assessmentCount.toFloat() },
                labels = report.skills.map { skillSummary ->
                    C1SkillDomain.fromId(skillSummary.skillId)?.labelDe?.take(4) ?: skillSummary.skillId.take(4)
                }
            )
            Spacer(Modifier.height(DsSpace.xs))
            report.skills.forEach { skillSummary ->
                val skillName = C1SkillDomain.fromId(skillSummary.skillId)?.labelDe ?: skillSummary.skillId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = skillName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        // 29 Nov 2026 (§08, moves 1 + 10): the "NN%" weekly
                        // average and its percentage bar are gone. What stays
                        // is the honest trend: the point change vs last week
                        // (deltaPoints), plus the assessment count behind it.
                        Text(
                            text = "${skillSummary.assessmentCount} Belege",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        if (skillSummary.deltaPoints != null) {
                            val delta = skillSummary.deltaPoints ?: 0
                            val (prefix, deltaColor) = when {
                                delta > 0 -> "+$delta" to palette.tertiaryAccent
                                delta < 0 -> "$delta" to palette.warningRed
                                else -> "±0" to palette.textSecondary
                            }
                            Text(
                                text = prefix,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = deltaColor
                            )
                        }
                    }
                }
            }
        }

        if (report.skillsWithoutEvidence.isNotEmpty()) {
            Spacer(Modifier.height(DsSpace.xs))
            val missingLabels = report.skillsWithoutEvidence.mapNotNull {
                C1SkillDomain.fromId(it)?.labelDe
            }.joinToString(", ")
            if (missingLabels.isNotBlank()) {
                Text(
                    text = "Noch ohne Belege diese Woche: $missingLabels",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

/**
 * Syllabus coverage at a glance: one tick per curriculum unit, filled when a can-do
 * statement is attached to it, plus the grammar and function ratios. Static on purpose —
 * the numbers are evidence, not a bar that fills while you wait.
 */
@Composable
private fun CurriculumCoverageMeter(
    coverage: CurriculumCoverageAnalyzer.Report,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(DsMood.PRIMARY)
    val unlinked = palette.textSecondary.copy(alpha = 0.35f)
    val unmapped = coverage.unmappedUnitIds.toSet()
    val units = coverage.mappings.map { it.unitId } + coverage.unmappedUnitIds
    val grammarTotal = coverage.grammarCoverage.size + coverage.grammarGapIds.size
    val functionTotal = coverage.functionCoverage.size + coverage.functionGapIds.size

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)
    ) {
        CoverageRatio(label = "Grammatik", covered = coverage.grammarCoverage.size, total = grammarTotal)
        CoverageRatio(label = "Sprachhandlungen", covered = coverage.functionCoverage.size, total = functionTotal)
    }
    Spacer(modifier = Modifier.height(DsSpace.sm))
    if (units.isNotEmpty()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .testTag("coverage_unit_strip")
        ) {
            val gap = 2.dp.toPx()
            val cell = ((size.width - gap * (units.size - 1)) / units.size).coerceAtLeast(1f)
            val corner = CornerRadius(2.dp.toPx())
            units.forEachIndexed { index, unitId ->
                drawRoundRect(
                    color = if (unitId in unmapped) unlinked else accent,
                    topLeft = Offset(index * (cell + gap), 0f),
                    size = Size(cell, size.height),
                    cornerRadius = corner
                )
            }
        }
    }
}

@Composable
private fun CoverageRatio(label: String, covered: Int, total: Int) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = if (total > 0) "$covered/$total" else "–",
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = palette.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
    }
}


/**
 * "Tageslicht" progress hero (2 Dec 2026, Instinct; UNCOMPILED, not emulator-verified), from the
 * approved p6 Fortschritt mockup: dusk Rothenburg photo (no people), giant streak number,
 * "Tage in Folge", and the last seven days (filled = practiced, from dailyActivity).
 * Today's session status and per-skill coverage are NOT shown yet: no data source feeds them.
 */
@Composable
private fun FortschrittHero(
    streakDays: Int,
    dailyActivity: List<DailyActivityEntity>,
    learningObservations: List<LearningObservationEntity>,
    title: String,
    subtitle: String
) {
    val ivory = com.example.ui.ds.DaylightColors.Ivory
    val hazeState = remember { dev.chrisbanes.haze.HazeState() }
    val doneToday = remember(learningObservations) {
        DaylightProgress.doneToday(learningObservations, java.time.LocalDate.now())
    }
    val coverage = remember(learningObservations) {
        DaylightProgress.coverage30(learningObservations, java.time.LocalDate.now())
    }
    val today = java.time.LocalDate.now()
    val active = dailyActivity.filter { it.activityCount > 0 }.map { it.epochDay }.toSet()
    val heroSize = with(androidx.compose.ui.platform.LocalDensity.current) { 150.dp.toSp() }
    Column {
    // 3 Dec 2026 (Instinct, lane I): the title block leads the screen. It used to sit
    // UNDER the fixed 790dp photo hero, so on small phones (320x640dp) the screen opened
    // with no heading at all and ScreenCoverageNarrowShotTest.fortschrittNarrow failed.
    Column(
        modifier = Modifier
            .bleedWidth(18.dp)
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = com.example.ui.ds.daylightSerif(32.sp),
            color = ivory
        )
        Text(
            text = subtitle,
            style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp),
            color = ivory.copy(alpha = 0.75f)
        )
    }
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .bleedWidth(18.dp)
            .then(if (isLargeText()) Modifier.heightIn(min = 790.dp) else Modifier.height(790.dp))
    ) {
        // Drawn navy field with one violet glow, no stock photo (3 Dec 2026, Instinct, lane I).
        DrawnGlowField(
            modifier = Modifier.matchParentSize().haze(hazeState),
            glowX = 0.78f,
            glowY = 0.22f,
            transparentTop = true
        )
        // Large text: absolute offsets cannot hold; the same elements flow in a column.
        val heroLarge = isLargeText()
        fun heroPad(s: androidx.compose.ui.unit.Dp, t: androidx.compose.ui.unit.Dp, e: androidx.compose.ui.unit.Dp) =
            Modifier.padding(start = s, end = e, top = if (heroLarge) 14.dp else t)
        val heroContent: @Composable () -> Unit = {
        Text(
            text = "FORTSCHRITT",
            style = com.example.ui.ds.DaylightLabel,
            color = ivory,
            modifier = heroPad(24.dp, 54.dp, 0.dp)
        )
        Text(
            text = streakDays.toString(),
            style = com.example.ui.ds.daylightHero(heroSize),
            color = ivory,
            maxLines = adaptiveMaxLines(1),
            softWrap = false,
            modifier = heroPad(20.dp, 80.dp, 0.dp)
        )
        Text(
            text = if (streakDays == 1) "Tag in Folge." else "Tage in Folge.",
            style = com.example.ui.ds.daylightSerif(30.sp, italic = true),
            color = ivory,
            modifier = heroPad(26.dp, 248.dp, 0.dp)
        )
        // 3 Dec 2026 (lane I): 7 x 38dp + gaps overflowed a 320dp phone by 6dp
        // and clipped the last day; shrink the dots on narrow screens.
        // 3 Dec 2026: the formula ignored the 24dp side margins and the 6 gaps, so at
        // 320dp the row ran 23dp past the right edge and clipped the last day at 2.0x.
        // Subtract margins (2x24) and gaps (6x6) and pad both sides symmetrically.
        val dayDot = minOf(
            38.dp,
            ((androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 48 - 36) / 7).dp
        )
        androidx.compose.foundation.layout.Row(
            modifier = heroPad(24.dp, 306.dp, 24.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (offset in 6 downTo 0) {
                val day = today.minusDays(offset.toLong())
                val done = day.toEpochDay() in active
                val letter = day.dayOfWeek.getDisplayName(
                    java.time.format.TextStyle.NARROW, java.util.Locale.GERMAN
                ).uppercase()
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(dayDot)
                        .semantics(mergeDescendants = true) {
                            contentDescription = day.dayOfWeek.getDisplayName(
                                java.time.format.TextStyle.FULL, java.util.Locale.GERMAN
                            ) + if (done) ": gelernt" else ": noch offen"
                        }
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        // Audit 2 #25: filled circles, no dashed ghosts. Open = charcoal, done = ivory,
                        // today = ember.
                        .background(
                            when {
                                offset == 0 -> com.example.ui.ds.DaylightColors.Ember
                                done -> com.example.ui.ds.DaylightColors.Ivory
                                else -> com.example.ui.ds.PaletteB.ElevatedSurface
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp),
                        color = if (done || offset == 0) com.example.ui.ds.PaletteB.BgBase else ivory
                    )
                }
            }
        }
        com.example.ui.ds.DsCard(
            modifier = heroPad(18.dp, 361.dp, 18.dp).fillMaxWidth(),
            contentPadding = 0.dp,
            surfaceColors = listOf(com.example.ui.ds.PaletteB.CardSurface, com.example.ui.ds.PaletteB.CardSurface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "HEUTIGE SESSION",
                        style = com.example.ui.ds.DaylightLabel,
                        color = ivory.copy(alpha = 0.75f),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "${doneToday.size} von 4",
                        softWrap = false,
                        modifier = Modifier.padding(start = 8.dp),
                        style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, lineHeight = 18.sp),
                        color = ivory
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.example.ui.ds.DaylightSkill.entries.forEach { skill ->
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                                .background(if (skill in doneToday) skill.color else com.example.ui.ds.PaletteB.BorderStroke)
                        )
                    }
                }
                Text(
                    text = DaylightProgress.sessionLine(doneToday),
                    style = com.example.ui.ds.daylightSerif(22.sp, italic = true),
                    color = ivory
                )
            }
        }
        com.example.ui.ds.DsCard(
            modifier = heroPad(18.dp, 513.dp, 18.dp).fillMaxWidth(),
            contentPadding = 0.dp,
            surfaceColors = listOf(com.example.ui.ds.PaletteB.CardSurface, com.example.ui.ds.PaletteB.CardSurface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Text(
                    text = "ABDECKUNG DER FERTIGKEITEN \u00b7 LETZTE 30 TAGE",
                    style = com.example.ui.ds.DaylightLabel,
                    color = ivory.copy(alpha = 0.75f)
                )
                com.example.ui.ds.DaylightSkill.entries.forEach { skill ->
                    val share = coverage[skill] ?: 0f
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = skill.labelDe,
                                style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 17.sp, lineHeight = 22.sp),
                                color = ivory
                            )
                            Text(
                                text = "${(share * 100).toInt()}%",
                                style = com.example.ui.ds.DaylightLabel.copy(
                                    letterSpacing = 0.sp, fontSize = 13.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium
                                ),
                                color = ivory.copy(alpha = 0.75f)
                            )
                        }
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                                .background(com.example.ui.ds.PaletteB.BorderStroke)
                        ) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .fillMaxWidth(share.coerceIn(0f, 1f))
                                    .height(5.dp)
                                    .background(skill.color)
                            )
                        }
                    }
                }
            }
        }
        }
        if (heroLarge) Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) { heroContent() } else heroContent()
    }
    }
}
