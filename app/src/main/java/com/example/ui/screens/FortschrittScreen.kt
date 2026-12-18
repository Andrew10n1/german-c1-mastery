package com.example.ui.screens

import com.example.ui.ds.GlassPanel
import androidx.compose.ui.semantics.heading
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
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
import com.example.domain.engine.LearnerEvidenceEngine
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
import com.example.ui.theme.LocalVibePalette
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
    // The same report that feeds Coach. When null the screen builds it from [learningObservations]
    // (without the mistake ledger, so recurring mistakes stay hidden).
    learnerEvidenceReport: LearnerEvidenceEngine.LearnerEvidenceReport? = null,
    onOpenRoadmap: () -> Unit = {},
    onOpenTool: (String) -> Unit = {},
    // 9 Dec 2026 (placement-checkin): opens the 4-week Check-in; the card shows only once 28 days have passed.
    onOpenCheckIn: () -> Unit = {},
    // 7 Dec 2026 (UX slice B2): today's minutes and the daily goal feed the goal ring in the hero. Optional.
    minutesToday: Int = 0,
    dailyGoalMinutes: Int = 0,
    // Audit M2 (3 Dec 2026, Instinct, lane I): back affordance, same DsBackAction
    // row Coach/Sprechen/Üben already use.
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var showAllCurriculumMappings by remember { mutableStateOf(false) }
    com.example.ui.ds.ImmersiveHubFrame(accent = com.example.ui.ds.HubAccent.Coach, modifier = modifier) {
        com.example.ui.ds.ImmersiveHubHeader(
            kicker = "Dein Stand",
            title = "Fortschritt",
            scene = com.example.ui.ds.HubSceneKind.Progress,
            accent = com.example.ui.ds.HubAccent.Coach,
            onBack = onBack,
            backTag = "fortschritt_back_btn",
            height = 210,
            // 6 Dec 2026 (worker 3, rc-2 critique): the Progress scene is a spinner-like ring -
            // off-spec (no rings). The header leads plain.
            showScene = false
        )
        // 29 Nov 2026 (lane W6b): the decorative auroraWash behind the header
        // is deleted (§4.2) — a wash that carries no information is not a
        // header. The header leads plain.
        FortschrittHero(
            streakDays = streakDays,
            dailyActivity = dailyActivity,
            learningObservations = learningObservations,
            minutesToday = minutesToday,
            dailyGoalMinutes = dailyGoalMinutes,
            title = "Wo du gerade stehst.",
            subtitle = if (proficiencyProfile.validScoredSkillCount == 0)
                "Noch keine bewerteten Antworten."
            else "Aus deinen bewerteten Antworten."
        )

        // Insights from real evidence: what improved, where it still hurts, one concrete next step.
        val evidence = learnerEvidenceReport ?: remember(learningObservations) {
            LearnerEvidenceEngine.build(learningObservations, emptyList())
        }
        val otherEmptyShown = learningInsights?.insights.orEmpty().isEmpty() && learningInsights?.insufficientData == true
        EvidenceInsightsSection(
            report = evidence,
            showEmpty = !otherEmptyShown,
            onOpenRoadmap = onOpenRoadmap
        )

        // One canonical multi-week progression report. Profile links here
        // rather than rendering a second, competing progress summary.
        ProgressionReportSection(progressionReport)

        // Lane H (2 Dec 2026, Instinct): entry points to the six new feature screens.
        FortschrittWerkzeugeCard(onOpenTool = onOpenTool)

        CheckInCard(onStart = onOpenCheckIn)

        // 8 Dec 2026 (Verlauf): weekly charts of retention, listening minutes and estimated level. One additive entry.
        var showVerlauf by remember { mutableStateOf(false) }
        DsSectionHeader(title = "Verlauf")
        com.example.ui.ds.DsGhostAction(
            text = if (showVerlauf) "Verlauf ausblenden" else "Verlauf ansehen",
            onClick = { showVerlauf = !showVerlauf },
            testTag = "fortschritt_verlauf_entry"
        )
        if (showVerlauf) VerlaufSection()

        // 7-day rolling report from valid evaluated evidence (spec §24, §4.10)
        weeklyProgressReport?.let { report ->
            WeeklyProgressCard(report = report)
        }

        // LearningInsightEngine (wired 25 Nov 2026): honest pattern claims with evidence.
        val insights = learningInsights?.insights.orEmpty()
        when {
            insights.isNotEmpty() -> GlassPanel {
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
                                color = com.example.ui.ds.HubAccent.Coach.glow,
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
                body = "Schließe weitere Einheiten ab.",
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
            GlassPanel {
                DsSectionHeader(title = "Lehrplan-Abdeckung")
                CurriculumCoverageMeter(coverage = coverage)
                Spacer(modifier = Modifier.height(DsSpace.sm))
                Text(
                    text = "${coverage.grammarCoverage.size} Grammatikthemen, ${coverage.functionCoverage.size} Sprachhandlungen",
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
                if (coverage.mappings.size > 3) {
                    com.example.ui.ds.DsGhostAction(
                        text = if (showAllCurriculumMappings) "Weniger anzeigen" else "Alle ${coverage.mappings.size} Kann-Beschreibungen",
                        onClick = { showAllCurriculumMappings = !showAllCurriculumMappings },
                        testTag = "fortschritt_curriculum_show_all"
                    )
                } else {
                    Text(
                        text = "${coverage.mappings.size} Einheiten im Lehrplan",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
        // A-18: a failed load is shown, not silently swallowed.
        if (coverageFailed) {
            GlassPanel {
                DsSectionHeader(title = "Lehrplan-Abdeckung")
                Text(
                    text = "Noch nicht geladen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        // Visual Memory Wall: mastered competencies as drawn tokens (recall layer)
        if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
            GlassPanel {
                DsSectionHeader(title = "Deine Bildergalerie")
                com.example.ui.components.VisualMemoryWall(
                    competencies = proficiencyProfile.demonstratedCompetencies,
                    accent = com.example.ui.ds.HubAccent.Coach.glow
                )
            }
        }

        // Evaluated proficiency only; never XP, minutes or completions
        if (proficiencyProfile.validScoredSkillCount == 0 &&
            proficiencyProfile.demonstratedCompetencies.isEmpty() &&
            proficiencyProfile.remainingWeaknesses.isEmpty()
        ) {
            GlassPanel {
                DsSectionHeader(title = "Dein Niveau")
                Text(
                    text = "Erscheint nach den ersten bewerteten Antworten.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            // Competence dashboard: one real bar per evaluated skill
            if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
                GlassPanel {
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
                    // 7 Dec 2026 (UX slice B2): mastery in words. Each skill shows a label from its real evidence
                    // (Erste Belege / Im Aufbau / Stabil / Gefestigt, thresholds in masteryLevel) and the evidence
                    // count. No percentage. Gold marks "Gefestigt" only (semantic highlight).
                    proficiencyProfile.demonstratedCompetencies
                        .sortedByDescending { it.averageScorePercent }
                        .take(5)
                        .forEach { comp ->
                            MasteryRow(
                                skillLabel = comp.skill.labelDe,
                                level = masteryLevel(comp.assessmentCount, comp.averageScorePercent),
                                evidenceCount = comp.assessmentCount
                            )
                        }
                }
            }
            if (proficiencyProfile.demonstratedCompetencies.isNotEmpty()) {
                GlassPanel {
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
                GlassPanel {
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
        GlassPanel(onClick = onOpenRoadmap) {
            DsSectionHeader(title = "Lernpfad")
            Text(
                text = "Alle Stufen im Überblick",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            DsPill(text = "Roadmap öffnen", mood = DsMood.PRIMARY)
        }
    }
}

/** Werkzeuge section as icon tiles (4 Dec 2026, Instinct): one icon and a one-line label per tool. */
/**
 * Progress insights (6 Dec 2026, worker 1, UNCOMPILED). Flat panel, three blocks from the real evidence
 * report: Verbessert, Hakt noch, Nächster Schritt. Nothing is invented: every line is the report's own text.
 * Without evidence the panel says so in words and offers one action.
 */
@Composable
private fun EvidenceInsightsSection(
    report: LearnerEvidenceEngine.LearnerEvidenceReport,
    showEmpty: Boolean,
    onOpenRoadmap: () -> Unit
) {
    val palette = LocalVibePalette.current
    val improved = report.improvements.take(2)
    val struggles = report.struggles.take(2)
    val focus = report.todayFocusDe.ifBlank { report.tomorrowRationaleDe }
    val hasContent = improved.isNotEmpty() || struggles.isNotEmpty() || report.todayFocusDe.isNotBlank()
    if (!hasContent) {
        if (showEmpty) {
            GlassPanel(modifier = Modifier.testTag("fortschritt_evidence_empty")) {
                DsSectionHeader(title = "Deine Auswertung")
                Text(
                    "Schließe eine Einheit ab, dann siehst du hier deine Auswertung.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(DsSpace.sm))
                com.example.ui.ds.AppButton(
                    "Zur Roadmap", onOpenRoadmap, Modifier.fillMaxWidth(),
                    com.example.ui.ds.AppButtonStyle.Primary, tag = "fortschritt_evidence_action"
                )
            }
        }
        return
    }
    GlassPanel(modifier = Modifier.testTag("fortschritt_evidence")) {
        DsSectionHeader(title = "Deine Auswertung")
        @Composable
        fun block(label: String, items: List<LearnerEvidenceEngine.Insight>) {
            if (items.isEmpty()) return
            Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            items.forEach { insight ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(insight.answerDe, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                    Text(insight.basisDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            Spacer(Modifier.height(DsSpace.xs))
        }
        block("Verbessert", improved)
        block("Hakt noch", struggles)
        if (focus.isNotBlank()) {
            Text("NÄCHSTER SCHRITT", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Text(focus, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
            if (report.todayFocusDe.isNotBlank() && report.todayWhyDe.isNotBlank()) {
                Text(report.todayWhyDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Spacer(Modifier.height(DsSpace.sm))
            com.example.ui.ds.AppButton(
                "Zur Roadmap", onOpenRoadmap, Modifier.fillMaxWidth(),
                com.example.ui.ds.AppButtonStyle.Primary, tag = "fortschritt_next_step"
            )
        }
    }
}

@Composable
internal fun FortschrittWerkzeugeCard(onOpenTool: (String) -> Unit) {
    // 6 Dec 2026 (Berlin, Instinct; OPEN-ITEMS-2026-12-05): the tile counts are
    // computed from the real banks - the hard-coded "77 Fragen"/"40 Aufgaben"
    // were stale (Hoeren pool now carries 156 items) and would silently lie again
    // on the next bank change. While a bank loads, the tile shows no count.
    val context = androidx.compose.ui.platform.LocalContext.current
    val hoerenCount by androidx.compose.runtime.produceState<Int?>(null) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                com.example.data.curriculum.HoerenPracticeLoader.load(context).sumOf { it.items.size }
            }.getOrNull()
        }
    }
    val schreibenCount by androidx.compose.runtime.produceState<Int?>(null) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.example.data.curriculum.SchreibenTaskLoader.load(context).size }.getOrNull()
        }
    }
    val grammarDue by androidx.compose.runtime.produceState<Int?>(null) { value = grammarDueCount(context) }
    val leechCount by androidx.compose.runtime.produceState<Int?>(null) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.example.domain.engine.LeechStore(java.io.File(context.filesDir, "fsrs")).suspendedIds().size }.getOrNull()
        }
    }
    val tiles = listOfNotNull(
        com.example.ui.components.ToolTile("fortschritt_tool_Fehler-Journal", "Fehler-Journal", Icons.Rounded.EditNote) to com.example.ROUTE_FEHLER_JOURNAL,
        // 12 Dec 2026 (owner wave 4): mistake patterns over weeks and the short grammar library.
        com.example.ui.components.ToolTile("fortschritt_tool_Fehlermuster", "Fehlermuster", Icons.Rounded.Insights, "Was wiederkommt, was seltener wird") to com.example.ROUTE_FEHLERMUSTER,
        com.example.ui.components.ToolTile("fortschritt_tool_Grammatik-Bibliothek", "Grammatik kurz erklärt", Icons.Rounded.School, "Regeln mit echten Sätzen") to com.example.ROUTE_GRAMMATIK_BIBLIOTHEK,
        com.example.ui.components.ToolTile("fortschritt_tool_Grammatik-faellig", "Grammatik fällig", Icons.Rounded.Repeat, grammarDue?.takeIf { it > 0 }?.let { "$it Muster" }) to com.example.ROUTE_GRAMMATIK_FAELLIG,
        com.example.ui.components.ToolTile("fortschritt_tool_Problemwoerter", "Problemwörter", Icons.Rounded.Repeat, leechCount?.takeIf { it > 0 }?.let { "$it pausiert" }) to com.example.ROUTE_LEECHES,
        com.example.ui.components.ToolTile("fortschritt_tool_Inhalte-pruefen", "Inhalte prüfen", Icons.Rounded.Quiz, "Wischen: stimmt oder fehlerhaft") to com.example.ROUTE_REVIEW_QUEUE,
        com.example.ui.components.ToolTile("fortschritt_tool_Schwachstellen", "Schwachstellen", Icons.Rounded.Repeat, "Eigene Fehler wiederholen") to com.example.ROUTE_SCHWACHSTELLEN,
        com.example.ui.components.ToolTile("fortschritt_tool_Wort-Sichtungen", "Wort-Sichtungen", Icons.Rounded.Newspaper) to com.example.ROUTE_WORT_SICHTUNGEN,
        (com.example.ui.components.ToolTile("fortschritt_tool_Prüfungstraining", "Prüfungstraining", Icons.Rounded.Quiz) to com.example.ROUTE_EXAM_TRAINING)
            .takeIf { com.example.ExamFeature.enabled },
        com.example.ui.components.ToolTile("fortschritt_tool_Hoerbuch", "Hörbuch", Icons.Rounded.Headphones, "Echte Stimmen, echter Text") to com.example.ROUTE_HOERBUCH,
        com.example.ui.components.ToolTile("fortschritt_tool_Lesetexte", "Originaltexte", Icons.Rounded.Newspaper, "Echte Autoren, kein Lehrbuch") to com.example.ROUTE_LESETEXTE,
        com.example.ui.components.ToolTile("fortschritt_tool_Hoeren-ueben", "Hören üben", Icons.Rounded.Headphones, hoerenCount?.let { "$it Fragen" }) to com.example.ROUTE_HOEREN_UEBUNG,
        com.example.ui.components.ToolTile("fortschritt_tool_Schreibaufgaben", "Schreibaufgaben", Icons.Rounded.Edit, schreibenCount?.let { "$it Aufgaben" }) to com.example.ROUTE_SCHREIBEN_AUFGABEN,
        com.example.ui.components.ToolTile("fortschritt_tool_Diktat", "Diktat", Icons.Rounded.Keyboard) to com.example.ROUTE_DIKTAT,
        com.example.ui.components.ToolTile("fortschritt_tool_Diktat-Aufnahmen", "Diktat mit Aufnahmen", Icons.Rounded.RecordVoiceOver, "Echte Sätze, echte Stimmen") to com.example.ROUTE_DIKTAT_BANK,
        com.example.ui.components.ToolTile("fortschritt_tool_Satzordnung", "Satzordnung", Icons.Rounded.Reorder, "Hören und Wörter ordnen") to com.example.ROUTE_SATZORDNUNG,
        com.example.ui.components.ToolTile("fortschritt_tool_Register-Leiter", "Register-Leiter", Icons.Rounded.Tune) to com.example.ROUTE_REGISTER_LEITER,
        com.example.ui.components.ToolTile("fortschritt_tool_Wiederhol-Prognose", "Prognose", Icons.Rounded.Repeat) to com.example.ROUTE_SRS_PROGNOSE,
        com.example.ui.components.ToolTile("fortschritt_tool_Wochen-Brief", "Wochen-Brief", Icons.Rounded.Mail) to com.example.ROUTE_WOCHEN_BRIEF,
    )
    androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
        DsSectionHeader(title = "Werkzeuge")
        com.example.ui.components.ToolTileGrid(
            tiles = tiles.map { it.first },
            onClick = { tile -> tiles.first { it.first.tag == tile.tag }.second.let(onOpenTool) },
        )
    }
}

@Composable
private fun WeeklyProgressCard(report: WeeklyProgressReport) {
    val palette = LocalVibePalette.current
    GlassPanel {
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
                    .padding(DsSpace.sm),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${report.totalValidAssessments}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = com.example.ui.ds.HubAccent.Coach.glow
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
    val accent = com.example.ui.ds.HubAccent.Coach.glow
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
 * Fortschritt hero, editorial (7 Dec 2026, UX slice B2; UNCOMPILED, not emulator-verified). Title block, the
 * streak numeral (gold from three days in a row, otherwise ivory) beside today's goal ring, the last seven days
 * as a labelled dot strip (gold = streak day, violet = practised), today's four lights and the 30-day coverage.
 * One accent: the skill bars are violet, not per-skill hues (owner, 7 Dec 2026). java.time-free: day maths is
 * local epoch-day based (HeuteEditorial.kt), the app has no desugaring.
 */
@Composable
private fun FortschrittHero(
    streakDays: Int,
    dailyActivity: List<DailyActivityEntity>,
    learningObservations: List<LearningObservationEntity>,
    minutesToday: Int,
    dailyGoalMinutes: Int,
    title: String,
    subtitle: String
) {
    val ivory = com.example.ui.ds.DaylightColors.Ivory
    val hazeState = remember { dev.chrisbanes.haze.HazeState() }
    val todayEpoch = currentLocalEpochDay()
    val doneToday = remember(learningObservations, todayEpoch) {
        heuteSkillsDoneToday(learningObservations, todayEpoch)
    }
    val coverage = remember(learningObservations, todayEpoch) {
        heuteCoverage30(learningObservations, todayEpoch)
    }
    val hasCoverage = coverage.values.any { it > 0f }
    val active = remember(dailyActivity, learningObservations) {
        heuteActiveEpochDays(dailyActivity, learningObservations)
    }
    val practisedToday = todayEpoch in active || minutesToday > 0
    val week = remember(todayEpoch, active, streakDays, practisedToday) {
        // Monday first, same calendar week as Heute (German convention).
        heuteWeek(calendarWeekEpochDays(todayEpoch), todayEpoch, active, streakDays, practisedToday)
    }
    val heroSize = with(androidx.compose.ui.platform.LocalDensity.current) {
        // Editorial rebuild (12 Dec 2026): the streak is the spread's giant numeral, like the mockup's "68".
        (if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 360) 120 else 150).dp.toSp()
    }
    val numeralColor = if (fortschrittStreakIsGold(streakDays)) com.example.ui.ds.PaletteB.AchievementGold else ivory
    Column {
    // 3 Dec 2026 (Instinct, lane I): the title block leads the screen so small phones open with a heading.
    Column(
        modifier = Modifier
            .bleedWidth(18.dp)
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 8.dp)
            .editorialEnter(0),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = com.example.ui.ds.daylightSerif(32.sp),
            color = ivory,
            modifier = Modifier.semantics { heading() }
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
    ) {
        val room = LocalEditorialCityFrame.current
        if (room != null) {
            // The report is a ruled work surface, not a second copy of the street or a new progress metric.
            androidx.compose.foundation.layout.Box(Modifier.matchParentSize()) {
                EditorialDeskPlane(1f, height = 166.dp, tint = com.example.ui.ds.PaletteB.AccentVioletLight,
                    fadeTo = com.example.ui.ds.PaletteB.BgBase, witnessTag = "fortschritt_editorial_desk", settleOnEntry = true)
            }
        }
        // Haze source kept (glass panels below sample it).
        androidx.compose.foundation.layout.Box(Modifier.matchParentSize().haze(hazeState))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Streak numeral + goal ring on one line; the numeral and its line stay one tight block.
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 4.dp).editorialEnter(1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f).testTag("fortschritt_streak_numeral"),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = streakDays.toString(),
                        // The Bodoni numeral's own leading left a ~30dp gap before "Tage in Folge.";
                        // 0.72em line height pulls it tight (rc-5 pass).
                        style = com.example.ui.ds.daylightHero(heroSize).copy(lineHeight = (heroSize.value * 0.72f).sp),
                        color = numeralColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = if (streakDays == 1) "Tag in Folge." else "Tage in Folge.",
                        style = com.example.ui.ds.daylightSerif(22.sp, italic = true),
                        color = numeralColor
                    )
                }
                if (dailyGoalMinutes > 0) {
                    HeuteGoalRing(minutesToday = minutesToday, goalMinutes = dailyGoalMinutes)
                }
            }
            HeuteWeekStrip(
                days = week,
                dot = 14.dp,
                modifier = Modifier.padding(horizontal = 18.dp).editorialEnter(2)
            )
            // 11 Dec 2026: editorial block (hairline rule, no card), same content and tags.
            Column(
                modifier = Modifier.padding(start = 18.dp, end = 18.dp).fillMaxWidth().editorialEnter(3)
                    .drawBehind { drawLine(ivory.copy(alpha = 0.12f), Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx()) }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "HEUTIGE SESSION",
                            style = com.example.ui.ds.DaylightLabel,
                            color = ivory.copy(alpha = 0.75f)
                        )
                        Text(
                            text = "${doneToday.size} von 4",
                            style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, lineHeight = 18.sp),
                            color = ivory
                        )
                    }
                    androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.example.ui.ds.DaylightSkill.entries.forEach { skill ->
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                                    .background(if (skill in doneToday) com.example.ui.ds.PaletteB.AccentVioletLight else ivory.copy(alpha = 0.08f))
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
            Column(
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp).fillMaxWidth().editorialEnter(4)
                    .drawBehind { drawLine(ivory.copy(alpha = 0.12f), Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx()) }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Text(
                        text = "ABDECKUNG DER FERTIGKEITEN · LETZTE 30 TAGE",
                        // 6 Dec 2026 (worker 2, owner audit): tracks are the spec's 8% hairline, so a bar only
                        // reads where real coverage exists.
                        style = com.example.ui.ds.DaylightLabel,
                        color = ivory.copy(alpha = 0.75f)
                    )
                    if (!hasCoverage) {
                        // Honest empty state: no bars and no 0% until a real practised day exists.
                        Column(
                            modifier = Modifier.testTag("fortschritt_coverage_empty"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Noch keine Daten aus den letzten 30 Tagen.",
                                style = com.example.ui.ds.daylightSerif(22.sp, italic = true),
                                color = ivory
                            )
                            Text(
                                text = "Übe einmal, dann füllt sich diese Ansicht.",
                                style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, lineHeight = 21.sp),
                                color = ivory.copy(alpha = 0.75f)
                            )
                        }
                    } else {
                    com.example.ui.ds.DaylightSkill.entries.forEach { skill ->
                            val share = coverage[skill] ?: 0f
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = skill.labelDe,
                                        style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 17.sp, lineHeight = 22.sp),
                                        color = ivory
                                    )
                                    Text(
                                        text = "${Math.round(share * 30f)} von 30 Tagen",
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
                                        .background(ivory.copy(alpha = 0.08f))
                                ) {
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier
                                            .fillMaxWidth(share.coerceIn(0f, 1f))
                                            .height(5.dp)
                                            .background(com.example.ui.ds.PaletteB.AccentVioletLight)
                                    )
                                }
                            }
                        }
                        }
                }
            }
        }
    }
    }
}


/** One mastery row: skill, evidence-based label, three pips (gold only when "Gefestigt"), evidence count. */
@Composable
private fun MasteryRow(skillLabel: String, level: MasteryLevel, evidenceCount: Int) {
    val palette = LocalVibePalette.current
    val secure = level == MasteryLevel.SECURE
    val pipOn = if (secure) com.example.ui.ds.PaletteB.AchievementGold else com.example.ui.ds.PaletteB.AccentVioletLight
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$skillLabel: ${level.labelDe}, $evidenceCount Belege"
            }
            .testTag("fortschritt_mastery_row"),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = skillLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = "${level.labelDe} \u00b7 $evidenceCount Belege",
                style = MaterialTheme.typography.labelMedium,
                color = if (secure) com.example.ui.ds.PaletteB.AchievementGold else palette.textSecondary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0 until 3) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(width = 18.dp, height = 5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i < level.pips) pipOn else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f))
                )
            }
        }
    }
}
