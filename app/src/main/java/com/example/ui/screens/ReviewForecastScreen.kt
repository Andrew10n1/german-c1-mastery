package com.example.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.reviewforecast.ReviewForecast
import com.example.ui.ds.AppButton
import com.example.ui.ds.SonareColor

/**
 * SRS-Prognose screen — Lane H, 2 Dec 2026 (Instinct). Saved-word label,
 * caller-supplied capacity and review link 3 Dec 2026 (Instinct).
 * UNCOMPILED locally.
 *
 * Seven-day review-load outlook for the learner's SAVED WORDS (the SRS cards
 * behind Mein Wortschatz): one bar per day, overload marker against the
 * caller-supplied daily capacity, steady pace suggestion, and a button that
 * starts the actual review. The caller computes the [ReviewForecast] from
 * real due-dates; this screen renders only.
 */
@Composable
fun ReviewForecastScreen(
    forecast: ReviewForecast,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onStartReview: () -> Unit = {},
) {
    LaneHDaylightScreen(
        kicker = "Wiederhol-Prognose",
        hero = LaneHHero.FORECAST,
        showScene = false,
        title = "Die nächsten 7 Tage.",
        onBack = onBack,
        modifier = modifier,
    ) {
        InsightLead(
            kicker = "Heute · gespeicherte Wörter",
            headline = "${forecast.dueToday} fällig",
            support = "Diese Woche insgesamt ${forecast.weekTotal}. Ein ruhiges Tempo wären ${forecast.suggestedDailyPace} pro Tag.",
        )

        if (forecast.dueToday > 0) {
            AppButton(text = "Wiederholungen starten", onClick = onStartReview, tag = "forecast-start-review")
        }

        InsightSection("7-Tage-Blick") {
            val maxCount = (forecast.days.maxOfOrNull { it.dueCount } ?: 0).coerceAtLeast(1)
            forecast.days.forEach { day ->
                InsightBarRow(
                    label = dayLabel(day.dayOffset),
                    value = "${day.dueCount}",
                    fraction = day.dueCount.toFloat() / maxCount,
                    emphasised = day.overloaded,
                    labelWidth = 64.dp,
                )
            }
            forecast.firstOverloadedDay?.let { offset ->
                Text(
                    text = "${dayLabel(offset)} wird voll (mehr als ${forecast.dailyCapacity} pro Tag). Verteile vorher ein paar Wiederholungen.",
                    style = InsightBodyStyle,
                    color = SonareColor.AccentText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun dayLabel(offset: Int): String = when (offset) {
    0 -> "Heute"
    1 -> "Morgen"
    else -> "+$offset Tage"
}
