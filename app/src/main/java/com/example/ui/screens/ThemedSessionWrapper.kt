package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalConfiguration
import com.example.ui.ds.DsSpace
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.MasterControlState
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPhaseRibbon
import com.example.ui.ds.DsPill
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

/**
 * Unified visual session wrapper: violet aurora backdrop, session header and
 * footer indicators. Wraps session content without changing session mechanics.
 */
@Composable
fun ThemedSessionWrapper(
    controlState: MasterControlState,
    activeBeat: com.example.domain.engine.DailySessionBeat? = null,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onExit: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    // Single signature session identity (no switchable themes).
    val sessionTheme = SessionTheme.SIGNATURE

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Theme-specific ambient backdrop
        SessionAmbientBackdrop(palette = palette)

        // Item 17: on wide viewports (tablet/landscape) the session becomes a
        // two-column stage — the beat content keeps the left column and the
        // phase rail (header + footer) sits beside it instead of stacking.
        val viewportWidth = LocalConfiguration.current.screenWidthDp
        val twoColumn = viewportWidth >= 600

        if (twoColumn) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        content()
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .padding(top = DsSpace.lg, end = DsSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    SessionHeader(
                        theme = sessionTheme,
                        palette = palette,
                        controlState = controlState,
                        activeBeat = activeBeat,
                        onExit = onExit
                    )
                    SessionFooter(
                        theme = sessionTheme,
                        palette = palette,
                        controlState = controlState
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
            ) {
                // Theme-specific session header
                SessionHeader(
                    theme = sessionTheme,
                    palette = palette,
                    controlState = controlState,
                    activeBeat = activeBeat,
                    onExit = onExit
                )

                // Main session content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    content()
                }

                // Theme-specific session footer indicators
                SessionFooter(
                    theme = sessionTheme,
                    palette = palette,
                    controlState = controlState
                )
            }
        }
    }
}

/** The one session identity: violet aurora glow. */
enum class SessionTheme { SIGNATURE }

@Composable
private fun SessionAmbientBackdrop(
    palette: com.example.ui.theme.VibePalette,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Aurora energy-flow lines under the violet glow
        EnergyFlowBackdrop(palette = palette)

        // Subtle vignette overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.canvasBg.copy(alpha = 0.0f),
                            palette.canvasBg.copy(alpha = 0.15f),
                            palette.canvasBg.copy(alpha = 0.35f)
                        )
                    )
                )
        )
    }
}





@Composable
private fun EnergyFlowBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        val primaryColor = palette.primaryAccent.copy(alpha = 0.06f)
        val secondaryColor = palette.secondaryAccent.copy(alpha = 0.04f)
        val accentColor = palette.heroSecondaryAccent.copy(alpha = 0.05f)

        // Flowing energy lines (electric field lines)
        for (layer in 0..2) {
            val offset = layer * 80f
            val path = androidx.compose.ui.graphics.Path()
            val steps = 30
            for (i in 0..steps) {
                val x = width * i / steps
                val amplitude = 40f + layer * 15f
                val y = height * 0.5f + amplitude * kotlin.math.sin(i * 0.4f + offset * 0.01f)

                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val colors = listOf(primaryColor, secondaryColor, accentColor)
            drawPath(path, colors[layer], style = Stroke(1.2.dp.toPx()))
        }

        // Particle nodes (energy packets)
        for (i in 0..8) {
            val x = width * (i + 0.5f) / 9f
            val y = height * (0.3f + 0.4f * kotlin.math.sin(i * 0.8f))
            val radius = (3f + 2f * kotlin.math.sin(i * 1.2f)).dp.toPx()
            drawCircle(
                color = palette.primaryAccent.copy(alpha = 0.12f),
                center = androidx.compose.ui.geometry.Offset(x, y),
                radius = radius
            )
        }

        // Regen braking indicator (bottom)
        val regenPath = androidx.compose.ui.graphics.Path()
        regenPath.moveTo(width * 0.1f, height * 0.85f)
        regenPath.cubicTo(
            width * 0.3f, height * 0.75f,
            width * 0.7f, height * 0.75f,
            width * 0.9f, height * 0.85f
        )
        drawPath(regenPath, palette.tertiaryAccent.copy(alpha = 0.08f), style = Stroke(1.dp.toPx()))
    }
}



@Composable
private fun SessionHeader(
    theme: SessionTheme,
    palette: com.example.ui.theme.VibePalette,
    controlState: MasterControlState,
    activeBeat: com.example.domain.engine.DailySessionBeat? = null,
    onExit: (() -> Unit)? = null
) {
    val directive = controlState.directive
    // §47.8: consistent activity header with phase and profile from the planner.
    val sessionLabel = when (theme) {
        SessionTheme.SIGNATURE -> "DEINE SESSION"
    }
    val phase = activeBeat?.sessionPhase
    val phaseLabel = phase?.labelDe
    val profileLabel = activeBeat?.sessionProfileId?.let { id ->
        com.example.domain.engine.SessionProfile.fromId(id).labelDe
    }
    val objectiveDe = activeBeat?.sessionObjectiveDe

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        color = palette.imprintStageSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sessionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = palette.primaryAccent
                )
                // Visible exit: the session is immersive, so the only way out used to be
                // the system back gesture. A quiet 48 dp chevron keeps it discoverable.
                onExit?.let { exit ->
                    DsIconAction(
                        icon = AppIcon.CHEVRON_LEFT,
                        contentDescription = "Sitzung verlassen",
                        onClick = exit,
                        size = 40.dp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = phaseLabel ?: directive.headline,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.imprintStageText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                // §47.8: phase position (03/07) and profile label, plus theme indicator.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (phase != null) {
                        val index = com.example.domain.engine.SessionPhase.LOOP.indexOf(phase) + 1
                        Text(
                            text = "%02d / %02d".format(index, com.example.domain.engine.SessionPhase.LOOP.size),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary
                        )
                    }
                    profileLabel?.let {
                        DsPill(text = it, mood = DsMood.SECONDARY)
                    }
                    ThemeLiveIndicator(theme = theme, palette = palette)
                }
            }

            // Focus Stage: the Discover→Retain phase ribbon — where you are, nothing else.
            DsPhaseRibbon(phase = phase)

            // Sector progress with theme metaphor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Current sector
                val queue = controlState.dailySessionQueue
                // Redesign 26 Nov 2026 (Instinct): the old value used minutesToday as a proxy,
                // so "TEIL k / n" did not follow the active unit. Use the active beat's real position.
                val totalSectors = queue.size.coerceAtLeast(1)
                val activeIdx = queue.indexOfFirst { it.id == activeBeat?.id }
                val currentSector = if (activeIdx >= 0) activeIdx + 1 else 1

                Text(
                    text = sectorLabel(theme, currentSector, totalSectors),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary
                )

                Spacer(Modifier.width(8.dp))

                // Visual progress
                androidx.compose.material3.LinearProgressIndicator(
                    progress = (currentSector.toFloat() / totalSectors).coerceIn(0f, 1f),
                    color = palette.primaryAccent,
                    trackColor = palette.elevatedSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )

                Text(
                    text = "${directive.estimatedMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }

            // Redesign 26 Nov 2026 (Instinct): the objective and the controller reason now share
            // one collapsed "Warum dieser Schritt?" disclosure, so the lesson starts higher.
            val reason = activeBeat?.controllerReason?.takeIf { it.isNotBlank() }
            val objective = objectiveDe?.takeIf { it.isNotBlank() }
            if (reason != null || objective != null) {
                val showWhyStep = remember { mutableStateOf(false) }
                Text(
                    text = if (showWhyStep.value) "Warum dieser Schritt? ausblenden" else "Warum dieser Schritt?",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent,
                    modifier = Modifier.clickable { showWhyStep.value = !showWhyStep.value }
                )
                if (showWhyStep.value) {
                    objective?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = palette.imprintStageSubtext)
                    }
                    reason?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

private fun sectorLabel(theme: SessionTheme, current: Int, total: Int): String {
    return when (theme) {
        SessionTheme.SIGNATURE -> "TEIL $current / $total"
    }
}

@Composable
private fun ThemeLiveIndicator(
    theme: SessionTheme,
    palette: com.example.ui.theme.VibePalette
) {
    val icon: String
    val label: String
    val color: androidx.compose.ui.graphics.Color
    when (theme) {
        SessionTheme.SIGNATURE -> {
            icon = "⚡"
            label = "LIVE"
            color = palette.primaryAccent
        }
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = icon, fontSize = 10.sp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}

@Composable
private fun SessionFooter(
    theme: SessionTheme,
    palette: com.example.ui.theme.VibePalette,
    controlState: MasterControlState
) {
    // Subtle footer with theme-specific metrics
    val telemetry = controlState.precisionTelemetry

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Cognitive load / focus
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            // UNKNOWN load means "no telemetry yet" — never show "Unbekannt".
            if (controlState.cognitiveLoad != com.example.domain.model.CognitiveLoadLevel.UNKNOWN) {
                Text(
                    text = "FOKUS: ${controlState.cognitiveLoad.label}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.textSecondary
                )
            }
            Text(
                text = "Strategie: ${controlState.strategyMode.title}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }

        // Right: Theme-specific metric
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            when (theme) {
                SessionTheme.SIGNATURE -> {
                    telemetry.meanRetrievabilityPercent?.let { retr ->
                        Text("ABRUF: $retr%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    }
                    Text("PRÄZISION: ${telemetry.diagnosticPrecisionPercent}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }
        }
    }
}