package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.ProficiencyTrendEngine
import com.example.ui.ds.PaletteB
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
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

private val tnumLabel
    @Composable get() = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

/**
 * Weekly rhythm chart (7 Dec 2026, UX slice B2/Fortschritt; UNCOMPILED, not emulator-verified).
 * Seven labelled columns, oldest left, today right. Bar height = recorded activities that day, relative to the
 * busiest day of the week; gold = a day of the current streak (semantic highlight), violet = practised,
 * a hairline stub = nothing recorded, an outlined stub = today, still open. Replaces the 14dp dot row, whose
 * "today" anchor was also off by a day in zones east of UTC (local midnight divided by 24 h); the day maths now
 * uses the controller's local epoch-day convention (HeuteEditorial.currentLocalEpochDay).
 */
@Composable
fun StreakCalendarCard(
    streakDays: Int,
    dailyActivity: List<DailyActivityEntity>
) {
    // N-A-05: a keyless remember froze "today" for the whole process, so a screen left open past midnight kept
    // yesterday's anchor. The ticker wakes shortly after the next local midnight and refreshes it.
    var todayEpochDay by remember { mutableLongStateOf(currentLocalEpochDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            val local = now + java.util.TimeZone.getDefault().getOffset(now)
            val untilMidnight = DAY_MILLIS - Math.floorMod(local, DAY_MILLIS)
            delay((untilMidnight + 1_000L).coerceAtLeast(60_000L))
            todayEpochDay = currentLocalEpochDay()
        }
    }
    val counts = remember(dailyActivity) {
        dailyActivity.filter { it.activityCount > 0 }.associate { it.epochDay to it.activityCount }
    }
    val days = remember(counts, todayEpochDay, streakDays) {
        heuteWeek(
            epochDays = calendarWeekEpochDays(todayEpochDay),
            today = todayEpochDay,
            activeEpochDays = counts.keys,
            streakDays = streakDays,
            practisedToday = todayEpochDay in counts.keys
        )
    }
    val maxCount = days.maxOfOrNull { counts[it.epochDay] ?: 0 } ?: 0
    val activeCount = days.count { (counts[it.epochDay] ?: 0) > 0 }
    val barArea = 76.dp

    InsightSection("Dein Rhythmus") {
      Column(verticalArrangement = Arrangement.spacedBy(SonareSpace.md), modifier = Modifier.padding(top = SonareSpace.xs)) {
        Text(
            text = "$activeCount ${if (activeCount == 1) "Tag" else "Tage"} aktiv diese Woche" +
                if (streakDays > 0) " · ${if (streakDays == 1) "1 Tag" else "$streakDays Tage"} in Folge" else "",
            style = SonareType.uiHeading,
            color = SonareColor.TextPrimary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fortschritt_rhythm_chart")
                .clearAndSetSemantics { contentDescription = heuteWeekDescription(days) },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEach { day ->
                val count = counts[day.epochDay] ?: 0
                val fraction = rhythmBarFraction(count, maxCount)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Direct label: the day's recorded count sits on its bar (empty days stay unlabelled).
                    Text(
                        text = if (count > 0) "$count" else "",
                        style = tnumLabel.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = SonareColor.TextPrimary,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier.fillMaxWidth().height(barArea),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val barColor = when (day.state) {
                            WeekDayState.STREAK -> PaletteB.AchievementGold
                            WeekDayState.ACTIVE -> PaletteB.AccentVioletLight
                            else -> Color.White.copy(alpha = 0.14f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (count > 0) barArea * fraction else 4.dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(barColor)
                                .then(
                                    if (day.state == WeekDayState.PENDING_TODAY) {
                                        Modifier.border(
                                            1.5.dp,
                                            PaletteB.AccentVioletLight,
                                            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                    Text(
                        text = day.label,
                        style = tnumLabel.copy(
                            fontSize = 12.sp,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (day.isToday) SonareColor.TextPrimary else SonareColor.TextTertiary,
                        maxLines = 1
                    )
                }
            }
        }
        InsightNote("Höhe = Aktivitäten pro Tag. Gold: Tage deiner aktuellen Serie.")
      }
    }
}

@Composable
fun ProficiencyTrendCard(
    learningObservations: List<LearningObservationEntity>
) {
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

    InsightSection("Dein Fortschritt") {
      Column(verticalArrangement = Arrangement.spacedBy(SonareSpace.md), modifier = Modifier.padding(top = SonareSpace.xs)) {
        if (evaluatedWeeks < 2) {
            InsightEmpty(
                title = "Noch keine Kurve.",
                body = "Noch zu wenige Bewertungen für eine Kurve.",
            )
        } else {
            trend.latest?.let { latest ->
                Text(
                    text = "Ø ${latest.average}",
                    style = daylightSerif(44.sp, lineHeightEm = 1.02f).copy(fontFeatureSettings = "tnum"),
                    color = SonareColor.TextPrimary
                )
            }
            trajectoryDe?.let { line ->
                Text(text = line, style = SonareType.uiHeading, color = SonareColor.TextSecondary)
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(132.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val lastEvaluated = weeks.indexOfLast { it.average != null }
                weeks.forEachIndexed { index, week ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        // Direct label on the latest evaluated week only; the other weeks read off the bar height.
                        Text(
                            text = if (index == lastEvaluated) "${week.average}" else "",
                            style = tnumLabel.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = SonareColor.TextPrimary,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(88.dp)
                                // No radius token (28 Nov 2026): 5.dp top-only rounding is tied to these chart bars, not a scale step.
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(SonareColor.Surface2),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (week.average != null) {
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height((88 * (week.average ?: 0) / 100).dp.coerceAtLeast(4.dp))
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(if (index == lastEvaluated) SonareColor.AccentText else SonareColor.Accent.copy(alpha = 0.6f))
                                )
                            }
                        }
                        Text(
                            text = week.label,
                            style = tnumLabel.copy(fontSize = 12.sp),
                            color = SonareColor.TextTertiary,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
            InsightNote("Wochenschnitt deiner bewerteten Antworten · letzte 8 Wochen")
        }
      }
    }
}
