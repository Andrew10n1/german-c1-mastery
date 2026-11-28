package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import com.example.ui.components.GeneratedSceneCanvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.CurriculumCoverageAnalyzer
import com.example.domain.engine.LearningInsightEngine
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.domain.engine.WeeklyProgressReport
import com.example.domain.model.C1SkillDomain
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsDrawOnBars
import com.example.ui.ds.DsLinearProgress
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
import com.example.ui.theme.auroraWash
import com.example.ui.theme.particleDrift

/**
 * Fortschritt — one of the five primary destinations (master spec §5.4):
 * skills, evidence, trends, weaknesses and retention.
 *
 * Every number here derives from evaluated, valid answers — never XP,
 * minutes, completions or invented percentages (spec §24.3).
 */
@Composable
fun FortschrittScreen(
    proficiencyProfile: ProficiencyProfileSnapshot,
    streakDays: Int = 0,
    dailyActivity: List<DailyActivityEntity> = emptyList(),
    learningObservations: List<LearningObservationEntity> = emptyList(),
    weeklyProgressReport: WeeklyProgressReport? = null,
    learningInsights: LearningInsightEngine.WeeklyReport? = null,
    accentStyle: AccentStyle = AccentStyle.DEFAULT,
    onOpenRoadmap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    DsScreen(modifier = modifier) {
        // Redesign 26 Nov 2026 (Instinct): decorative gallery scene removed from the top;
        // status content leads the first viewport.
        Box {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .auroraWash(base = palette.canvasBg, accent = palette.goldAccent, accentAlpha = 0.16f, fillBase = false)
            )
            DsScreenHeader(
                kicker = "Fortschritt",
                title = "Wo du gerade stehst.",
                subtitle = if (proficiencyProfile.validScoredSkillCount == 0)
                    "Noch keine bewerteten Antworten. Die Werte sind Startannahmen, kein Nachweis."
                else "Dein echtes Niveau aus bewerteten Antworten.",
                trailing = { StyleCrest(style = accentStyle) }
            )
        }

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
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            insight.evidenceDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (insight.suggestedActionDe.isNotBlank()) {
                            Text(
                                "→ ${insight.suggestedActionDe}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentFor(DsMood.PRIMARY),
                                maxLines = 1,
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
        val coverageContext = LocalContext.current
        val curriculumCoverage = remember(coverageContext) {
            runCatching {
                val mapJson = coverageContext.assets.open("c1_curriculum_map.json").bufferedReader().use { it.readText() }
                val bundleJson = coverageContext.assets.open("c1_repo_bundle.json").bufferedReader().use { it.readText() }
                val start = bundleJson.indexOf("\"curriculumUnits\"")
                val section = bundleJson.substring(start, bundleJson.indexOf("visualLessonDecks", start))
                val unitIds = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(section).map { it.groupValues[1] }.toList()
                CurriculumCoverageAnalyzer.analyze(mapJson, unitIds)
            }.getOrNull()
        }
        curriculumCoverage?.let { coverage ->
            DsCard {
                DsSectionHeader(title = "Lehrplan-Abdeckung")
                CurriculumCoverageMeter(coverage = coverage)
                Spacer(modifier = Modifier.height(DsSpace.sm))
                Text(
                    text = "${coverage.grammarCoverage.size} Grammatikthemen und ${coverage.functionCoverage.size} " +
                        "Sprachhandlungen sind mit den 46 Einheiten verknüpft. Jede Verknüpfung nennt, was du konkret können kannst.",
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
                coverage.mappings.take(3).forEach { mapping ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            mapping.ability,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            mapping.unitId + " · " + mapping.grammarTopicIds.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "Alle ${coverage.mappings.size} Einheiten mit ihren Kann-Beschreibungen stehen im Lehrplan.",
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
                    // Visual anchor: weighted overall ring, then the per-skill bars
                    val competencies = proficiencyProfile.demonstratedCompetencies
                    val totalEvidence = competencies.sumOf { it.assessmentCount }
                    val overall = if (totalEvidence > 0) {
                        competencies.sumOf { it.averageScorePercent * it.assessmentCount } / totalEvidence
                    } else {
                        0
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                    ) {
                        MiniRing(
                            percent = overall,
                            color = palette.accentFor(DsMood.PRIMARY),
                            size = 64.dp,
                            strokeWidth = 5.dp,
                            centerText = "$overall"
                        )
                        Column {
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
                    }
                    Spacer(Modifier.height(DsSpace.sm))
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
                                    text = "${comp.averageScorePercent}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentFor(DsMood.PRIMARY)
                                )
                            }
                            DsLinearProgress(
                                progress = (comp.averageScorePercent / 100f).coerceIn(0f, 1f),
                                mood = DsMood.PRIMARY
                            )
                        }
                }
            }
            if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
                DsCard {
                    DsSectionHeader(title = "Das kannst du schon")
                    // Label wraps instead of clipping; evidence as quiet caption
                    proficiencyProfile.demonstratedCompetencies.take(4).forEach { comp ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                        ) {
                            MiniRing(
                                percent = comp.averageScorePercent,
                                color = palette.accentFor(DsMood.PRIMARY),
                                size = 28.dp,
                                strokeWidth = 3.dp
                            )
                            Text(
                                text = comp.competencyLabelDe,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Ø ${comp.averageScorePercent}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentFor(DsMood.PRIMARY)
                            )
                        }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = weakness.pillar.titleDe,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            // 26 Nov 2026 (Instinct): per-pillar gate. A zero-attempt pillar shows a
                            // labeled prior estimate, never measured accuracy. Value is never clipped:
                            // the tier moves to the caption line instead of a truncating pill.
                            Text(
                                text = if (weakness.attemptsCount == 0)
                                    "≈ ${weakness.accuracyPercent} %"
                                else "${weakness.accuracyPercent} %",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentFor(DsMood.PRIMARY)
                            )
                        }
                        Text(
                            text = buildString {
                                if (weakness.attemptsCount == 0) append("Schätzung, kein Nachweis")
                                else append("gemessen")
                                append(" · Stufe ${weakness.targetDifficultyTier}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        DsLinearProgress(
                            progress = (weakness.mastery / 100f).coerceIn(0f, 1f),
                            mood = DsMood.PRIMARY
                        )
                        // Per-pillar honest summary (Schätzung/Belege) from the domain projection.
                        Text(
                            text = weakness.evidenceSummaryDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 2,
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

@Composable
private fun MiniRing(
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    strokeWidth: Dp = 4.dp,
    centerText: String? = null
) {
    val palette = LocalVibePalette.current
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val diameter = this.size.minDimension - strokePx
            val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = palette.elevatedSurface,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = percent.coerceIn(0, 100) * 3.6f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        if (centerText != null) {
            Text(
                text = centerText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.textPrimary
            )
        }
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
            maxLines = 2,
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
            // evidence this week, rising once to its real average. Skills
            // without evidence are named below, never zero-filled here.
            DsDrawOnBars(
                values = report.skills.map { skillSummary -> skillSummary.averageScorePercent.toFloat() },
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
                        Text(
                            text = "${skillSummary.averageScorePercent}%",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        if (skillSummary.deltaPoints != null) {
                            val delta = skillSummary.deltaPoints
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
                DsLinearProgress(
                    progress = (skillSummary.averageScorePercent / 100f).coerceIn(0f, 1f),
                    mood = DsMood.PRIMARY
                )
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
