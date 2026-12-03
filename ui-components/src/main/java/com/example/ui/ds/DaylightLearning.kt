package com.example.ui.ds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.pow

/**
 * Exercise cards and progress visuals in the Tageslicht look (2 Dec 2026, Instinct, lane F).
 * New composables only, not wired into any screen yet. UNCOMPILED until a CI run is green.
 * No lime, no figures, no error wording: a row reads "Passt" or "Noch einmal".
 */

/** How one answer row of an exercise card reads. State is shown by shape and text, not by colour alone. */
enum class ExerciseRowState(val markerDe: String?) {
    IDLE(null),
    CHOSEN("Gewählt"),
    FITS("Passt"),
    RETRY("Offen")
}

/** WCAG 2.x relative luminance of an sRGB colour. */
fun daylightLuminance(color: Color): Double {
    fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
}

/** WCAG contrast ratio between two opaque colours, 1.0 to 21.0. */
fun daylightContrast(a: Color, b: Color): Double {
    val la = daylightLuminance(a)
    val lb = daylightLuminance(b)
    val hi = maxOf(la, lb)
    val lo = minOf(la, lb)
    return (hi + 0.05) / (lo + 0.05)
}

/**
 * Sweep angles in degrees for a ring of segments. Each fraction is clamped to 0..1 and
 * the segment owns an equal share of the circle, minus [gapDegrees] between segments.
 */
fun daylightRingSweeps(fractions: List<Float>, gapDegrees: Float = 8f): List<Float> {
    if (fractions.isEmpty()) return emptyList()
    val share = 360f / fractions.size
    val usable = (share - gapDegrees).coerceAtLeast(0f)
    return fractions.map { it.coerceIn(0f, 1f) * usable }
}

/** Fractions for the four skill lights from done and planned minutes per skill. Zero planned reads as 0. */
fun daylightSkillFractions(done: Map<DaylightSkill, Int>, planned: Map<DaylightSkill, Int>): List<Float> =
    DaylightSkill.values().map { skill ->
        val p = planned[skill] ?: 0
        if (p <= 0) 0f else ((done[skill] ?: 0).toFloat() / p.toFloat()).coerceIn(0f, 1f)
    }

/**
 * One exercise card: skill kicker, serif prompt, answer rows with 48dp targets.
 * Ivory paper, ink text. The skill light only marks the kicker dot and the chosen edge.
 */
@Composable
fun DaylightExerciseCard(
    skill: DaylightSkill,
    kicker: String,
    prompt: String,
    options: List<String>,
    rowStates: List<ExerciseRowState>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    answerTagPrefix: String = "daylight_answer_"
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .padding(vertical = 8.dp)
            .testTag("daylight_exercise_card"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(skill.color))
            Text(
                text = kicker.uppercase(),
                style = DaylightLabel,
                color = DaylightColors.Ivory.copy(alpha = 0.72f)
            )
        }
        Text(
            text = prompt,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = InstrumentSerifFamily,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                color = DaylightColors.Ivory
            )
        )
        options.forEachIndexed { index, option ->
            val state = rowStates.getOrElse(index) { ExerciseRowState.IDLE }
            DaylightAnswerRow(
                letter = ('A' + index).toString(),
                text = option,
                state = state,
                skill = skill,
                onClick = { onSelect(index) },
                modifier = Modifier.testTag("$answerTagPrefix$index")
            )
        }
    }
}

@Composable
private fun DaylightAnswerRow(
    letter: String,
    text: String,
    state: ExerciseRowState,
    skill: DaylightSkill,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val edge = when (state) {
        ExerciseRowState.IDLE -> DaylightColors.Ivory.copy(alpha = 0.2f)
        ExerciseRowState.CHOSEN, ExerciseRowState.FITS -> PaletteB.AccentVioletLight
        ExerciseRowState.RETRY -> DaylightColors.Ivory.copy(alpha = 0.55f)
    }
    val edgeWidth = if (state == ExerciseRowState.IDLE) 1.dp else 2.dp
    val fill = if (state == ExerciseRowState.IDLE) Color.Transparent else PaletteB.AccentViolet.copy(alpha = 0.16f)
    val marker = state.markerDe
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(fill)
            .border(edgeWidth, edge, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (marker != null) contentDescription = "$text, $marker" }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            Modifier.padding(end = 14.dp).size(30.dp).clip(CircleShape)
                .border(1.5.dp, if (state == ExerciseRowState.IDLE) DaylightColors.Ivory.copy(alpha = 0.4f) else PaletteB.AccentVioletLight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(letter, style = androidx.compose.ui.text.TextStyle(fontFamily = InstrumentSerifFamily, fontSize = 16.sp, color = DaylightColors.Ivory))
        }
        Text(
            text = text,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = InterDaylightFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = DaylightColors.Ivory
            ),
            modifier = Modifier.weight(1f)
        )
        if (marker != null) {
            Text(
                text = marker,
                style = DaylightLabel,
                color = DaylightColors.Ivory.copy(alpha = 0.72f),
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

/** Four-light ring: one arc per skill (Lesen, Hören, Sprechen, Schreiben), filled by [fractions]. */
@Composable
fun DaylightProgressRing(
    fractions: List<Float>,
    modifier: Modifier = Modifier,
    diameter: Dp = 96.dp,
    stroke: Dp = 10.dp,
    track: Color = DaylightColors.Ink.copy(alpha = 0.10f)
) {
    val skills = DaylightSkill.values()
    val sweeps = daylightRingSweeps(fractions, 8f)
    val share = if (fractions.isEmpty()) 0f else 360f / fractions.size
    val description = skills.indices.joinToString(", ") { i ->
        val f = fractions.getOrElse(i) { 0f }.coerceIn(0f, 1f)
        "${skills[i].labelDe} ${(f * 100).toInt()} Prozent"
    }
    Canvas(
        modifier = modifier
            .size(diameter)
            .semantics { contentDescription = description }
            .testTag("daylight_progress_ring")
    ) {
        val w = stroke.toPx()
        val inset = w / 2f
        val arcSize = Size(size.width - w, size.height - w)
        val topLeft = Offset(inset, inset)
        for (i in 0 until fractions.size) {
            val start = -90f + i * share + 4f
            val full = (share - 8f).coerceAtLeast(0f)
            drawArc(track, start, full, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
            val sweep = sweeps.getOrElse(i) { 0f }
            if (sweep > 0f) {
                val color = skills.getOrNull(i)?.color ?: DaylightColors.Ember
                drawArc(color, start, sweep, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
    }
}


/**
 * Palette for an ivory paper card on a Night page (Lane J, 3 Dec 2026 Berlin, Instinct): ink text,
 * cream tiles, ink as the action colour. No red: the "wrong" colour is ink, state is shown by text.
 */
fun daylightIvoryCardPalette(base: com.example.ui.theme.VibePalette): com.example.ui.theme.VibePalette = base.copy(
    // 3 Dec 2026 Berlin, Instinct: despite the name this is now the DARK card palette (Night glass, ivory text,
    // ember action) so session cards match the rest of the app. No light slabs.
    isDark = true,
    cardSurface = Color.Transparent,
    elevatedSurface = DaylightColors.Ivory.copy(alpha = 0.06f),
    imprintStageBg = Color.Transparent,
    imprintStageSurface = DaylightColors.Ivory.copy(alpha = 0.08f),
    imprintStageText = DaylightColors.Ivory,
    imprintStageSubtext = DaylightColors.Ivory.copy(alpha = 0.72f),
    borderStroke = DaylightColors.Ivory.copy(alpha = 0.22f),
    primaryAccent = DaylightColors.Ember,
    onPrimaryAccent = DaylightColors.Ink,
    secondaryAccent = DaylightColors.Ivory.copy(alpha = 0.8f),
    tertiaryAccent = DaylightColors.Ember,
    goldAccent = DaylightColors.Ember,
    warningRed = DaylightColors.Ivory,
    textPrimary = DaylightColors.Ivory,
    textSecondary = DaylightColors.Ivory.copy(alpha = 0.72f)
)
