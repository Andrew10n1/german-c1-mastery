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
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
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
    val today = remember { LocalDate.now() }
    val month = YearMonth.from(today)
    val firstOfMonth = month.atDay(1)
    val leadingBlanks = firstOfMonth.dayOfWeek.value - 1 // Monday first
    val monthLabel = firstOfMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN))
    val todayEpochDay = today.toEpochDay()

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
        val totalCells = leadingBlanks + month.lengthOfMonth()
        val rows = (totalCells + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(rows) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(7) { col ->
                        val cellIndex = row * 7 + col
                        val day = cellIndex - leadingBlanks + 1
                        if (day < 1 || day > month.lengthOfMonth()) {
                            Box(modifier = Modifier.weight(1f).height(34.dp))
                        } else {
                            val date = month.atDay(day)
                            val isToday = date == today
                            val isFuture = date.isAfter(today)
                            val isActive = activeDays.contains(date.toEpochDay())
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

private data class WeekPoint(val label: String, val average: Int?)

@Composable
fun ProficiencyTrendCard(
    learningObservations: List<LearningObservationEntity>
) {
    val palette = LocalVibePalette.current
    val lime = palette.accentFor(DsMood.PRIMARY)
    val zone = remember { ZoneId.systemDefault() }
    val weekFields = WeekFields.of(Locale.GERMANY)
    val labelFormat = remember { DateTimeFormatter.ofPattern("d. MMM", Locale.GERMAN) }

    val weeks = remember(learningObservations) {
        val today = LocalDate.now()
        val currentWeekStart = today.with(weekFields.dayOfWeek(), 1L)
        (7 downTo 0).map { back ->
            val weekStart = currentWeekStart.minusWeeks(back.toLong())
            val weekEnd = weekStart.plusDays(6)
            val scores = learningObservations.filter { obs ->
                if (!obs.isValid) return@filter false
                val score = obs.scorePercent ?: return@filter false
                val date = java.time.Instant.ofEpochMilli(obs.createdAt).atZone(zone).toLocalDate()
                !date.isBefore(weekStart) && !date.isAfter(weekEnd)
            }.mapNotNull { it.scorePercent }
            WeekPoint(
                label = weekStart.format(labelFormat),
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
