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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Du insights: streak calendar + evaluated-proficiency trend.
 * Editorial style: graphite surfaces, tabular numerals, one lime accent.
 * The calendar shows real recorded activity; the chart only ever plots
 * evaluated, valid observations — never XP, minutes or completions.
 */

private val tnumLabel
    @Composable get() = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

@Composable
fun StreakCalendarCard(
    streakDays: Int,
    dailyActivity: List<DailyActivityEntity>
) {
    val palette = LocalVibePalette.current
    val lime = palette.accentFor(DsMood.PRIMARY)
    val activeDays = remember(dailyActivity) {
        dailyActivity.filter { it.activityCount > 0 }.map { it.epochDay }.toSet()
    }
    // API-24-safe date math (no java.time/desugaring): local-midnight
    // "epoch days" are used consistently for grid, today and activity keys.
    val todayCal = remember { zeroedLocalCalendar() }
    val todayEpochDay = remember { todayCal.timeInMillis / DAY_MS }
    val monthLabel = remember {
        SimpleDateFormat("MMMM yyyy", Locale.GERMANY).format(todayCal.time)
    }
    val monthGrid = remember {
        val first = zeroedLocalCalendar().apply { set(Calendar.DAY_OF_MONTH, 1) }
        val leadingBlanks = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday first
        val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstEpochDay = first.timeInMillis / DAY_MS
        Triple(leadingBlanks, daysInMonth, firstEpochDay)
    }

    DsCard {
        DsSectionHeader(
            title = "Dein Rhythmus",
            trailing = {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
                ) {
                    Text(
                        text = "$streakDays",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = lime
                    )
                    Text(
                        text = "Tage in Folge",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        )
        Text(
            text = monthLabel.replaceFirstChar { it.uppercase(Locale.GERMAN) },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("M", "D", "M", "D", "F", "S", "S").forEach { label ->
                Text(
                    text = label,
                    style = tnumLabel,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        val totalCells = monthGrid.first + monthGrid.second
        val rows = (totalCells + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(rows) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(7) { col ->
                        val cellIndex = row * 7 + col
                        val day = cellIndex - monthGrid.first + 1
                        if (day < 1 || day > monthGrid.second) {
                            Box(modifier = Modifier.weight(1f).height(34.dp))
                        } else {
                            val cellEpochDay = monthGrid.third + (day - 1)
                            val isToday = cellEpochDay == todayEpochDay
                            val isFuture = cellEpochDay > todayEpochDay
                            val isActive = activeDays.contains(cellEpochDay)
                            val bg = when {
                                isActive -> lime
                                else -> palette.cardSurface
                            }
                            val borderColor = when {
                                isToday && !isActive -> lime
                                else -> androidx.compose.ui.graphics.Color.Transparent
                            }
                            val textColor = when {
                                isActive -> palette.canvasBg
                                isFuture -> palette.textSecondary.copy(alpha = 0.4f)
                                else -> palette.textSecondary
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(bg)
                                    .border(1.dp, borderColor, RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$day",
                                    style = tnumLabel.copy(
                                        fontWeight = if (isActive || isToday) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Box(modifier = Modifier.width(10.dp).height(10.dp).clip(RoundedCornerShape(3.dp)).background(lime))
                Text("aktiv", style = tnumLabel, color = palette.textSecondary)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Box(modifier = Modifier.width(10.dp).height(10.dp).clip(RoundedCornerShape(3.dp)).border(1.dp, lime, RoundedCornerShape(3.dp)))
                Text("heute", style = tnumLabel, color = palette.textSecondary)
            }
        }
    }
}

private const val DAY_MS = 86_400_000L

private fun zeroedLocalCalendar(): Calendar = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

private data class WeekPoint(val label: String, val average: Int?)

@Composable
fun ProficiencyTrendCard(
    learningObservations: List<LearningObservationEntity>
) {
    val palette = LocalVibePalette.current
    val lime = palette.accentFor(DsMood.PRIMARY)
    val labelFormat = remember { SimpleDateFormat("d. MMM", Locale.GERMANY) }

    val weeks = remember(learningObservations) {
        // API-24-safe week bucketing: Monday-first, Calendar arithmetic so
        // DST weeks stay correct, timestamps compared in millis.
        val currentWeekStart = zeroedLocalCalendar().apply {
            add(Calendar.DAY_OF_YEAR, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
        }
        (7 downTo 0).map { back ->
            val startCal = (currentWeekStart.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, -back)
            }
            val endExclusive = ((startCal.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, 1)
            }).timeInMillis
            val scores = learningObservations.filter { obs ->
                if (!obs.isValid) return@filter false
                obs.scorePercent ?: return@filter false
                obs.createdAt >= startCal.timeInMillis && obs.createdAt < endExclusive
            }.mapNotNull { it.scorePercent }
            WeekPoint(
                label = labelFormat.format(Date(startCal.timeInMillis)),
                average = scores.takeIf { it.isNotEmpty() }?.average()?.toInt()
            )
        }
    }
    val evaluatedWeeks = weeks.count { it.average != null }

    DsCard {
        DsSectionHeader(
            title = "Dein Fortschritt",
            trailing = {
                weeks.lastOrNull { it.average != null }?.let { latest ->
                    Text(
                        text = "Ø ${latest.average}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = lime
                    )
                }
            }
        )
        if (evaluatedWeeks < 2) {
            Text(
                text = "Noch zu wenige bewertete Antworten für eine Kurve. Sobald dein Coach mehrere Wochen bewertet hat, siehst du hier deinen Verlauf.",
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
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(palette.cardSurface),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (week.average != null) {
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height((88 * week.average / 100).dp.coerceAtLeast(4.dp))
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(lime)
                                )
                            }
                        }
                        Text(
                            text = week.label,
                            style = tnumLabel.copy(fontSize = 9.sp),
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
        }
    }
}
