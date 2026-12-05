package com.example.ui.ds

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Immersive design system (4 Dec 2026, Instinct; UNCOMPILED at app level until CI). Andrew asked for a
 * bolder, premium look after the gradient-header pass was rejected: full-bleed skill backdrop with glows,
 * glass tiles, segmented progress, pressed-state scale, big type, bottom sheet for info, confetti on good
 * results. Colours may be new hues (no gold, amber, orange). No mascot, no outline buttons, no cards in cards.
 */
object Immersive {
    val Base = Color(0xFF080B18)
    val Ink = Color(0xFF0B1020)
    val Sheet = Color(0xFF151A33)
    val Good = Color(0xFF22C58B)
    val GoodDeep = Color(0xFF0E8F68)
    val Bad = Color(0xFFE5446D)
    val Glass = Color.White.copy(alpha = 0.10f)
}

/** Tap target that shrinks a little while pressed. */
fun Modifier.pressScale(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    this.graphicsLayer { scaleX = sc; scaleY = sc }.clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
}

/** Full-bleed skill backdrop: deep gradient, two big glows, soft bottom decor. Content goes inside. */
@Composable
fun ImmersiveBackdrop(accent: SkillAccent, modifier: Modifier = Modifier, decor: HeroDecor = HeroDecor.Waves, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize().background(Immersive.Base)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(accent.deep.copy(alpha = 0.95f), Immersive.Base), startY = 0f, endY = size.height * 0.85f))
            drawCircle(Brush.radialGradient(listOf(accent.bright.copy(alpha = 0.60f), Color.Transparent), center = Offset(size.width * 0.85f, size.height * 0.10f), radius = size.width * 0.9f), radius = size.width * 0.9f, center = Offset(size.width * 0.85f, size.height * 0.10f))
            drawCircle(Brush.radialGradient(listOf(accent.glow.copy(alpha = 0.22f), Color.Transparent), center = Offset(size.width * 0.05f, size.height * 0.62f), radius = size.width * 0.8f), radius = size.width * 0.8f, center = Offset(size.width * 0.05f, size.height * 0.62f))
            when (decor) {
                HeroDecor.Waves -> {
                    val n = 28; val gap = size.width / (n + 1)
                    for (i in 1..n) {
                        val h = size.height * (0.03f + 0.10f * kotlin.math.abs(kotlin.math.sin(i * 0.7f)) * (0.55f + 0.45f * kotlin.math.cos(i * 0.23f)))
                        drawRoundRect(Color.White.copy(alpha = 0.07f), Offset(gap * i, size.height * 0.93f - h), Size(gap * 0.42f, h), CornerRadius(gap * 0.2f))
                    }
                }
                HeroDecor.Pages -> {
                    for (k in 0..2) rotate(-14f + k * 9f, Offset(size.width * 0.8f, size.height * 0.88f)) {
                        drawRoundRect(Color.White.copy(alpha = 0.05f + 0.025f * k), Offset(size.width * 0.52f, size.height * 0.80f), Size(size.width * 0.42f, size.height * 0.24f), CornerRadius(24.dp.toPx()))
                    }
                }
                HeroDecor.Dots -> {
                    for (r in 0..6) for (c in 0..9) drawCircle(Color.White.copy(alpha = 0.07f), 2.5.dp.toPx(), Offset(size.width * 0.45f + c * 20.dp.toPx(), size.height * 0.86f + r * 20.dp.toPx()))
                }
            }
        }
        content()
    }
}

/** Concentric sound rings around the middle of its box. Put the play disc on top. */
@Composable
fun SoundRings(accent: SkillAccent, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        for (i in 1..5) drawCircle(accent.glow.copy(alpha = 0.34f - i * 0.055f), radius = size.minDimension * (0.22f + i * 0.085f), center = c, style = Stroke(width = (3.5f - i * 0.4f).dp.toPx()))
        drawCircle(Brush.radialGradient(listOf(accent.bright.copy(alpha = 0.5f), Color.Transparent), center = c, radius = size.minDimension * 0.5f), radius = size.minDimension * 0.5f, center = c)
    }
}

/** Big glowing play disc. */
@Composable
fun GlowDisc(icon: ImageVector, accent: SkillAccent, onClick: () -> Unit, tag: String, size: Int = 132, description: String = "Abspielen") {
    Box(
        Modifier.size(size.dp).graphicsLayer { shadowElevation = 0f }.clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color.White, accent.glow)))
            .pressScale(onClick).testTag(tag),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = description, tint = accent.deep, modifier = Modifier.size((size * 0.5f).dp)) }
}

/** Top row: glass back button, step label, glass info button, and a segmented progress bar. */
@Composable
fun ImmersiveTopBar(label: String, current: Int, total: Int, onBack: () -> Unit, tag: String, onInfo: (() -> Unit)? = null, infoTag: String? = null, accent: SkillAccent = SkillAccent.Hoeren) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(Immersive.Glass).pressScale(onBack).testTag("${tag}_back"), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(label, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f).testTag("${tag}_step"))
            if (onInfo != null) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Immersive.Glass).pressScale(onInfo).testTag(infoTag ?: "${tag}_info_btn"), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Info, contentDescription = "Info", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().testTag("${tag}_progress"), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (i in 0 until total.coerceAtLeast(1)) {
                val on by animateFloatAsState(if (i < current) 1f else 0f, label = "seg")
                Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.14f))) {
                    Box(Modifier.fillMaxWidth(on).fillMaxHeight().background(Brush.horizontalGradient(listOf(accent.glow, Color.White))))
                }
            }
        }
    }
}

enum class GlassState { Idle, Selected, Right, Wrong, Dim }

/** Big glass answer tile with a letter chip. Selected = white, right = green, wrong = rose. */
@Composable
fun GlassTile(letter: String, text: String, state: GlassState, accent: SkillAccent, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    val bg: Brush = when (state) {
        GlassState.Selected -> Brush.horizontalGradient(listOf(Color.White, Color(0xFFE8ECFF)))
        GlassState.Right -> Brush.horizontalGradient(listOf(Immersive.GoodDeep, Immersive.Good))
        GlassState.Wrong -> Brush.horizontalGradient(listOf(Immersive.Bad.copy(alpha = 0.55f), Immersive.Bad.copy(alpha = 0.35f)))
        else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.07f)))
    }
    val ink = if (state == GlassState.Selected) Immersive.Ink else Color.White
    val a = if (state == GlassState.Dim) 0.5f else 1f
    Row(
        modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(26.dp)).background(bg).pressScale(onClick)
            .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(if (state == GlassState.Selected) accent.deep else Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Text(letter.uppercase(), style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 16.sp, fontWeight = FontWeight.Bold), color = if (state == GlassState.Selected) Color.White else ink.copy(alpha = a))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, style = ExamBodyStyle, color = ink.copy(alpha = a), modifier = Modifier.weight(1f))
        when (state) {
            GlassState.Right -> Icon(Icons.Rounded.Check, contentDescription = "Richtig", tint = Color.White, modifier = Modifier.size(26.dp))
            GlassState.Wrong -> Icon(Icons.Rounded.Close, contentDescription = "Falsch", tint = Color.White, modifier = Modifier.size(26.dp))
            else -> {}
        }
    }
}

private val ExamBodyStyle = androidx.compose.ui.text.TextStyle(fontFamily = InterDaylightFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp)

/** Main action: white pill with dark text (primary) or glass pill (secondary). Disabled = dimmed, no tap. */
@Composable
fun ImmersiveButton(text: String, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier, primary: Boolean = true, accent: SkillAccent = SkillAccent.Hoeren, icon: ImageVector? = null, enabled: Boolean = true) {
    Row(
        modifier.fillMaxWidth().testTag(tag).heightIn(min = 62.dp).clip(RoundedCornerShape(31.dp))
            .background(if (primary) Brush.horizontalGradient(listOf(Color.White, Color(0xFFEAF0FF))) else Brush.horizontalGradient(listOf(Immersive.Glass, Immersive.Glass)))
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .then(if (enabled) Modifier.pressScale(onClick) else Modifier).padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, tint = if (primary) accent.deep else Color.White, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp)) }
        Text(text, style = ExamBodyStyle.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp), color = if (primary) Immersive.Ink else Color.White)
    }
}

/** Small glass chip. */
@Composable
fun GlassChip(text: String, modifier: Modifier = Modifier) {
    Text(text, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp), color = Color.White.copy(alpha = 0.92f),
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(Immersive.Glass).padding(horizontal = 14.dp, vertical = 8.dp))
}

/** Bottom sheet over a scrim. Shown while [visible]; tap the scrim or the close button to dismiss. */
@Composable
fun ImmersiveSheet(visible: Boolean, title: String, onClose: () -> Unit, tag: String, content: @Composable () -> Unit) {
    if (!visible) return
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.60f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().testTag(tag).clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                .background(Immersive.Sheet).padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 28.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.25f)))
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = daylightSerif(26.sp).copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(CircleShape).background(Immersive.Glass).pressScale(onClose).testTag("${tag}_close"), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = "Schließen", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

/** Light body line for sheets. */
@Composable
fun SheetLine(text: String, tag: String) {
    Text(text, style = ExamBodyStyle.copy(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal), color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 10.dp).testTag(tag))
}

/** Score ring with the number in the middle. */
@Composable
fun BigScore(right: Int, total: Int, accent: SkillAccent, tag: String, modifier: Modifier = Modifier, diameter: Int = 220) {
    val f by animateFloatAsState(if (total == 0) 0f else right.toFloat() / total, label = "score")
    Box(modifier.size(diameter.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter.dp)) {
            val w = 18.dp.toPx(); val tl = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
            drawArc(Color.White.copy(alpha = 0.12f), -90f, 360f, false, tl, sz, style = Stroke(w))
            if (f > 0f) drawArc(Brush.sweepGradient(listOf(accent.glow, Color.White, accent.glow)), -90f, 360f * f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$right", style = daylightSerif(88.sp).copy(fontWeight = FontWeight.Black, lineHeight = 90.sp), color = Color.White, modifier = Modifier.testTag(tag))
            Text("von $total", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 17.sp), color = Color.White.copy(alpha = 0.8f))
        }
    }
}

/** Static confetti burst in the upper part of the screen (seeded, so renders are stable). */
@Composable
fun ConfettiLayer(accent: SkillAccent, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val rnd = java.util.Random(11L)
        val cols = listOf(accent.glow, Color.White, accent.bright, Immersive.Good, Color(0xFFFF6FA5), Color(0xFF7FD6FF))
        for (i in 0 until 54) {
            val x = rnd.nextFloat() * size.width
            val y = rnd.nextFloat() * size.height * 0.55f
            val w = (6 + rnd.nextInt(8)).dp.toPx(); val h = (10 + rnd.nextInt(10)).dp.toPx()
            rotate(rnd.nextFloat() * 180f, Offset(x, y)) { drawRoundRect(cols[i % cols.size].copy(alpha = 0.85f), Offset(x, y), Size(w, h), CornerRadius(2.dp.toPx())) }
        }
    }
}

enum class SceneKind { Hoeren, Schreiben, Lesen, Sprechen, Pruefung, Kompass, Ki }

/** Custom vector scene per skill, drawn on a canvas (no images). Layered flat shapes with soft glow. */
@Composable
fun SkillScene(kind: SceneKind, accent: SkillAccent, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val c = Offset(w / 2, h / 2)
        drawCircle(Brush.radialGradient(listOf(accent.bright.copy(alpha = 0.55f), Color.Transparent), center = c, radius = h * 0.75f), radius = h * 0.75f, center = c)
        drawCircle(Color.White.copy(alpha = 0.08f), radius = h * 0.46f, center = c)
        val white = Color.White; val soft = Color.White.copy(alpha = 0.55f)
        when (kind) {
            SceneKind.Hoeren -> {
                val r = h * 0.30f
                drawArc(white, 180f, 180f, false, Offset(c.x - r, c.y - r * 1.15f), Size(r * 2, r * 2), style = Stroke(h * 0.07f, cap = StrokeCap.Round))
                drawRoundRect(white, Offset(c.x - r - h * 0.06f, c.y - r * 0.12f), Size(h * 0.15f, h * 0.30f), CornerRadius(h * 0.07f))
                drawRoundRect(white, Offset(c.x + r - h * 0.09f, c.y - r * 0.12f), Size(h * 0.15f, h * 0.30f), CornerRadius(h * 0.07f))
                for (i in 1..3) { drawArc(soft, -35f, 70f, false, Offset(c.x + r + h * 0.04f, c.y - h * 0.03f - i * h * 0.05f), Size(i * h * 0.10f, i * h * 0.10f), style = Stroke(h * 0.022f, cap = StrokeCap.Round)) }
            }
            SceneKind.Schreiben -> {
                val pw = h * 0.50f; val ph = h * 0.62f
                rotate(-8f, c) {
                    drawRoundRect(white, Offset(c.x - pw / 2, c.y - ph / 2), Size(pw, ph), CornerRadius(h * 0.05f))
                    for (i in 0..4) drawRoundRect(accent.deep.copy(alpha = 0.35f), Offset(c.x - pw * 0.36f, c.y - ph * 0.30f + i * ph * 0.14f), Size(pw * (if (i == 4) 0.4f else 0.72f), h * 0.022f), CornerRadius(h * 0.01f))
                    for (i in 0..4) drawCircle(accent.deep, h * 0.018f, Offset(c.x - pw / 2, c.y - ph * 0.36f + i * ph * 0.18f))
                }
                rotate(38f, Offset(c.x + pw * 0.45f, c.y + ph * 0.15f)) {
                    drawRoundRect(accent.glow, Offset(c.x + pw * 0.40f, c.y - ph * 0.30f), Size(h * 0.075f, h * 0.52f), CornerRadius(h * 0.035f))
                    drawRoundRect(white, Offset(c.x + pw * 0.40f, c.y + ph * 0.18f), Size(h * 0.075f, h * 0.07f), CornerRadius(h * 0.02f))
                }
            }
            SceneKind.Lesen -> {
                val bw = h * 0.46f; val bh = h * 0.56f
                val left = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - bh / 2); lineTo(c.x - bw, c.y - bh / 2 + h * 0.06f); lineTo(c.x - bw, c.y + bh / 2); lineTo(c.x, c.y + bh / 2 - h * 0.06f); close()
                }
                val right = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - bh / 2); lineTo(c.x + bw, c.y - bh / 2 + h * 0.06f); lineTo(c.x + bw, c.y + bh / 2); lineTo(c.x, c.y + bh / 2 - h * 0.06f); close()
                }
                drawPath(left, white.copy(alpha = 0.92f)); drawPath(right, white)
                for (i in 0..3) {
                    drawRoundRect(accent.deep.copy(alpha = 0.30f), Offset(c.x - bw * 0.85f, c.y - bh * 0.28f + i * bh * 0.17f), Size(bw * 0.68f, h * 0.02f), CornerRadius(h * 0.01f))
                    drawRoundRect(accent.deep.copy(alpha = 0.30f), Offset(c.x + bw * 0.17f, c.y - bh * 0.28f + i * bh * 0.17f), Size(bw * 0.68f, h * 0.02f), CornerRadius(h * 0.01f))
                }
                drawRoundRect(accent.glow, Offset(c.x + bw * 0.55f, c.y - bh / 2 + h * 0.05f), Size(h * 0.05f, h * 0.16f), CornerRadius(h * 0.012f))
            }
            SceneKind.Sprechen -> {
                val mw = h * 0.22f; val mh = h * 0.40f
                drawRoundRect(white, Offset(c.x - mw / 2, c.y - mh * 0.75f), Size(mw, mh), CornerRadius(mw / 2))
                drawArc(white, 0f, 180f, false, Offset(c.x - mw * 0.85f, c.y - mh * 0.78f), Size(mw * 1.7f, mh * 1.1f), style = Stroke(h * 0.035f, cap = StrokeCap.Round))
                drawRoundRect(white, Offset(c.x - h * 0.017f, c.y + mh * 0.30f), Size(h * 0.034f, h * 0.12f), CornerRadius(h * 0.01f))
                drawRoundRect(white, Offset(c.x - h * 0.10f, c.y + mh * 0.30f + h * 0.11f), Size(h * 0.20f, h * 0.03f), CornerRadius(h * 0.015f))
                drawRoundRect(soft, Offset(c.x + h * 0.20f, c.y - h * 0.32f), Size(h * 0.30f, h * 0.18f), CornerRadius(h * 0.07f))
                drawRoundRect(accent.glow.copy(alpha = 0.7f), Offset(c.x - h * 0.50f, c.y - h * 0.10f), Size(h * 0.20f, h * 0.13f), CornerRadius(h * 0.06f))
            }
            // 4 Dec 2026 (redesign worker 1): scenes for the exam/practice group.
            SceneKind.Pruefung -> {
                // Target with a check stroke: the exam is a goal you hit.
                for (i in 1..3) drawCircle(white.copy(alpha = 0.85f - i * 0.22f), radius = h * (0.13f + i * 0.10f), center = c, style = Stroke(h * 0.028f, cap = StrokeCap.Round))
                drawCircle(white, radius = h * 0.062f, center = c)
                val tick = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x - h * 0.17f, c.y + h * 0.005f)
                    lineTo(c.x - h * 0.045f, c.y + h * 0.125f)
                    lineTo(c.x + h * 0.21f, c.y - h * 0.15f)
                }
                drawPath(tick, accent.glow, style = Stroke(h * 0.055f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            SceneKind.Kompass -> {
                // Compass: the placement shows where you start, not a grade.
                drawCircle(white, radius = h * 0.36f, center = c, style = Stroke(h * 0.032f))
                for (k in 0..3) rotate(k * 90f, c) {
                    drawRoundRect(soft, Offset(c.x - h * 0.012f, c.y - h * 0.42f), Size(h * 0.024f, h * 0.075f), CornerRadius(h * 0.012f))
                }
                val needle = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - h * 0.26f); lineTo(c.x + h * 0.065f, c.y + h * 0.02f); lineTo(c.x, c.y + h * 0.10f); lineTo(c.x - h * 0.065f, c.y + h * 0.02f); close()
                }
                rotate(38f, c) { drawPath(needle, accent.glow) }
                drawCircle(white, h * 0.04f, c)
            }
            SceneKind.Ki -> {
                // Spark network: the coach connects your errors.
                val rr = h * 0.34f
                val pts = (0 until 6).map { i ->
                    val a = Math.toRadians((i * 60 - 90).toDouble())
                    Offset(c.x + (rr * kotlin.math.cos(a)).toFloat(), c.y + (rr * kotlin.math.sin(a)).toFloat())
                }
                pts.forEach { p -> drawLine(soft.copy(alpha = 0.4f), c, p, h * 0.016f) }
                drawCircle(accent.glow.copy(alpha = 0.45f), radius = h * 0.17f, center = c)
                drawCircle(white, radius = h * 0.095f, center = c)
                pts.forEachIndexed { i, p -> drawCircle(if (i % 2 == 0) accent.glow else white.copy(alpha = 0.85f), radius = h * 0.042f, center = p) }
            }
        }
    }
}
