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
fun ExamTopBar(title: String, fraction: Float, onBack: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "exam_progress")
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(PaletteB.ElevatedSurface)
                    .clickable(role = Role.Button, onClick = onBack).testTag("${tag}_back"),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = PaletteB.TextPrimary, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(14.dp))
            Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.8f), modifier = Modifier.testTag("${tag}_step"))
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(PaletteB.ElevatedSurface).testTag("${tag}_progress")) {
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(PaletteB.PrimaryFill))
        }
    }
}

enum class ExamTileState { Idle, Selected, Right, Wrong, Dim }

/** Big answer tile: letter badge, text, state icon. Right/Wrong never rely on red or outlines. */
@Composable
fun ExamOptionTile(letter: String, text: String, state: ExamTileState, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    val fill = when (state) {
        ExamTileState.Selected -> PaletteB.TextPrimary
        ExamTileState.Right -> PaletteB.PrimaryFill
        else -> PaletteB.ElevatedSurface
    }
    val ink = if (state == ExamTileState.Selected) PaletteB.InkOnLight else PaletteB.TextPrimary
    val alpha = if (state == ExamTileState.Dim || state == ExamTileState.Wrong) 0.55f else 1f
    Row(
        modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(20.dp)).background(fill)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(ink.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Text(letter.uppercase(), style = DaylightLabel.copy(letterSpacing = 0.sp), color = ink.copy(alpha = alpha))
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
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(PaletteB.CardSurface).testTag(tag)) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }.heightIn(min = 52.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = PaletteB.AccentVioletLight, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = ExamSmall.copy(fontWeight = FontWeight.SemiBold), color = PaletteB.TextSecondary, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.size(22.dp).rotate(turn))
        }
        if (open) {
            Column(Modifier.padding(start = 48.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lines.forEachIndexed { i, l -> Text(l, style = ExamSmall, color = PaletteB.TextSecondary.copy(alpha = 0.75f), modifier = Modifier.testTag("${tag}_line_$i")) }
            }
        }
    }
}

/** Word-count ring: fills toward [target], turns solid once [min] is reached. */
@Composable
fun ExamWordRing(words: Int, min: Int, target: Int, tag: String, modifier: Modifier = Modifier, diameter: Int = 72) {
    val f by animateFloatAsState((words.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f), label = "exam_ring")
    val reached = words >= min
    Box(modifier.size(diameter.dp).testTag(tag), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter.dp)) {
            val w = 8.dp.toPx()
            val tl = Offset(w / 2, w / 2)
            val sz = Size(size.width - w, size.height - w)
            drawArc(PaletteB.ElevatedSurface, -90f, 360f, false, tl, sz, style = Stroke(w))
            if (f > 0f) drawArc(if (reached) PaletteB.PrimaryFill else PaletteB.AccentVioletLight, -90f, 360f * f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$words", style = daylightSerif(22.sp), color = PaletteB.TextPrimary)
        }
    }
}
