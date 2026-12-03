package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.model.MentalDiagramArchetype
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * A drawn picture per mental-model archetype (Lane J, 3 Dec 2026 Berlin, Instinct). Pure Compose
 * drawing, no assets and no licences. One shape per lesson node, the focused node filled with
 * [accent]. The words stay in the rows below; this is the picture that comes first.
 */
@Composable
fun ConceptDrawing(
    diagramType: MentalDiagramArchetype,
    nodeCount: Int,
    highlightIndex: Int,
    accent: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 132.dp
) {
    val n = nodeCount.coerceIn(1, 6)
    val hi = highlightIndex.coerceIn(0, n - 1)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = "Skizze: ${diagramType.name.lowercase()} mit $n Teilen, Teil ${hi + 1} im Fokus" }
            .testTag("concept_drawing")
    ) {
        // 3 Dec 2026, Instinct (lane A): all archetype colours come from PaletteB (owner
        // direction via Main) - violet focus marks, blue-grey neutrals instead of warm
        // ivory/ember. The accent/ink params stay for source compatibility.
        val drawAccent = com.example.ui.ds.PaletteB.PrimaryFill
        val drawInk = com.example.ui.ds.PaletteB.TextPrimary
        val faint = drawInk.copy(alpha = 0.28f)
        val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        when (diagramType) {
            MentalDiagramArchetype.PIPELINE -> pipeline(n, hi, drawAccent, drawInk, faint, stroke)
            MentalDiagramArchetype.SPECTRUM -> spectrum(n, hi, drawAccent, drawInk, faint, stroke)
            MentalDiagramArchetype.BRACKET -> bracket(n, hi, drawAccent, drawInk, faint, stroke)
            MentalDiagramArchetype.MATRIX_2X2 -> matrix(n, hi, drawAccent, drawInk, faint, stroke)
            MentalDiagramArchetype.SCALE -> scale(n, hi, drawAccent, drawInk, faint, stroke)
            MentalDiagramArchetype.BRIDGE -> bridge(n, hi, drawAccent, drawInk, faint, stroke)
            MentalDiagramArchetype.FUNNEL -> funnel(n, hi, drawAccent, drawInk, faint, stroke)
            MentalDiagramArchetype.LOOP -> loop(n, hi, drawAccent, drawInk, faint, stroke)
        }
    }
}

private fun DrawScope.node(center: Offset, r: Float, focused: Boolean, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    if (focused) {
        drawCircle(accent, radius = r * 1.25f, center = center)
        drawCircle(ink, radius = r * 1.25f, center = center, style = stroke)
    } else {
        drawCircle(faint.copy(alpha = 0.12f), radius = r, center = center)
        drawCircle(faint, radius = r, center = center, style = stroke)
    }
}

private fun DrawScope.arrowHead(tip: Offset, dir: Offset, color: Color, size: Float) {
    val len = kotlin.math.sqrt(dir.x * dir.x + dir.y * dir.y).coerceAtLeast(0.001f)
    val ux = dir.x / len
    val uy = dir.y / len
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(tip.x - ux * size - uy * size * 0.6f, tip.y - uy * size + ux * size * 0.6f)
        lineTo(tip.x - ux * size + uy * size * 0.6f, tip.y - uy * size - ux * size * 0.6f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.pipeline(n: Int, hi: Int, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    val r = min(size.height * 0.2f, size.width / (n * 3f))
    val step = (size.width - 2 * r * 1.5f) / (n - 1).coerceAtLeast(1)
    val y = size.height / 2
    for (i in 0 until n) {
        val x = r * 1.5f + (if (n == 1) (size.width - 3 * r) / 2 else step * i)
        if (i < n - 1) {
            val nx = r * 1.5f + step * (i + 1)
            drawLine(faint, Offset(x + r * 1.3f, y), Offset(nx - r * 1.5f, y), stroke.width, StrokeCap.Round)
            arrowHead(Offset(nx - r * 1.3f, y), Offset(1f, 0f), faint, r * 0.5f)
        }
        node(Offset(x, y), r, i == hi, accent, ink, faint, stroke)
    }
}

private fun DrawScope.spectrum(n: Int, hi: Int, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    val y = size.height / 2
    val pad = size.width * 0.08f
    drawLine(faint, Offset(pad, y), Offset(size.width - pad, y), stroke.width, StrokeCap.Round)
    arrowHead(Offset(size.width - pad + 6f, y), Offset(1f, 0f), faint, 14f)
    arrowHead(Offset(pad - 6f, y), Offset(-1f, 0f), faint, 14f)
    val r = size.height * 0.1f
    for (i in 0 until n) {
        val x = if (n == 1) size.width / 2 else pad + (size.width - 2 * pad) * (0.1f + 0.8f * i / (n - 1))
        node(Offset(x, y), r, i == hi, accent, ink, faint, stroke)
    }
}

private fun DrawScope.bracket(n: Int, hi: Int, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    val rowH = size.height / n
    val barH = (rowH * 0.6f).coerceAtMost(26f)
    val left = size.width * 0.06f
    val braceX = size.width * 0.58f
    for (i in 0 until n) {
        val cy = rowH * (i + 0.5f)
        val focused = i == hi
        val w = size.width * (0.5f - 0.03f * i)
        drawRoundRect(if (focused) accent else faint.copy(alpha = 0.14f), Offset(left, cy - barH / 2), Size(w, barH), CornerRadius(barH / 2))
        drawRoundRect(if (focused) ink else faint, Offset(left, cy - barH / 2), Size(w, barH), CornerRadius(barH / 2), style = stroke)
    }
    val top = rowH * 0.5f
    val bottom = rowH * (n - 0.5f)
    val mid = (top + bottom) / 2
    val path = Path().apply {
        moveTo(braceX, top)
        quadraticBezierTo(braceX + 16f, top, braceX + 16f, (top + mid) / 2)
        quadraticBezierTo(braceX + 16f, mid, braceX + 34f, mid)
        quadraticBezierTo(braceX + 16f, mid, braceX + 16f, (mid + bottom) / 2)
        quadraticBezierTo(braceX + 16f, bottom, braceX, bottom)
    }
    drawPath(path, ink, style = stroke)
    val rw = size.width * 0.28f
    val rh = (size.height * 0.4f)
    drawRoundRect(accent.copy(alpha = 0.35f), Offset(size.width - rw - left, mid - rh / 2), Size(rw, rh), CornerRadius(18f))
    drawRoundRect(ink, Offset(size.width - rw - left, mid - rh / 2), Size(rw, rh), CornerRadius(18f), style = stroke)
}

private fun DrawScope.matrix(n: Int, hi: Int, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    val gap = 10f
    val cell = min((size.width * 0.5f - gap) / 2, (size.height - gap) / 2)
    val x0 = (size.width - (2 * cell + gap)) / 2
    val y0 = (size.height - (2 * cell + gap)) / 2
    for (i in 0 until 4) {
        val cx = x0 + (i % 2) * (cell + gap)
        val cy = y0 + (i / 2) * (cell + gap)
        val used = i < n
        val focused = i == hi
        drawRoundRect(if (focused) accent else faint.copy(alpha = if (used) 0.14f else 0.05f), Offset(cx, cy), Size(cell, cell), CornerRadius(16f))
        drawRoundRect(if (focused) ink else faint.copy(alpha = if (used) 0.28f else 0.12f), Offset(cx, cy), Size(cell, cell), CornerRadius(16f), style = stroke)
    }
}

private fun DrawScope.scale(n: Int, hi: Int, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    val cx = size.width / 2
    val baseY = size.height - 10f
    val pivotY = size.height * 0.28f
    val tilt = if (hi == 0 || n == 1) -0.14f else 0.14f
    val half = size.width * 0.34f
    val dy = half * tilt
    val l = Offset(cx - half, pivotY + dy)
    val r = Offset(cx + half, pivotY - dy)
    val tri = Path().apply { moveTo(cx, pivotY); lineTo(cx - 22f, baseY); lineTo(cx + 22f, baseY); close() }
    drawPath(tri, faint.copy(alpha = 0.2f))
    drawPath(tri, faint, style = stroke)
    drawLine(ink, l, r, stroke.width * 1.4f, StrokeCap.Round)
    for ((i, p) in listOf(l, r).withIndex()) {
        val focused = (if (i == 0) hi == 0 else hi != 0)
        val pan = Path().apply { moveTo(p.x - 38f, p.y + 34f); lineTo(p.x + 38f, p.y + 34f); quadraticBezierTo(p.x, p.y + 62f, p.x - 38f, p.y + 34f); close() }
        drawLine(faint, p, Offset(p.x - 38f, p.y + 34f), 2f)
        drawLine(faint, p, Offset(p.x + 38f, p.y + 34f), 2f)
        drawPath(pan, if (focused) accent else faint.copy(alpha = 0.25f))
        drawPath(pan, if (focused) ink else faint, style = stroke)
    }
}

private fun DrawScope.bridge(n: Int, hi: Int, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    val baseY = size.height - 12f
    val pw = size.width * 0.12f
    val deckY = size.height * 0.5f
    drawRoundRect(faint.copy(alpha = 0.2f), Offset(0f, deckY), Size(pw, baseY - deckY), CornerRadius(8f))
    drawRoundRect(faint.copy(alpha = 0.2f), Offset(size.width - pw, deckY), Size(pw, baseY - deckY), CornerRadius(8f))
    drawLine(ink, Offset(pw, deckY), Offset(size.width - pw, deckY), stroke.width * 1.4f, StrokeCap.Round)
    val arc = Path().apply { moveTo(pw, deckY + 34f); quadraticBezierTo(size.width / 2, deckY - 34f, size.width - pw, deckY + 34f) }
    drawPath(arc, faint, style = stroke)
    val r = size.height * 0.1f
    for (i in 0 until n) {
        val x = if (n == 1) size.width / 2 else pw + (size.width - 2 * pw) * (0.12f + 0.76f * i / (n - 1))
        node(Offset(x, deckY - r * 1.6f), r, i == hi, accent, ink, faint, stroke)
    }
}

private fun DrawScope.funnel(n: Int, hi: Int, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    val layerH = size.height / n
    val topW = size.width * 0.86f
    val botW = size.width * 0.22f
    val cx = size.width / 2
    for (i in 0 until n) {
        val t0 = i.toFloat() / n
        val t1 = (i + 1).toFloat() / n
        val w0 = topW + (botW - topW) * t0
        val w1 = topW + (botW - topW) * t1
        val y0 = layerH * i + 3f
        val y1 = layerH * (i + 1) - 3f
        val path = Path().apply {
            moveTo(cx - w0 / 2, y0); lineTo(cx + w0 / 2, y0); lineTo(cx + w1 / 2, y1); lineTo(cx - w1 / 2, y1); close()
        }
        val focused = i == hi
        drawPath(path, if (focused) accent else faint.copy(alpha = 0.14f))
        drawPath(path, if (focused) ink else faint, style = stroke)
    }
}

private fun DrawScope.loop(n: Int, hi: Int, accent: Color, ink: Color, faint: Color, stroke: Stroke) {
    val c = Offset(size.width / 2, size.height / 2)
    val rad = size.height * 0.36f
    drawCircle(faint, radius = rad, center = c, style = stroke)
    val r = size.height * 0.1f
    for (i in 0 until n) {
        val a = -PI / 2 + 2 * PI * i / n
        val p = Offset(c.x + rad * cos(a).toFloat(), c.y + rad * sin(a).toFloat())
        node(p, r, i == hi, accent, ink, faint, stroke)
    }
    val a = -PI / 2 + 2 * PI * 0.5 / n
    val tip = Offset(c.x + rad * cos(a).toFloat(), c.y + rad * sin(a).toFloat())
    val dir = Offset(-sin(a).toFloat(), cos(a).toFloat())
    arrowHead(tip, dir, ink, 16f)
}
