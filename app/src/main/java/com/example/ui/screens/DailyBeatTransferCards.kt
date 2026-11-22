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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.ui.components.ImprintLiveWaveformBars
import com.example.ui.components.ImprintMentalModelCanvas
import com.example.ui.components.InteractiveTacticalPitchCanvas
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.components.VisualMediationFunnelCard
import com.example.ui.components.pillarAccentColor
import com.example.ui.components.visualIllustrationResFor
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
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
import com.example.ui.theme.contentColorOnAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmbeddedTextbookBlueprintBeat(
    beat: DailySessionBeat,
    activeTrack: ContextTrack,
    onSpeakPhrase: (String) -> Unit,
    onRecordStep: (String, String) -> Unit,
    onSectorDone: () -> Unit
) {
    val palette = LocalVibePalette.current
    val uItem = beat.repoUnit ?: return
    val unit = uItem.unit
    val deck = unit.visualDeck
    val transform = deck?.contextTransforms?.get(activeTrack)
        ?: deck?.contextTransforms?.values?.firstOrNull()
    val puzzle = deck?.clausePuzzle

    val selectedTiles = remember(unit.id) { mutableStateListOf<String>() }
    var puzzleSolved by remember(unit.id) { mutableStateOf(puzzle == null) }
    var activeStepIdx by remember(unit.id) { mutableIntStateOf(0) }
    val unitAccent = pillarAccentColor(unit.mappedPillar)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Illustrated Context & B2->C1 Contrast Banner
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.imprintStageBg,
            border = BorderStroke(1.2.dp, palette.secondaryAccent.copy(alpha = 0.55f))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = visualIllustrationResFor(track = activeTrack)),
                    contentDescription = activeTrack.titleDe,
                    contentScale = ContentScale.Crop,
                    alpha = 0.36f,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.imprintStageBg.copy(alpha = 0.62f), palette.imprintStageBg.copy(alpha = 0.96f))
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${unit.bookBridge?.shortBookBadge ?: "C1 LEHRWERK"} · ${activeTrack.shortLabel.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    Text(
                        text = unit.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.imprintStageText
                    )

                    if (transform != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = palette.warningRed.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("✕ FLACH (B2)", style = MaterialTheme.typography.labelSmall, color = palette.warningRed)
                                    Text(transform.avoidPhrase, style = MaterialTheme.typography.bodySmall, color = palette.imprintStageText)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSpeakPhrase(transform.c1Phrase) },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.tertiaryAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.2.dp, palette.tertiaryAccent)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Anhören", tint = palette.tertiaryAccent, modifier = Modifier.size(14.dp))
                                        Text("✓ SOUVERÄN C1", style = MaterialTheme.typography.labelSmall, color = palette.tertiaryAccent)
                                    }
                                    Text(transform.c1Phrase, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Imprint Animated Geometric Mental Model Diagram + 3-Step Explorer
        if (deck != null && deck.steps.isNotEmpty()) {
            val safeIdx = activeStepIdx.coerceIn(0, deck.motionSpec.revealOrder.lastIndex)
            val stepIndex = deck.motionSpec.revealOrder[safeIdx]
            val currentStep = deck.steps[stepIndex]

            ImprintMentalModelCanvas(
                diagramType = deck.diagramType,
                modelTitle = deck.modelTitle,
                visualHook = deck.visualHook,
                nodes = currentStep.nodes,
                highlightIndex = deck.motionSpec.highlightSequence
                    .getOrElse(safeIdx) { currentStep.highlightIndex },
                motionSpec = deck.motionSpec,
                accent = unitAccent
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                deck.motionSpec.revealOrder.forEachIndexed { idx, contentIndex ->
                    val step = deck.steps[contentIndex]
                    val sel = idx == safeIdx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { activeStepIdx = idx },
                        shape = RoundedCornerShape(14.dp),
                        color = if (sel) unitAccent.copy(alpha = 0.15f) else palette.cardSurface,
                        border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) unitAccent else palette.borderStroke)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = step.tag.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) unitAccent else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.elevatedSurface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, unitAccent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = unitAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = currentStep.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
            }
        }

        if (puzzle != null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SATZKLAMMER-SNAP · BAUSTEINE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                        if (selectedTiles.isNotEmpty() && !puzzleSolved) {
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.warningRed,
                                modifier = Modifier.clickable { selectedTiles.clear() }
                            )
                        }
                    }
                    Text(puzzle.instruction, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.imprintStageBg,
                        border = BorderStroke(1.2.dp, if (puzzleSolved) palette.tertiaryAccent else palette.borderStroke),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = puzzleSolved) {
                                onSpeakPhrase(puzzle.targetOrder.joinToString(" "))
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (puzzleSolved) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Satz anhören", tint = palette.tertiaryAccent, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = if (selectedTiles.isEmpty()) "Tippen Sie die Bausteine in C1-Reihenfolge an…"
                                else selectedTiles.joinToString(" "),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (puzzleSolved) palette.tertiaryAccent else palette.imprintStageText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        puzzle.tiles.forEach { tile ->
                            val used = tile in selectedTiles
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !used && !puzzleSolved) {
                                        selectedTiles.add(tile)
                                        if (selectedTiles.size == puzzle.targetOrder.size) {
                                            if (selectedTiles.toList() == puzzle.targetOrder) {
                                                puzzleSolved = true
                                                onRecordStep(unit.id, "VISUAL")
                                                onRecordStep(unit.id, "PUZZLE")
                                                onSpeakPhrase(puzzle.targetOrder.joinToString(" "))
                                            } else {
                                                selectedTiles.clear()
                                            }
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (used) palette.elevatedSurface.copy(alpha = 0.45f) else palette.secondaryAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, if (used) palette.borderStroke else palette.secondaryAccent)
                            ) {
                                Text(
                                    text = tile,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (used) palette.textSecondary else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = puzzleSolved,
                        enter = expandVertically(tween(280)) + fadeIn(tween(280))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.tertiaryAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.tertiaryAccent)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.tertiaryAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = puzzle.syntaxRule,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (puzzleSolved) {
            Button(
                onClick = onSectorDone,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("next_sector_btn")
            ) {
                Text(
                    "Satzbau sitzt · Nächster Sektor →",
                    color = contentColorOnAccent(palette.primaryAccent),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StintCompletedCard(
    completedCount: Int,
    totalSectorsCount: Int = completedCount,
    overallIndexPercent: Int,
    cefrLevel: String = "C1.1",
    hasScoredEvidence: Boolean = false,
    adaptationSummary: PostSessionAdaptationSummary?,
    onBackToHome: () -> Unit = {},
    onNextStint: () -> Unit,
    onOpenEngine: () -> Unit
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
                    Text(
                        text = adaptationSummary.automaticityVerdictDe,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = palette.accentFor(DsMood.SECONDARY)
                    )
                    Text(
                        text = "Dein Coach wertet die Session aus...",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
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
        shape = RoundedCornerShape(14.dp),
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
