package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.MasterControlState
import com.example.domain.model.ContextTrack
import com.example.ui.components.DailyProgressRing
import com.example.ui.components.GarageVibeGallerySelector
import com.example.ui.components.ImprintStreakTrackerComponent
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.PulsingStatusDot
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.paletteForVibe
import com.example.ui.theme.tactilePressScale
import kotlin.math.roundToInt

/**
 * State-of-the-Art 10/10 Flagship Home Hub:
 * - Luxury Editorial Studio Header with CEFR badge, Theme Studio Sheet trigger, and live Cockpit pill.
 * - Automotive Cockpit Hero Banner with animated theme backdrop, live Context Track Switcher,
 *   Daily Ring Gauge & 1-tap Drive-Mode theme chips.
 * - Busuu-style Next Session Card with connected glowing step timeline.
 * - 3 Quick-Launch Power Pods: Gemini Live Voice Roleplay, Aussprache-Radar, Curriculum Grand Prix.
 * - Total C1 Completion & Readiness Dual Gauges.
 * - Daily Streak & Momentum Card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailySessionScreen(
    controlState: MasterControlState,
    selectedVibeTheme: AppVibeTheme = AppVibeTheme.PORSCHE_911,
    onSelectVibeTheme: (AppVibeTheme) -> Unit = {},
    onSelectContextTrack: (ContextTrack?) -> Unit = {},
    onStartSession: (Int) -> Unit = {},
    onOpenRoadmap: () -> Unit = {},
    onOpenEngineSettings: () -> Unit,
    onOpenAiStudio: () -> Unit = {},
    onOpenArena: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val haptic = LocalHapticFeedback.current
    val queue = controlState.dailySessionQueue
    var showVibeSheet by remember { mutableStateOf(false) }

    val totalSessionMinutes = remember(queue) {
        queue.sumOf { it.estimatedMinutes }.coerceAtLeast(controlState.dailyGoalMinutes)
    }
    val completedUnitsCount = remember(controlState.prioritizedRepoUnits) {
        controlState.prioritizedRepoUnits.count { it.completedStepsCount >= 1 }
    }
    val hasAnyActivity = controlState.totalXp > 0 ||
        controlState.minutesToday > 0 ||
        controlState.streakDays > 0 ||
        completedUnitsCount > 0
    val totalUnitsCount = controlState.prioritizedRepoUnits.size.coerceAtLeast(28)
    val totalCompletionPct = remember(controlState.prioritizedRepoUnits, totalUnitsCount) {
        val stepsDone = controlState.prioritizedRepoUnits.sumOf { it.completedStepsCount }
        val stepsTotal = (totalUnitsCount * 4).coerceAtLeast(1)
        ((stepsDone.toFloat() / stepsTotal.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }
    val topPillarSnap = controlState.pillarSnapshots.firstOrNull()
    val dailyGoalProgress = if (controlState.minutesToday <= 0) 0f else {
        (controlState.minutesToday.toFloat() / controlState.dailyGoalMinutes.coerceAtLeast(1).toFloat())
            .coerceIn(0.04f, 1f)
    }

    if (showVibeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVibeSheet = false },
            containerColor = palette.cardSurface,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Cockpit-Stil & Theme",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Bespoke Motorsport & BVB Signature Liveries",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = palette.primaryAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = selectedVibeTheme.badgeTag,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                GarageVibeGallerySelector(
                    selectedTheme = selectedVibeTheme,
                    onSelectTheme = { picked ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectVibeTheme(picked)
                    }
                )
            }
        }
    }

    AmbientVibeBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. EDITORIAL TOP STUDIO HEADER BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.imprintStageBg,
                        border = BorderStroke(1.2.dp, palette.primaryAccent.copy(alpha = 0.65f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.c1_studio_logo_1795162594270),
                            contentDescription = "German C1 Studio Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column {
                        Text(
                            text = "Deutsch Studio",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = controlState.cefrLevel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryAccent
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = if (controlState.isAutoRotateTrack) {
                                    "Auto: ${controlState.selectedContextTrack.shortLabel}"
                                } else {
                                    "Fixiert: ${controlState.selectedContextTrack.shortLabel}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Theme Drawer Button
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showVibeSheet = true
                            }
                            .testTag("open_theme_sheet_btn"),
                        shape = RoundedCornerShape(99.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryAccent)
                            )
                            Text(
                                text = selectedVibeTheme.shortChip,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Theme wählen",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Engine Shortcut Pill with Live Pulsing Dot
                    Surface(
                        modifier = Modifier
                            .testTag("open_controller_pill")
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenEngineSettings()
                            },
                        shape = RoundedCornerShape(99.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(
                            1.dp,
                            (if (controlState.commanderConfig.commanderEnabled) palette.primaryAccent else palette.secondaryAccent)
                                .copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PulsingStatusDot(
                                color = if (controlState.commanderConfig.commanderEnabled) palette.primaryAccent else palette.secondaryAccent,
                                size = 7.dp
                            )
                            Text(
                                text = if (controlState.commanderConfig.commanderEnabled) "Commander" else "Engine",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // 2. FLAGSHIP HERO CLUSTER: Theme Backdrop + Context Track Chips + Goal Ring + Drive Modes
            LuxuryGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                backgroundColor = palette.imprintStageBg,
                borderColor = palette.primaryAccent.copy(alpha = 0.45f),
                elevation = if (palette.isDark) 6.dp else 8.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Crossfade(
                        targetState = palette.heroDrawableRes,
                        animationSpec = tween(520, easing = FastOutSlowInEasing),
                        label = "homeHeroArt"
                    ) { drawableId ->
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = selectedVibeTheme.displayName,
                            contentScale = ContentScale.Crop,
                            alpha = 0.38f,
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
                                        palette.imprintStageBg.copy(alpha = 0.72f),
                                        palette.imprintStageBg.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = palette.secondaryAccent.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = controlState.strategyMode.title.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.secondaryAccent,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "Dein C1-Tagesplan",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.imprintStageText
                                )
                                if (topPillarSnap != null) {
                                    Text(
                                        text = "Fokus: ${topPillarSnap.pillar.shortLabel} · Tier L${topPillarSnap.targetDifficultyTier}/4",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.imprintStageSubtext,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            DailyProgressRing(
                                progress = dailyGoalProgress,
                                centerTitle = "${controlState.minutesToday}m",
                                centerSubtitle = "/${controlState.dailyGoalMinutes}m",
                                accentColor = palette.primaryAccent,
                                size = 72.dp,
                                centerTextColor = palette.imprintStageText
                            )
                        }

                        // 1-Tap Auto-Rotation & Optional Manual Pinning Strip
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (controlState.isAutoRotateTrack) {
                                    "KONTEXT-ROTATION (AUTO · AKTUELL: ${controlState.selectedContextTrack.shortLabel.uppercase()}):"
                                } else {
                                    "KONTEXT FIXIERT (TIPPE AUTO ZUM ROTIEREN):"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.imprintStageSubtext
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val autoSelected = controlState.isAutoRotateTrack
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectContextTrack(null)
                                        }
                                        .testTag("home_track_chip_AUTO"),
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (autoSelected) palette.primaryAccent else palette.imprintStageSurface.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (autoSelected) palette.primaryAccent else Color.White.copy(alpha = 0.14f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        PulsingStatusDot(
                                            color = if (autoSelected) contentColorOnAccent(palette.primaryAccent) else palette.secondaryAccent,
                                            size = 6.dp
                                        )
                                        Text(
                                            text = "Auto (Rotiert)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (autoSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (autoSelected) contentColorOnAccent(palette.primaryAccent) else palette.imprintStageText
                                        )
                                    }
                                }

                                ContextTrack.entries.forEach { track ->
                                    val isPinned = !controlState.isAutoRotateTrack && track == controlState.selectedContextTrack
                                    val isAutoActive = controlState.isAutoRotateTrack && track == controlState.selectedContextTrack
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectContextTrack(if (isPinned) null else track)
                                            }
                                            .testTag("home_track_chip_${track.id}"),
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (isPinned) palette.primaryAccent else palette.imprintStageSurface.copy(alpha = 0.85f),
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isPinned -> palette.primaryAccent
                                                isAutoActive -> palette.secondaryAccent.copy(alpha = 0.75f)
                                                else -> Color.White.copy(alpha = 0.14f)
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = if (isAutoActive) "● ${track.shortLabel}" else track.shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isPinned || isAutoActive) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = when {
                                                isPinned -> contentColorOnAccent(palette.primaryAccent)
                                                isAutoActive -> palette.secondaryAccent
                                                else -> palette.imprintStageText
                                            },
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Integrated Drive-Mode Theme Dial
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compact_theme_toggle"),
                            shape = RoundedCornerShape(99.dp),
                            color = palette.imprintStageSurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppVibeTheme.entries.forEach { theme ->
                                    val isSelected = theme == selectedVibeTheme
                                    val spec = paletteForVibe(theme)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectVibeTheme(theme)
                                            }
                                            .testTag("vibe_chip_${theme.id}"),
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (isSelected) spec.primaryAccent else Color.Transparent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) contentColorOnAccent(spec.primaryAccent)
                                                        else spec.primaryAccent
                                                    )
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = theme.shortChip,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) contentColorOnAccent(spec.primaryAccent) else palette.imprintStageSubtext
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. PRIMARY BUSUU-STYLE SESSION LAUNCHER CARD WITH VISUAL TIMELINE
            LuxuryGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_next_session_card"),
                shape = RoundedCornerShape(26.dp),
                elevation = if (palette.isDark) 4.dp else 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "NÄCHSTE C1-SESSION",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryAccent
                            )
                            Text(
                                text = "${queue.size} fokussierte Schritte · ~$totalSessionMinutes Min.",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.secondaryAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = when {
                                    controlState.unresolvedMistakes.isNotEmpty() -> "${controlState.unresolvedMistakes.size} Repair"
                                    !hasAnyActivity -> "Tag 1 · Start bei 0"
                                    else -> "Adaptiv"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.secondaryAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    queue.firstOrNull()?.controllerReason?.let { reason ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.elevatedSurface.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }

                    // Connected Timeline Stepper
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        queue.forEachIndexed { idx, beat ->
                            val isFirst = idx == 0
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStartSession(idx)
                                    }
                                    .testTag("home_session_step_$idx"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isFirst) palette.primaryAccent.copy(alpha = if (palette.isDark) 0.12f else 0.07f)
                                else palette.elevatedSurface.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = if (isFirst) 1.4.dp else 1.dp,
                                    color = if (isFirst) palette.primaryAccent.copy(alpha = 0.65f)
                                    else palette.borderStroke.copy(alpha = 0.75f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(34.dp),
                                        shape = CircleShape,
                                        color = if (isFirst) palette.primaryAccent else palette.cardSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isFirst) palette.primaryAccent else palette.borderStroke
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = iconForBeatType(beat.beatType),
                                                contentDescription = beat.beatType.shortSectorLabel,
                                                tint = if (isFirst) contentColorOnAccent(palette.primaryAccent) else palette.secondaryAccent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = "${idx + 1}. ${beat.beatType.shortSectorLabel}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isFirst) palette.primaryAccent else palette.secondaryAccent
                                        )
                                        Text(
                                            text = beat.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.cardSurface
                                    ) {
                                        Text(
                                            text = "~${beat.estimatedMinutes}m",
                                            style = MonoTelemetryStyle,
                                            color = palette.textSecondary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Schritt öffnen",
                                        tint = if (isFirst) palette.primaryAccent else palette.textSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Flagship Action Button
                    val btnInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStartSession(0)
                        },
                        interactionSource = btnInteraction,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                        shape = RoundedCornerShape(16.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .tactilePressScale(interactionSource = btnInteraction)
                            .testTag("start_daily_session_btn")
                    ) {
                        val fg = contentColorOnAccent(palette.primaryAccent)
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = fg)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Session starten (~$totalSessionMinutes Min.)",
                            color = fg,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // 4. THREE QUICK-LAUNCH POWER PODS (Live Voice, Aussprache-Radar, Curriculum)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Pod 1: Live Voice
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStartSession(0)
                        }
                        .tactilePressScale()
                        .testTag("pod_live_voice"),
                    shape = RoundedCornerShape(20.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.primaryAccent.copy(alpha = 0.16f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = palette.primaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "Live-Rolle",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Streaming Audio · 0 Tippen",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Pod 2: Aussprache & Phonem-Radar
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenArena()
                        }
                        .tactilePressScale()
                        .testTag("pod_phoneme_radar"),
                    shape = RoundedCornerShape(20.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.secondaryAccent.copy(alpha = 0.16f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = palette.secondaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "Aussprache",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Ch-, Umlaut- & R-Diagnostik",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Pod 3: Grand Prix Circuit
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenRoadmap()
                        }
                        .tactilePressScale()
                        .testTag("pod_curriculum"),
                    shape = RoundedCornerShape(20.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.tertiaryAccent.copy(alpha = 0.16f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Route,
                                    contentDescription = null,
                                    tint = palette.tertiaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "Roadmap",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "$completedUnitsCount/$totalUnitsCount Units frei",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 5. Curriculum completion is tracked separately from scored skill evidence.
            LuxuryGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_total_completion_card"),
                shape = RoundedCornerShape(24.dp),
                elevation = if (palette.isDark) 2.dp else 4.dp
            ) {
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
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.tertiaryAccent,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "CURRICULUM-FORTSCHRITT",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        TextButton(
                            onClick = onOpenRoadmap,
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Rounded.Route, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$completedUnitsCount/$totalUnitsCount Einheiten",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.secondaryAccent
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Curriculum-Fortschritt",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.textSecondary
                            )
                            Text(
                                text = "$totalCompletionPct%",
                                style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                                color = palette.tertiaryAccent
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (totalCompletionPct / 100f).coerceIn(0f, 1f) },
                            color = palette.tertiaryAccent,
                            trackColor = palette.elevatedSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (controlState.hasFunctionalReadinessEvidence) {
                            HomeReadinessMiniBar(
                                label = "Interne C1-Schätzung",
                                percent = controlState.functionalC1ReadinessPercent,
                                color = palette.primaryAccent,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = "C1-Schätzung: noch keine passende Evidenz",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (controlState.hasExamReadinessEvidence) {
                            HomeReadinessMiniBar(
                                label = "Interne Prüfungs-Schätzung",
                                percent = controlState.examReadinessPercent,
                                color = palette.secondaryAccent,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = "Prüfung: noch keine passende Evidenz",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 6. DAILY STREAK & MOMENTUM CARD
            ImprintStreakTrackerComponent(
                streakDays = controlState.streakDays,
                minutesToday = controlState.minutesToday,
                dailyGoalMinutes = controlState.dailyGoalMinutes,
                totalXp = controlState.totalXp,
                recentStudyDaysActive = controlState.recentStudyDaysActive
            )

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun HomeReadinessMiniBar(
    label: String,
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Text(
                "$percent%",
                style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { if (percent <= 0) 0f else (percent / 100f).coerceIn(0.04f, 1f) },
            color = color,
            trackColor = palette.elevatedSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
        )
    }
}

private fun iconForBeatType(type: DailyBeatType): ImageVector = when (type) {
    DailyBeatType.ADAPTIVE_PRODUCTION -> Icons.Rounded.AutoAwesome
    DailyBeatType.ADAPTIVE_PROBE_BURST -> Icons.Rounded.Bolt
    DailyBeatType.BLIND_LISTENING_SCENE -> Icons.Rounded.Headphones
    DailyBeatType.SPONTANEOUS_SPEAKING -> Icons.Rounded.RecordVoiceOver
    DailyBeatType.NATIVE_MEDIA_IMMERSION -> Icons.Rounded.Headphones
    DailyBeatType.SRS_VOCAB_BURST -> Icons.Rounded.Layers
    DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> Icons.Rounded.MenuBook
    DailyBeatType.LIVE_TACTICAL_TRANSFER -> Icons.Rounded.AutoAwesome
}
