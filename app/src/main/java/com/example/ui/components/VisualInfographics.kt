package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.model.C1Pillar
import com.example.domain.model.VisualDiagramType
import com.example.ui.ds.DsShape
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** German display labels for assessment dimension ids; unknown ids pass through. */
fun dimensionLabelDe(id: String): String = when (id) {
    "grammar" -> "Grammatik"
    "lexicalRange" -> "Wortschatzbreite"
    "coherence" -> "Kohärenz"
    "taskAchievement" -> "Aufgabenerfüllung"
    "fluency" -> "Flüssigkeit"
    "register" -> "Register"
    "goalAchievement" -> "Zielerreichung"
    "naturalness" -> "Natürlichkeit"
    else -> id
}

/**
 * Fixed pillar identity colours. Seven of the eight values coincide with palette
 * tokens, but they are NOT token references on purpose: a pillar's colour is
 * its fixed identity and must not follow the "Dein Stil" accent swap (under
 * Zinnober the NOMINALISIERUNG pillar would otherwise turn red). Sage
 * `#C8D6B9` exists nowhere else. Keep this palette local and fixed; do not
 * "tokenise" it into primaryAccent etc. (28 Nov 2026, completion run,
 * worker A — reviewed, deliberately unchanged.)
 * D7 (29 Nov 2026): ADJEKTIV_NOMEN + VERB_ADVERB share NOMEN_VERB's gold —
 * one identity colour for the collocation area.
 */
fun pillarAccentColor(pillar: C1Pillar): Color = when (pillar) {
    C1Pillar.NOMINALISIERUNG -> Color(0xFFE8A33D)
    C1Pillar.KONJUNKTIV -> Color(0xFFF5D9A8)
    C1Pillar.SATZGEFUEGE -> Color(0xFF7FB069)
    C1Pillar.NOMEN_VERB,
    // D7 (29 Nov 2026): the collocation patterns share NOMEN_VERB's gold.
    C1Pillar.ADJEKTIV_NOMEN,
    C1Pillar.VERB_ADVERB -> Color(0xFFE8C872)
    C1Pillar.MODALPARTIKELN -> Color(0xFF9BA1A5)
    C1Pillar.RHETORIK -> Color(0xFFC8D6B9)
}

@Composable
fun C1RadarChart(
    snapshots: List<PillarDiagnosticSnapshot>,
    hasMeasuredMastery: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val ordered = C1Pillar.entries.map { pillar ->
        snapshots.find { it.pillar == pillar }
    }
    val primaryColor = palette.primaryAccent
    val secondaryColor = palette.secondaryAccent
    val outlineColor = palette.borderStroke
    val targetColor = palette.tertiaryAccent
    val dotHalo = palette.cardSurface

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(180.dp)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 8.dp.toPx()
                // D7 (29 Nov 2026): eight pillars now — the polygon, axes and
                // labels all derive from the taxonomy, never a hardcoded 6.
                val count = C1Pillar.entries.size

                // Concentric grid polygons (25%, 50%, 75%, 100%)
                listOf(0.25f, 0.50f, 0.75f, 1.0f).forEach { level ->
                    val path = Path()
                    for (i in 0 until count) {
                        val angle = (-PI / 2.0 + i * (2 * PI / count)).toFloat()
                        val pt = Offset(
                            center.x + radius * level * cos(angle),
                            center.y + radius * level * sin(angle)
                        )
                        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    path.close()
                    drawPath(
                        path = path,
                        color = if (level == 0.75f) targetColor.copy(alpha = 0.48f) else outlineColor.copy(alpha = 0.55f),
                        style = Stroke(
                            width = if (level == 0.75f) 1.5.dp.toPx() else 1.dp.toPx(),
                            pathEffect = if (level == 0.75f) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
                        )
                    )
                }

                // Axes
                for (i in 0 until count) {
                    val angle = (-PI / 2.0 + i * (2 * PI / count)).toFloat()
                    drawLine(
                        color = outlineColor.copy(alpha = 0.5f),
                        start = center,
                        end = Offset(center.x + radius * cos(angle), center.y + radius * sin(angle)),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // A pillar plots only on real evaluated data: session attempts,
                // or a completed placement (hasMeasuredMastery — the placement
                // writes measured mastery but leaves attemptsCount at 0, so
                // attempts alone would hide real data). Day-1 seeded priors
                // (attempts 0, uncalibrated) never plot. The ratio has no
                // floor: a measured 3% plots at 3%, never inflated to 12%.
                val assessedPoints = ordered.mapIndexedNotNull { i, snap ->
                    if (snap == null || (!hasMeasuredMastery && snap.attemptsCount == 0)) return@mapIndexedNotNull null
                    val ratio = (snap.mastery / 100f).coerceIn(0f, 1f)
                    val angle = (-PI / 2.0 + i * (2 * PI / count)).toFloat()
                    i to Offset(
                        center.x + radius * ratio * cos(angle),
                        center.y + radius * ratio * sin(angle)
                    )
                }

                if (assessedPoints.size == count) {
                    val dataPath = Path().apply {
                        assessedPoints.forEachIndexed { index, (_, point) ->
                            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                        }
                        close()
                    }
                    drawPath(
                        path = dataPath,
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.36f), secondaryColor.copy(alpha = 0.14f)),
                            center = center,
                            radius = radius
                        )
                    )
                    drawPath(
                        path = dataPath,
                        color = primaryColor,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                } else {
                    assessedPoints.forEach { (_, point) ->
                        drawLine(
                            color = primaryColor.copy(alpha = 0.65f),
                            start = center,
                            end = point,
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }

                assessedPoints.forEach { (idx, point) ->
                    val color = pillarAccentColor(C1Pillar.entries[idx])
                    drawCircle(color = dotHalo, radius = 5.5.dp.toPx(), center = point)
                    drawCircle(color = color, radius = 3.8.dp.toPx(), center = point)
                }
            }

            // Perimeter Labels — D7 (29 Nov 2026): eight pillars now, so the
            // labels are placed by index around the octagon (top, then clockwise)
            // instead of six fixed slots; the list must track C1Pillar.entries.
            val labelPlacements = listOf(
                Alignment.TopCenter to Modifier.align(Alignment.TopCenter),
                Alignment.TopEnd to Modifier.align(Alignment.TopEnd).padding(top = 34.dp),
                Alignment.CenterEnd to Modifier.align(Alignment.CenterEnd),
                Alignment.BottomEnd to Modifier.align(Alignment.BottomEnd).padding(bottom = 34.dp),
                Alignment.BottomCenter to Modifier.align(Alignment.BottomCenter),
                Alignment.BottomStart to Modifier.align(Alignment.BottomStart).padding(bottom = 34.dp),
                Alignment.CenterStart to Modifier.align(Alignment.CenterStart),
                Alignment.TopStart to Modifier.align(Alignment.TopStart).padding(top = 34.dp)
            )
            ordered.forEachIndexed { i, snap ->
                val (alignment, placement) = labelPlacements[i % labelPlacements.size]
                val assessed = snap != null && (hasMeasuredMastery || snap.attemptsCount > 0)
                RadarLabelBadge(snap, assessed, alignment, placement)
            }
        }
    }
}

@Composable
private fun RadarLabelBadge(
    snapshot: PillarDiagnosticSnapshot?,
    assessed: Boolean,
    alignment: Alignment,
    modifier: Modifier = Modifier
) {
    if (snapshot == null) return
    val palette = LocalVibePalette.current
    val color = pillarAccentColor(snapshot.pillar)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
        color = palette.elevatedSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (assessed) color else palette.textSecondary)
            )
            Text(
                text = "${snapshot.pillar.shortLabel} ${
                    if (assessed) "${snapshot.mastery.roundToInt()}%" else "—"
                }",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
fun VisualConceptInfographic(
    diagramType: VisualDiagramType,
    formulaBefore: String,
    formulaAfter: String,
    highlightRule: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.heroRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.2.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (diagramType) {
                VisualDiagramType.NOMINAL_TRANSFORM_FLOW -> NominalTransformDiagram(formulaBefore, formulaAfter)
                VisualDiagramType.SENTENCE_BRACKET_ARCH -> SentenceBracketArchDiagram(highlightRule)
                VisualDiagramType.KONJUNKTIV_SPECTRUM -> KonjunktivSpectrumDiagram()
                VisualDiagramType.PARTICIPLE_UNPACK_TREE -> ParticipleUnpackDiagram(formulaBefore, formulaAfter)
                VisualDiagramType.MODAL_PARTICLE_MATRIX -> ModalParticleMatrixDiagram(highlightRule)
                VisualDiagramType.ARGUMENT_PYRAMID -> ArgumentPyramidDiagram()
                VisualDiagramType.COLLOCATION_NETWORK -> CollocationNetworkDiagram()
                VisualDiagramType.TEKAMOLO_PIPELINE -> TekamoloPipelineDiagram()
                VisualDiagramType.CONCESSION_CONTRAST -> ConcessionContrastDiagram(formulaBefore, formulaAfter)
            }

            Surface(
                shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                color = palette.primaryAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.35f))
            ) {
                Text(
                    text = highlightRule,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}

/**
 * Concession diagram (obwohl / trotzdem family): teaches the *concept*, not the word.
 * Four lanes: (1) expectation from fact A, (2) conflicting reality B, (3) how the
 * connector fuses them — with the verb position that changes per connector, and
 * (4) obwohl-vs-trotzdem contrast on the same pair of facts.
 */
@Composable
private fun ConcessionContrastDiagram(expectation: String, reality: String) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1 + 2: expectation and conflicting reality, side by side.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp), color = palette.secondaryAccent.copy(alpha = 0.10f), border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.4f)), modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ERWARTUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.secondaryAccent)
                    Text(expectation, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }
            Surface(shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp), color = palette.warningRed.copy(alpha = 0.10f), border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f)), modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ABER: REALITÄT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                    Text(reality, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }
        }

        // Collision: the two lanes crash into the concession.
        Box(modifier = Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                drawLine(palette.secondaryAccent.copy(alpha = 0.5f), Offset(w * 0.2f, 0f), Offset(w * 0.5f, size.height * 0.6f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(palette.warningRed.copy(alpha = 0.5f), Offset(w * 0.8f, 0f), Offset(w * 0.5f, size.height * 0.6f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(palette.primaryAccent, radius = 5.dp.toPx(), center = Offset(w * 0.5f, size.height * 0.65f))
            }
        }

        Surface(shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp), color = palette.primaryAccent.copy(alpha = 0.10f), border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.4f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DIE BEZIEHUNG: EINRÄUMEN, NICHT WIDERSPRECHEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                Text(
                    "Beide Fakten bleiben wahr. Der Satz sagt nicht „B ist falsch“, sondern: B gilt trotzdem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
            }
        }

        // 3: construction — connector choice moves the verb.
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ConcessionFormulaRow("obwohl", "Nebensatz → Verb ans ENDE", palette)
            ConcessionFormulaRow("trotzdem", "Hauptsatz → Position 1, Verb bleibt Position 2", palette)
            ConcessionFormulaRow("trotz + Genitiv", "Nominalstil: trotzdem + Substantiv", palette)
        }

        // 4: same facts, three constructions.
        Surface(shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp), color = palette.cardSurface, border = BorderStroke(1.dp, palette.borderStroke)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("GLEICHE FAKTEN, DREI BAUWEISEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                Text("obwohl: „…, obwohl es regnete.“", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                Text("trotzdem: „Es regnete, trotzdem gingen wir.“", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                Text("trotz: „Trotz des Regens gingen wir.“", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
            }
        }
    }
}

@Composable
private fun ConcessionFormulaRow(connector: String, rule: String, palette: com.example.ui.theme.VibePalette) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Surface(shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp), color = palette.primaryAccent) {
            Text(connector, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(palette.primaryAccent), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
        }
        Text(rule, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
    }
}

@Composable
private fun NominalTransformDiagram(before: String, after: String) {    val palette = LocalVibePalette.current
    val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
    val inf = rememberInfiniteTransition(label = "nomFlow")
    val pulseY = if (reducedMotion) 0.9f else inf.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "nomDot"
    ).value
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // B2 Verbal Block
        Surface(
            shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
            color = palette.warningRed.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Text("B2 VERBALSATZ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                Text(before, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            }
        }

        // Compression Arrow Graphic with travelling pulse
        Box(modifier = Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = size.width / 2f
                drawLine(
                    color = palette.secondaryAccent.copy(alpha = 0.45f),
                    start = Offset(midX, 0f),
                    end = Offset(midX, size.height - 6.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = palette.primaryAccent,
                    radius = 4.5.dp.toPx(),
                    center = Offset(midX, size.height * pulseY)
                )
            }
            Surface(
                shape = DsShape.pill,
                color = palette.secondaryAccent,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    "NOMINAL-KOMPRESSION + GENITIV",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColorOnAccent(palette.secondaryAccent),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // C1 Nominal Block
        Surface(
            shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
            color = palette.tertiaryAccent.copy(alpha = 0.12f),
            border = BorderStroke(1.2.dp, palette.tertiaryAccent.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Text("C1 NOMINALSTIL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                Text(
                    after,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
            }
        }
    }
}

@Composable
private fun SentenceBracketArchDiagram(rule: String) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
            val leftX = size.width * 0.24f
            val rightX = size.width * 0.78f
            val baseY = size.height * 0.85f
            val archPath = Path().apply {
                moveTo(leftX, baseY)
                cubicTo(leftX, 8.dp.toPx(), rightX, 8.dp.toPx(), rightX, baseY)
            }
            drawPath(
                path = archPath,
                brush = Brush.horizontalGradient(listOf(palette.secondaryAccent, palette.tertiaryAccent)),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(palette.secondaryAccent, radius = 6.dp.toPx(), center = Offset(leftX, baseY))
            drawCircle(palette.tertiaryAccent, radius = 6.dp.toPx(), center = Offset(rightX, baseY))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BracketNode("Vorfeld", palette.goldAccent, Modifier.weight(1f))
            BracketNode("Verb II", palette.secondaryAccent, Modifier.weight(1f))
            BracketNode("Mittelfeld", palette.primaryAccent, Modifier.weight(1.3f))
            BracketNode("Ende", palette.tertiaryAccent, Modifier.weight(1f))
        }
        if (rule.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                color = palette.primaryAccent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.4f))
            ) {
                Text(
                    text = rule,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun BracketNode(label: String, color: Color, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (palette.isDark) color else palette.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun KonjunktivSpectrumDiagram() {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SpectrumZone("INDIKATIV", "Fakt / Realität", palette.tertiaryAccent, Modifier.weight(1f))
            SpectrumZone("KONJUNKTIV I", "Neutrale Distanz", palette.secondaryAccent, Modifier.weight(1f))
            SpectrumZone("KONJUNKTIV II", "Irrealis / Ersatz", palette.primaryAccent, Modifier.weight(1f))
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            drawLine(
                brush = Brush.horizontalGradient(listOf(palette.tertiaryAccent, palette.secondaryAccent, palette.primaryAccent)),
                start = Offset(12.dp.toPx(), size.height / 2f),
                end = Offset(size.width - 12.dp.toPx(), size.height / 2f),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(palette.cardSurface, radius = 6.dp.toPx(), center = Offset(size.width * 0.5f, size.height / 2f))
            drawCircle(palette.secondaryAccent, radius = 4.dp.toPx(), center = Offset(size.width * 0.5f, size.height / 2f))
        }
    }
}

@Composable
private fun SpectrumZone(title: String, sub: String, color: Color, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color, textAlign = TextAlign.Center)
            Spacer(Modifier.height(2.dp))
            Text(sub, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = palette.textPrimary)
        }
    }
}

@Composable
private fun ParticipleUnpackDiagram(before: String, after: String) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BracketNode("Artikel", palette.secondaryAccent, Modifier.weight(0.8f))
            BracketNode("[ Erweiterung + Partizip ]", palette.goldAccent, Modifier.weight(1.8f))
            BracketNode("Nomen", palette.tertiaryAccent, Modifier.weight(0.9f))
        }
        Surface(
            shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
            color = palette.elevatedSurface
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    before,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Transforms to",
                    tint = palette.secondaryAccent,
                    modifier = Modifier.padding(horizontal = 6.dp).size(16.dp)
                )
                Text(
                    after,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ModalParticleMatrixDiagram(highlightRule: String) {
    val palette = LocalVibePalette.current
    // The slide's own particle examples drive the matrix (up to four, split on ":");
    // the ja/doch/halt/etwa quartet is only the fallback when a slide names none.
    val entries = highlightRule.lines()
        .mapNotNull { line ->
            val idx = line.indexOf(':')
            if (idx <= 0) null else line.substring(0, idx).trim() to line.substring(idx + 1).trim()
        }
        .filter { (particle, shade) -> particle.isNotEmpty() && shade.isNotEmpty() }
        .take(4)
    val particleEntries = if (entries.isEmpty()) {
        listOf(
            "ja (Bekanntes)" to palette.tertiaryAccent,
            "doch (Appell)" to palette.secondaryAccent,
            "halt / eben (Fakt)" to palette.goldAccent,
            "etwa (Empörung)" to palette.warningRed
        )
    } else {
        val nodeColors = listOf(palette.tertiaryAccent, palette.secondaryAccent, palette.goldAccent, palette.warningRed)
        entries.mapIndexed { i, (particle, shade) -> "$particle ($shade)" to nodeColors[i % nodeColors.size] }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp))
            .background(palette.elevatedSurface)
            .border(1.dp, palette.borderStroke, RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = palette.borderStroke,
                start = Offset(size.width / 2f, 8.dp.toPx()),
                end = Offset(size.width / 2f, size.height - 8.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = palette.borderStroke,
                start = Offset(8.dp.toPx(), size.height / 2f),
                end = Offset(size.width - 8.dp.toPx(), size.height / 2f),
                strokeWidth = 1.5.dp.toPx()
            )
        }
        MatrixNode(particleEntries[0].first, particleEntries[0].second, Modifier.align(Alignment.TopStart).padding(12.dp))
        MatrixNode(particleEntries[1].first, particleEntries[1].second, Modifier.align(Alignment.TopEnd).padding(12.dp))
        MatrixNode(particleEntries[2].first, particleEntries[2].second, Modifier.align(Alignment.BottomStart).padding(12.dp))
        MatrixNode(particleEntries[3].first, particleEntries[3].second, Modifier.align(Alignment.BottomEnd).padding(12.dp))
    }
}

@Composable
private fun MatrixNode(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = DsShape.pill,
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ArgumentPyramidDiagram() {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        PyramidTier("4 · Synthese: Abwägend lässt sich festhalten...", palette.tertiaryAccent, 0.64f)
        PyramidTier("3 · Replik: Dem ist jedoch entgegenzuhalten...", palette.secondaryAccent, 0.78f)
        PyramidTier("2 · Konzession: Zwar lässt sich anführen...", palette.goldAccent, 0.90f)
        PyramidTier("1 · These & Datenbasis: Aus der Grafik geht hervor...", palette.primaryAccent, 1.0f)
    }
}

@Composable
private fun PyramidTier(label: String, color: Color, widthFraction: Float) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(widthFraction),
        shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (palette.isDark) color else palette.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CollocationNetworkDiagram() {
    val palette = LocalVibePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
            color = palette.goldAccent.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, palette.goldAccent),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("NOMEN-KERN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent)
                Text("in Kraft / Kritik", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            }
        }
        Column(
            modifier = Modifier.weight(1.25f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            BracketNode("treten (Beginn)", palette.tertiaryAccent, Modifier.fillMaxWidth())
            BracketNode("setzen (Kausativ)", palette.secondaryAccent, Modifier.fillMaxWidth())
            BracketNode("üben an (Aktiv)", palette.primaryAccent, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TekamoloPipelineDiagram() {
    val palette = LocalVibePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BracketNode("TE · Wann", palette.secondaryAccent, Modifier.weight(1f))
        BracketNode("KA · Warum", palette.warningRed, Modifier.weight(1f))
        BracketNode("MO · Wie", palette.goldAccent, Modifier.weight(1f))
        BracketNode("LO · Wo", palette.tertiaryAccent, Modifier.weight(1f))
    }
}

