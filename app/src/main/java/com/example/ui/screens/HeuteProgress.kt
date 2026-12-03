package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightSkill
import com.example.ui.ds.InterDaylightFamily
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlin.math.cos
import kotlin.math.sin

/**
 * Heute streak, progress and daily focus (3 Dec 2026, Instinct, lane N).
 *
 * The streak stops being a number in a text line and becomes the screen's
 * signature visual: a ring of thirty ticks, one lit per day in a row, in the
 * dial's violet-to-blue language with the lavender glow. Today's minutes run
 * as an arc inside the ticks; the four skill dots sit next to it with the
 * daylight session line. Every word on the block comes from a real number
 * (heuteStreakLine / heuteMinutesLine / DaylightProgress.sessionLine), so a
 * zero streak or zero minutes simply shows dim ticks and the day ahead.
 *
 * HeuteFocusPanel replaces the one-line mix strip: a filled elevated panel
 * (no border, no card-in-card) that ties today's evidence-based focus to the
 * chosen fields as chips. PaletteB tokens only; no gold, no ember.
 */
@Composable
fun HeuteStreakRing(
    streakDays: Int,
    minutesToday: Int,
    dailyGoalMinutes: Int,
    skillsDoneToday: Set<DaylightSkill>,
    modifier: Modifier = Modifier
) {
    val b = PaletteB
    val streakLine = heuteStreakLine(streakDays)
    val minutesLine = heuteMinutesLine(minutesToday, dailyGoalMinutes)
    val goalRatio = if (dailyGoalMinutes > 0) {
        (minutesToday.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    // Large text (3 Dec 2026, render review via Main): at 2.0x the fixed 172dp
    // ring left ~80dp for the text column and words broke mid-word
    // ("Naechst es"). Ring and facts stack vertically instead.
    val ring: @Composable () -> Unit = {
        Box(Modifier.size(172.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(172.dp)) {
                val c = center
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(b.GlowLavender.copy(alpha = 0.26f), Color.Transparent),
                        center = c, radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f, center = c
                )
                val rOuter = size.minDimension / 2f - 14.dp.toPx()
                val tickLen = 7.dp.toPx()
                val ticks = 30
                val lit = streakDays.coerceIn(0, ticks)
                for (i in 0 until ticks) {
                    val a = Math.toRadians(-90.0 + i * (360.0 / ticks))
                    val isLit = i < lit
                    val col = if (isLit) {
                        lerp(b.AccentViolet, b.AccentBlue, i.toFloat() / (ticks - 1))
                    } else {
                        b.BorderStroke.copy(alpha = 0.45f)
                    }
                    drawLine(
                        color = col,
                        start = Offset(
                            c.x + (rOuter - tickLen) * cos(a).toFloat(),
                            c.y + (rOuter - tickLen) * sin(a).toFloat()
                        ),
                        end = Offset(
                            c.x + rOuter * cos(a).toFloat(),
                            c.y + rOuter * sin(a).toFloat()
                        ),
                        strokeWidth = (if (isLit) 3.dp else 2.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                }
                if (goalRatio > 0f) {
                    val rArc = rOuter - tickLen - 8.dp.toPx()
                    drawArc(
                        color = b.AccentVioletLight,
                        startAngle = -90f,
                        sweepAngle = 360f * goalRatio,
                        useCenter = false,
                        topLeft = Offset(c.x - rArc, c.y - rArc),
                        size = Size(rArc * 2, rArc * 2),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (streakDays > 0) "$streakDays" else "$minutesToday",
                    style = daylightSerif(52.sp),
                    color = b.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (streakDays > 0) "TAGE IN FOLGE" else "MIN HEUTE",
                    style = DaylightLabel,
                    color = b.TextSecondary.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
    val facts: @Composable () -> Unit = {
        Column(
            Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            streakLine?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = b.AccentVioletLight,
                    modifier = Modifier.testTag("heute_streak_line")
                )
            }
            minutesLine?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = b.TextSecondary)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                DaylightSkill.entries.forEach { skill ->
                    val done = skill in skillsDoneToday
                    Box(
                        Modifier
                            .size(12.dp)
                            .semantics {
                                contentDescription = "${skill.labelDe} ${if (done) "erledigt" else "offen"}"
                            }
                            .clip(CircleShape)
                            .background(if (done) b.GlowLavender else b.BorderStroke.copy(alpha = 0.6f))
                    )
                }
            }
            Text(
                DaylightProgress.sessionLine(skillsDoneToday),
                style = MaterialTheme.typography.bodySmall,
                color = b.TextSecondary.copy(alpha = 0.9f)
            )
        }
    }
    if (isLargeText()) {
        Column(
            modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ring()
            facts()
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ring()
            Spacer(Modifier.width(20.dp))
            Box(Modifier.weight(1f)) { facts() }
        }
    }
}

/**
 * Daily focus tied to the chosen fields. The focus text is evidence only
 * (the engine's report or the weakest pillar); the directive headline is not
 * repeated here because the cover already carries it. Chips come from the
 * profile's mix label ("Automotive 50 · Coaching 50").
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun HeuteFocusPanel(
    focusLine: String?,
    mixLabel: String,
    modifier: Modifier = Modifier,
    // Lane M (3 Dec 2026, Instinct): today's scene lives in this one panel, no second panel.
    scene: HeuteScene? = null
) {
    // The engine's focus text can carry its own "Fokus heute:" prefix; the
    // kicker says that, so the headline drops it.
    val focus = focusLine?.trim()?.removePrefix("Fokus heute:")?.trim().orEmpty()
    if (focus.isEmpty() && mixLabel.isBlank() && scene == null) return
    val b = PaletteB
    val fields = mixLabel.split("·").map { it.trim() }.filter { it.isNotEmpty() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(b.ElevatedSurface)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(b.GlowLavender.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(0f, 0f), radius = size.minDimension
                    ),
                    center = Offset(0f, 0f), radius = size.minDimension
                )
            }
            .padding(20.dp)
            .testTag("heute_personalisation_strip"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("DEIN FOKUS HEUTE", style = DaylightLabel, color = b.AccentVioletLight)
        if (focus.isNotEmpty()) {
            Text(focus, style = daylightSerif(26.sp), color = b.TextPrimary)
        }
        if (fields.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fields.take(3).forEach { field ->
                    Text(
                        field,
                        fontFamily = InterDaylightFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = b.AccentVioletLight,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(b.CardSurface)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
        if (scene != null && scene.title.isNotBlank()) {
            Text(
                "SZENE DES TAGES", style = DaylightLabel, color = b.AccentVioletLight,
                modifier = Modifier.padding(top = 10.dp).testTag("heute_scene_of_day")
            )
            Text(scene.title, style = daylightSerif(22.sp), color = b.TextPrimary)
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf(scene.fieldLabel) + scene.topics).filter { it.isNotBlank() }.distinct().take(3).forEach { chip ->
                    Text(
                        chip,
                        fontFamily = InterDaylightFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = b.AccentVioletLight,
                        modifier = Modifier.clip(CircleShape).background(b.CardSurface)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
