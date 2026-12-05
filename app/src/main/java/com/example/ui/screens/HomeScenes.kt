package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.ds.SkillAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signature vector scenes for Heute, Welcome, Studio, Entdecken, Bibliothek, Profil
 * (4 Dec 2026, Instinct, redesign worker 3). UNCOMPILED. Pure Canvas, no images, no people,
 * no mascot. Colours come from SkillAccent (teal, violet, green, rose) on the night base; no
 * gold, amber or orange. Every scene is decoration only: callers put text on top and keep a
 * dark scrim under it, so text contrast does not depend on the scene.
 * [phase] 0..1 loops; pass the value from [rememberScenePhase], or a constant for stills.
 */
private val skillOrder = listOf(SkillAccent.Lesen, SkillAccent.Hoeren, SkillAccent.Sprechen, SkillAccent.Schreiben)

/** Slow looping 0..1 clock for scene motion. 24 s default, so motion stays calm. */
@Composable
fun rememberScenePhase(seconds: Int = 24): Float {
    val t = rememberInfiniteTransition(label = "scene")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(seconds * 1000, easing = LinearEasing), RepeatMode.Restart), label = "phase")
    return p
}

/**
 * Heute / Welcome: first light over a horizon. A wide arc carries four light nodes (one per
 * skill). Nodes up to [litSteps] glow; the next one breathes. Soft sound rings widen from the sun.
 */
@Composable
fun DawnArcScene(modifier: Modifier = Modifier, litSteps: Int = 1, backdrop: Boolean = true, showSun: Boolean = true, phase: Float = rememberScenePhase()) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sun = Offset(w * 0.5f, h * 0.78f)
        val base = Color(0xFF080B18)
        if (backdrop) drawRect(Brush.verticalGradient(0f to Color(0xFF171238), 0.55f to base, 1f to base))
        // horizon glow in violet and teal, no warm hues
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF8B5CF6).copy(alpha = 0.55f), Color(0xFF1AA6C4).copy(alpha = 0.18f), Color.Transparent), center = sun, radius = w * 0.95f),
            radius = w * 0.95f, center = sun
        )
        // sound rings, each offset in phase, fading as they grow
        for (i in 0 until 4) {
            val f = (phase + i * 0.25f) % 1f
            drawCircle(Color.White.copy(alpha = 0.16f * (1f - f)), radius = w * (0.12f + 0.62f * f), center = sun, style = Stroke(1.5f * density))
        }
        // arc with four nodes
        val rx = w * 0.40f; val ry = h * 0.50f
        val arcTop = Offset(sun.x - rx, sun.y - ry)
        drawArc(Color.White.copy(alpha = 0.22f), 180f, 180f, false, arcTop, Size(rx * 2, ry * 2), style = Stroke(2f * density, cap = StrokeCap.Round))
        for (i in 0 until 4) {
            val a = PI * (1.0 - (i + 0.5) / 4.0)
            val p = Offset(sun.x + (rx * cos(a)).toFloat(), sun.y - (ry * sin(a)).toFloat())
            val acc = skillOrder[i]
            val lit = i < litSteps
            val current = i == litSteps - 1
            val pulse = if (current) 1f + 0.18f * sin(phase * 2f * PI.toFloat() * 3f) else 1f
            if (lit) drawCircle(Brush.radialGradient(listOf(acc.glow.copy(alpha = 0.55f), Color.Transparent), center = p, radius = 30f * density * pulse), radius = 30f * density * pulse, center = p)
            drawCircle(if (lit) acc.glow else Color.White.copy(alpha = 0.25f), radius = (if (lit) 7f else 5f) * density * pulse, center = p)
        }
        // sun disc, half set into the horizon (hidden on compact screens, where text sits there)
        if (showSun) {
            drawCircle(Brush.linearGradient(listOf(Color.White, Color(0xFFC4B5FD)), start = Offset(sun.x, sun.y - w * 0.07f), end = Offset(sun.x, sun.y + w * 0.07f)), radius = w * 0.07f, center = sun)
        }
        if (!backdrop) return@Canvas
        // two ridge layers in front of the sun
        val ridgeA = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, h); lineTo(0f, h * 0.88f)
            cubicTo(w * 0.2f, h * 0.82f, w * 0.35f, h * 0.90f, w * 0.55f, h * 0.85f)
            cubicTo(w * 0.75f, h * 0.80f, w * 0.9f, h * 0.88f, w, h * 0.84f)
            lineTo(w, h); close()
        }
        drawPath(ridgeA, Color(0xFF151A33))
        val ridgeB = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, h); lineTo(0f, h * 0.95f)
            cubicTo(w * 0.25f, h * 0.91f, w * 0.5f, h * 0.97f, w * 0.7f, h * 0.93f)
            cubicTo(w * 0.85f, h * 0.91f, w * 0.95f, h * 0.95f, w, h * 0.94f)
            lineTo(w, h); close()
        }
        drawPath(ridgeB, Color(0xFF0B1020))
    }
}

/**
 * Studio: four skill orbs on one orbit round a quiet centre. Each orb carries its skill glyph
 * (headphones arc, pen, page, bubble) drawn small; the orbit turns slowly.
 */
@Composable
fun StudioOrbitScene(modifier: Modifier = Modifier, backdrop: Boolean = true, phase: Float = rememberScenePhase(48)) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        val r = minOf(w, h) * 0.34f
        if (backdrop) drawRect(Brush.verticalGradient(listOf(Color(0xFF171238), Color(0xFF080B18))))
        drawCircle(Color.White.copy(alpha = 0.10f), r, c, style = Stroke(1.5f * density))
        drawCircle(Color.White.copy(alpha = 0.06f), r * 0.62f, c, style = Stroke(1.5f * density))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8B5CF6).copy(alpha = 0.45f), Color.Transparent), center = c, radius = r * 0.7f), r * 0.7f, c)
        for (i in 0 until 4) {
            val a = (phase + i / 4f) * 2f * PI.toFloat() - PI.toFloat() / 2f
            val p = Offset(c.x + r * cos(a), c.y + r * sin(a))
            val acc = skillOrder[i]
            val d = minOf(w, h) * 0.085f
            drawCircle(Brush.radialGradient(listOf(acc.bright.copy(alpha = 0.5f), Color.Transparent), center = p, radius = d * 2.2f), d * 2.2f, p)
            drawCircle(Brush.linearGradient(listOf(acc.glow, acc.bright), start = Offset(p.x, p.y - d), end = Offset(p.x, p.y + d)), d, p)
            val ink = acc.deep
            when (i) {
                0 -> { // Lesen: open page
                    // Two angled pages meeting at a spine, so the glyph reads as a book, not a pause icon.
                    val left = androidx.compose.ui.graphics.Path().apply {
                        moveTo(p.x - d * 0.64f, p.y - d * 0.30f); lineTo(p.x - d * 0.04f, p.y - d * 0.46f)
                        lineTo(p.x - d * 0.04f, p.y + d * 0.50f); lineTo(p.x - d * 0.64f, p.y + d * 0.34f); close()
                    }
                    val right = androidx.compose.ui.graphics.Path().apply {
                        moveTo(p.x + d * 0.64f, p.y - d * 0.30f); lineTo(p.x + d * 0.04f, p.y - d * 0.46f)
                        lineTo(p.x + d * 0.04f, p.y + d * 0.50f); lineTo(p.x + d * 0.64f, p.y + d * 0.34f); close()
                    }
                    drawPath(left, ink)
                    drawPath(right, ink)
                }
                1 -> { // Hören: headphone band
                    drawArc(ink, 180f, 180f, false, Offset(p.x - d * 0.55f, p.y - d * 0.6f), Size(d * 1.1f, d * 1.1f), style = Stroke(d * 0.16f, cap = StrokeCap.Round))
                    drawRoundRect(ink, Offset(p.x - d * 0.68f, p.y - d * 0.05f), Size(d * 0.3f, d * 0.5f), CornerRadius(d * 0.12f))
                    drawRoundRect(ink, Offset(p.x + d * 0.38f, p.y - d * 0.05f), Size(d * 0.3f, d * 0.5f), CornerRadius(d * 0.12f))
                }
                2 -> { // Sprechen: bubble
                    drawRoundRect(ink, Offset(p.x - d * 0.6f, p.y - d * 0.45f), Size(d * 1.2f, d * 0.8f), CornerRadius(d * 0.4f))
                    drawCircle(ink, d * 0.14f, Offset(p.x - d * 0.3f, p.y + d * 0.5f))
                }
                else -> rotate(40f, p) { // Schreiben: pen
                    drawRoundRect(ink, Offset(p.x - d * 0.09f, p.y - d * 0.6f), Size(d * 0.18f, d * 1.2f), CornerRadius(d * 0.09f))
                }
            }
        }
    }
}

/**
 * Entdecken: a constellation of source nodes joined by thin lines, drifting slowly.
 * Reads as "a wider world of sources" without any photo.
 */
@Composable
fun ConstellationScene(modifier: Modifier = Modifier, backdrop: Boolean = true, phase: Float = rememberScenePhase(40)) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        if (backdrop) drawRect(Brush.verticalGradient(listOf(Color(0xFF0A0D24), Color(0xFF080B18))))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF1AA6C4).copy(alpha = 0.35f), Color.Transparent), center = Offset(w * 0.85f, h * 0.2f), radius = w * 0.7f), w * 0.7f, Offset(w * 0.85f, h * 0.2f))
        val rnd = java.util.Random(7L)
        val pts = List(14) { i ->
            val bx = rnd.nextFloat(); val by = rnd.nextFloat()
            val a = phase * 2f * PI.toFloat() + i
            Offset(w * (0.05f + 0.9f * bx) + 5f * density * sin(a), h * (0.1f + 0.8f * by) + 5f * density * cos(a))
        }
        for (i in pts.indices) for (j in i + 1 until pts.size) {
            val d = (pts[i] - pts[j]).getDistance()
            if (d < w * 0.30f) drawLine(Color.White.copy(alpha = 0.14f * (1f - d / (w * 0.30f))), pts[i], pts[j], strokeWidth = 1f * density)
        }
        pts.forEachIndexed { i, p ->
            val acc = skillOrder[i % 4]
            drawCircle(acc.glow.copy(alpha = 0.25f), 9f * density, p)
            drawCircle(acc.glow, (2.5f + (i % 3)) * density, p)
        }
    }
}

/** Bibliothek: a shelf of book spines in the four skill hues, one leaning, over a soft glow. */
@Composable
fun ShelfScene(modifier: Modifier = Modifier, backdrop: Boolean = true) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        if (backdrop) drawRect(Brush.verticalGradient(listOf(Color(0xFF151A33), Color(0xFF080B18))))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF19B58A).copy(alpha = 0.28f), Color.Transparent), center = Offset(w * 0.2f, h * 0.3f), radius = w * 0.6f), w * 0.6f, Offset(w * 0.2f, h * 0.3f))
        val shelfY = h * 0.86f
        val rnd = java.util.Random(3L)
        var x = w * 0.08f
        var i = 0
        while (x < w * 0.92f) {
            val bw = (14 + rnd.nextInt(14)) * density
            val bh = h * (0.35f + 0.35f * rnd.nextFloat())
            val acc = skillOrder[i % 4]
            val lean = if (i == 5) -12f else 0f
            rotate(lean, Offset(x + bw, shelfY)) {
                drawRoundRect(Brush.verticalGradient(listOf(acc.bright, acc.deep), startY = shelfY - bh, endY = shelfY), Offset(x, shelfY - bh), Size(bw, bh), CornerRadius(3f * density))
                drawRect(Color.White.copy(alpha = 0.28f), Offset(x + bw * 0.2f, shelfY - bh * 0.8f), Size(bw * 0.6f, 2f * density))
                drawRect(Color.White.copy(alpha = 0.18f), Offset(x + bw * 0.2f, shelfY - bh * 0.7f), Size(bw * 0.6f, 2f * density))
            }
            x += bw + 3f * density + (if (i == 5) 10f * density else 0f)
            i++
        }
        drawRect(Color.White.copy(alpha = 0.18f), Offset(w * 0.04f, shelfY), Size(w * 0.92f, 3f * density))
    }
}

/**
 * Profil: four nested rings, one per skill. [fractions] are 0..1 (Lesen, Hören, Sprechen,
 * Schreiben), drawn as real progress, so only pass real values; pass zeros for an empty state.
 */
@Composable
fun SkillRingsScene(fractions: List<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val maxR = minOf(size.width, size.height) * 0.46f
        val sw = maxR * 0.11f
        for (i in 0 until 4) {
            val r = maxR - i * sw * 1.55f
            val acc = skillOrder[i]
            val f = fractions.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            drawCircle(Color.White.copy(alpha = 0.10f), r, c, style = Stroke(sw))
            if (f > 0f) drawArc(
                Brush.sweepGradient(listOf(acc.bright, acc.glow, acc.bright), center = c), -90f, 360f * f, false,
                Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Profil header: a halo of three slow-turning dashed rings with a soft violet and teal glow at
 * the right edge, so the header reads as "you" without a face or a mascot. Transparent, sits
 * over the header photo.
 */
@Composable
fun HaloScene(modifier: Modifier = Modifier, phase: Float = rememberScenePhase(60)) {
    Canvas(modifier) {
        val c = Offset(size.width * 0.88f, size.height * 0.5f)
        val base = minOf(size.width, size.height * 2.2f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8B5CF6).copy(alpha = 0.40f), Color(0xFF1AA6C4).copy(alpha = 0.12f), Color.Transparent), center = c, radius = base * 0.5f), base * 0.5f, c)
        for (i in 0 until 3) {
            val r = base * (0.14f + 0.09f * i)
            val dir = if (i % 2 == 0) 1f else -1f
            rotate(dir * phase * 360f, c) {
                drawCircle(
                    Color.White.copy(alpha = 0.30f - 0.07f * i), r, c,
                    style = Stroke(1.5f * density, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f * density, 10f * density)))
                )
            }
        }
        drawCircle(Color.White.copy(alpha = 0.85f), 3.5f * density, c)
    }
}
