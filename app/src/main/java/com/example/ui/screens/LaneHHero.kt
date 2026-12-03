package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.ui.ds.PaletteB
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Drawn hero art for the Lane H tools (3 Dec 2026, Instinct). Pure Canvas line
 * work in PaletteB: no photos, no people, no text. Decorative, so it carries no
 * semantics and never takes touch.
 */
internal enum class LaneHHero { DIKTAT, JOURNAL, LADDER, FORECAST, BRIEF }

@Composable
internal fun LaneHHeroArt(hero: LaneHHero, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp)
            .clearAndSetSemantics { }
            .testTag("laneh-hero"),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
            val path = Brush.horizontalGradient(
                listOf(PaletteB.AccentBlue, PaletteB.GlowLavender),
            )
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            when (hero) {
                LaneHHero.DIKTAT -> drawWave(path)
                LaneHHero.JOURNAL -> drawStrata(path, stroke)
                LaneHHero.LADDER -> drawLadder(path, stroke)
                LaneHHero.FORECAST -> drawForecast(path, stroke)
                LaneHHero.BRIEF -> drawLines(path, stroke)
            }
        }
    }
}

private fun DrawScope.glow(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(PaletteB.GlowLavender.copy(alpha = 0.95f), PaletteB.AccentViolet.copy(alpha = 0.42f), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** Dictation: a spoken waveform. */
private fun DrawScope.drawWave(brush: Brush) {
    val bars = 28
    val gap = size.width / bars
    for (i in 0 until bars) {
        val h = (0.18f + 0.82f * abs(sin(i * 0.55f + 0.6f) * sin(i * 0.17f + 1f))) * size.height * 0.9f
        val x = gap * (i + 0.5f)
        drawLine(brush, Offset(x, (size.height - h) / 2f), Offset(x, (size.height + h) / 2f), 3.dp.toPx(), StrokeCap.Round)
    }
}

/** Fehlerjournal: layered strata that settle upward as patterns retire. */
private fun DrawScope.drawStrata(brush: Brush, stroke: Stroke) {
    for (k in 0 until 4) {
        val y = size.height * (0.25f + k * 0.18f)
        val p = Path().apply {
            moveTo(0f, y)
            var x = 0f
            while (x <= size.width) {
                lineTo(x, y + sin((x / size.width) * 2 * PI.toFloat() + k) * 10.dp.toPx())
                x += 8.dp.toPx()
            }
        }
        drawPath(p, brush, alpha = 1f - k * 0.2f, style = stroke)
    }
    glow(Offset(size.width * 0.82f, size.height * 0.25f), 26.dp.toPx())
}

/** Register-Leiter: three rungs climbing a ladder, one lit. */
private fun DrawScope.drawLadder(brush: Brush, stroke: Stroke) {
    val left = size.width * 0.32f
    val right = size.width * 0.68f
    drawLine(brush, Offset(left, size.height), Offset(left + 20.dp.toPx(), 0f), stroke.width, StrokeCap.Round)
    drawLine(brush, Offset(right, size.height), Offset(right + 20.dp.toPx(), 0f), stroke.width, StrokeCap.Round)
    for (k in 0 until 3) {
        val t = (k + 1) / 4f
        val y = size.height * (1f - t)
        drawLine(brush, Offset(left + 20.dp.toPx() * t, y), Offset(right + 20.dp.toPx() * t, y), stroke.width, StrokeCap.Round)
    }
    glow(Offset(size.width * 0.5f + 10.dp.toPx(), size.height * 0.5f), 22.dp.toPx())
}

/** Review-Prognose: a rising curve with nodes along it. */
private fun DrawScope.drawForecast(brush: Brush, stroke: Stroke) {
    val pts = (0..6).map { i ->
        val x = size.width * (0.06f + i * 0.145f)
        val y = size.height * (0.85f - 0.62f * (i / 6f) * (0.6f + 0.4f * (i / 6f)))
        Offset(x, y)
    }
    val p = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        pts.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(p, brush, style = stroke)
    pts.forEach { drawCircle(PaletteB.AccentVioletLight, 4.dp.toPx(), it) }
    glow(pts.last(), 24.dp.toPx())
}

/** Wochenbrief: the lines of a letter, the last one short. */
private fun DrawScope.drawLines(brush: Brush, stroke: Stroke) {
    // Letter motif: a glowing page with a fold, text lines and a seal dot.
    val pageW = size.width * 0.34f
    val pageH = size.height * 0.92f
    val left = (size.width - pageW) / 2f
    val top = (size.height - pageH) / 2f
    glow(Offset(size.width / 2f, size.height / 2f), size.width * 0.42f)
    drawRoundRect(
        color = PaletteB.CardSurface,
        topLeft = Offset(left, top),
        size = Size(pageW, pageH),
        cornerRadius = CornerRadius(14.dp.toPx()),
    )
    drawRoundRect(
        brush = brush,
        topLeft = Offset(left, top),
        size = Size(pageW, pageH),
        cornerRadius = CornerRadius(14.dp.toPx()),
        style = Stroke(width = 2.dp.toPx()),
    )
    val pad = pageW * 0.14f
    listOf(0.0f to 0.5f, 0.2f to 0.72f, 0.4f to 0.64f, 0.6f to 0.72f).forEachIndexed { i, (dy, w) ->
        val y = top + pageH * (0.3f + dy * 0.8f / 1.0f * 0.7f)
        drawLine(brush, Offset(left + pad, y), Offset(left + pad + (pageW - 2 * pad) * (if (i == 0) 0.45f else w + 0.2f), y), stroke.width, StrokeCap.Round)
    }
    drawCircle(PaletteB.AccentVioletLight, radius = 7.dp.toPx(), center = Offset(left + pageW - pad - 7.dp.toPx(), top + pageH * 0.14f))
}
