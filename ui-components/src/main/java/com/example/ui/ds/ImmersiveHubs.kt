package com.example.ui.ds

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Immersive hubs (4 Dec 2026, redesign worker 2; UNCOMPILED). One signature vector scene per screen
 * group for Werkzeuge, Coach, Üben, Wortschatz, Grammatik, Sprechen and the Lane H tools.
 * Builds on Immersive.kt (ImmersiveBackdrop, SkillAccent, pressScale, GlassChip). No images, no
 * mascot, no gold, amber, ember or orange. Scenes animate slowly (one shared 0..1 clock).
 */
object HubAccent {
    /** Coach: calm indigo, guidance. */
    val Coach = SkillAccent(Color(0xFF1F2F9E), Color(0xFF4F6BFF), Color(0xFFAFC0FF))
    /** Üben: steel teal, focus. */
    val Ueben = SkillAccent(Color(0xFF0A5A66), Color(0xFF14A3B8), Color(0xFF8FE6F2))
    /** Wortschatz: green, growth. */
    val Wortschatz = SkillAccent.Lesen
    /** Grammatik: violet, structure. */
    val Grammatik = SkillAccent.Schreiben
    /** Sprechen: rose, voice. */
    val Sprechen = SkillAccent.Sprechen
    /** Werkzeuge: slate blue, instruments. */
    val Werkzeuge = SkillAccent(Color(0xFF243B6B), Color(0xFF4A78D6), Color(0xFFB3CCFF))
    /** Fehler-Journal: crimson-rose, patterns. */
    val Journal = SkillAccent(Color(0xFF7A1D44), Color(0xFFD0406F), Color(0xFFF7A8C4))
}

enum class HubSceneKind { Coach, Ueben, Wortschatz, Grammatik, Sprechen, Werkzeuge, Journal, Ladder, Forecast, Brief, Diktat, Progress, Roadmap }

/** 0..1 repeating clock, [seconds] per loop. */
@Composable
private fun rememberHubClock(seconds: Int = 7): Float {
    val t = rememberInfiniteTransition(label = "hubclock")
    val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(seconds * 1000, easing = LinearEasing), RepeatMode.Restart), label = "hubclock_v")
    return v
}

private fun tri(p: Float): Float = 1f - abs(2f * (p - kotlin.math.floor(p)) - 1f)   // 0..1..0 triangle wave

/** The scene for [kind], drawn on a canvas of any size. Put it right-aligned behind the title. */
@Composable
fun HubScene(kind: HubSceneKind, accent: SkillAccent, modifier: Modifier = Modifier) {
    val clock = rememberHubClock()
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val u = minOf(w, h)
        drawCircle(Brush.radialGradient(listOf(accent.bright.copy(alpha = 0.50f), Color.Transparent), center = c, radius = u * 0.8f), radius = u * 0.8f, center = c)
        drawCircle(Color.White.copy(alpha = 0.07f), radius = u * 0.44f, center = c)
        when (kind) {
            HubSceneKind.Coach -> coachScene(accent, clock, w, h)
            HubSceneKind.Ueben -> uebenScene(accent, clock, c, u)
            HubSceneKind.Wortschatz -> wortschatzScene(accent, clock, c, u)
            HubSceneKind.Grammatik -> grammatikScene(accent, clock, c, u)
            HubSceneKind.Sprechen -> sprechenScene(accent, clock, c, u)
            HubSceneKind.Werkzeuge -> werkzeugeScene(accent, clock, c, u)
            HubSceneKind.Journal -> journalScene(accent, clock, c, u)
            HubSceneKind.Ladder -> ladderScene(accent, clock, c, u)
            HubSceneKind.Forecast -> forecastScene(accent, clock, w, h)
            HubSceneKind.Brief -> briefScene(accent, clock, c, u)
            HubSceneKind.Diktat -> diktatScene(accent, clock, c, u)
            HubSceneKind.Progress -> progressScene(accent, clock, c, u)
            HubSceneKind.Roadmap -> roadmapScene(accent, clock, w, h)
        }
    }
}

private val Soft = Color.White.copy(alpha = 0.55f)

/** Coach: a winding path with three waypoints; a light travels it and the last stop pulses as a four-point star. */
private fun DrawScope.coachScene(a: SkillAccent, p: Float, w: Float, h: Float) {
    val path = Path().apply {
        moveTo(w * 0.08f, h * 0.84f)
        cubicTo(w * 0.40f, h * 0.90f, w * 0.20f, h * 0.52f, w * 0.52f, h * 0.55f)
        cubicTo(w * 0.80f, h * 0.58f, w * 0.60f, h * 0.24f, w * 0.88f, h * 0.20f)
    }
    drawPath(path, Soft, style = Stroke(h * 0.022f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(h * 0.05f, h * 0.045f), p * h * 0.19f)))
    val stops = listOf(Offset(w * 0.08f, h * 0.84f), Offset(w * 0.52f, h * 0.55f))
    stops.forEach { s -> drawCircle(Color.White, h * 0.032f, s); drawCircle(a.deep, h * 0.014f, s) }
    val e = Offset(w * 0.88f, h * 0.20f)
    val pulse = 0.85f + 0.25f * tri(p * 2f)
    drawCircle(Brush.radialGradient(listOf(a.glow.copy(alpha = 0.7f), Color.Transparent), center = e, radius = h * 0.26f * pulse), radius = h * 0.26f * pulse, center = e)
    val r = h * 0.12f * pulse; val k = r * 0.22f
    val star = Path().apply {
        moveTo(e.x, e.y - r); lineTo(e.x + k, e.y - k); lineTo(e.x + r, e.y); lineTo(e.x + k, e.y + k)
        lineTo(e.x, e.y + r); lineTo(e.x - k, e.y + k); lineTo(e.x - r, e.y); lineTo(e.x - k, e.y - k); close()
    }
    drawPath(star, Color.White)
    val pm = android.graphics.PathMeasure(path.asAndroidPath(), false)
    val pos = FloatArray(2)
    if (pm.getPosTan(pm.length * p, pos, null)) drawCircle(a.glow, h * 0.028f, Offset(pos[0], pos[1]))
}

/** Üben: a target; the rings breathe and a dart sits in the middle. Three rising bars beside it. */
private fun DrawScope.uebenScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val breathe = 1f + 0.03f * sin(p * 2f * PI.toFloat())
    for (i in 0..3) drawCircle(if (i % 2 == 0) Color.White.copy(alpha = 0.92f) else a.deep.copy(alpha = 0.85f), u * (0.34f - i * 0.075f) * breathe, c)
    drawCircle(a.glow, u * 0.04f, c)
    rotate(-38f, c) {
        drawRoundRect(Color.White, Offset(c.x, c.y - u * 0.012f), Size(u * 0.42f, u * 0.024f), CornerRadius(u * 0.012f))
        drawRoundRect(a.glow, Offset(c.x + u * 0.34f, c.y - u * 0.05f), Size(u * 0.08f, u * 0.10f), CornerRadius(u * 0.02f))
    }
    for (i in 0..2) {
        val bh = u * (0.10f + 0.07f * i + 0.03f * tri(p + i * 0.2f))
        drawRoundRect(Color.White.copy(alpha = 0.35f + 0.15f * i), Offset(c.x - u * 0.62f + i * u * 0.075f, c.y + u * 0.30f - bh), Size(u * 0.05f, bh), CornerRadius(u * 0.02f))
    }
}

/** Wortschatz: a fan of three word cards with drifting word chips around it. */
private fun DrawScope.wortschatzScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val cw = u * 0.40f; val ch = u * 0.54f
    listOf(-16f to 0.55f, 0f to 0.75f, 14f to 1f).forEach { (deg, alpha) ->
        rotate(deg, Offset(c.x, c.y + ch * 0.4f)) {
            drawRoundRect(Color.White.copy(alpha = alpha), Offset(c.x - cw / 2, c.y - ch / 2), Size(cw, ch), CornerRadius(u * 0.05f))
        }
    }
    rotate(14f, Offset(c.x, c.y + ch * 0.4f)) {
        drawRoundRect(a.deep, Offset(c.x - cw * 0.34f, c.y - ch * 0.30f), Size(cw * 0.5f, u * 0.05f), CornerRadius(u * 0.02f))
        for (i in 0..2) drawRoundRect(a.deep.copy(alpha = 0.28f), Offset(c.x - cw * 0.34f, c.y - ch * 0.08f + i * u * 0.075f), Size(cw * (0.68f - i * 0.12f), u * 0.022f), CornerRadius(u * 0.01f))
    }
    for (i in 0..4) {
        val ang = (p + i / 5f) * 2f * PI.toFloat()
        val o = Offset(c.x + cos(ang) * u * 0.46f, c.y + sin(ang) * u * 0.30f)
        drawRoundRect(if (i % 2 == 0) a.glow else Color.White.copy(alpha = 0.7f), Offset(o.x - u * 0.06f, o.y - u * 0.03f), Size(u * (0.09f + 0.02f * (i % 3)), u * 0.055f), CornerRadius(u * 0.027f))
    }
}

/** Grammatik: a sentence built from blocks. The verb block slides into second position (V2). */
private fun DrawScope.grammatikScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val bh = u * 0.15f; val gap = u * 0.04f
    val widths = listOf(0.26f, 0.20f, 0.30f)
    val ease = tri(p * 1f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
    val y1 = c.y - u * 0.18f
    var x = c.x - u * 0.42f
    val slots = widths.map { val s = x; x += u * it + gap; s }
    // top row: Subjekt, Objekt, Verb at the end (ghost); bottom row: Subjekt, Verb, Objekt
    drawRoundRect(Color.White, Offset(slots[0], y1), Size(u * widths[0], bh), CornerRadius(bh / 2))
    drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(slots[1], y1), Size(u * widths[1], bh), CornerRadius(bh / 2))
    drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(slots[2], y1), Size(u * widths[2], bh), CornerRadius(bh / 2), style = Stroke(u * 0.012f))
    val y2 = c.y + u * 0.14f
    val verbX = slots[2] + (slots[1] - slots[2]) * ease
    drawRoundRect(Color.White, Offset(slots[0], y2), Size(u * widths[0], bh), CornerRadius(bh / 2))
    drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(slots[1] + (u * (widths[2] - widths[1]) + gap) * ease, y2), Size(u * widths[1], bh), CornerRadius(bh / 2))
    drawRoundRect(Brush.horizontalGradient(listOf(a.glow, Color.White)), Offset(verbX, y2), Size(u * widths[2] * 0.78f, bh), CornerRadius(bh / 2))
    drawArc(Soft, 200f, 140f, false, Offset(slots[0] + u * 0.10f, y1 + bh), Size(u * 0.5f, u * 0.28f), style = Stroke(u * 0.012f, cap = StrokeCap.Round))
}

/** Sprechen: a breathing voice orb ringed by a live waveform. */
private fun DrawScope.sprechenScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val breathe = 1f + 0.06f * sin(p * 2f * PI.toFloat())
    drawCircle(Brush.radialGradient(listOf(Color.White, a.glow, a.bright), center = Offset(c.x - u * 0.06f, c.y - u * 0.08f), radius = u * 0.26f * breathe), radius = u * 0.22f * breathe, center = c)
    val n = 36
    for (i in 0 until n) {
        val ang = i / n.toFloat() * 2f * PI.toFloat()
        val amp = 0.03f + 0.075f * abs(sin(ang * 3f + p * 2f * PI.toFloat()))
        val r0 = u * 0.30f
        drawLine(Color.White.copy(alpha = 0.75f), Offset(c.x + cos(ang) * r0, c.y + sin(ang) * r0), Offset(c.x + cos(ang) * (r0 + u * amp), c.y + sin(ang) * (r0 + u * amp)), strokeWidth = u * 0.016f, cap = StrokeCap.Round)
    }
}

/** Werkzeuge: a small instrument board of tiles; one tile lifts in turn. */
private fun DrawScope.werkzeugeScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val t = u * 0.22f; val g = u * 0.045f
    val lit = ((p * 6f).toInt()) % 6
    for (i in 0 until 6) {
        val col = i % 3; val row = i / 3
        val lift = if (i == lit) -u * 0.02f * tri(p * 6f) else 0f
        val o = Offset(c.x - (t * 1.5f + g) + col * (t + g), c.y - (t + g / 2) + row * (t + g) + lift)
        drawRoundRect(if (i == lit) Color.White else Color.White.copy(alpha = 0.20f + 0.08f * ((col + row) % 3)), o, Size(t, t), CornerRadius(u * 0.06f))
        drawCircle(if (i == lit) a.deep else Color.White.copy(alpha = 0.7f), t * 0.16f, Offset(o.x + t / 2, o.y + t / 2))
    }
}

/** Fehler-Journal: scattered dots that gather into a ring around the recurring ones. */
private fun DrawScope.journalScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val rnd = java.util.Random(5L)
    for (i in 0 until 26) {
        val x = c.x + (rnd.nextFloat() - 0.5f) * u * 0.95f
        val y = c.y + (rnd.nextFloat() - 0.5f) * u * 0.80f
        drawCircle(Color.White.copy(alpha = 0.35f), u * (0.012f + 0.01f * rnd.nextFloat()), Offset(x, y))
    }
    val ring = 0.9f + 0.1f * tri(p * 2f)
    for (i in 0..2) {
        val o = Offset(c.x - u * 0.12f + i * u * 0.12f, c.y + (if (i == 1) -u * 0.08f else u * 0.05f))
        drawCircle(Color.White, u * 0.035f, o)
        drawCircle(a.glow.copy(alpha = 0.8f), u * 0.075f * ring, o, style = Stroke(u * 0.012f))
    }
}

/** Register-Leiter: three rising steps, informal to formal. A marker climbs them. */
private fun DrawScope.ladderScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val sw = u * 0.2f
    for (i in 0..2) {
        val h = u * (0.20f + 0.16f * i)
        drawRoundRect(Color.White.copy(alpha = 0.45f + 0.25f * i), Offset(c.x - u * 0.32f + i * (sw + u * 0.03f), c.y + u * 0.30f - h), Size(sw, h), CornerRadius(u * 0.035f))
    }
    val step = (p * 3f).toInt().coerceIn(0, 2)
    val h = u * (0.20f + 0.16f * step)
    drawCircle(a.glow, u * 0.04f, Offset(c.x - u * 0.32f + step * (sw + u * 0.03f) + sw / 2, c.y + u * 0.30f - h - u * 0.06f))
}

/** Wiederhol-Prognose: a forgetting curve that drops and is lifted by each review. */
private fun DrawScope.forecastScene(a: SkillAccent, p: Float, w: Float, h: Float) {
    val path = Path().apply {
        moveTo(w * 0.08f, h * 0.20f)
        for (k in 0..2) {
            val x0 = w * (0.08f + k * 0.28f)
            cubicTo(x0 + w * 0.08f, h * (0.62f - k * 0.10f), x0 + w * 0.16f, h * (0.68f - k * 0.10f), x0 + w * 0.26f, h * (0.74f - k * 0.10f))
            lineTo(x0 + w * 0.28f, h * (0.30f - k * 0.08f))
        }
    }
    drawPath(path, Color.White, style = Stroke(h * 0.025f, cap = StrokeCap.Round))
    for (k in 1..3) drawCircle(a.glow.copy(alpha = if (p * 3f >= k - 0.5f) 1f else 0.35f), h * 0.034f, Offset(w * (0.08f + k * 0.28f) + w * 0.0f, h * (0.30f - (k - 1) * 0.08f)))
}

/** Wochenbrief: a letter with a sparkline rising across it. */
private fun DrawScope.briefScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val pw = u * 0.62f; val ph = u * 0.74f
    rotate(-6f, c) {
        drawRoundRect(Color.White, Offset(c.x - pw / 2, c.y - ph / 2), Size(pw, ph), CornerRadius(u * 0.05f))
        drawRoundRect(a.deep.copy(alpha = 0.85f), Offset(c.x - pw * 0.38f, c.y - ph * 0.38f), Size(pw * 0.34f, u * 0.04f), CornerRadius(u * 0.02f))
        for (i in 0..1) drawRoundRect(a.deep.copy(alpha = 0.25f), Offset(c.x - pw * 0.38f, c.y - ph * 0.26f + i * u * 0.06f), Size(pw * (0.74f - i * 0.2f), u * 0.02f), CornerRadius(u * 0.01f))
        val line = Path().apply {
            moveTo(c.x - pw * 0.38f, c.y + ph * 0.36f)
            lineTo(c.x - pw * 0.15f, c.y + ph * 0.16f); lineTo(c.x + pw * 0.02f, c.y + ph * 0.26f)
            lineTo(c.x + pw * 0.2f, c.y + ph * 0.02f); lineTo(c.x + pw * 0.38f, c.y - ph * 0.08f)
        }
        drawPath(line, a.bright, style = Stroke(u * 0.022f, cap = StrokeCap.Round))
        drawCircle(a.glow, u * 0.03f * (0.9f + 0.3f * tri(p * 2f)), Offset(c.x + pw * 0.38f, c.y - ph * 0.08f))
    }
}

/** Diktat: sound bars on the left resolve into lines of text on the right. */
private fun DrawScope.diktatScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    for (i in 0..8) {
        val bh = u * (0.08f + 0.20f * tri(p + i * 0.11f))
        drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(c.x - u * 0.46f + i * u * 0.045f, c.y - bh / 2), Size(u * 0.026f, bh), CornerRadius(u * 0.013f))
    }
    val shown = (p * 4f).coerceAtMost(3f)
    for (i in 0..2) {
        val frac = (shown - i + 1f).coerceIn(0f, 1f)
        drawRoundRect(a.glow, Offset(c.x + u * 0.04f, c.y - u * 0.16f + i * u * 0.12f), Size(u * 0.40f * frac * (1f - 0.18f * i), u * 0.03f), CornerRadius(u * 0.015f))
    }
}

/** Fortschritt: a score ring that fills, with rising columns beside it. */
private fun DrawScope.progressScene(a: SkillAccent, p: Float, c: Offset, u: Float) {
    val r = u * 0.26f; val ringC = Offset(c.x + u * 0.12f, c.y - u * 0.04f)
    drawCircle(Color.White.copy(alpha = 0.16f), r, ringC, style = Stroke(u * 0.07f))
    val sweep = 360f * (0.55f + 0.30f * tri(p))
    drawArc(Brush.sweepGradient(listOf(a.glow, Color.White, a.glow), ringC), -90f, sweep, false, Offset(ringC.x - r, ringC.y - r), Size(r * 2, r * 2), style = Stroke(u * 0.07f, cap = StrokeCap.Round))
    for (i in 0..3) {
        val bh = u * (0.12f + 0.09f * i)
        drawRoundRect(Color.White.copy(alpha = 0.30f + 0.15f * i), Offset(c.x - u * 0.62f + i * u * 0.07f, c.y + u * 0.30f - bh), Size(u * 0.045f, bh), CornerRadius(u * 0.02f))
    }
}

/** Roadmap: a road climbing through four chapter nodes to a summit marker; the current node pulses. */
private fun DrawScope.roadmapScene(a: SkillAccent, p: Float, w: Float, h: Float) {
    val pts = listOf(Offset(w * 0.12f, h * 0.86f), Offset(w * 0.42f, h * 0.66f), Offset(w * 0.30f, h * 0.42f), Offset(w * 0.70f, h * 0.30f), Offset(w * 0.86f, h * 0.10f))
    val road = Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until pts.size) quadraticBezierTo((pts[i - 1].x + pts[i].x) / 2f + (if (i % 2 == 0) -w * 0.12f else w * 0.12f), (pts[i - 1].y + pts[i].y) / 2f, pts[i].x, pts[i].y) }
    drawPath(road, Color.White.copy(alpha = 0.22f), style = Stroke(h * 0.07f, cap = StrokeCap.Round))
    drawPath(road, Soft, style = Stroke(h * 0.012f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(h * 0.04f, h * 0.04f))))
    pts.forEachIndexed { i, o ->
        val cur = i == 2
        if (cur) drawCircle(a.glow.copy(alpha = 0.55f), h * (0.07f + 0.03f * tri(p * 2f)), o)
        drawCircle(if (i <= 2) Color.White else Color.White.copy(alpha = 0.45f), h * 0.034f, o)
    }
    val t = pts.last()
    val flag = Path().apply { moveTo(t.x, t.y - h * 0.02f); lineTo(t.x, t.y - h * 0.16f); lineTo(t.x + h * 0.11f, t.y - h * 0.12f); lineTo(t.x, t.y - h * 0.08f) }
    drawPath(flag, a.glow)
}

/**
 * Hub frame: full-bleed skill backdrop behind a scrolling, width-capped column. Replaces DsScreen /
 * DaylightProfilePage on hub screens. [content] is a ColumnScope, same as those.
 */
@Composable
fun ImmersiveHubFrame(
    accent: SkillAccent,
    modifier: Modifier = Modifier,
    decor: HeroDecor = HeroDecor.Dots,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        HubBackdrop(accent)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()) {
            Column(
                Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 22.dp).padding(top = 12.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                content = content,
            )
        }
    }
}

/**
 * Hub header: glass back button, the scene on the right half, kicker chip, big serif title and a
 * one-line subtitle on the left, with a scrim so white text always has at least 4.5:1.
 */
@Composable
fun ImmersiveHubHeader(
    kicker: String,
    title: String,
    scene: HubSceneKind,
    accent: SkillAccent,
    onBack: () -> Unit,
    backTag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    height: Int = 280,
    showScene: Boolean = true,
) {
    // The scene lives in its own band above the text and never sits under a headline.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.fillMaxWidth().height(if (!showScene) 48.dp else if (height >= 260) 170.dp else 140.dp)) {
            if (showScene) {
                HubScene(scene, accent, Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.62f))
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF0B1020).copy(alpha = 0.55f)).pressScale(onBack).testTag(backTag),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        GlassChip(kicker.uppercase())
        Text(
            title,
            style = daylightSerif(40.sp).copy(fontWeight = FontWeight.Black, lineHeight = 44.sp),
            color = Color.White,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(subtitle, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 16.sp, lineHeight = 22.sp), color = Color.White.copy(alpha = 0.92f), maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Full-bleed skill backdrop without the fixed bottom decor (decor showed through between scrolling panels). */
@Composable
private fun HubBackdrop(accent: SkillAccent, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().background(Immersive.Base)) {
        drawRect(Brush.verticalGradient(listOf(accent.deep.copy(alpha = 0.95f), Immersive.Base), startY = 0f, endY = size.height * 0.85f))
        val c1 = Offset(size.width * 0.85f, size.height * 0.10f)
        drawCircle(Brush.radialGradient(listOf(accent.bright.copy(alpha = 0.50f), Color.Transparent), center = c1, radius = size.width * 0.9f), radius = size.width * 0.9f, center = c1)
    }
}
