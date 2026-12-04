package com.example.ui.ds

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Shared exam-flow pieces (4 Dec 2026, Instinct; UNCOMPILED until CI): one question or task per
 * screen, thin progress bar, big option tiles, a word-count ring, and an info row that keeps labels
 * and credits one tap away instead of in the body copy. PaletteB tokens only, no outlines, no new hex.
 */
private val ExamBody = TextStyle(fontFamily = InterDaylightFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp)
private val ExamSmall = TextStyle(fontFamily = InterDaylightFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp)

/** Top row: round back button, step label, and a progress bar under it. */
@Composable
fun ExamTopBar(title: String, fraction: Float, onBack: () -> Unit, tag: String, modifier: Modifier = Modifier, accent: SkillAccent? = null) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "exam_progress")
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(Immersive.Glass)
                    .clickable(role = Role.Button, onClick = onBack).testTag("${tag}_back"),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = PaletteB.TextPrimary, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(14.dp))
            Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.8f), modifier = Modifier.testTag("${tag}_step"))
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(PaletteB.ElevatedSurface).testTag("${tag}_progress")) {
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(if (accent != null) Brush.horizontalGradient(listOf(accent.deep, accent.bright)) else Brush.horizontalGradient(listOf(PaletteB.PrimaryFill, PaletteB.PrimaryFill))))
        }
    }
}

enum class ExamTileState { Idle, Selected, Right, Wrong, Dim }

/** Big answer tile: letter badge, text, state icon. Right/Wrong never rely on red or outlines. */
@Composable
fun ExamOptionTile(letter: String, text: String, state: ExamTileState, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier, accent: SkillAccent? = null) {
    val fill: Brush = when (state) {
        ExamTileState.Selected -> Brush.horizontalGradient(listOf(Color.White, Color(0xFFE8ECFF)))
        ExamTileState.Right -> Brush.horizontalGradient(listOf(Immersive.GoodDeep, Immersive.Good))
        ExamTileState.Wrong -> Brush.horizontalGradient(listOf(Immersive.Bad.copy(alpha = 0.55f), Immersive.Bad.copy(alpha = 0.35f)))
        else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.07f)))
    }
    val ink = if (state == ExamTileState.Selected) Immersive.Ink else Color.White
    val alpha = if (state == ExamTileState.Dim || state == ExamTileState.Wrong) 0.55f else 1f
    Row(
        modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(24.dp)).background(fill)
            .pressScale(onClick).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(if (state == ExamTileState.Selected) (accent?.deep ?: Immersive.Ink) else Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Text(letter.uppercase(), style = DaylightLabel.copy(letterSpacing = 0.sp), color = if (state == ExamTileState.Selected) Color.White else ink.copy(alpha = alpha))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, style = ExamBody, color = ink.copy(alpha = alpha), modifier = Modifier.weight(1f))
        when (state) {
            ExamTileState.Right -> Icon(Icons.Rounded.Check, contentDescription = "Richtig", tint = ink, modifier = Modifier.size(22.dp))
            ExamTileState.Wrong -> Icon(Icons.Rounded.Close, contentDescription = "Falsch", tint = ink.copy(alpha = alpha), modifier = Modifier.size(22.dp))
            else -> {}
        }
    }
}

/** Round icon badge used as the visual anchor of a screen. */
@Composable
fun ExamBadge(icon: ImageVector, modifier: Modifier = Modifier, size: Int = 84, onClick: (() -> Unit)? = null, tag: String? = null) {
    val base = modifier.size(size.dp).clip(CircleShape).background(PaletteB.ElevatedSurface)
        .then(if (tag != null) Modifier.testTag(tag) else Modifier)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
    Box(base, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = PaletteB.AccentVioletLight, modifier = Modifier.size((size * 0.46f).dp))
    }
}

/** Collapsed row that holds labels and credits. Tap to open. */
@Composable
fun ExamInfoRow(title: String, lines: List<String>, tag: String, modifier: Modifier = Modifier, initiallyOpen: Boolean = false) {
    var open by remember { mutableStateOf(initiallyOpen) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "exam_info_turn")
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.horizontalGradient(listOf(PaletteB.AccentVioletLight.copy(alpha = if (open) 0.20f else 0.12f), Color.Transparent))).testTag(tag)) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }.heightIn(min = 52.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = PaletteB.AccentVioletLight, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = ExamSmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White.copy(alpha = 0.9f), modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.size(22.dp).rotate(turn))
        }
        if (open) {
            Column(Modifier.padding(start = 48.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lines.forEachIndexed { i, l -> Text(l, style = ExamSmall, color = Color.White.copy(alpha = 0.82f), modifier = Modifier.testTag("${tag}_line_$i")) }
            }
        }
    }
}

/** Word-count ring: fills toward [target], turns solid once [min] is reached. */
@Composable
fun ExamWordRing(words: Int, min: Int, target: Int, tag: String, modifier: Modifier = Modifier, diameter: Int = 72, accent: SkillAccent? = null) {
    val f by animateFloatAsState((words.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f), label = "exam_ring")
    val reached = words >= min
    Box(modifier.size(diameter.dp).testTag(tag), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter.dp)) {
            val w = 8.dp.toPx()
            val tl = Offset(w / 2, w / 2)
            val sz = Size(size.width - w, size.height - w)
            drawArc(PaletteB.ElevatedSurface, -90f, 360f, false, tl, sz, style = Stroke(w))
            if (f > 0f) drawArc(if (accent != null) (if (reached) accent.glow else accent.bright) else if (reached) PaletteB.PrimaryFill else PaletteB.AccentVioletLight, -90f, 360f * f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$words", style = daylightSerif(22.sp), color = PaletteB.TextPrimary)
        }
    }
}


/** Per-skill colour set (4 Dec 2026, Instinct; UNCOMPILED until CI). Andrew allowed new hues here; no gold, amber or orange. */
class SkillAccent(val deep: Color, val bright: Color, val glow: Color) {
    companion object {
        val Hoeren = SkillAccent(Color(0xFF0B5E70), Color(0xFF1AA6C4), Color(0xFF7DE3F4))
        val Schreiben = SkillAccent(Color(0xFF3B2FB8), Color(0xFF8B5CF6), Color(0xFFC4B5FD))
        val Lesen = SkillAccent(Color(0xFF0B6B52), Color(0xFF19B58A), Color(0xFF86EFCB))
        val Sprechen = SkillAccent(Color(0xFFA11C5A), Color(0xFFE0488F), Color(0xFFF9A8D4))
        // 4 Dec 2026 (redesign worker 1): exam-group accent for Placement, Modelltest and the
        // exam simulation. Deep indigo, no gold/amber/orange.
        val Pruefung = SkillAccent(Color(0xFF1B2F6E), Color(0xFF4C7DF0), Color(0xFF9DB9FF))
    }
}

enum class HeroDecor { Waves, Pages, Dots }

/** Gradient header with layered shapes, a frosted icon disc and a big title. Pure canvas, no images. */
@Composable
fun ExamHero(accent: SkillAccent, icon: ImageVector, title: String, subtitle: String?, decor: HeroDecor, tag: String, modifier: Modifier = Modifier, height: Int = 250, content: (@Composable () -> Unit)? = null) {
    Box(modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(34.dp)).background(Brush.linearGradient(listOf(accent.deep, accent.bright))).testTag(tag)) {
        Canvas(Modifier.fillMaxWidth().height(height.dp)) {
            drawCircle(Color.White.copy(alpha = 0.10f), radius = size.height * 0.85f, center = Offset(size.width * 0.95f, -size.height * 0.1f))
            drawCircle(Color.White.copy(alpha = 0.08f), radius = size.height * 0.5f, center = Offset(size.width * 0.05f, size.height * 1.05f))
            when (decor) {
                HeroDecor.Waves -> {
                    val n = 22; val gap = size.width / (n + 1)
                    for (i in 1..n) {
                        val h = size.height * (0.10f + 0.34f * kotlin.math.abs(kotlin.math.sin(i * 0.62f)) * (0.5f + 0.5f * kotlin.math.cos(i * 0.21f)))
                        drawRoundRect(Color.White.copy(alpha = 0.18f), topLeft = Offset(gap * i, size.height * 0.78f - h / 2), size = Size(gap * 0.45f, h), cornerRadius = CornerRadius(gap * 0.22f))
                    }
                }
                HeroDecor.Pages -> {
                    for (k in 0..2) {
                        val w = size.width * (0.34f - k * 0.04f)
                        drawRoundRect(Color.White.copy(alpha = 0.10f + 0.04f * k), topLeft = Offset(size.width * 0.60f + k * 22.dp.toPx(), size.height * 0.30f - k * 12.dp.toPx()), size = Size(w, size.height * 0.62f), cornerRadius = CornerRadius(18.dp.toPx()))
                    }
                    for (l in 0..3) drawRoundRect(Color.White.copy(alpha = 0.22f), topLeft = Offset(size.width * 0.66f, size.height * (0.46f + l * 0.09f)), size = Size(size.width * (0.22f - l * 0.02f), 5.dp.toPx()), cornerRadius = CornerRadius(3.dp.toPx()))
                }
                HeroDecor.Dots -> {
                    for (r in 0..4) for (c in 0..9) drawCircle(Color.White.copy(alpha = 0.14f), radius = 3.dp.toPx(), center = Offset(size.width * 0.5f + c * 18.dp.toPx(), 28.dp.toPx() + r * 18.dp.toPx()))
                }
            }
        }
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Bottom) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = daylightSerif(36.sp).copy(fontWeight = FontWeight.Bold, lineHeight = 40.sp), color = Color.White, maxLines = 2)
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = ExamBody.copy(fontWeight = FontWeight.Normal), color = Color.White.copy(alpha = 0.88f))
            }
            content?.invoke()
        }
    }
}

/** Filled gradient pill button in the skill colour. */
@Composable
fun AccentButton(text: String, accent: SkillAccent, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier.fillMaxWidth().testTag(tag).heightIn(min = 60.dp).clip(RoundedCornerShape(30.dp))
            .background(Brush.horizontalGradient(listOf(accent.deep, accent.bright)))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp)) }
        Text(text, style = ExamBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
    }
}

/** Big round gradient play/action disc with a soft halo. */
@Composable
fun AccentDisc(icon: ImageVector, accent: SkillAccent, onClick: () -> Unit, tag: String, size: Int = 112) {
    Box(Modifier.size((size + 36).dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size((size + 36).dp).clip(CircleShape).background(accent.bright.copy(alpha = 0.16f)))
        Box(Modifier.size((size + 14).dp).clip(CircleShape).background(accent.bright.copy(alpha = 0.22f)))
        Box(
            Modifier.size(size.dp).clip(CircleShape).background(Brush.linearGradient(listOf(accent.deep, accent.bright)))
                .clickable(role = Role.Button, onClick = onClick).testTag(tag),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = "Abspielen", tint = Color.White, modifier = Modifier.size((size * 0.5f).dp)) }
    }
}
