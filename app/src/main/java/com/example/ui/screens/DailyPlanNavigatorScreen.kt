package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.DragAndDropSource
import androidx.compose.foundation.gestures.dragAndDropTarget
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.CognitiveLoadLevel
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1Pillar
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.tactilePressScale
import kotlin.math.roundToInt

/**
 * Daily Plan Navigator - Visualizes the full sequenced daily loop before execution.
 * Shows all sectors (2-6) with beat types, EVPM scores, controller reasoning, and adaptations.
 * Commander mode enables drag-reorder, beat-type toggles, and pillar pinning.
 */
@Composable
fun DailyPlanNavigatorScreen(
    controlState: MasterControlState,
    onStartSession: () -> Unit,
    onBackToCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val queue = controlState.dailySessionQueue
    val commanderConfig = controlState.commanderConfig
    val strategyMode = controlState.strategyMode
    val cognitiveLoad = controlState.cognitiveLoad
    val isAutoRotate = controlState.isAutoRotateTrack
    val selectedTrack = controlState.selectedContextTrack
    val dailyGoalMinutes = controlState.dailyGoalMinutes

    // Commander mode state
    var commanderMode by remember { mutableStateOf(commanderConfig.commanderEnabled) }
    var beats by remember { mutableStateOf(queue.toMutableList()) }
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    // Sync beats when controlState updates (new stint generated)
    LaunchedEffect(controlState.dailySessionQueue.size, controlState.dailySessionQueue.hashCode()) {
        if (controlState.dailySessionQueue != beats) {
            beats = controlState.dailySessionQueue.toMutableList()
        }
    }

    val totalMinutes = beats.sumOf { it.estimatedMinutes }
    val hasAdaptations = beats.any { it.adaptation != null }

    // Beat type icons mapping
    fun beatTypeIcon(type: DailyBeatType): AppIcon = when (type) {
        DailyBeatType.ADAPTIVE_PROBE_BURST -> AppIcon.QUIZ
        DailyBeatType.ADAPTIVE_PRODUCTION -> AppIcon.WRITE
        DailyBeatType.BLIND_LISTENING_SCENE -> AppIcon.LISTEN
        DailyBeatType.SPONTANEOUS_SPEAKING -> AppIcon.SPEAK
        DailyBeatType.NATIVE_MEDIA_IMMERSION -> AppIcon.PODCAST
        DailyBeatType.SRS_VOCAB_BURST -> AppIcon.SRS
        DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> AppIcon.REPO
        DailyBeatType.LIVE_TACTICAL_TRANSFER -> AppIcon.TACTICAL
        DailyBeatType.DELAYED_TRANSFER -> AppIcon.TRANSFER
    }

    // Beat type accent colors
    fun beatTypeAccent(type: DailyBeatType): Color = when (type) {
        DailyBeatType.ADAPTIVE_PROBE_BURST -> palette.primaryAccent
        DailyBeatType.ADAPTIVE_PRODUCTION -> palette.secondaryAccent
        DailyBeatType.BLIND_LISTENING_SCENE -> palette.tertiaryAccent
        DailyBeatType.SPONTANEOUS_SPEAKING -> palette.primaryAccent
        DailyBeatType.NATIVE_MEDIA_IMMERSION -> palette.goldAccent
        DailyBeatType.SRS_VOCAB_BURST -> palette.secondaryAccent
        DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> palette.tertiaryAccent
        DailyBeatType.LIVE_TACTICAL_TRANSFER -> palette.heroSecondaryAccent
        DailyBeatType.DELAYED_TRANSFER -> palette.goldAccent
    }

    // Cognitive load badge
    @Composable
    fun CognitiveLoadBadge() {
        val (label, color) = when (cognitiveLoad) {
            CognitiveLoadLevel.FRESH -> "Frisch" to palette.tertiaryAccent
            CognitiveLoadLevel.OPTIMAL -> "Optimal" to palette.secondaryAccent
            CognitiveLoadLevel.ELEVATED -> "Erhöht" to palette.goldAccent
            CognitiveLoadLevel.FATIGUED -> "Ermüdet" to palette.warningRed
            CognitiveLoadLevel.UNKNOWN -> "Unbekannt" to palette.textSecondary
        }
        Surface(
            modifier = Modifier.padding(8.dp),
            shape = RoundedCornerShape(99.dp),
            color = color.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
        ) {
            Text(
                text = "Kognitive Last: $label",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }

    // Sector card
    @Composable
    fun SectorCard(
        beat: DailySessionBeat,
        index: Int,
        isDragged: Boolean,
        onDragStart: () -> Unit,
        onDragEnd: (Int) -> Unit,
        onToggleExpand: () -> Unit,
        onCommanderAction: (DailySessionBeat) -> Unit
    ) {
        val accent = beatTypeAccent(beat.beatType)
        val isExpanded = beat.id.endsWith("_expanded")
        val bgColor by animateColorAsState(
            targetValue = if (isDragged) palette.primaryAccent.copy(alpha = 0.12f) else palette.cardSurface,
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "cardBg_$index"
        )
        val elevation by animateFloatAsState(
            targetValue = if (isDragged) 12f else 4f,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
            label = "cardElevation_$index"
        )
        val scale by animateFloatAsState(
            targetValue = if (isDragged) 1.02f else 1f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = 180f),
            label = "cardScale_$index"
        )

        val dragAndDropSource = DragAndDropSource(onDragStart = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onDragStart()
        })

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .shadow(elevation.dp, shape = RoundedCornerShape(16.dp))
                .scale(scale)
                .draggable(
                    state = rememberDraggableState(
                        onDragStarted = { onDragStart() },
                        onDragStopped = { onDragEnd(index) }
                    ) { delta ->
                        dragOffset += delta
                    },
                    orientation = androidx.compose.foundation.gestures.Orientation.Vertical
                )
                .dragAndDropSource(dragAndDropSource)
                .testTag("sector_card_${beat.sectorNumber}"),
            colors = CardDefaults.cardColors(
                containerColor = bgColor,
                containerColorHovered = palette.elevatedSurface,
                containerColorFocused = palette.elevatedSurface,
                containerColorPressed = palette.elevatedSurface
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.5.dp,
                if (isDragged) palette.primaryAccent else palette.borderStroke
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header row: Sector number + Beat type icon + Title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleExpand() }
                        .tactilePressScale(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Sector badge + beat type icon
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Sector number circle
                            Surface(
                                modifier = Modifier.size(28.dp),
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.18f),
                                border = BorderStroke(1.5.dp, accent)
                            ) {
                                Text(
                                    text = "${beat.sectorNumber}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                            // Beat type icon overlay (small)
                            if (commanderMode) {
                                ThemeIcon(
                                    icon = beatTypeIcon(beat.beatType),
                                    tint = accent,
                                    modifier = Modifier
                                        .offset(x = 18.dp, y = 18.dp)
                                        .size(20.dp)
                                        .background(CircleShape, palette.canvasBg)
                                        .clip(CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = beat.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThemeIcon(icon = beat.targetPillar.icon, tint = accent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${beat.targetPillar.shortLabel} · ${beat.estimatedMinutes} Min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                if (beat.evPerMinute > 0) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${beat.evPerMinute.roundToInt()} EV/m",
                                        style = MonoTelemetryStyle.copy(color = accent)
                                    )
                                }
                            }
                        }
                    }

                    // Expand/Collapse + Commander actions
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (commanderMode) {
                            // Pin pillar button
                            IconButton(
                                onClick = { onCommanderAction(beat) },
                                modifier = Modifier.padding(4.dp)
                            ) {
                                ThemeIcon(
                                    icon = AppIcon.PIN,
                                    tint = if (commanderConfig.pinnedFocusPillar == beat.targetPillar) accent else palette.textSecondary
                                )
                            }
                            // Beat type toggle (cycle through allowed)
                            IconButton(
                                onClick = { /* cycle beat type */ },
                                modifier = Modifier.padding(4.dp)
                            ) {
                                ThemeIcon(icon = AppIcon.SWAP_VERTICAL, tint = palette.textSecondary)
                            }
                        }
                        ThemeIcon(
                            icon = if (isExpanded) AppIcon.CHEVRON_UP else AppIcon.CHEVRON_DOWN,
                            tint = palette.textSecondary,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }

                // Expanded details
                if (isExpanded) {
                    Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Controller reason
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.imprintStageBg.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = beat.controllerReason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.imprintStageText,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        // Adaptation spec
                        beat.adaptation?.let { adapt ->
                            LuxuryGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                backgroundColor = accent.copy(alpha = 0.08f),
                                borderColor = accent.copy(alpha = 0.4f),
                                elevation = 2.dp
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ThemeIcon(icon = AppIcon.ADAPTATION, tint = accent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = adapt.adaptationBadge,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent
                                        )
                                    }
                                    Text(
                                        text = adapt.modifiedConstraintDe,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ThemeIcon(icon = AppIcon.TIMER, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Ziel-Latenz: ${adapt.targetLatencySeconds}s · Audio: ${adapt.recommendedAudioRate}× · Scaffolding: ${adapt.scaffoldingLevel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // Content preview
                        beat.personalizedExercise?.let { ex ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.borderStroke)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Persönliche Übung: ${ex.title}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                                    Text(ex.promptDe, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        beat.mediaMission?.let { mission ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.borderStroke)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Echt-Podcast: ${mission.title}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                                    Text("Goethe: ${mission.goetheExamPartTag} · ${mission.durationMinutes} Min", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                        beat.repoUnit?.let { unit ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.borderStroke)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Repo-Unit: ${unit.unit.title}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                                    Text("${unit.unit.bookBridge?.shortBookBadge ?: \"C1 Struktur\"} · ${unit.completedStepsCount}/${unit.unit.totalSteps} Schritte", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                        if (beat.quizProbes.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.borderStroke)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Präzisions-Quiz: ${beat.quizProbes.size} Items", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                                    Text("Schwierigkeit: Ø ${(beat.quizProbes.map { it.difficulty }.average()).roundToInt()} · ${beat.quizProbes.count { it.isAiGenerated }} KI-generiert", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Main screen
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Top App Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = palette.canvasBg,
            border = BorderStroke(0.dp, palette.borderStroke)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackToCoach,
                        modifier = Modifier.testTag("plan_back_btn")
                    ) {
                        ThemeIcon(icon = AppIcon.CHEVRON_LEFT, tint = palette.primaryAccent)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Tagesplan",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${beats.size} Sektoren · ${totalMinutes} Min · ${selectedTrack.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                    // Commander toggle
                    Surface(
                        modifier = Modifier.padding(8.dp),
                        shape = RoundedCornerShape(99.dp),
                        color = if (commanderMode) palette.primaryAccent.copy(alpha = 0.18f) else palette.cardSurface,
                        border = BorderStroke(1.dp, if (commanderMode) palette.primaryAccent else palette.borderStroke)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            ThemeIcon(icon = AppIcon.COMMANDER, tint = if (commanderMode) palette.primaryAccent else palette.textSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (commanderMode) "Commander" else "Auto",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (commanderMode) palette.primaryAccent else palette.textSecondary
                            )
                        }
                    }.clickable {
                        commanderMode = !commanderMode
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }

                CognitiveLoadBadge()

                // Strategy mode badge
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = RoundedCornerShape(99.dp),
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Text(
                        text = "Strategie: ${strategyMode.title} · ${if (isAutoRotate) \"Auto-Rotation (${selectedTrack.shortLabel})\" else \"Fix: ${selectedTrack.shortLabel}\"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Sector list
        if (beats.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ThemeIcon(icon = AppIcon.SEARCH, tint = palette.textSecondary, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("Kein Tagesplan verfügbar", style = MaterialTheme.typography.titleMedium, color = palette.textSecondary)
                    Text("Starten Sie eine neue Sitzung vom Coach-Bildschirm", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, modifier = Modifier.padding(top = 4.dp))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 100.dp), // Space for bottom CTA
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)
            ) {
                items(beats.size) { idx ->
                    val beat = beats[idx]
                    val isDragged = draggedIndex == idx
                    SectorCard(
                        beat = beat,
                        index = idx,
                        isDragged = isDragged,
                        onDragStart = { draggedIndex = idx },
                        onDragEnd = { fromIdx ->
                            if (draggedIndex != null && draggedIndex != fromIdx) {
                                val item = beats.removeAt(draggedIndex!!)
                                beats.add(fromIdx, item)
                                // Renumber sectors
                                beats = beats.mapIndexed { i, b -> b.copy(sectorNumber = i + 1) }.toMutableList()
                            }
                            draggedIndex = null
                        },
                        onToggleExpand = {
                            // Toggle expand state by modifying ID suffix
                            val currentBeat = beats[idx]
                            val newId = if (currentBeat.id.endsWith("_expanded"))
                                currentBeat.id.replace("_expanded", "_collapsed")
                            else
                                currentBeat.id.replace("_collapsed", "_expanded")
                            beats[idx] = currentBeat.copy(id = newId)
                        },
                        onCommanderAction = { b ->
                            // Pin this pillar
                            // TODO: Connect to ViewModel to update CommanderOverrideConfig
                        }
                    )
                }
            }
        }

        // Bottom CTA Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .navigationBarsPadding(),
            shape = RoundedCornerShape(20.dp),
            color = palette.primaryAccent,
            shadowElevation = 8.dp
        ) {
            Button(
                onClick = onStartSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .tactilePressScale(),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = contentColorOnAccent(palette.primaryAccent)
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemeIcon(icon = AppIcon.PLAY, tint = contentColorOnAccent(palette.primaryAccent), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Session starten · ${totalMinutes} Min",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${beats.size} Sektoren",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
@androidx.compose.ui.tooling.preview.Preview(showBackground = true, showSystemUi = true)
fun DailyPlanNavigatorScreenPreview() {
    com.example.ui.theme.GermanC1Theme {
        DailyPlanNavigatorScreen(
            controlState = createMockControlState(),
            onStartSession = {},
            onBackToCoach = {}
        )
    }
}

private fun createMockControlState(): MasterControlState {
    return com.example.domain.engine.MasterControlState(
        overallC1Index = 87f,
        cefrLevel = "C1",
        functionalC1ReadinessPercent = 82,
        examReadinessPercent = 79,
        selectedContextTrack = com.example.domain.model.ContextTrack.COACHING,
        isAutoRotateTrack = true,
        strategyMode = com.example.domain.model.ControllerStrategyMode.BALANCED_GROWTH,
        cognitiveLoad = com.example.domain.engine.CognitiveLoadLevel.OPTIMAL,
        calibrated = true,
        paretoSummary = com.example.domain.engine.ParetoSummary(
            vitalPillars = emptyList(),
            vitalGainSharePercent = 68,
            activeMistakesCount = 3,
            resolvedMistakesCount = 12,
            prunedItemsCount = 0,
            minutesSavedByPruning = 0,
            aiAddedContentCount = 2,
            headlineSummary = "Test"
        ),
        pillarSnapshots = emptyList(),
        stagesRoadmap = emptyList(),
        prioritizedRepoUnits = emptyList(),
        personalizedLibrary = com.example.domain.model.PersonalizedLibraryBundle(
            contentAudit = com.example.domain.model.ContentAuditReport("", "", emptyList(), emptyList(), emptyList()),
            validationReport = com.example.domain.model.BatchValidationReport(
                "", 0, 0, emptyMap(), emptyMap(), emptyMap(), 0, emptyList(), emptyList(), ""
            ),
            scenarioFamilies = emptyList(),
            exercises = emptyList(),
        ),
        prioritizedPersonalizedExercises = emptyList(),
        mediaMissions = emptyList(),
        yearAuditReport = null,
        conversations = emptyList(),
        mediations = emptyList(),
        footballScenarios = emptyList(),
        errorStats = emptyList(),
        dominantErrorArchetype = null,
        unresolvedMistakes = emptyList(),
        prunedItems = emptyList(),
        directive = com.example.domain.engine.ControllerDirective(
            actionType = com.example.domain.engine.DirectiveActionType.RUN_CALIBRATION_SWEEP,
            headline = "Test",
            rationale = "Test",
            badgeText = "Test",
            roiBadgeText = "Test",
            targetPillar = com.example.domain.model.C1Pillar.SATZGEFUEGE,
            targetModuleId = null,
            estimatedMinutes = 15
        ),
        dailySessionQueue = listOf(
            com.example.domain.engine.DailySessionBeat(
                id = "beat_1_collapsed",
                sectorNumber = 1,
                beatType = com.example.domain.engine.DailyBeatType.BLIND_LISTENING_SCENE,
                title = "Team-Besprechung: Sprint-Review",
                controllerReason = "Prio 1 Studio-Mehrsprecher (24 EV/m) · 3 Verschleifungen",
                estimatedMinutes = 4,
                targetPillar = com.example.domain.model.C1Pillar.KONJUNKTIV,
                evPerMinute = 24f,
                adaptation = com.example.domain.engine.BeatAdaptationSpec(
                    adaptationBadge = "AUTO-MOD: 1.05× STUDIO-DIALOG",
                    modifiedConstraintDe = "Blind-First Fokus: Achten Sie gezielt auf verschliffene Endungen...",
                    targetLatencySeconds = 8,
                    recommendedAudioRate = 1.05f,
                    scaffoldingLevel = 1
                )
            ),
            com.example.domain.engine.DailySessionBeat(
                id = "beat_2_collapsed",
                sectorNumber = 2,
                beatType = com.example.domain.engine.DailyBeatType.SPONTANEOUS_SPEAKING,
                title = "Spontan-Reaktion: Feedback geben",
                controllerReason = "Übersetzungs-Latenz erkannt (22 EV/m) · Erzwingt Direkt-Abruf",
                estimatedMinutes = 4,
                targetPillar = com.example.domain.model.C1Pillar.KONJUNKTIV,
                evPerMinute = 22f,
                adaptation = com.example.domain.engine.BeatAdaptationSpec(
                    adaptationBadge = "AUTO-MOD: ANTI-ÜBERSETZUNG",
                    modifiedConstraintDe = "Sofort-Einstieg ohne Übersetzen: Beginnen Sie mit einem natürlichen Gesprächsanker...",
                    targetLatencySeconds = 7,
                    recommendedAudioRate = 1.05f,
                    scaffoldingLevel = 0
                )
            ),
            com.example.domain.engine.DailySessionBeat(
                id = "beat_3_collapsed",
                sectorNumber = 3,
                beatType = com.example.domain.engine.DailyBeatType.NATIVE_MEDIA_IMMERSION,
                title = "NDR Info: KI in der Medizin",
                controllerReason = "Echt-Audio & Leseverstehen (19 EV/m)",
                estimatedMinutes = 5,
                targetPillar = com.example.domain.model.C1Pillar.SATZGEFUEGE,
                evPerMinute = 19f,
                adaptation = com.example.domain.engine.BeatAdaptationSpec(
                    adaptationBadge = "ECHT-RUNDFUNK & PODCAST",
                    modifiedConstraintDe = "100% echtes Muttersprachler-Audio...",
                    targetLatencySeconds = 8,
                    recommendedAudioRate = 1.0f,
                    scaffoldingLevel = 1
                )
            )
        ),
        orderedModules = emptyList(),
        orderedSrsCards = emptyList(),
        dueSrsCount = 12,
        dailyGoalMinutes = 15,
        minutesToday = 0,
        streakDays = 14,
        totalXp = 2340,
        aiDiagnosticBriefing = "Test",
        commanderConfig = com.example.domain.engine.CommanderOverrideConfig()
    )
}
