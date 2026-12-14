package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsAmberAnnotation
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMonoValue
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsProgressRing
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsStatTile
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

/**
 * 2 Dec 2026 (Instinct, audit G6): a proficiency percentage appears only on
 * at least 10 scored assessments across at least 2 skills; below that the card
 * says "noch nicht eingestuft" and shows its honest counts.
 */
internal fun hasEvidenceFloorForPercent(assessmentCount: Int, skillCount: Int): Boolean =
    assessmentCount >= 10 && skillCount >= 2

/**
 * Completion subtitle (2 Dec 2026, Instinct). Elapsed minutes are real wall-clock
 * time rounded to whole minutes, so a session finished in under 30 s is a true 0;
 * it is shown as "unter 1 Min" instead of a bare "0 Min". While the post-session
 * summary has not arrived yet (null) no minutes are claimed at all.
 */
internal fun sessionCompletionSubtitle(
    elapsedMinutes: Int?,
    completedCount: Int,
    totalCount: Int,
    scoredCount: Int?
): String {
    val time = when {
        elapsedMinutes == null -> "Zeit wird berechnet"
        elapsedMinutes < 1 -> "unter 1 Min"
        else -> "$elapsedMinutes Min"
    }
    val scored = when {
        scoredCount == null -> ""
        scoredCount > 0 -> " · $scoredCount bewertet"
        else -> " · nichts bewertet"
    }
    return "$time · $completedCount/$totalCount Schritte$scored"
}

/** The C1 trajectory needs 10 scored assessments; say how far the learner is. */
internal fun trajectoryPendingLabel(scoredCount: Int): String =
    "noch nicht eingestuft · ${scoredCount.coerceIn(0, 10)}/10 Bewertungen"

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StintCompletedCard(
    completedCount: Int,
    totalSectorsCount: Int = completedCount,
    overallIndexPercent: Int,
    cefrLevel: String = "C1.1",
    hasScoredEvidence: Boolean = false,
    adaptationSummary: PostSessionAdaptationSummary?,
    practicedSkills: List<String> = emptyList(),
    expressionsEncountered: Int = 0,
    keyCorrectionDe: String = "",
    onBackToHome: () -> Unit = {},
    onNextStint: () -> Unit,
    onOpenEngine: () -> Unit,
    onOpenCoachDebrief: () -> Unit = {}
) {
    DaylightNightScope {
    val palette = daylightNightPalette(LocalVibePalette.current)

    val effectiveTrajectory = if (hasScoredEvidence) {
        adaptationSummary?.c1TrajectoryPercent?.takeIf { it > 0 } ?: overallIndexPercent
    } else {
        null
    }
    val effectiveCefr = if (hasScoredEvidence) {
        adaptationSummary?.cefrLevelAfter?.ifBlank { cefrLevel } ?: cefrLevel
    } else {
        "Noch nicht eingestuft"
    }

    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
        // Premium transformation (12 Dec 2026): the end of a session is a moment, not a list row.
        // A lit ring closes around a check (fills once; static renders show it closed), the headline
        // is set large in the serif, the honest subtitle stays word for word.
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = DsSpace.lg).testTag("session_complete_hero"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            val ring = com.example.ui.ds.rememberSonareFill(1f, durationMs = 1100)
            val check = com.example.ui.ds.rememberSonareFill(1f, delayMs = 700, durationMs = 400)
            Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val stroke = 7.dp.toPx()
                    val r = size.minDimension / 2f - stroke
                    drawCircle(
                        brush = androidx.compose.ui.graphics.Brush.radialGradient(
                            listOf(com.example.ui.ds.SonareColor.Accent.copy(alpha = 0.32f * ring), androidx.compose.ui.graphics.Color.Transparent)
                        ),
                        radius = size.minDimension / 2f
                    )
                    drawCircle(
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f),
                        radius = r,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)
                    )
                    drawArc(
                        brush = androidx.compose.ui.graphics.Brush.sweepGradient(
                            listOf(
                                com.example.ui.ds.SonareColor.AccentDeep,
                                com.example.ui.ds.SonareColor.Accent,
                                com.example.ui.ds.SonareColor.AccentText,
                                com.example.ui.ds.SonareColor.AccentDeep
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * ring,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(stroke, stroke),
                        size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                }
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.Rounded.Check,
                    contentDescription = null,
                    tint = com.example.ui.ds.SonareColor.TextPrimary,
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer { alpha = check; scaleX = 0.7f + 0.3f * check; scaleY = 0.7f + 0.3f * check }
                )
            }
            Text(
                text = "Sitzung geschafft",
                style = com.example.ui.ds.daylightSerif(44.sp, italic = true),
                color = palette.textPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text = sessionCompletionSubtitle(
                    elapsedMinutes = adaptationSummary?.elapsedDurationMinutes,
                    completedCount = completedCount,
                    totalCount = totalSectorsCount.coerceAtLeast(completedCount),
                    scoredCount = adaptationSummary?.scoredAssessmentCount
                ),
                style = com.example.ui.ds.DaylightLabel,
                color = palette.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        // §7.15–7.20: dedicated AI Coach Debrief — the core closing experience.
        // Lane 4 (29 Nov 2026): the debrief button used to appear only once the
        // async session conclusion had landed, with no loading state — the user
        // saw the completed card with no path to the debrief and could leave
        // before it appeared. While the conclusion is still running
        // (adaptationSummary == null) show the debrief as "being prepared" so
        // the user waits for it instead of leaving.
        if (adaptationSummary?.coachDebrief != null) {
            BeatPanel(modifier = Modifier.testTag("open_coach_debrief_btn")) {
                Text(
                    text = "RÜCKBLICK",
                    style = com.example.ui.ds.DaylightLabel,
                    color = palette.textSecondary
                )
                Text(
                    text = "Was lief gut, was kommt als Nächstes.",
                    style = com.example.ui.ds.daylightSerif(22.sp),
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(DsSpace.sm))
                BeatPrimary(text = "Coach-Debrief öffnen", onClick = onOpenCoachDebrief, mood = DsMood.PRIMARY)
            }
        } else if (adaptationSummary == null) {
            BeatPanel(modifier = Modifier.testTag("open_coach_debrief_btn")) {
                Text(
                    text = "RÜCKBLICK",
                    style = com.example.ui.ds.DaylightLabel,
                    color = palette.textSecondary
                )
                Text(
                    text = "Debrief wird vorbereitet…",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        // §7.7: what was learned / practiced / encountered, plus the key correction.
        if (practicedSkills.isNotEmpty() || expressionsEncountered > 0 || keyCorrectionDe.isNotBlank()) {
            BeatPanel(modifier = Modifier.testTag("post_session_learned_card")) {
                Text(
                    text = "GELERNT & GEÜBT",
                    style = com.example.ui.ds.DaylightLabel,
                    color = palette.textSecondary
                )
                if (practicedSkills.isNotEmpty()) {
                    Text(
                        text = "Geübt: " + practicedSkills.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
                if (expressionsEncountered > 0) {
                    Text(
                        text = "$expressionsEncountered Ausdrücke begegnet" +
                            (adaptationSummary?.retentionReviewCount?.takeIf { it > 0 }?.let { " · $it aktiv wiederholt" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                if (keyCorrectionDe.isNotBlank()) {
                    Text(
                        text = "Wichtigste Korrektur: $keyCorrectionDe",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                }
            }
        }

        // 1. WHAT THE COACH OBSERVED — centerpiece, right after the hero
        BeatPanel(modifier = Modifier.testTag("post_session_diagnostic_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DEIN COACH HAT BEOBACHTET",
                    style = com.example.ui.ds.DaylightLabel,
                    color = palette.textSecondary
                )
                if (adaptationSummary != null) {
                    DsPill(
                        text = "${adaptationSummary.sessionAccuracyPercent?.let { "$it%" } ?: "—"} · " +
                            (adaptationSummary.medianLatencySeconds?.let { "${it}s" } ?: "—"),
                        mood = DsMood.SECONDARY
                    )
                }
            }

            if (adaptationSummary != null) {
                if (adaptationSummary.automaticityVerdictDe.isNotBlank()) {
                    // Focus Stage: the verdict arrives as a quiet amber annotation, never a popup.
                    DsAmberAnnotation(
                        verdict = "Einschätzung des Coaches",
                        detail = adaptationSummary.automaticityVerdictDe
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.cardGap)
                ) {
                    DsStatTile(
                        value = adaptationSummary.sessionAccuracyPercent?.let { "$it%" } ?: "—",
                        label = "Präzision",
                        mood = DsMood.SUCCESS,
                        modifier = Modifier.weight(1f)
                    )
                    DsStatTile(
                        value = adaptationSummary.medianLatencySeconds?.let { "${it}s" } ?: "—",
                        label = "Reaktion",
                        mood = if ((adaptationSummary.medianLatencySeconds ?: 0f) > 12.5f) DsMood.DANGER else DsMood.SECONDARY,
                        modifier = Modifier.weight(1f)
                    )
                    DsStatTile(
                        value = "${adaptationSummary.unresolvedMistakesCount}",
                        label = "Offen",
                        mood = if (adaptationSummary.unresolvedMistakesCount > 0) DsMood.DANGER else DsMood.SUCCESS,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (adaptationSummary.weakestPillarLabel.isNotBlank() || adaptationSummary.strongestPillarLabel.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.cardGap)
                    ) {
                        if (adaptationSummary.weakestPillarLabel.isNotBlank()) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                            ) {
                                Text(
                                    text = "Engpass / Fokus",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = adaptationSummary.weakestPillarLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentFor(DsMood.PRIMARY),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (adaptationSummary.strongestPillarLabel.isNotBlank()) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                            ) {
                                Text(
                                    text = "Stärkste Säule",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = adaptationSummary.strongestPillarLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentFor(DsMood.SUCCESS),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                // Coach evaluation in progress: skeleton lines, not a
                // spinner (directive §4.2 / §5.3, 29 Nov 2026, worker W5).
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(
                        text = "Dein Coach wertet die Sitzung aus...",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // Wave 4 (14 Dec 2026): the three detail panels (decision, next time, trajectory) sit one
        // tap deeper; the hero, debrief and the coach's headline numbers stay in view.
        var showDetails by rememberSaveable { mutableStateOf(false) }
        BeatGhost(
            text = if (showDetails) "Details ausblenden" else "Details ansehen",
            onClick = { showDetails = !showDetails },
            testTag = "post_session_details_toggle"
        )
        AnimatedVisibility(
            visible = showDetails,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
                // 2. WHAT THE COACH DECIDED
                if (adaptationSummary != null) {
                    BeatPanel(modifier = Modifier.testTag("post_session_adaptation_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ENTSCHEIDUNG DEINES COACHS",
                                style = com.example.ui.ds.DaylightLabel,
                                color = palette.textSecondary
                            )
                            DsPill(
                                text = if (adaptationSummary.strategyChanged) "Neue Strategie" else "Aktiv",
                                mood = DsMood.PRIMARY
                            )
                        }

                        Text(
                            text = adaptationSummary.controllerDecisionHeadlineDe.ifBlank {
                                "Strategie: ${adaptationSummary.strategyModeAfter.title}" +
                                    if (adaptationSummary.strategyChanged) " (angepasst)" else " (bleibt)"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )

                        if (adaptationSummary.primaryAdaptationReasonDe.isNotBlank()) {
                            Text(
                                text = adaptationSummary.primaryAdaptationReasonDe,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    // 3. WHAT CHANGES NEXT TIME
                    if (adaptationSummary.adjustedPillarsSummary.isNotEmpty() ||
                        adaptationSummary.prunedLowRoiCount > 0 ||
                        adaptationSummary.nextStintPreviewTitles.isNotEmpty()
                    ) {
                        BeatPanel {
                            Text(
                                text = "DAS ÄNDERT SICH NÄCHSTES MAL",
                                style = com.example.ui.ds.DaylightLabel,
                                color = palette.textSecondary
                            )
                            if (adaptationSummary.adjustedPillarsSummary.isNotEmpty() || adaptationSummary.prunedLowRoiCount > 0) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                ) {
                                    adaptationSummary.adjustedPillarsSummary.forEach { tag ->
                                        DsPill(text = tag, mood = DsMood.SUCCESS)
                                    }
                                    if (adaptationSummary.prunedLowRoiCount > 0) {
                                        DsPill(
                                            text = "${adaptationSummary.prunedLowRoiCount} leichte Items gefiltert",
                                            mood = DsMood.SECONDARY
                                        )
                                    }
                                }
                            }
                            adaptationSummary.nextStintPreviewTitles.take(1).forEach { line ->
                                Text(
                                    text = "Nächster Fokus: $line",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Long-term trajectory + session numbers, compact
                BeatPanel(modifier = Modifier.testTag("post_session_completion_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "C1-TRAJEKTORIE",
                            style = com.example.ui.ds.DaylightLabel,
                            color = palette.textSecondary
                        )
                        DsMonoValue(
                            text = effectiveTrajectory?.let { "$effectiveCefr · $it%" }
                                ?: trajectoryPendingLabel(adaptationSummary?.scoredAssessmentCount ?: 0),
                            color = palette.textPrimary
                        )
                    }
                    effectiveTrajectory?.let { trajectory ->
                        DsLinearProgress(
                            progress = (trajectory / 100f).coerceIn(0f, 1f),
                            mood = DsMood.SUCCESS
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.cardGap)
                    ) {
                        DsStatTile(
                            value = adaptationSummary?.retentionAccuracyPercent?.let { "$it%" } ?: "—",
                            label = "Abruf",
                            sublabel = adaptationSummary?.retentionReviewCount?.let { "$it Wdh." },
                            mood = DsMood.PRIMARY,
                            modifier = Modifier.weight(1f)
                        )
                        DsStatTile(
                            value = adaptationSummary?.transferAverageScorePercent?.let { "$it%" } ?: "—",
                            label = "Transfer",
                            sublabel = adaptationSummary?.transferAssessmentCount?.let { "$it Bew." },
                            mood = DsMood.SECONDARY,
                            modifier = Modifier.weight(1f)
                        )
                        DsStatTile(
                            value = adaptationSummary?.let { "${it.elapsedDurationMinutes}/${it.plannedDurationMinutes}m" } ?: "—",
                            label = "Zeit",
                            mood = DsMood.SUCCESS,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // ACTIONS
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            BeatPrimary(
                text = "Zurück zur Übersicht",
                onClick = onBackToHome,
                icon = AppIcon.CHEVRON_LEFT,
                testTag = "finish_session_to_home_btn"
            )
            BeatPrimary(
                text = "Nächste Sitzung direkt starten",
                onClick = onNextStint,
                mood = DsMood.SECONDARY,
                icon = AppIcon.PLAY,
                testTag = "start_next_stint_btn"
            )
            BeatGhost(
                text = "Sitzungslänge und Planung anpassen",
                onClick = onOpenEngine
            )
        }
    }
    }
}
