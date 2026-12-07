package com.example.ui.ds

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.compositeOver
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
                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2)
                    .clickable(role = Role.Button, onClick = onBack).testTag("${tag}_back"),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = PaletteB.TextPrimary, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(14.dp))
            Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.8f), modifier = Modifier.testTag("${tag}_step"))
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(PaletteB.ElevatedSurface).testTag("${tag}_progress")) {
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Immersive.Violet))
        }
    }
}

enum class ExamTileState { Idle, Selected, Right, Wrong, Dim }

/** Big answer tile: letter badge, text, state icon. Right/Wrong never rely on red or outlines. */
@Composable
fun ExamOptionTile(letter: String, text: String, state: ExamTileState, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier, accent: SkillAccent? = null) {
    // Spec 6 (flat rows, radius 12, hairline): no gradients, no letter disc. One violet accent.
    val fill: Color = when (state) {
        ExamTileState.Selected -> Immersive.Violet.copy(alpha = 0.16f)
        ExamTileState.Right -> Immersive.Good.copy(alpha = 0.16f)
        ExamTileState.Wrong -> Immersive.Bad.copy(alpha = 0.14f)
        else -> Immersive.Surface1
    }
    val edge: Color = when (state) {
        ExamTileState.Selected -> Immersive.Violet
        ExamTileState.Right -> Immersive.Good
        ExamTileState.Wrong -> Immersive.Bad.copy(alpha = 0.7f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val ink = Color.White
    val alpha = if (state == ExamTileState.Dim || state == ExamTileState.Wrong) 0.6f else 1f
    Row(
        modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(12.dp)).background(fill)
            .border(1.dp, edge, RoundedCornerShape(12.dp))
            .pressScale(onClick).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
            Text(letter.uppercase(), style = DaylightLabel.copy(letterSpacing = 0.sp), color = if (state == ExamTileState.Selected) Immersive.Violet else ink.copy(alpha = 0.7f * alpha))
        }
        Spacer(Modifier.width(8.dp))
        Text(text, style = ExamBody, color = ink.copy(alpha = alpha), modifier = Modifier.weight(1f))
        when (state) {
            ExamTileState.Right -> Icon(Icons.Rounded.Check, contentDescription = "Richtig", tint = ink, modifier = Modifier.size(22.dp))
            ExamTileState.Wrong -> Icon(Icons.Rounded.Close, contentDescription = "Falsch", tint = ink.copy(alpha = alpha), modifier = Modifier.size(22.dp))
            else -> {}
        }
    }
}

/** Icon anchor for a screen: bare icon on a flat Surface 2 rounded square (radius 16), no circle disc (spec 6). Signature unchanged. */
@Composable
fun ExamBadge(icon: ImageVector, modifier: Modifier = Modifier, size: Int = 84, onClick: (() -> Unit)? = null, tag: String? = null) {
    val base = modifier.size(size.dp).clip(RoundedCornerShape(16.dp)).background(Immersive.Surface2)
        .then(if (tag != null) Modifier.testTag(tag) else Modifier)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
    Box(base, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Immersive.Violet, modifier = Modifier.size((size * 0.46f).dp))
    }
}

/** Collapsed row that holds labels and credits. Tap to open. */
@Composable
fun ExamInfoRow(title: String, lines: List<String>, tag: String, modifier: Modifier = Modifier, initiallyOpen: Boolean = false) {
    var open by remember { mutableStateOf(initiallyOpen) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "exam_info_turn")
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (open) Immersive.Surface2 else Immersive.Surface1).testTag(tag)) {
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

/**
 * Word counter, restyled 5 Dec 2026 (redesign worker 1, UNCOMPILED): no ring any more. The count in
 * serif, "von [target]" beneath and a 3dp progress rule that turns brighter once [min] is reached.
 * Same signature and tag as the old ring; [diameter] now only sets the width.
 */
@Composable
fun ExamWordRing(words: Int, min: Int, target: Int, tag: String, modifier: Modifier = Modifier, diameter: Int = 72, accent: SkillAccent? = null) {
    val f by animateFloatAsState((words.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f), label = "exam_ring")
    val reached = words >= min
    val fill = if (accent != null) (if (reached) accent.glow else accent.bright) else if (reached) PaletteB.PrimaryFill else PaletteB.AccentVioletLight
    Column(modifier.width((diameter + 16).dp).testTag(tag), horizontalAlignment = Alignment.End) {
        Text("$words", style = daylightSerif(30.sp), color = PaletteB.TextPrimary)
        Text("von $target", style = ExamSmall, color = PaletteB.TextSecondary)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(PaletteB.ElevatedSurface)) {
            Box(Modifier.fillMaxWidth(f).height(3.dp).background(fill))
        }
    }
}


/**
 * Per-skill colour set. Owner decision (7 Dec 2026): ONE main accent app-wide. [deep], [bright] and [glow]
 * therefore resolve to the same three violet tokens for every skill and hub (the names stay so existing
 * screens compile unchanged); a skill is told apart only by its small colour [dot] (see [SkillDot]), plus
 * icon, scene and label. The dots keep today's distinct violet-family hues. Never use [dot] for text or large
 * fills. Spec: docs/design/sonare-tokens.md.
 */
class SkillAccent(val deep: Color, val bright: Color, val glow: Color, val dot: Color = bright) {
    companion object {
        /** The single accent set with a skill-specific [dot]. */
        fun flat(dot: Color): SkillAccent = SkillAccent(SonareColor.AccentDeep, SonareColor.Accent, SonareColor.AccentText, dot)

        val Hoeren = flat(Color(0xFF6F72F5))
        val Schreiben = flat(Color(0xFF8B5CF6))
        val Lesen = flat(Color(0xFFA27BF5))
        val Sprechen = flat(Color(0xFFB86BF0))
        // Exam group (Placement, Modelltest, exam simulation); exams are hidden. Same single accent, blue-violet dot.
        val Pruefung = flat(Color(0xFF4C7DF0))
    }
}

enum class HeroDecor { Waves, Pages, Dots }

/** Flat hero panel (spec 6): Surface 1, radius 16, a 2dp skill rule on top, serif title, no decor, no gradient. [decor] is kept for source compatibility and draws nothing. */
@Composable
fun ExamHero(accent: SkillAccent, icon: ImageVector, title: String, subtitle: String?, decor: HeroDecor, tag: String, modifier: Modifier = Modifier, height: Int = 250, content: (@Composable () -> Unit)? = null) {
    val rule = accent.bright.copy(alpha = 0.75f)
    Box(
        modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1)
            .drawBehind { drawRect(rule, Offset.Zero, Size(size.width, 2.dp.toPx())) }
            .testTag(tag)
    ) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Bottom) {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(14.dp))
            Text(title, style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 38.sp), color = Color.White, maxLines = 2)
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = ExamBody.copy(fontWeight = FontWeight.Normal), color = Color.White.copy(alpha = 0.78f))
            }
            content?.invoke()
        }
    }
}

/** Filled gradient pill button in the skill colour. */
@Composable
fun AccentButton(text: String, accent: SkillAccent, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    AppButton(text, onClick, modifier, AppButtonStyle.Primary, icon = icon, tag = tag, accent = accent)
}
