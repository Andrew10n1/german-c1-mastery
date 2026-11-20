package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MasterControlState
import com.example.ui.ArenaMode
import com.example.ui.ArenaUiState
import com.example.ui.components.C1RadarChart
import com.example.ui.components.VisualConceptInfographic
import com.example.ui.components.pillarAccentColor
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.PulsingStatusDot
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.tactilePressScale
import kotlin.math.roundToInt

@Composable
fun DiagnosticArenaScreen(
    controlState: MasterControlState,
    arenaState: ArenaUiState,
    onStartSession: (ArenaMode) -> Unit,
    onSelectOption: (Int) -> Unit,
    onSubmitAnswer: () -> Unit,
    onDismissIntervention: () -> Unit,
    onAdvanceQuestion: () -> Unit,
    onOpenAiForge: () -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val palette = LocalVibePalette.current

    LaunchedEffect(Unit) {
        if (arenaState.currentItem == null) {
            onStartSession(ArenaMode.ADAPTIVE_CAT)
        }
    }

    AmbientVibeBackdrop(
        accentColor = palette.primaryAccent,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with Luxury Glass Backdrop
                LuxuryGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .testTag("arena_back_button")
                                .tactilePressScale()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Roadmap",
                                tint = palette.textPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PulsingStatusDot(color = palette.primaryAccent, size = 7.dp)
                                Text(
                                    text = arenaState.mode.title.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryAccent
                                )
                            }
                            Text(
                                text = "Adaptive CAT Arena",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.elevatedSurface,
                            border = BorderStroke(1.dp, palette.borderStroke)
                        ) {
                            Text(
                                text = if (controlState.hasScoredSkillEvidence) {
                                    "${controlState.cefrLevel} · ${controlState.overallC1Index.roundToInt()}%"
                                } else {
                                    "Noch keine bewertete Sprach-Evidenz"
                                },
                                style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // 4 High-ROI Arena Mode Switcher Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArenaModePill(
                        label = "80/20 CAT",
                        selected = arenaState.mode == ArenaMode.ADAPTIVE_CAT,
                        onClick = { onStartSession(ArenaMode.ADAPTIVE_CAT) },
                        modifier = Modifier.weight(1f).testTag("arena_mode_cat")
                    )
                    ArenaModePill(
                        label = "Fix (${controlState.paretoSummary.activeMistakesCount})",
                        selected = arenaState.mode == ArenaMode.MISTAKE_REPAIR,
                        onClick = { onStartSession(ArenaMode.MISTAKE_REPAIR) },
                        modifier = Modifier.weight(1f).testTag("arena_mode_repair")
                    )
                    ArenaModePill(
                        label = "Sweep",
                        selected = arenaState.mode == ArenaMode.CALIBRATION_SWEEP,
                        onClick = { onStartSession(ArenaMode.CALIBRATION_SWEEP) },
                        modifier = Modifier.weight(1f).testTag("arena_mode_sweep")
                    )
                    ArenaModePill(
                        label = "AI Drills",
                        selected = arenaState.mode == ArenaMode.AI_CUSTOM_DRILLS,
                        onClick = onOpenAiForge,
                        modifier = Modifier.weight(1f).testTag("arena_mode_ai")
                    )
                }

                if (arenaState.sessionFinished) {
                    LuxuryGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        elevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.Radar,
                                contentDescription = "Calibration Complete",
                                tint = palette.tertiaryAccent,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = "DiagnosticController Recalibrated",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Accuracy: ${arenaState.correctInSession}/${arenaState.totalQuestions} · " +
                                    "C1-Index: ${if (controlState.hasScoredSkillEvidence) "${controlState.overallC1Index.roundToInt()}% (intern)" else "noch nicht eingestuft"} · " +
                                    "Pruned: ${controlState.paretoSummary.prunedItemsCount}",
                                style = MonoTelemetryStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                                color = palette.textSecondary
                            )

                            C1RadarChart(snapshots = controlState.pillarSnapshots)

                            Button(
                                onClick = { onStartSession(arenaState.mode) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primaryAccent,
                                    contentColor = contentColorOnAccent(palette.primaryAccent)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("arena_restart_button")
                                    .tactilePressScale()
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Launch Next 80/20 Set", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (arenaState.interventionSlide != null) {
                    val slide = arenaState.interventionSlide
                    LuxuryGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        backgroundColor = palette.primaryAccent.copy(alpha = 0.10f),
                        borderColor = palette.primaryAccent,
                        elevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Psychology,
                                    contentDescription = "Controller Scaffolding",
                                    tint = palette.primaryAccent
                                )
                                Text(
                                    text = "CONTROLLER VISUAL INTERVENTION",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryAccent
                                )
                            }
                            Text(
                                text = "Consecutive errors detected — DiagnosticController injected this visual rule for ${slide.pillar.titleDe}:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = slide.headline,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            VisualConceptInfographic(
                                diagramType = slide.diagramType,
                                formulaBefore = slide.formulaBefore,
                                formulaAfter = slide.formulaAfter,
                                highlightRule = slide.highlightRule
                            )
                            Text(
                                text = slide.keyInsight,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Button(
                                onClick = {
                                    onDismissIntervention()
                                    onAdvanceQuestion()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primaryAccent,
                                    contentColor = contentColorOnAccent(palette.primaryAccent)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("intervention_continue_button")
                                    .tactilePressScale()
                            ) {
                                Text("Got the Visual — Continue CAT", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    val item = arenaState.currentItem
                    if (item != null) {
                        val accent = pillarAccentColor(item.pillar)
                        val snap = controlState.pillarSnapshots.find { it.pillar == item.pillar }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Probe ${arenaState.questionNumber}/${arenaState.totalQuestions}",
                                    style = MonoTelemetryStyle.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = "Tier L${item.difficulty}/4 · ROI ${(snap?.roiScore ?: 25f).roundToInt()} pts",
                                    style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { arenaState.questionNumber.toFloat() / arenaState.totalQuestions.coerceAtLeast(1) },
                                color = accent,
                                trackColor = accent.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                        }

                        LuxuryGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            elevation = 4.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = item.pillar.shortLabel.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (snap?.isParetoVital20 == true) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.primaryAccent.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "80/20 VITAL",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.primaryAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (item.isAiGenerated) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.secondaryAccent.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.5f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = palette.secondaryAccent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    "AI PROBE",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.secondaryAccent
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = item.promptDe,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.elevatedSurface,
                                    border = BorderStroke(1.dp, palette.borderStroke)
                                ) {
                                    Text(
                                        text = item.contextSnippet,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    )
                                }

                                item.options.forEachIndexed { idx, opt ->
                                    val selected = arenaState.selectedOptionIndex == idx
                                    val isCorrect = idx == item.correctIndex
                                    val bgColor = when {
                                        !arenaState.isSubmitted && selected -> palette.primaryAccent.copy(alpha = 0.16f)
                                        !arenaState.isSubmitted -> palette.cardSurface
                                        isCorrect -> palette.tertiaryAccent.copy(alpha = 0.18f)
                                        selected -> palette.errorColor.copy(alpha = 0.18f)
                                        else -> palette.cardSurface
                                    }
                                    val borderColor = when {
                                        !arenaState.isSubmitted && selected -> palette.primaryAccent
                                        !arenaState.isSubmitted -> palette.borderStroke
                                        isCorrect -> palette.tertiaryAccent
                                        selected -> palette.errorColor
                                        else -> palette.borderStroke.copy(alpha = 0.4f)
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("arena_option_$idx")
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !arenaState.isSubmitted) {
                                                onSelectOption(idx)
                                            }
                                            .tactilePressScale(0.98f),
                                        shape = RoundedCornerShape(14.dp),
                                        color = bgColor,
                                        border = BorderStroke(if (selected || (arenaState.isSubmitted && isCorrect)) 1.8.dp else 1.dp, borderColor)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = opt,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = if (selected || (arenaState.isSubmitted && isCorrect)) FontWeight.SemiBold else FontWeight.Normal
                                                ),
                                                color = palette.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (arenaState.isSubmitted && isCorrect) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = palette.tertiaryAccent)
                                            } else if (arenaState.isSubmitted && selected && !isCorrect) {
                                                Icon(Icons.Rounded.Cancel, contentDescription = "Incorrect", tint = palette.errorColor)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (arenaState.isSubmitted) {
                            val wasCorrect = arenaState.selectedOptionIndex == item.correctIndex
                            LuxuryGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                borderColor = if (wasCorrect) palette.tertiaryAccent else palette.errorColor,
                                elevation = 3.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (wasCorrect) "✓ Mastery & Difficulty Tier Calibrated" else "✕ Added to Surgical Mistake Repair Ledger (${item.archetype.shortCode})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (wasCorrect) palette.tertiaryAccent else palette.errorColor
                                    )
                                    Text(
                                        text = item.explanationDe,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = item.explanationEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                    VisualConceptInfographic(
                                        diagramType = item.visualDiagram,
                                        formulaBefore = item.contextSnippet,
                                        formulaAfter = item.options[item.correctIndex],
                                        highlightRule = item.archetype.labelDe
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = item.trapNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.primaryAccent
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (!arenaState.isSubmitted) onSubmitAnswer() else onAdvanceQuestion()
                            },
                            enabled = arenaState.selectedOptionIndex != null || arenaState.isSubmitted,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryAccent,
                                contentColor = contentColorOnAccent(palette.primaryAccent)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("arena_primary_action")
                                .tactilePressScale()
                        ) {
                            Text(
                                if (!arenaState.isSubmitted) "Evaluate & Adapt Difficulty"
                                else if (arenaState.questionNumber >= arenaState.totalQuestions) "View Diagnostic Summary"
                                else "Next High-ROI Probe",
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ArenaModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val bg = if (selected) palette.primaryAccent else palette.elevatedSurface
    val text = if (selected) contentColorOnAccent(palette.primaryAccent) else palette.textSecondary
    val border = if (selected) palette.primaryAccent else palette.borderStroke

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .tactilePressScale(0.96f),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
