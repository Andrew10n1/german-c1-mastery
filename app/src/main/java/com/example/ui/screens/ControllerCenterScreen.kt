package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CommanderOverrideConfig
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.ui.AiOrchestrationUiState
import com.example.ui.ExploreUiState
import com.example.ui.components.C1RadarChart
import com.example.ui.components.DailySectorMixVisualBar
import com.example.ui.components.ErrorArchetypeChart
import com.example.ui.components.CustomSrsRetentionAndLatencyChart
import com.example.ui.components.GarageVibeGallerySelector
import com.example.ui.components.ImprintGoetheVisualMatrix
import com.example.ui.components.ImprintTelemetryTachometer
import com.example.ui.components.ParetoRoiVisualChart
import com.example.ui.components.pillarAccentColor
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SegmentedPillMenu
import com.example.ui.theme.contentColorOnAccent
import kotlin.math.roundToInt

/**
 * Engine / Pit Wall Controller Page (Tab 2):
 * Signature Garage Vibe Theme Picker (AMG Red / EQ Cyan / Porsche 911 / BVB 09),
 * Daily Session Length (5-45m), Context Track, Chrono C1 Tachometer, Flat-6 Cylinders & Goethe Visual Matrix.
 */
@Composable
fun ControllerCenterScreen(
    controlState: MasterControlState,
    selectedVibeTheme: AppVibeTheme = AppVibeTheme.PORSCHE_911,
    aiOrchestrationState: AiOrchestrationUiState,
    lastPruneCount: Int?,
    onSelectVibeTheme: (AppVibeTheme) -> Unit,
    onSelectContextTrack: (ContextTrack?) -> Unit,
    onRunAiOptimizer: () -> Unit,
    onRunParetoPruneSweep: () -> Unit,
    onRestorePrunedItem: (String) -> Unit,
    onLaunchMistakeRepair: () -> Unit,
    isSessionPreparing: Boolean = false,
    sessionPreparationError: String? = null,
    onSelectStrategy: (ControllerStrategyMode) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onStartCalibration: () -> Unit = {},
    onJumpToPillarModule: (C1Pillar) -> Unit = {},
    onOpenAiStudio: () -> Unit = {},
    onResetTelemetry: () -> Unit,
    onSetCommanderEnabled: (Boolean) -> Unit,
    onPinFocusPillar: (C1Pillar?) -> Unit,
    onToggleBeatType: (DailyBeatType) -> Unit,
    onSetAudioSpeed: (Float) -> Unit,
    onSetDifficultyOffset: (Int) -> Unit,
    onResetCommanderAutopilot: () -> Unit,
    resourceState: ExploreUiState,
    onRefreshResources: () -> Unit,
    onMoveSessionBeat: (DailyBeatType, Int) -> Unit,
    onRemoveSessionBeat: (DailyBeatType) -> Unit,
    onAddSessionBeat: (DailyBeatType) -> Unit,
    onResetSessionQueue: () -> Unit,
    onRegenerateSessionQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val pareto = controlState.paretoSummary
    val pt = controlState.precisionTelemetry
    var activeEngineTab by remember { mutableIntStateOf(0) }
    var showAdvancedPruner by remember { mutableStateOf(false) }
    var showAuditMatrix by remember { mutableStateOf(false) }
    var showResetConfirmation by remember { mutableStateOf(false) }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = { Text("Diagnose und Trainingsdaten zurücksetzen?") },
            text = {
                Text(
                    "Dabei werden Diagnose- und Sessionverlauf, SRS-Zustände, Fehlerspeicher, " +
                        "Filter, Kursfortschritt, aktive KI-Folien, KI-Wortschatz und KI-Quiz sowie " +
                        "adaptive Aufgaben und deren Evidenz gelöscht. Säulenwerte, Tageswerte " +
                        "und Kontextauswahl werden zurückgesetzt; die manuelle Session-Auswahl entfällt. " +
                        "Lernbeobachtungen, Bewertungen, Aufnahmen und Profil bleiben erhalten und " +
                        "können spätere Vorschläge weiterhin beeinflussen. Dies kann nicht rückgängig gemacht werden."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (showResetConfirmation) {
                            showResetConfirmation = false
                            onResetTelemetry()
                        }
                    },
                    modifier = Modifier.testTag("confirm_reset_diagnostics_btn")
                ) { Text("Jetzt zurücksetzen", color = palette.warningRed) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirmation = false },
                    modifier = Modifier.testTag("cancel_reset_diagnostics_btn")
                ) { Text("Abbrechen") }
            }
        )
    }

    AmbientVibeBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sleek sliding segmented pill switcher
            val engineSubTabs = listOf("Stil & Ziel", "Grafik & Status", "Steuerung")
            SegmentedPillMenu(
                options = engineSubTabs,
                selectedIndex = activeEngineTab,
                onSelect = { activeEngineTab = it },
                testTagPrefix = "engine_subtab"
            )

            AnimatedContent(
                targetState = activeEngineTab,
                transitionSpec = {
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)))
                        .togetherWith(fadeOut(tween(150)))
                },
                label = "engineSubTabContent"
            ) { tabIdx ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (tabIdx) {
                        0 -> {
                            // SUB-TAB 0: Stil & Ziel (Themes, Session Length, Context Track, AI Stint Builder)
                            GarageVibeGallerySelector(
                                selectedTheme = selectedVibeTheme,
                                onSelectTheme = onSelectVibeTheme
                            )

            // 2. Daily Session Length & Context Controller Card
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.3.dp, palette.primaryAccent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Crossfade(
                        targetState = palette.heroDrawableRes,
                        animationSpec = tween(550, easing = FastOutSlowInEasing),
                        label = "engineBackdrop"
                    ) { drawableId ->
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = "Engine Controller",
                            contentScale = ContentScale.Crop,
                            alpha = 0.36f,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        palette.imprintStageBg.copy(alpha = 0.96f),
                                        palette.imprintStageBg.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.primaryAccent)
                                Text(
                                    text = "DEIN TRAININGS-COCKPIT",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryAccent
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = palette.secondaryAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${controlState.dailySessionQueue.size} Schritte / Session",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondaryAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = palette.imprintStageText, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Tägliche Stint-Länge",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.imprintStageText
                                )
                            }
                            Text(
                                text = "${controlState.dailyGoalMinutes} Min.",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryAccent
                            )
                        }

                        Slider(
                            value = controlState.dailyGoalMinutes.toFloat(),
                            onValueChange = { onUpdateDailyGoal(it.roundToInt()) },
                            valueRange = 5f..45f,
                            steps = 7,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.primaryAccent,
                                activeTrackColor = palette.primaryAccent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier.testTag("daily_goal_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5 to "Sprint 5m", 15 to "15m", 25 to "25m", 35 to "Profi 35m").forEach { (mins, label) ->
                                val active = controlState.dailyGoalMinutes == mins
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onUpdateDailyGoal(mins) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) palette.primaryAccent else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (active) palette.primaryAccent else Color.White.copy(alpha = 0.2f))
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) contentColorOnAccent(palette.primaryAccent) else palette.imprintStageText,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (controlState.isAutoRotateTrack) {
                                "KONTEXT-ROTATION (AUTO · AKTUELL: ${controlState.selectedContextTrack.shortLabel.uppercase()})"
                            } else {
                                "KONTEXT MANUELL FIXIERT (${controlState.selectedContextTrack.shortLabel.uppercase()})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.imprintStageSubtext
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val autoActive = controlState.isAutoRotateTrack
                            Surface(
                                modifier = Modifier
                                    .testTag("track_chip_AUTO")
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { onSelectContextTrack(null) },
                                shape = RoundedCornerShape(99.dp),
                                color = if (autoActive) palette.secondaryAccent else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, if (autoActive) palette.secondaryAccent else Color.White.copy(alpha = 0.22f))
                            ) {
                                Text(
                                    text = "↻ Auto-Rotation",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (autoActive) contentColorOnAccent(palette.secondaryAccent) else palette.imprintStageText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }

                            ContextTrack.entries.forEach { track ->
                                val selected = !controlState.isAutoRotateTrack && track == controlState.selectedContextTrack
                                val autoCurrent = controlState.isAutoRotateTrack && track == controlState.selectedContextTrack
                                val tag = when (track) {
                                    ContextTrack.ENGINEERING -> "⚡ AMG · 911"
                                    ContextTrack.COACHING -> "⚽ BVB · Taktik"
                                    ContextTrack.SOCIAL -> "🥨 Esslingen"
                                    ContextTrack.GENERAL -> "🏛 Alltag"
                                }
                                Surface(
                                    modifier = Modifier
                                        .testTag("track_chip_${track.id}")
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { onSelectContextTrack(if (selected) null else track) },
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (selected) palette.secondaryAccent else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            selected -> palette.secondaryAccent
                                            autoCurrent -> palette.primaryAccent.copy(alpha = 0.7f)
                                            else -> Color.White.copy(alpha = 0.22f)
                                        }
                                    )
                                ) {
                                    Text(
                                        text = if (autoCurrent) "$tag ●" else tag,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) contentColorOnAccent(palette.secondaryAccent) else palette.imprintStageText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onRunAiOptimizer,
                            enabled = aiOrchestrationState !is AiOrchestrationUiState.Running,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ai_curriculum_optimizer_btn")
                        ) {
                            val btnFg = contentColorOnAccent(palette.primaryAccent)
                            if (aiOrchestrationState is AiOrchestrationUiState.Running) {
                                CircularProgressIndicator(color = btnFg, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("KI optimiert Stint-Rotation...", color = btnFg)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = btnFg, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("AI 80/20 Stint-Inhalte optimieren", color = btnFg)
                            }
                        }
                        Text(
                            text = "Erstellt KI-Vorschläge und kann Strategie, Schwierigkeitsstufen und Inhaltssperren ändern. KI-Inhalte sind nicht unabhängig verifiziert; bitte kritisch prüfen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.imprintStageSubtext
                        )
                    }
                }
            }

            // Live Firebase AI Orchestration Feedback
            when (aiOrchestrationState) {
                is AiOrchestrationUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.warningRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, palette.warningRed)
                    ) {
                        Text(
                            text = aiOrchestrationState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.warningRed,
                            modifier = Modifier.fillMaxWidth().padding(14.dp)
                        )
                    }
                }
                is AiOrchestrationUiState.Success -> {
                    val rep = aiOrchestrationState.report
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.tertiaryAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.2.dp, palette.tertiaryAccent)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "KI-VORSCHLÄGE GESPEICHERT · AUSWAHL KANN VARIIEREN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.tertiaryAccent
                            )
                            Text(rep.executiveSummary, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                    }
                }
                else -> Unit
            }

                            // Compact Quick Summary Strip linking cleanly to Graphics & Coach tabs
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.borderStroke),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { activeEngineTab = 1 }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "C1 ${if (controlState.hasFunctionalReadinessEvidence) "${controlState.functionalC1ReadinessPercent}%" else "ohne Evidenz"} · Prüfung ${if (controlState.hasExamReadinessEvidence) "${controlState.examReadinessPercent}%" else "ohne Evidenz"}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${pareto.activeMistakesCount} offene Fokus-Punkte · Diagramme ansehen",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Text(
                                        text = "Grafik →",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryAccent
                                    )
                                }
                            }
                        }

                        1 -> {
                            // SUB-TAB 1: Grafik & Status (Tachometer, Graphs, 6-Pillar Grid)

            if (controlState.hasFunctionalReadinessEvidence && controlState.hasExamReadinessEvidence) {
                ImprintTelemetryTachometer(
                    functionalPercent = controlState.functionalC1ReadinessPercent,
                    examPercent = controlState.examReadinessPercent,
                    precisionPercent = pt.diagnosticPrecisionPercent,
                    automaticityPercent = pt.automaticityIndexPercent
                )
            } else {
                Text(
                    text = "Readiness-Anzeige: " +
                        "C1 ${if (controlState.hasFunctionalReadinessEvidence) "${controlState.functionalC1ReadinessPercent}%" else "noch keine passende Evidenz"} · " +
                        "Prüfung ${if (controlState.hasExamReadinessEvidence) "${controlState.examReadinessPercent}%" else "noch keine passende Evidenz"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }

            // Sector Time & EV/min Visual Distribution Bar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    DailySectorMixVisualBar(beats = controlState.dailySessionQueue)
                }
            }

            // Interactive 3-Graph Telemetry Analytics Suite (6-Pillar Radar / SRS & Latency / Pareto 80-20)
            var activeTelemetryGraphTab by remember { mutableIntStateOf(0) }
            val telemetryTabs = listOf("6-Säulen Radar", "SRS & Latenz", "Pareto 80/20")
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.2.dp, palette.primaryAccent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("engine_telemetry_graph_suite")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(99.dp))
                            .background(palette.elevatedSurface)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        telemetryTabs.forEachIndexed { idx, tabLabel ->
                            val selected = activeTelemetryGraphTab == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { activeTelemetryGraphTab = idx }
                                    .testTag("telemetry_graph_tab_$idx"),
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) palette.primaryAccent else Color.Transparent
                            ) {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) contentColorOnAccent(palette.primaryAccent) else palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = activeTelemetryGraphTab,
                        transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(180))) },
                        label = "telemetryGraphSwitch"
                    ) { tabIdx ->
                        if (controlState.pillarSnapshots.none { it.attemptsCount > 0 }) {
                            Text(
                                text = "Säulenprofile erscheinen nach passenden bewerteten Aufgaben.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        } else {
                            when (tabIdx) {
                                0 -> C1RadarChart(snapshots = controlState.pillarSnapshots)
                                1 -> CustomSrsRetentionAndLatencyChart(
                                    snapshots = controlState.pillarSnapshots,
                                    precisionTelemetry = pt
                                )
                                else -> ParetoRoiVisualChart(snapshots = controlState.pillarSnapshots)
                            }
                        }
                    }
                }
            }

            // Error Archetype & Remediation Friction Chart
            ErrorArchetypeChart(errorStats = controlState.errorStats)

            // 5. 6-Säulen C1 Stärke
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "6-Säulen C1 Stärke",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "C1 ${if (controlState.hasFunctionalReadinessEvidence) "${controlState.functionalC1ReadinessPercent}%" else "—"} · Prüfung ${if (controlState.hasExamReadinessEvidence) "${controlState.examReadinessPercent}%" else "—"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.secondaryAccent
                    )
                }

                controlState.pillarSnapshots.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { snap ->
                            FlatSixCylinderTile(snap = snap, modifier = Modifier.weight(1f))
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
                        }

                        else -> {
                            // SUB-TAB 2: Steuerung & Matrix (Visible Coach Decisions, Commander Deck, Strategy, Pruner & Audit Matrix)
                            SessionQueueEditorDeck(
                                controlState = controlState,
                                onMove = onMoveSessionBeat,
                                onRemove = onRemoveSessionBeat,
                                onAdd = onAddSessionBeat,
                                onReset = onResetSessionQueue,
                                onRegenerate = onRegenerateSessionQueue
                            )

                            Button(
                                onClick = onLaunchMistakeRepair,
                                enabled = !isSessionPreparing && controlState.dailySessionQueue.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                                modifier = Modifier.fillMaxWidth().testTag("controller_start_session_btn")
                            ) {
                                Text(
                                    if (isSessionPreparing) "Session wird vorbereitet …" else "Konfigurierte Session starten",
                                    color = contentColorOnAccent(palette.primaryAccent)
                                )
                            }
                            sessionPreparationError?.let { error ->
                                Text("Vorbereitung fehlgeschlagen: $error", color = palette.warningRed, style = MaterialTheme.typography.bodySmall)
                            }

                            ControllerResourceDeck(
                                state = resourceState,
                                onRefresh = onRefreshResources
                            )

                            VisibleControllerFeedbackCard(controlState = controlState)

                            ControllerCommanderDeck(
                                config = controlState.commanderConfig,
                                pillarSnapshots = controlState.pillarSnapshots,
                                onSetCommanderEnabled = onSetCommanderEnabled,
                                onPinFocusPillar = onPinFocusPillar,
                                onToggleBeatType = onToggleBeatType,
                                onSetAudioSpeed = onSetAudioSpeed,
                                onSetDifficultyOffset = onSetDifficultyOffset,
                                onResetAutopilot = onResetCommanderAutopilot
                            )

            // 4. Controller Strategy Selector
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Lernstrategie",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    ControllerStrategyMode.entries.forEach { mode ->
                        val selected = mode == controlState.strategyMode
                        val itemScale by animateFloatAsState(
                            targetValue = if (selected) 1f else 0.99f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "stratScale"
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(itemScale)
                                .testTag("strategy_mode_${mode.id}")
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectStrategy(mode) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) palette.primaryAccent.copy(alpha = 0.14f) else palette.elevatedSurface,
                            border = BorderStroke(1.2.dp, if (selected) palette.primaryAccent else palette.borderStroke)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.primaryAccent else palette.textPrimary
                                    )
                                    Text(
                                        text = mode.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 6. Collapsible Low-ROI Pruner, Mistakes & Telemetry Reset
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { showAdvancedPruner = !showAdvancedPruner }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.secondaryAccent)
                            Column {
                                Text("Filter, Fehlerspeicher & Reset", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    text = "${pareto.activeMistakesCount} Fehler · ${pareto.prunedItemsCount} ausgesiebt (${pareto.minutesSavedByPruning}m gespart)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showAdvancedPruner) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.textSecondary
                        )
                    }

                    AnimatedVisibility(
                        visible = showAdvancedPruner,
                        enter = expandVertically(tween(300)) + fadeIn(tween(300)),
                        exit = shrinkVertically(tween(240)) + fadeOut(tween(220))
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (controlState.unresolvedMistakes.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.BuildCircle, contentDescription = null, tint = palette.warningRed, modifier = Modifier.size(16.dp))
                                    Text("Aktive Fehler (Sektor 1 Priorität):", style = MaterialTheme.typography.labelSmall, color = palette.warningRed)
                                }
                                controlState.unresolvedMistakes.take(3).forEach { m ->
                                    Text(
                                        text = "• ✕ ${m.wrongChoice} → ✓ ${m.correctForm}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onRunParetoPruneSweep,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pareto_prune_sweep_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("80/20 Low-ROI Filter ausführen")
                            }

                            if (lastPruneCount != null) {
                                Text(
                                    text = if (lastPruneCount > 0) "$lastPruneCount einfache Items aus Stints entfernt."
                                    else "Stint-Pool ist bereits optimal gefiltert.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.tertiaryAccent
                                )
                            }

                            controlState.prunedItems.take(3).forEach { pruned ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = pruned.titleLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRestorePrunedItem(pruned.contentId) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = "Wiederherstellen", tint = palette.secondaryAccent)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showResetConfirmation = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_diagnostics_btn")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = palette.warningRed)
                                Spacer(Modifier.width(8.dp))
                                Text("Diagnose und Trainingsdaten zurücksetzen", color = palette.warningRed)
                            }
                        }
                    }
                }
            }

            // 7. 365-Tage Release-Audit & Visual Goethe C1 Matrix
            controlState.yearAuditReport?.let { audit ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.imprintStageBg,
                    border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { showAuditMatrix = !showAuditMatrix }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "365-TAGE GOETHE C1 MATRIX",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondaryAccent
                                )
                                Text(
                                    text = "${audit.totalMultiSpeakerScenarios} Szenen · ${audit.totalLiveMediaMissions} Podcasts/YT · ${audit.totalContextualVocabChunks} Chunks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.imprintStageSubtext
                                )
                            }
                            Icon(
                                imageVector = if (showAuditMatrix) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Audit Matrix",
                                tint = palette.secondaryAccent
                            )
                        }

                        AnimatedVisibility(
                            visible = showAuditMatrix,
                            enter = expandVertically(tween(320)) + fadeIn(tween(320)),
                            exit = shrinkVertically(tween(240)) + fadeOut(tween(220))
                        ) {
                            Column(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ImprintGoetheVisualMatrix(modules = audit.goetheExamMatrix)
                            }
                        }
                    }
                }
            }

                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Controller-specific deck: launching the edited queue is a separate, always-visible action. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControllerCommanderDeck(
    config: CommanderOverrideConfig,
    pillarSnapshots: List<PillarDiagnosticSnapshot>,
    onSetCommanderEnabled: (Boolean) -> Unit,
    onPinFocusPillar: (C1Pillar?) -> Unit,
    onToggleBeatType: (DailyBeatType) -> Unit,
    onSetAudioSpeed: (Float) -> Unit,
    onSetDifficultyOffset: (Int) -> Unit,
    onResetAutopilot: () -> Unit
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("commander_control_deck"),
        shape = RoundedCornerShape(24.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.dp, if (config.commanderEnabled) palette.primaryAccent else palette.borderStroke)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (config.commanderEnabled) "COMMANDER MODUS AKTIV" else "AUTOPILOT · COMMANDER STEUERUNG",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    Text("Fokus und Session-Mix steuern", style = MaterialTheme.typography.bodySmall, color = palette.imprintStageSubtext)
                }
                Switch(
                    checked = config.commanderEnabled,
                    onCheckedChange = onSetCommanderEnabled,
                    modifier = Modifier.testTag("commander_mode_switch")
                )
            }
            if (config.commanderEnabled) {
                TextButton(onClick = onResetAutopilot, modifier = Modifier.testTag("commander_reset_btn")) {
                    Text("Auf Autopilot zurücksetzen")
                }
            }

            Text("FOKUS-SÄULE", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ControllerCommanderChoice(
                    label = "Auto 80/20",
                    selected = config.pinnedFocusPillar == null,
                    enabled = config.pinnedFocusPillar != null,
                    tag = "cmd_pillar_auto",
                    onClick = { onPinFocusPillar(null) }
                )
                pillarSnapshots.forEach { snap ->
                    val selected = config.pinnedFocusPillar == snap.pillar
                    ControllerCommanderChoice(
                        label = snap.pillar.shortLabel,
                        selected = selected,
                        tag = "cmd_pillar_${snap.pillar.id}",
                        onClick = { onPinFocusPillar(if (selected) null else snap.pillar) }
                    )
                }
            }

            Text("AKTIVE SEKTOREN (${config.enabledBeatTypes.size}/${DailyBeatType.entries.size})", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DailyBeatType.entries.forEach { type ->
                    val selected = type in config.enabledBeatTypes
                    ControllerCommanderChoice(
                        label = type.shortSectorLabel,
                        selected = selected,
                        enabled = !selected || config.enabledBeatTypes.size > 1,
                        tag = "cmd_beat_${type.name}",
                        onClick = { onToggleBeatType(type) }
                    )
                }
            }
            Text("Mindestens ein Sektortyp bleibt ausgewählt.", style = MaterialTheme.typography.bodySmall, color = palette.imprintStageSubtext)

            Text("AUDIO-TEMPO", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.90f to "0.9×", 1.00f to "Auto", 1.15f to "1.15×").forEachIndexed { index, (speed, label) ->
                    ControllerCommanderChoice(
                        label = label,
                        selected = kotlin.math.abs(config.audioSpeedBias - speed) < 0.04f,
                        tag = "cmd_speed_$index",
                        onClick = { onSetAudioSpeed(speed) }
                    )
                }
            }
            Text("SCHWIERIGKEIT", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(-1 to "−1 Klar", 0 to "Auto", 1 to "+1 C1+").forEach { (offset, label) ->
                    ControllerCommanderChoice(
                        label = label,
                        selected = config.difficultyOffset == offset,
                        tag = "cmd_difficulty_$offset",
                        onClick = { onSetDifficultyOffset(offset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ControllerCommanderChoice(
    label: String,
    selected: Boolean,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.testTag(tag).defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) palette.primaryAccent else palette.imprintStageSurface,
        border = BorderStroke(1.dp, if (selected) palette.primaryAccent else palette.borderStroke)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) contentColorOnAccent(palette.primaryAccent) else palette.imprintStageText
            )
        }
    }
}

@Composable
private fun FlatSixCylinderTile(
    snap: PillarDiagnosticSnapshot,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val accent = if (snap.isParetoVital20) palette.primaryAccent else pillarAccentColor(snap.pillar)
    val animMastery by animateFloatAsState(
        targetValue = if (snap.attemptsCount > 0) (snap.mastery / 100f).coerceIn(0.06f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 120f),
        label = "cyl_${snap.pillar.id}"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = BorderStroke(
            width = if (snap.isParetoVital20) 1.5.dp else 1.dp,
            color = if (snap.isParetoVital20) palette.primaryAccent.copy(alpha = 0.65f) else palette.borderStroke
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(46.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 4.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    drawArc(
                        color = accent.copy(alpha = 0.18f),
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent,
                        startAngle = 140f,
                        sweepAngle = 260f * animMastery,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = if (snap.attemptsCount > 0) "${snap.mastery.roundToInt()}%" else "—",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (snap.attemptsCount > 0) accent else palette.textSecondary
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = snap.pillar.shortLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (snap.attemptsCount > 0) {
                        if (snap.isParetoVital20) "★ Vital · L${snap.targetDifficultyTier}" else "Tier L${snap.targetDifficultyTier}"
                    } else {
                        "Noch nicht bewertet"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (snap.attemptsCount > 0) accent else palette.textSecondary
                )
            }
        }
    }
}
