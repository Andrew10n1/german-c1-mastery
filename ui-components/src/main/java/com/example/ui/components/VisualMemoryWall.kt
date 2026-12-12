package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DemonstratedCompetency
import com.example.domain.model.C1SkillDomain
import kotlin.math.cos
import kotlin.math.sin
import com.example.ui.theme.particleDrift

/**
 * Visual Memory Wall — the recall layer (audit gap 1). Every demonstrated competency is a
 * drawn visual token, unique per skill, so the learner's profile becomes a gallery of
 * pictures they have earned instead of numbers. Tokens draw stronger as mastery grows.
 */
@Composable
fun VisualMemoryWall(
    competencies: List<DemonstratedCompetency>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val mastered = competencies.sortedByDescending { it.averageScorePercent }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .particleDrift(color = accent, count = 12, seed = competencies.size),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            mastered.take(2).forEach {
                MemoryToken(competency = it, accent = accent, modifier = Modifier.weight(1f))
            }
        }
        if (mastered.size > 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                mastered.drop(2).take(2).forEach {
                    MemoryToken(competency = it, accent = accent, modifier = Modifier.weight(1f))
                }
            }
        }
        if (mastered.size > 4) {
            mastered.drop(4).forEach { MemoryToken(competency = it, accent = accent) }
        }
    }
}

@Composable
private fun MemoryToken(
    competency: DemonstratedCompetency,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val strength = (competency.averageScorePercent / 100f).coerceIn(0.15f, 1f)
    Column(modifier) {
        // 12 Dec 2026: Canvas does not clip, so the outer listening ring (radius w * 0.27) was drawn over the label below
        // on half-width tokens. The ring radius is now capped to the canvas height, and the canvas clips as a backstop.
        Canvas(modifier = Modifier.fillMaxWidth().height(64.dp).clipToBounds()) {
            val w = size.width
            val h = size.height
            val c = Offset(w / 2f, h / 2f)
            val stroke = Stroke(width = 3.dp.toPx() * (0.6f + strength), cap = StrokeCap.Round)
            when (competency.skill) {
                C1SkillDomain.LISTENING -> { // concentric sound waves
                    val maxRadius = (h / 2f - stroke.width).coerceAtLeast(1f)
                    for (ring in 1..3) {
                        val radius = minOf(w * 0.09f * ring, maxRadius * ring / 3f)
                        drawCircle(accent.copy(alpha = 0.25f + ring * 0.2f * strength), radius = radius, center = c, style = stroke)
                    }
                }
                C1SkillDomain.READING -> { // open book lines
                    for (line in 0..2) {
                        val y = h * (0.3f + line * 0.2f)
                        drawLine(accent.copy(alpha = 0.35f + line * 0.2f * strength), Offset(w * 0.2f, y), Offset(w * (0.5f + line * 0.15f), y), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    }
                }
                C1SkillDomain.SPEAKING -> { // speech arc
                    drawArc(accent.copy(alpha = 0.3f + 0.6f * strength), startAngle = 200f, sweepAngle = 140f, useCenter = false, style = stroke)
                }
                C1SkillDomain.WRITING -> { // pen path
                    val path = Path().apply {
                        moveTo(w * 0.2f, h * 0.7f)
                        cubicTo(w * 0.35f, h * 0.2f, w * 0.5f, h * 0.9f, w * 0.8f, h * 0.3f)
                    }
                    drawPath(path, accent.copy(alpha = 0.4f + 0.5f * strength), style = stroke)
                }
                C1SkillDomain.GRAMMAR -> { // sentence bracket arch
                    drawArc(accent.copy(alpha = 0.3f + 0.6f * strength), startAngle = 180f, sweepAngle = 180f, useCenter = false, style = stroke)
                    drawLine(accent, Offset(w * 0.2f, h * 0.7f), Offset(w * 0.8f, h * 0.7f), strokeWidth = stroke.width)
                }
                C1SkillDomain.VOCABULARY -> { // network nodes
                    val nodes = listOf(Offset(w * 0.3f, h * 0.35f), Offset(w * 0.7f, h * 0.3f), Offset(w * 0.5f, h * 0.7f))
                    nodes.forEachIndexed { i, a -> nodes.drop(i + 1).forEach { b -> drawLine(accent.copy(alpha = 0.4f + 0.4f * strength), a, b, strokeWidth = stroke.width) } }
                    nodes.forEach { drawCircle(accent, radius = 4.dp.toPx() * (0.5f + strength), center = it) }
                }
                C1SkillDomain.PRAGMATICS -> { // two-person exchange
                    drawCircle(accent.copy(alpha = 0.5f * strength), radius = w * 0.08f, center = Offset(w * 0.35f, h * 0.4f))
                    drawCircle(accent.copy(alpha = 0.3f + 0.6f * strength), radius = w * 0.08f, center = Offset(w * 0.65f, h * 0.6f))
                }
                C1SkillDomain.TRANSFER -> { // bridge
                    drawLine(accent.copy(alpha = 0.3f + 0.6f * strength), Offset(w * 0.15f, h * 0.6f), Offset(w * 0.85f, h * 0.6f), strokeWidth = stroke.width)
                    drawLine(accent, Offset(w * 0.3f, h * 0.4f), Offset(w * 0.3f, h * 0.6f), strokeWidth = stroke.width)
                    drawLine(accent, Offset(w * 0.7f, h * 0.4f), Offset(w * 0.7f, h * 0.6f), strokeWidth = stroke.width)
                }
                C1SkillDomain.COLLOCATIONS -> { // bound word pair
                    drawLine(accent.copy(alpha = 0.4f + 0.4f * strength), Offset(w * 0.22f, h * 0.5f), Offset(w * 0.78f, h * 0.5f), strokeWidth = stroke.width)
                    drawCircle(accent, radius = 4.dp.toPx() * (0.5f + strength), center = Offset(w * 0.22f, h * 0.5f))
                    drawCircle(accent.copy(alpha = 0.35f + 0.5f * strength), radius = 4.dp.toPx() * (0.5f + strength), center = Offset(w * 0.78f, h * 0.5f))
                }
                C1SkillDomain.RETENTION -> { // delayed recall loop
                    drawArc(accent.copy(alpha = 0.3f + 0.6f * strength), startAngle = -60f, sweepAngle = 300f, useCenter = false, style = stroke)
                    drawCircle(accent, radius = 4.dp.toPx(), center = Offset(w * 0.5f + w * 0.28f * cos(Math.toRadians(-60.0)).toFloat(), h * 0.5f + h * 0.28f * sin(Math.toRadians(-60.0)).toFloat()))
                }
            }
        }
        Text(
            text = competency.competencyLabelDe,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.9f)
        )
        Text(
            text = "${competency.averageScorePercent}% · ${competency.assessmentCount} Belege",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.55f)
        )
    }
}
