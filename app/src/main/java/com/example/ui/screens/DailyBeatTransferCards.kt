package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.GeminiLiveVoiceController
import com.example.audio.HybridC1AudioController
import com.example.audio.LiveConnectionState
import com.example.audio.LiveRoleplayPersona
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastRssClient
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.ui.SituationEvalUiState
import com.example.ui.components.ImprintMentalModelCanvas
import com.example.ui.components.InteractiveTacticalPitchCanvas
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.components.VisualMediationFunnelCard
import com.example.ui.components.pillarAccentColor
import com.example.ui.components.visualIllustrationResFor
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsAmberAnnotation
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMonoValue
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsProgressRing
import com.example.ui.ds.DsSkeletonLine
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsStatTile
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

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
    val palette = LocalVibePalette.current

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
        // Compact hero — glanceable, no paragraphs
        DsHeroCard(mood = DsMood.SUCCESS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)
            ) {
                DsProgressRing(
                    progress = 1f,
                    size = 64.dp,
                    mood = DsMood.SUCCESS
                ) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.SUCCESS)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    Text(
                        text = "Session geschafft",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${adaptationSummary?.elapsedDurationMinutes ?: 0} Min · $completedCount/${totalSectorsCount.coerceAtLeast(completedCount)} Sektoren" +
                            if ((adaptationSummary?.scoredAssessmentCount ?: 0) > 0)
                                " · ${adaptationSummary?.scoredAssessmentCount} bewertet"
                            else
                                " · nichts bewertet",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // §7.15–7.20: dedicated AI Coach Debrief — the core closing experience.
        // Lane 4 (29 Nov 2026): the debrief button used to appear only once the
        // async session conclusion had landed, with no loading state — the user
        // saw the completed card with no path to the debrief and could leave
        // before it appeared. While the conclusion is still running
        // (adaptationSummary == null) show the debrief as "being prepared" so
        // the user waits for it instead of leaving.
        if (adaptationSummary?.coachDebrief != null) {
            DsCard(modifier = Modifier.testTag("open_coach_debrief_btn")) {
                Text(
                    text = "SESSION DEBRIEF",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.PRIMARY)
                )
                Text(
                    text = "Du hast Fortschritte gemacht.",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Sieh, was heute gut lief, woran wir arbeiten und wie die nächste Session angepasst wird.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(DsSpace.sm))
                DsGlowButton(text = "Coach-Debrief öffnen", onClick = onOpenCoachDebrief, mood = DsMood.PRIMARY)
            }
        } else if (adaptationSummary == null) {
            DsCard(modifier = Modifier.testTag("open_coach_debrief_btn")) {
                Text(
                    text = "SESSION DEBRIEF",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.PRIMARY)
                )
                Text(
                    text = "Debrief wird vorbereitet…",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(DsSpace.sm))
                DsSkeletonLine(modifier = Modifier.fillMaxWidth())
                DsSkeletonLine(modifier = Modifier.fillMaxWidth())
            }
        }

        // §7.7: what was learned / practiced / encountered, plus the key correction.
        if (practicedSkills.isNotEmpty() || expressionsEncountered > 0 || keyCorrectionDe.isNotBlank()) {
            DsCard(modifier = Modifier.testTag("post_session_learned_card")) {
                Text(
                    text = "GELERNT & GEÜBT",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.SUCCESS)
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
                        color = palette.accentFor(DsMood.GOLD)
                    )
                }
            }
        }

        // 1. WHAT THE COACH OBSERVED — centerpiece, right after the hero
        DsCard(modifier = Modifier.testTag("post_session_diagnostic_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DEIN COACH HAT BEOBACHTET",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.SECONDARY)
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
                        text = "Dein Coach wertet die Session aus...",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    DsSkeletonLine(widthFraction = 0.85f)
                    DsSkeletonLine(widthFraction = 0.6f)
                }
            }
        }

        // 2. WHAT THE COACH DECIDED
        if (adaptationSummary != null) {
            DsCard(modifier = Modifier.testTag("post_session_adaptation_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ENTSCHEIDUNG DEINES COACHS",
                        style = DsKickerStyle,
                        color = palette.accentFor(DsMood.GOLD)
                    )
                    DsPill(
                        text = if (adaptationSummary.strategyChanged) "Neue Strategie" else "Aktiv",
                        mood = DsMood.GOLD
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
                DsCard {
                    Text(
                        text = "DAS ÄNDERT SICH NÄCHSTES MAL",
                        style = DsKickerStyle,
                        color = palette.accentFor(DsMood.PRIMARY)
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
        DsCard(modifier = Modifier.testTag("post_session_completion_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "C1-TRAJEKTORIE",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.PRIMARY)
                )
                DsMonoValue(
                    text = effectiveTrajectory?.let { "$effectiveCefr · $it%" } ?: "noch nicht eingestuft",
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

        // ACTIONS
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            DsGlowButton(
                text = "Zurück zur Übersicht",
                onClick = onBackToHome,
                icon = AppIcon.CHEVRON_LEFT,
                testTag = "finish_session_to_home_btn"
            )
            DsGlowButton(
                text = "Nächste Session direkt starten",
                onClick = onNextStint,
                mood = DsMood.SECONDARY,
                icon = AppIcon.PLAY,
                testTag = "start_next_stint_btn"
            )
            DsGhostAction(
                text = "Stint-Länge, Theme & Engine anpassen",
                onClick = onOpenEngine
            )
        }
    }
}

@Composable
private fun StintMetricPill(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
    }
}
