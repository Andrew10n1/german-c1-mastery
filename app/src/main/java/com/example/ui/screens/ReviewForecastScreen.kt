package com.example.ui.screens

import com.example.ui.ds.screenHeading
import com.example.ui.ds.GlassPanel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.reviewforecast.ReviewForecast
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DsSpace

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
        title = "Die nächsten 7 Tage.",
        subtitle = "Fällige Wiederholungen deiner gespeicherten Wörter, bevor die Welle dich trifft.",
        onBack = onBack,
        modifier = modifier,
    ) {
        GlassPanel {
            Text(
                text = "HEUTE · GESPEICHERTE WÖRTER",
                style = MaterialTheme.typography.labelSmall,
                color = DaylightColors.Cream,
            )
            Text(
                text = "${forecast.dueToday} fällig",
                style = MaterialTheme.typography.headlineMedium,
                color = DaylightColors.Ivory,
                modifier = Modifier.screenHeading(),
            )
            Text(
                text = "Diese Woche insgesamt ${forecast.weekTotal}. Ein ruhiges Tempo wären ${forecast.suggestedDailyPace} pro Tag.",
                style = MaterialTheme.typography.bodyMedium,
                color = DaylightColors.Ivory.copy(alpha = 0.92f),
            )
        }

        if (forecast.dueToday > 0) {
            DaylightPrimaryButton(
                text = "Wiederholungen starten",
                onClick = onStartReview,
                testTag = "forecast-start-review",
            )
        }

        GlassPanel {
            Text(
                text = "7-TAGE-BLICK",
                style = MaterialTheme.typography.labelSmall,
                color = DaylightColors.Cream,
            )
            val maxCount = (forecast.days.maxOfOrNull { it.dueCount } ?: 0).coerceAtLeast(1)
            forecast.days.forEach { day ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
                ) {
                    Text(
                        text = dayLabel(day.dayOffset),
                        style = MaterialTheme.typography.labelMedium,
                        color = DaylightColors.Ivory.copy(alpha = 0.92f),
                        modifier = Modifier.width(52.dp),
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .weight((day.dueCount.toFloat() / maxCount).coerceAtLeast(0.02f))
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (day.overloaded) DaylightColors.Sprechen else DaylightColors.Hoeren
                            ),
                    )
                    Text(
                        text = "${day.dueCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = DaylightColors.Ivory,
                    )
                }
            }
            forecast.firstOverloadedDay?.let { offset ->
                Text(
                    text = "${dayLabel(offset)} wird voll (mehr als ${forecast.dailyCapacity} pro Tag). Verteile vorher ein paar Wiederholungen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DaylightColors.Lesen,
                    maxLines = 2,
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
