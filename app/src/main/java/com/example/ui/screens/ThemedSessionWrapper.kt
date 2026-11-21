package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.MasterControlState
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.LocalVibePalette

/**
 * Unified visual session wrapper providing theme-specific metaphors:
 * - Porsche 911 = Track Session with telemetry
 * - AMG = Performance Run with dyno
 * - Mercedes-EQ = Electric Sprint with energy flow
 * - BVB = Training Drill with pitch zones
 *
 * Wraps the session content with theme-appropriate visual identity
 * without changing the underlying session mechanics.
 */
@Composable
fun ThemedSessionWrapper(
    controlState: MasterControlState,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val theme = controlState.commanderConfig.pinnedFocusPillar?.let { _ ->
        // Use the app's selected theme from vibeTheme
        AppVibeTheme.PORSCHE_911 // This will be overridden by the actual theme via GermanC1Theme
    }

    // The actual theme is determined by GermanC1Theme composition local
    // We detect it via palette characteristics
    val sessionTheme = detectSessionTheme(palette)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Theme-specific ambient backdrop
        SessionAmbientBackdrop(theme = sessionTheme, palette = palette)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
        ) {
            // Theme-specific session header
            SessionHeader(
                theme = sessionTheme,
                palette = palette,
                controlState = controlState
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

/**
 * Detects the active theme from palette characteristics
 */
private fun detectSessionTheme(palette: com.example.ui.theme.VibePalette): SessionTheme {
    val primary = palette.primaryAccent
    // Match by primary accent color
    return when {
        primary == Color(0xFFC8102E) -> SessionTheme.PORSCHE_911      // Guards Red
        primary == Color(0xFFFF2440) -> SessionTheme.AMG_RED         // AMG Crimson
        primary == Color(0xFF2DE6D3) -> SessionTheme.MERCEDES_EQ_CYAN // Petronas Cyan
        primary == Color(0xFFFFD52A) -> SessionTheme.BVB_DORTMUND     // Signal Yellow
        else -> SessionTheme.PORSCHE_911
    }
}

enum class SessionTheme {
    PORSCHE_911,      // Track Session with telemetry
    AMG_RED,          // Performance Run with dyno
    MERCEDES_EQ_CYAN, // Electric Sprint with energy flow
    BVB_DORTMUND      // Training Drill with pitch zones
}

@Composable
private fun SessionAmbientBackdrop(
    theme: SessionTheme,
    palette: com.example.ui.theme.VibePalette,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (theme) {
            SessionTheme.PORSCHE_911 -> {
                // Track telemetry grid lines
                TrackTelemetryGrid(palette = palette)
            }
            SessionTheme.AMG_RED -> {
                // Dyno graph backdrop
                DynoGraphBackdrop(palette = palette)
            }
            SessionTheme.MERCEDES_EQ_CYAN -> {
                // Energy flow lines
                EnergyFlowBackdrop(palette = palette)
            }
            SessionTheme.BVB_DORTMUND -> {
                // Pitch zone markings
                PitchZonesBackdrop(palette = palette)
            }
        }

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
private fun TrackTelemetryGrid(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        val strokeWidth = 0.5.dp.toPx()
        val color = palette.heroSecondaryAccent.copy(alpha = 0.06f)
        val gridSpacing = (width / 12).coerceAtLeast(40f)

        // Vertical grid lines (track sectors)
        for (i in 0..12) {
            val x = i * gridSpacing
            drawLine(
                color = color,
                start = androidx.compose.ui.geometry.Offset(x, 0f),
                end = androidx.compose.ui.geometry.Offset(x, height),
                strokeWidth = strokeWidth
            )
        }

        // Horizontal reference lines (speed/telemetry)
        for (i in 1..5) {
            val y = height * i / 6f
            drawLine(
                color = color.copy(alpha = 0.04f),
                start = androidx.compose.ui.geometry.Offset(0f, y),
                end = androidx.compose.ui.geometry.Offset(width, y),
                strokeWidth = strokeWidth
            )
        }

        // Sector markers at top
        for (i in 1..11) {
            val x = i * gridSpacing
            drawLine(
                color = palette.heroSecondaryAccent.copy(alpha = 0.15f),
                start = androidx.compose.ui.geometry.Offset(x, 0f),
                end = androidx.compose.ui.geometry.Offset(x, 30.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

@Composable
private fun DynoGraphBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        val color = palette.primaryAccent.copy(alpha = 0.05f)
        val secondaryColor = palette.secondaryAccent.copy(alpha = 0.04f)

        // Dyno curve background paths
        val path = androidx.compose.ui.graphics.Path()
        val steps = 20
        for (i in 0..steps) {
            val x = width * i / steps
            // Simulated dyno curve: torque + power
            val torqueY = height * (0.7f - 0.3f * kotlin.math.sin(i * 0.6f + 0.5f))
            val powerY = height * (0.4f - 0.2f * kotlin.math.cos(i * 0.8f))

            if (i == 0) {
                path.moveTo(x, torqueY)
            } else {
                path.lineTo(x, torqueY)
            }
        }
        drawPath(path, color, style = androidx.compose.ui.graphics.DrawingStyle.Stroke(1.5.dp.toPx()))

        // Power curve
        val powerPath = androidx.compose.ui.graphics.Path()
        for (i in 0..steps) {
            val x = width * i / steps
            val powerY = height * (0.35f - 0.15f * kotlin.math.cos(i * 0.8f))
            if (i == 0) powerPath.moveTo(x, powerY) else powerPath.lineTo(x, powerY)
        }
        drawPath(powerPath, secondaryColor, style = androidx.compose.ui.graphics.DrawingStyle.Stroke(1.dp.toPx()))

        // RPM grid lines
        for (i in 1..6) {
            val y = height * i / 7f
            drawLine(
                color = palette.borderStroke.copy(alpha = 0.03f),
                start = androidx.compose.ui.geometry.Offset(0f, y),
                end = androidx.compose.ui.geometry.Offset(width, y),
                strokeWidth = 0.5.dp.toPx()
            )
        }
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
            drawPath(path, colors[layer], style = androidx.compose.ui.graphics.DrawingStyle.Stroke(1.2.dp.toPx()))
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
        drawPath(regenPath, palette.tertiaryAccent.copy(alpha = 0.08f), style = androidx.compose.ui.graphics.DrawingStyle.Stroke(1.dp.toPx()))
    }
}

@Composable
private fun PitchZonesBackdrop(palette: com.example.ui.theme.VibePalette) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        val color = palette.primaryAccent.copy(alpha = 0.04f)
        val accentColor = palette.secondaryAccent.copy(alpha = 0.05f)

        // Pitch outline
        val marginX = width * 0.08f
        val marginY = height * 0.12f
        val pitchWidth = width - 2 * marginX
        val pitchHeight = height - 2 * marginY

        // Center circle
        drawCircle(
            color = color,
            center = androidx.compose.ui.geometry.Offset(width / 2f, height / 2f),
            radius = (pitchWidth * 0.12f).coerceAtMost(60.dp.toPx()),
            style = androidx.compose.ui.graphics.DrawingStyle.Stroke(1.dp.toPx())
        )

        // Center line
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(width / 2f, marginY),
            end = androidx.compose.ui.geometry.Offset(width / 2f, height - marginY),
            strokeWidth = 0.5.dp.toPx()
        )

        // Penalty areas
        val boxWidth = pitchWidth * 0.18f
        val boxHeight = pitchHeight * 0.35f
        val leftBoxX = marginX
        val rightBoxX = width - marginX - boxWidth
        val boxY = (height - boxHeight) / 2f

        // Left penalty area
        val leftPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(leftBoxX, boxY)
            lineTo(leftBoxX + boxWidth, boxY)
            lineTo(leftBoxX + boxWidth, boxY + boxHeight)
            lineTo(leftBoxX, boxY + boxHeight)
            close()
        }
        drawPath(leftPath, color, style = androidx.compose.ui.graphics.DrawingStyle.Stroke(0.8.dp.toPx()))

        // Right penalty area
        val rightPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(rightBoxX, boxY)
            lineTo(rightBoxX + boxWidth, boxY)
            lineTo(rightBoxX + boxWidth, boxY + boxHeight)
            lineTo(rightBoxX, boxY + boxHeight)
            close()
        }
        drawPath(rightPath, color, style = androidx.compose.ui.graphics.DrawingStyle.Stroke(0.8.dp.toPx()))

        // Goal lines
        drawLine(
            color = accentColor,
            start = androidx.compose.ui.geometry.Offset(marginX, boxY),
            end = androidx.compose.ui.geometry.Offset(marginX, boxY + boxHeight),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = accentColor,
            start = androidx.compose.ui.geometry.Offset(width - marginX, boxY),
            end = androidx.compose.ui.geometry.Offset(width - marginX, boxY + boxHeight),
            strokeWidth = 2.dp.toPx()
        )

        // Training zones (quarters)
        for (i in 1..3) {
            val x = marginX + pitchWidth * i / 4f
            drawLine(
                color = color.copy(alpha = 0.3f),
                start = androidx.compose.ui.geometry.Offset(x, marginY),
                end = androidx.compose.ui.geometry.Offset(x, height - marginY),
                strokeWidth = 0.5.dp.toPx()
            )
        }

        // Zone labels (subtle)
        val zoneLabels = listOf("AUFBAU", "ÜBERGANG", "ABLUSS", "PRESSING")
        for (i in zoneLabels.indices) {
            val x = marginX + pitchWidth * (i + 0.5f) / 4f
            val y = marginY + 20.dp.toPx()
            drawText(
                text = androidx.compose.ui.text.TextLayoutResult(
                    layoutInput = androidx.compose.ui.text.TextLayoutInput(
                        text = zoneLabels[i],
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.primaryAccent.copy(alpha = 0.18f)
                    ),
                    size = androidx.compose.ui.geometry.Size(100.dp.toPx(), 16.dp.toPx()),
                    multiParagraph = androidx.compose.ui.text.MultiParagraph(
                        paragraphs = listOf(),
                        size = androidx.compose.ui.geometry.Size(100.dp.toPx(), 16.dp.toPx()),
                        baseline = 0
                    ),
                    layouts = listOf()
                ),
                topLeft = androidx.compose.ui.geometry.Offset(x - 50.dp.toPx(), y),
                color = palette.primaryAccent.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
private fun SessionHeader(
    theme: SessionTheme,
    palette: com.example.ui.theme.VibePalette,
    controlState: MasterControlState
) {
    val directive = controlState.directive
    val sessionLabel = when (theme) {
        SessionTheme.PORSCHE_911 -> "TRACK SESSION"
        SessionTheme.AMG_RED -> "PERFORMANCE RUN"
        SessionTheme.MERCEDES_EQ_CYAN -> "ELECTRIC SPRINT"
        SessionTheme.BVB_DORTMUND -> "TRAINING DRILL"
    }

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
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sessionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = palette.primaryAccent
                    )
                    Text(
                        text = directive.headline,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.imprintStageText,
                        maxLines = 1
                    )
                }

                // Theme-specific live indicator
                ThemeLiveIndicator(theme = theme, palette = palette)
            }

            // Sector progress with theme metaphor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Current sector
                val queue = controlState.dailySessionQueue
                val completedCount = controlState.minutesToday // proxy
                val totalSectors = queue.size.coerceAtLeast(1)
                val currentSector = (completedCount % totalSectors) + 1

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
        }
    }
}

private fun sectorLabel(theme: SessionTheme, current: Int, total: Int): String {
    return when (theme) {
        SessionTheme.PORSCHE_911 -> "SEKTOR $current / $total"
        SessionTheme.AMG_RED -> "LAUF $current / $total"
        SessionTheme.MERCEDES_EQ_CYAN -> "PHASE $current / $total"
        SessionTheme.BVB_DORTMUND -> "DRILL $current / $total"
    }
}

@Composable
private fun ThemeLiveIndicator(
    theme: SessionTheme,
    palette: com.example.ui.theme.VibePalette
) {
    val (icon, label, color) = when (theme) {
        SessionTheme.PORSCHE_911 ->
            ("🏁", "LIVE TELEMETRY", palette.heroSecondaryAccent)
        SessionTheme.AMG_RED ->
            ("⚡", "DYNO ACTIVE", palette.primaryAccent)
        SessionTheme.MERCEDES_EQ_CYAN ->
            ("⚡", "ENERGY FLOW", palette.primaryAccent)
        SessionTheme.BVB_DORTMUND ->
            ("🎯", "DRILL ACTIVE", palette.primaryAccent)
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
            Text(
                text = "FOKUS: ${controlState.cognitiveLoad.label}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = palette.textSecondary
            )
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
                SessionTheme.PORSCHE_911 -> {
                    telemetry.medianResponseSeconds?.let { latency ->
                        Text("SEKTORZEIT: ${latency}s", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.heroSecondaryAccent)
                    }
                    Text("CONSISTENCY: ${telemetry.diagnosticPrecisionPercent}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                SessionTheme.AMG_RED -> {
                    telemetry.automaticityIndexPercent?.let { auto ->
                        Text("LEISTUNG: $auto%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    }
                    Text("DREHMOMENT: ${telemetry.diagnosticPrecisionPercent}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                SessionTheme.MERCEDES_EQ_CYAN -> {
                    telemetry.meanRetrievabilityPercent?.let { retr ->
                        Text("ENERGIE: $retr%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    }
                    Text("REKUPERATION: ${telemetry.diagnosticPrecisionPercent}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                SessionTheme.BVB_DORTMUND -> {
                    telemetry.automaticityIndexPercent?.let { auto ->
                        Text("BALLKONTAKT: $auto%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    }
                    Text("POSSESSION: ${telemetry.diagnosticPrecisionPercent}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }
        }
    }
}