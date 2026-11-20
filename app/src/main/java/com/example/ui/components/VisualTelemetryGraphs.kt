package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.EnginePrecisionTelemetry
import com.example.domain.engine.ErrorArchetypeSnapshot
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Glowing 7-Day Stint Momentum & Goal Line Area Sparkline (Mo - So)
 * embedded into the Streak Tracker / Daily Stint cockpit.
 */
@Composable
fun WeeklyMomentumAreaGraph(
    recentStudyDaysActive: List<Boolean>,
    minutesToday: Int,
    dailyGoalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val goal = dailyGoalMinutes.coerceAtLeast(10)
    // Derive realistic 7-day curve anchored on actual active days and today's real minutes
    val dayValues = recentStudyDaysActive.mapIndexed { idx, active ->
        when {
            idx == recentStudyDaysActive.lastIndex -> minutesToday.toFloat().coerceAtLeast(if (active) goal * 0.45f else 0f)
            active -> (goal * (0.72f + (idx % 3) * 0.16f)).coerceAtMost(goal * 1.28f)
            else -> goal * 0.12f
        }
    }
    val maxVal = max(goal * 1.3f, dayValues.maxOrNull() ?: goal.toFloat()).coerceAtLeast(15f)
    val animReveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "momentumReveal"
    )
    val inf = rememberInfiniteTransition(label = "todayDotPulse")
    val pulseRadius by inf.animateFloat(
        initialValue = 6f,
        targetValue = 11f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "todayPulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_momentum_area_graph"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Timeline, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(15.dp))
                Text(
                    text = "7-TAGE LERNKURVE VS. ZIEL (${goal}m)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.imprintStageSubtext
                )
            }
            Text(
                text = "Heute ${minutesToday}m",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.imprintStageSurface)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = dayValues.size.coerceAtLeast(2)
                val stepX = size.width / (count - 1).toFloat()
                val usableH = size.height

                // Dashed target threshold line at dailyGoalMinutes
                val goalY = usableH * (1f - (goal / maxVal).coerceIn(0.1f, 0.92f))
                drawLine(
                    color = palette.goldAccent.copy(alpha = 0.45f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                val pts = dayValues.mapIndexed { idx, v ->
                    val x = idx * stepX
                    val ratio = (v / maxVal).coerceIn(0.05f, 0.96f) * animReveal
                    val y = usableH * (1f - ratio)
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        val p0 = pts[i - 1]
                        val p1 = pts[i]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(pts.last().x, usableH)
                    lineTo(pts.first().x, usableH)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.primaryAccent.copy(alpha = 0.38f),
                            palette.secondaryAccent.copy(alpha = 0.04f)
                        )
                    )
                )

                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(
                        listOf(palette.secondaryAccent, palette.primaryAccent, palette.goldAccent)
                    ),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                pts.forEachIndexed { idx, pt ->
                    val isToday = idx == pts.lastIndex
                    val active = recentStudyDaysActive.getOrElse(idx) { false }
                    if (isToday) {
                        drawCircle(
                            color = palette.primaryAccent.copy(alpha = 0.28f),
                            radius = pulseRadius.dp.toPx() * 0.8f,
                            center = pt
                        )
                    }
                    drawCircle(
                        color = palette.imprintStageBg,
                        radius = if (isToday) 5.dp.toPx() else 3.8.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = when {
                            isToday -> palette.primaryAccent
                            active -> palette.secondaryAccent
                            else -> palette.warningRed
                        },
                        radius = if (isToday) 3.4.dp.toPx() else 2.5.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
    }
}

/**
 * Proportional Horizontal Stacked Telemetry Bar showing minute & EV/min share across
 * the active Daily Session sectors.
 */
@Composable
fun DailySectorMixVisualBar(
    beats: List<DailySessionBeat>,
    activeBeatId: String? = null,
    completedBeatIds: Set<String> = emptySet(),
    onSelectBeat: ((DailySessionBeat) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (beats.isEmpty()) return
    val palette = LocalVibePalette.current
    val totalMinutes = beats.sumOf { it.estimatedMinutes.coerceAtLeast(1) }.coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_sector_mix_visual_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "STINT SEKTOR-MIX · ${totalMinutes}m GESAMT",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            Text(
                text = "${beats.sumOf { it.evPerMinute.roundToInt() }} Σ EV/m",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
        }

        // Segmented proportional bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(palette.elevatedSurface)
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            beats.forEachIndexed { idx, beat ->
                val weight = beat.estimatedMinutes.coerceAtLeast(1).toFloat()
                val segColor = sectorSegmentColor(idx, palette)
                val isDone = beat.id in completedBeatIds
                val isCurrent = beat.id == activeBeatId
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            when {
                                isDone -> palette.tertiaryAccent
                                isCurrent -> segColor
                                else -> segColor.copy(alpha = 0.55f)
                            }
                        )
                        .let { mod ->
                            if (onSelectBeat != null) mod.clickable { onSelectBeat(beat) } else mod
                        }
                )
            }
        }

        // Color-coded legend pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            beats.forEachIndexed { idx, beat ->
                val segColor = if (beat.id in completedBeatIds) palette.tertiaryAccent else sectorSegmentColor(idx, palette)
                val isCurrent = beat.id == activeBeatId
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .let { mod -> if (onSelectBeat != null) mod.clickable { onSelectBeat(beat) } else mod },
                    shape = RoundedCornerShape(99.dp),
                    color = if (isCurrent) segColor.copy(alpha = 0.18f) else palette.elevatedSurface.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, if (isCurrent) segColor else segColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(segColor)
                        )
                        Text(
                            text = "${beat.beatType.shortSectorLabel} ${beat.estimatedMinutes}m",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun sectorSegmentColor(index: Int, palette: com.example.ui.theme.VibePalette): Color = when (index % 5) {
    0 -> palette.primaryAccent
    1 -> palette.secondaryAccent
    2 -> palette.goldAccent
    3 -> palette.tertiaryAccent
    else -> palette.primaryAccent.copy(alpha = 0.82f)
}

/**
 * Dual-Series local SRS retention & response latency telemetry graph across the 6 C1 pillars:
 * Plots Memory Mastery (%) bars alongside Accuracy (%) smooth curve + 75% C1 Benchmark line.
 */
@Composable
fun CustomSrsRetentionAndLatencyChart(
    snapshots: List<PillarDiagnosticSnapshot>,
    precisionTelemetry: EnginePrecisionTelemetry,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    if (snapshots.isEmpty()) return

    val animReveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "srsReveal"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("custom_srs_retention_latency_chart"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // KPI strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryMiniBadge(
                label = "SRS Abruf",
                value = precisionTelemetry.meanRetrievabilityPercent?.let { "$it%" } ?: "—",
                accent = palette.secondaryAccent,
                modifier = Modifier.weight(1f)
            )
            TelemetryMiniBadge(
                label = "Ø Latenz",
                value = precisionTelemetry.medianResponseSeconds?.let { "${it}s" } ?: "—",
                accent = if (precisionTelemetry.translationRiskDetected) palette.warningRed else palette.tertiaryAccent,
                modifier = Modifier.weight(1f)
            )
            TelemetryMiniBadge(
                label = "Automatik",
                value = precisionTelemetry.automaticityIndexPercent?.let { "$it%" } ?: "—",
                accent = palette.primaryAccent,
                modifier = Modifier.weight(1f)
            )
        }

        // Combined Bar + Spline Chart Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.imprintStageBg)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = snapshots.size.coerceAtLeast(2)
                val colWidth = size.width / count
                val barW = (colWidth * 0.36f).coerceIn(12f, 28f)

                // Horizontal gridlines (25%, 50%, 75% C1 target)
                listOf(0.25f, 0.50f, 0.75f).forEach { level ->
                    val y = size.height * (1f - level)
                    drawLine(
                        color = if (level == 0.75f) palette.tertiaryAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = if (level == 0.75f) 1.5.dp.toPx() else 1.dp.toPx(),
                        pathEffect = if (level == 0.75f) PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f) else null
                    )
                }

                val accPts = mutableListOf<Offset>()
                snapshots.forEachIndexed { idx, snap ->
                    val cx = idx * colWidth + colWidth / 2f
                    val masteryFrac = ((snap.mastery / 100f) * animReveal).coerceIn(0.08f, 1f)
                    val barH = size.height * masteryFrac
                    val barColor = if (snap.isParetoVital20) palette.primaryAccent else palette.secondaryAccent.copy(alpha = 0.72f)

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(barColor, barColor.copy(alpha = 0.32f))
                        ),
                        topLeft = Offset(cx - barW / 2f, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    val accRatio = ((if (snap.attemptsCount > 0) snap.accuracyPercent / 100f else snap.mastery / 100f) * animReveal)
                        .coerceIn(0.10f, 1f)
                    accPts.add(Offset(cx, size.height * (1f - accRatio)))
                }

                // Accuracy trend cubic spline
                val curve = Path().apply {
                    moveTo(accPts.first().x, accPts.first().y)
                    for (i in 1 until accPts.size) {
                        val p0 = accPts[i - 1]
                        val p1 = accPts[i]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                drawPath(
                    path = curve,
                    color = palette.goldAccent,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                accPts.forEach { pt ->
                    drawCircle(color = palette.imprintStageBg, radius = 4.5.dp.toPx(), center = pt)
                    drawCircle(color = palette.goldAccent, radius = 3.dp.toPx(), center = pt)
                }
            }
        }

        // X-Axis Pillar Labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            snapshots.forEach { snap ->
                Text(
                    text = snap.pillar.shortLabel.take(6),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (snap.isParetoVital20) palette.primaryAccent else palette.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendChip("Balken: C1 Mastery", palette.secondaryAccent)
            LegendChip("Linie: Trefferquote", palette.goldAccent)
            LegendChip("Ziel: 75%", palette.tertiaryAccent)
        }
    }
}

@Composable
private fun TelemetryMiniBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = palette.elevatedSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun LegendChip(text: String, color: Color) {
    val palette = LocalVibePalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
}

/**
 * Error Archetype Friction Chart:
 * Visualizes detected error patterns vs. repaired drills across C1 failure archetypes.
 */
@Composable
fun ErrorArchetypeChart(
    errorStats: List<ErrorArchetypeSnapshot>,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val active = errorStats.filter { it.errorCount > 0 || it.remediationCount > 0 }
        .sortedByDescending { it.severityScore }
        .take(4)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("error_archetype_chart"),
        shape = RoundedCornerShape(20.dp),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Fehler-Telemetrie & Reparatur",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = if (active.isEmpty()) "0 offen" else "${active.sumOf { it.errorCount }} Events",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (active.isEmpty()) palette.tertiaryAccent else palette.warningRed
                )
            }

            if (active.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.tertiaryAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.tertiaryAccent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.tertiaryAccent, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Null Fehler-Friktion registriert. Absolviere Probes im Daily Stint für tiefe Diagnostik.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            } else {
                val maxTotal = active.maxOf { (it.errorCount + it.remediationCount).coerceAtLeast(1) }.toFloat()
                active.forEach { stat ->
                    val errFrac = (stat.errorCount / maxTotal).coerceIn(0f, 1f)
                    val remFrac = (stat.remediationCount / maxTotal).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = stat.archetype.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${stat.errorCount} Fehler · ${stat.remediationCount} gelöst",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(palette.elevatedSurface),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (remFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(remFrac.coerceAtLeast(0.06f))
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.tertiaryAccent)
                                )
                            }
                            if (errFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(errFrac.coerceAtLeast(0.06f))
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.warningRed)
                                )
                            }
                            val remaining = (1f - remFrac - errFrac).coerceAtLeast(0.01f)
                            Spacer(Modifier.weight(remaining))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Upgraded 7-Stage Grand Prix Telemetry Circuit Graph for RoadmapScreen (Tab 2):
 * Combines vertical stage mastery columns, area-filled cubic spline track,
 * active cursor indicator, and tap-to-filter stage pills S0..S6.
 */
@Composable
fun SevenStageMasteryCircuitGraph(
    stagesMastery: List<Int>,
    selectedStage: Int,
    onSelectStage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val animReveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "circuitReveal"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("seven_stage_mastery_circuit_graph"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.imprintStageSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = stagesMastery.size.coerceAtLeast(2)
                val stepX = size.width / count
                val colW = (stepX * 0.44f).coerceIn(10f, 24f)

                // 75% benchmark line
                val targetY = size.height * 0.25f
                drawLine(
                    color = palette.tertiaryAccent.copy(alpha = 0.42f),
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )

                val pts = stagesMastery.mapIndexed { idx, pct ->
                    val cx = idx * stepX + stepX / 2f
                    val ratio = ((pct.coerceIn(10, 100) / 100f) * animReveal).coerceIn(0.12f, 0.96f)
                    val barH = size.height * ratio
                    val isSel = selectedStage == idx

                    // Vertical stage mastery bar
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                (if (isSel) palette.primaryAccent else palette.secondaryAccent).copy(alpha = if (isSel) 0.55f else 0.26f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset(cx - colW / 2f, size.height - barH),
                        size = Size(colW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    Offset(cx, size.height - barH)
                }

                val circuitPath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        val p0 = pts[i - 1]
                        val p1 = pts[i]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val areaPath = Path().apply {
                    addPath(circuitPath)
                    lineTo(pts.last().x, size.height)
                    lineTo(pts.first().x, size.height)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        listOf(palette.primaryAccent.copy(alpha = 0.24f), Color.Transparent)
                    )
                )

                drawPath(
                    path = circuitPath,
                    brush = Brush.horizontalGradient(
                        listOf(palette.secondaryAccent, palette.primaryAccent, palette.goldAccent)
                    ),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )

                pts.forEachIndexed { idx, pt ->
                    val pct = stagesMastery[idx]
                    val isSelected = selectedStage == idx
                    drawCircle(
                        color = if (isSelected) palette.primaryAccent else palette.imprintStageBg,
                        radius = if (isSelected) 7.5.dp.toPx() else 5.5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = if (pct >= 75) palette.tertiaryAccent else if (isSelected) Color.White else palette.goldAccent,
                        radius = if (isSelected) 4.dp.toPx() else 3.2.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        // Interactive Stage Markers S0..S6 directly synchronized with the graph columns
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            stagesMastery.forEachIndexed { idx, pct ->
                val isSelected = selectedStage == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectStage(if (isSelected) -1 else idx) }
                        .testTag("circuit_stage_marker_$idx"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) palette.primaryAccent else palette.imprintStageSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) palette.primaryAccent else Color.White.copy(alpha = 0.14f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "S$idx",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) contentColorOnAccent(palette.primaryAccent) else palette.imprintStageText
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) contentColorOnAccent(palette.primaryAccent).copy(alpha = 0.85f) else palette.secondaryAccent
                        )
                    }
                }
            }
        }
    }
}
