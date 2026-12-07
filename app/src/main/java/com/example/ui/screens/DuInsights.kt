package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.ProficiencyTrendEngine
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Du insights: streak calendar + evaluated-proficiency trend.
 * Editorial style: graphite surfaces, tabular numerals, one amber accent.
 * The calendar shows real recorded activity; the chart only ever plots
 * evaluated, valid observations — never XP, minutes or completions.
 *
 * 29 Nov 2026 (Heute W1, directive §1.6/§4.2): the streak calendar is
 * demoted, never the hero. The month grid and the headline streak number
 * are deleted — neither changes what the learner does next. What remains
 * is one quiet 7-day rhythm line. The trend card keeps its bars and gains
 * a one-line trajectory reading (rising / falling / stable, from the same
 * evaluated averages), so it answers "what changed". Both composables keep
 * their signatures: FortschrittScreen calls them and is not this lane's
 * file — its streak presentation becomes this quiet line with no call-site
 * change.
 */

private fun zeroedLocalCalendar(): Calendar = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

private val tnumLabel
    @Composable get() = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

@Composable
fun StreakCalendarCard(
    streakDays: Int,
    dailyActivity: List<DailyActivityEntity>
) {
    val palette = LocalVibePalette.current
    val accent = com.example.ui.ds.HubAccent.Coach.glow
    val activeDays = remember(dailyActivity) {
        dailyActivity.filter { it.activityCount > 0 }.map { it.epochDay }.toSet()
    }
    // API-24-safe date math (no java.time/desugaring): local-midnight
    // "epoch days" are used consistently for today and activity keys.
    // N-A-05: a keyless remember froze this value for the whole process, so a
    // screen left open past midnight kept yesterday's "today" dot. The ticker
    // wakes at the next local midnight and refreshes the anchor.
    var todayMidnightMillis by remember { mutableLongStateOf(zeroedLocalCalendar().timeInMillis) }
    LaunchedEffect(Unit) {
        while (true) {
            val nextMidnight = zeroedLocalCalendar()
                .apply { add(Calendar.DAY_OF_YEAR, 1) }
                .timeInMillis
            delay((nextMidnight - System.currentTimeMillis()).coerceAtLeast(60_000L))
            todayMidnightMillis = zeroedLocalCalendar().timeInMillis
        }
    }
    val todayEpochDay = remember(todayMidnightMillis) { todayMidnightMillis / DAY_MS }
    // Last 7 days, oldest first; today is the last dot. A streak count is a
    // subordinate fact here, never a headline number (29 Nov 2026, W1).
    val activeLast7 = remember(activeDays, todayEpochDay) {
        (6 downTo 0).map { back -> activeDays.contains(todayEpochDay - back) }
    }
    val activeCount = activeLast7.count { it }

    com.example.ui.ds.GlassPanel {
        DsSectionHeader(title = "Dein Rhythmus")
        Row(
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            activeLast7.forEachIndexed { index, active ->
                val isToday = index == activeLast7.lastIndex
                val borderColor = when {
                    active -> accent
                    isToday -> accent
                    else -> palette.textSecondary.copy(alpha = 0.4f)
                }
                Box(
                    modifier = Modifier
                        .size(if (isToday) 18.dp else 14.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (active) accent else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f))
                        .border(if (isToday) 2.dp else 0.dp, borderColor, androidx.compose.foundation.shape.CircleShape)
                )
            }
            Text(
                text = "$activeCount von 7 Tagen aktiv" +
                    if (streakDays > 0) " · ${if (streakDays == 1) "1 Tag" else "$streakDays Tage"} in Folge" else "",
                style = tnumLabel,
                color = palette.textSecondary
            )
        }
    }
}

private const val DAY_MS = 86_400_000L

@Composable
fun ProficiencyTrendCard(
    learningObservations: List<LearningObservationEntity>
) {
    val palette = LocalVibePalette.current
    val accent = com.example.ui.ds.HubAccent.Coach.glow
    val labelFormat = remember { SimpleDateFormat("d. MMM", Locale.GERMANY) }

    // Week bucketing + evidence rule live in the domain engine; UI only renders.
    val trend = remember(learningObservations) {
        ProficiencyTrendEngine.buildTrend(
            observations = learningObservations,
            labelForStart = { labelFormat.format(Date(it)) }
        )
    }
    val weeks = trend.weeks
    val evaluatedWeeks = trend.evaluatedWeeks
    // One-line trajectory reading from the same evaluated averages (29 Nov
    // 2026, W1): latest vs earliest evaluated week. ±5 points is a
    // presentation threshold for calling a move a rise or a fall, not a
    // diagnostic cut-off — the numbers themselves stay visible in the bars.
    val trajectoryDe = remember(weeks) {
        val evaluated = weeks.mapNotNull { it.average }
        if (evaluated.size < 2) {
            null
        } else {
            val delta = evaluated.last().toFloat() - evaluated.first().toFloat()
            val deltaPoints = delta.toInt()
            when {
                deltaPoints >= 5 -> "Steigend — $deltaPoints Punkte über dem ersten Wert."
                deltaPoints <= -5 -> "Rückläufig — ${-deltaPoints} Punkte unter dem ersten Wert."
                else -> "Stabil — kaum Veränderung über die letzten Wochen."
            }
        }
    }

    com.example.ui.ds.GlassPanel {
        DsSectionHeader(
            title = "Dein Fortschritt",
            trailing = {
                trend.latest?.let { latest ->
                    Text(
                        text = "Ø ${latest.average}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accent
                    )
                }
            }
        )
        if (evaluatedWeeks < 2) {
            com.example.ui.ds.DaylightEmptyVisual(com.example.ui.ds.EmptyVisualKind.CURVE)
            Text(
                text = "Noch zu wenige Bewertungen für eine Kurve.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                weeks.forEach { week ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(88.dp)
                                // No radius token (28 Nov 2026): 5.dp top-only rounding is tied to these chart bars, not a scale step.
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (week.average != null) {
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height((88 * (week.average ?: 0) / 100).dp.coerceAtLeast(4.dp))
                                        // No radius token (28 Nov 2026): 5.dp top-only rounding is tied to these chart bars, not a scale step.
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(accent)
                                )
                            }
                        }
                        Text(
                            text = week.label,
                            // No type token (28 Nov 2026): 9.sp tabular chart label is a single use, below labelSmall (10.5.sp).
                            style = tnumLabel.copy(fontSize = 12.sp),
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = "Wochenschnitt deiner bewerteten Antworten · letzte 8 Wochen",
                style = tnumLabel,
                color = palette.textSecondary
            )
            trajectoryDe?.let { line ->
                Text(
                    text = line,
                    style = tnumLabel.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }
        }
    }
}
