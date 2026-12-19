package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.ProgressSeries
import com.example.domain.engine.SpeakingProgress
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import java.util.Locale

/**
 * "Sprechen im Verlauf": compact card under the other Verlauf charts. One sparkline row per measured dimension of the
 * Nachsprechen / Nacherzählen attempts. Everything shown is computed on the device from the speech recogniser's output
 * ([SpeakingProgress]); no AI score, no CEFR level. Under [SpeakingProgress.MIN_ATTEMPTS] attempts only an honest empty state.
 */
@Composable
internal fun SpeakingTrendCard(summary: SpeakingProgress.Summary, modifier: Modifier = Modifier) {
    InsightSection("Sprechen im Verlauf", modifier = modifier.testTag("speaking_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(SonareSpace.md), modifier = Modifier.padding(top = SonareSpace.xs)) {
            if (!summary.enough) {
                Text(
                    "Noch zu wenig Daten",
                    style = SonareType.title3,
                    color = SonareColor.TextPrimary,
                    modifier = Modifier.testTag("speaking_empty")
                )
                Text(
                    if (summary.totalAttempts == 0) "Noch keine Sprechversuche. Der Verlauf entsteht aus Nachsprechen und Nacherzählen (Hörbuch)."
                    else "Bisher ${summary.totalAttempts} ${if (summary.totalAttempts == 1) "Sprechversuch" else "Sprechversuche"}. " +
                        "Verlauf ab ${SpeakingProgress.MIN_ATTEMPTS} Versuchen.",
                    style = InsightBodyStyle, color = SonareColor.TextSecondary,
                    modifier = Modifier.testTag("speaking_empty_note")
                )
            } else {
                summary.dimensions.filter { it.attempts > 0 }.forEach { SpeakingRow(it) }
            }
            InsightNote(
                "Grundlage: Spracherkennung auf diesem Gerät, ${summary.totalAttempts} ${if (summary.totalAttempts == 1) "Versuch" else "Versuche"}. " +
                    "Kein Sprachniveau und keine Bewertung der Kohärenz.",
                modifier = Modifier.testTag("speaking_note")
            )
        }
    }
}

internal fun speakingValueText(dim: SpeakingProgress.Dimension, v: Double): String = when (dim) {
    SpeakingProgress.Dimension.FILLERS -> String.format(Locale.GERMANY, "%.1f", v) + " " + dim.unitDe
    else -> "${Math.round(v)} ${dim.unitDe}"
}

internal fun speakingTrendText(t: SpeakingProgress.DimensionTrend): String? {
    val dir = t.direction ?: return null
    val better = t.dimension.higherIsBetter
    return when (dir) {
        SpeakingProgress.Direction.FLAT -> "ähnlich wie davor"
        SpeakingProgress.Direction.UP -> if (better == false) "höher als davor" else if (better == true) "besser als davor" else "höher als davor"
        SpeakingProgress.Direction.DOWN -> if (better == false) "niedriger als davor" else if (better == true) "schwächer als davor" else "niedriger als davor"
    }.let { "$it (28 Tage)" }
}

@Composable
private fun SpeakingRow(t: SpeakingProgress.DimensionTrend) {
    val tag = "speaking_${t.dimension.name.lowercase()}"
    var showValues by rememberSaveable(tag) { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().testTag("${tag}_row"), verticalArrangement = Arrangement.spacedBy(SonareSpace.xs)) {
        Text(t.dimension.labelDe, style = SonareType.uiHeading, color = SonareColor.TextPrimary)
        Text(
            if (t.dimension.measured) "Gemessen" else "Schätzung",
            style = InsightCaptionStyle.copy(fontWeight = FontWeight.SemiBold), color = SonareColor.TextSecondary,
            modifier = Modifier.testTag("${tag}_label")
        )
        val latest = t.series.points.lastOrNull { it.value != null }?.value
        val shown = t.recentMean ?: latest
        if (shown != null) {
            Text(
                (if (t.recentMean != null) "Ø 28 Tage: " else "Zuletzt: ") + speakingValueText(t.dimension, shown) +
                    (speakingTrendText(t)?.let { " · $it" } ?: ""),
                style = InsightBodyStyle, color = SonareColor.TextSecondary, modifier = Modifier.testTag("${tag}_value")
            )
        }
        if (t.series.state == ProgressSeries.State.OK && latest != null) {
            val lastMeasured = t.series.points.last { it.value != null }
            SpeakingSparkline(
                t.series.points,
                "${t.dimension.labelDe} pro Woche, eigene Skala. Letzter Wochenwert: " +
                    "${speakingValueText(t.dimension, latest)} ab ${weekDate(lastMeasured.weekStartEpochDay)}.",
                Modifier.testTag("${tag}_chart")
            )
            DsGhostAction(
                text = if (showValues) "Wochenwerte ausblenden: ${t.dimension.labelDe}" else "Wochenwerte lesen: ${t.dimension.labelDe}",
                onClick = { showValues = !showValues }, testTag = "${tag}_weeks_toggle"
            )
            if (showValues) Column(Modifier.fillMaxWidth().testTag("${tag}_weeks"), verticalArrangement = Arrangement.spacedBy(SonareSpace.xs)) {
                t.series.points.asReversed().forEach { point ->
                    val value = point.value?.let { speakingValueText(t.dimension, it) } ?: "Kein Wert"
                    Text("Woche ab ${weekDate(point.weekStartEpochDay)}: $value", style = InsightBodyStyle, color = SonareColor.TextPrimary)
                }
            }
        } else {
            Text("Noch zu wenig Daten für den Verlauf (${t.attempts} Versuche).", style = InsightCaptionStyle, color = SonareColor.TextTertiary,
                modifier = Modifier.testTag("${tag}_short"))
        }
    }
}

/** Small weekly line, auto-scaled to its own values; a null week breaks the line (nothing interpolated). */
@Composable
internal fun SpeakingSparkline(points: List<ProgressSeries.WeekPoint>, description: String, modifier: Modifier = Modifier) {
    val line = SonareColor.Accent
    val grid = SonareColor.Hairline
    val values = points.mapNotNull { it.value }
    val lo = values.minOrNull() ?: 0.0
    val hi = values.maxOrNull() ?: 1.0
    val span = hi - lo
    val lastMeasured = points.indexOfLast { it.value != null }
    Canvas(modifier.fillMaxWidth().height(44.dp).semantics { contentDescription = description }) {
        val pad = 6.dp.toPx()
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad
        drawLine(grid, Offset(pad, size.height - pad), Offset(size.width - pad, size.height - pad), strokeWidth = 1.dp.toPx())
        fun x(i: Int) = pad + if (points.size <= 1) w / 2 else w * i / (points.size - 1)
        fun y(v: Double) = if (span > 1e-9) (pad + h * (1.0 - (v - lo) / span)).toFloat() else pad + h / 2
        var prev: Offset? = null
        points.forEachIndexed { i, p ->
            val v = p.value
            if (v == null) { prev = null; return@forEachIndexed }
            val o = Offset(x(i), y(v))
            prev?.let { drawLine(line, it, o, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round) }
            drawCircle(line, radius = if (i == lastMeasured) 4.5.dp.toPx() else 3.dp.toPx(), center = o)
            prev = o
        }
    }
}
