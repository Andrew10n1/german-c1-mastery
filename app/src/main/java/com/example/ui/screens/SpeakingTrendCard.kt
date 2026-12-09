package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.GlassPanel
import com.example.ui.theme.LocalVibePalette
import java.util.Locale

/**
 * "Sprechen im Verlauf": compact card under the other Verlauf charts. One sparkline row per measured dimension of the
 * Nachsprechen / Nacherzählen attempts. Everything shown is computed on the device from the speech recogniser's output
 * ([SpeakingProgress]); no AI score, no CEFR level. Under [SpeakingProgress.MIN_ATTEMPTS] attempts only an honest empty state.
 */
@Composable
internal fun SpeakingTrendCard(summary: SpeakingProgress.Summary, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    GlassPanel(modifier = modifier.testTag("speaking_card")) {
        DsSectionHeader(title = "Sprechen im Verlauf")
        if (!summary.enough) {
            Text(
                "Noch zu wenig Daten",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                modifier = Modifier.padding(top = 8.dp).testTag("speaking_empty")
            )
            Text(
                if (summary.totalAttempts == 0) "Noch keine Sprechversuche. Der Verlauf entsteht aus Nachsprechen und Nacherzählen (Hörbuch)."
                else "Bisher ${summary.totalAttempts} Sprechversuch(e). Ab ${SpeakingProgress.MIN_ATTEMPTS} Versuchen zeige ich die Entwicklung.",
                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
                modifier = Modifier.padding(top = 6.dp).testTag("speaking_empty_note")
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm), modifier = Modifier.padding(top = 8.dp)) {
                summary.dimensions.filter { it.attempts > 0 }.forEach { SpeakingRow(it) }
            }
        }
        Text(
            "Gemessen aus der Spracherkennung auf dem Gerät, ${summary.totalAttempts} Versuche insgesamt. Keine KI-Bewertung und kein Sprachniveau. " +
                "Kohärenz wird nicht gemessen.",
            style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
            modifier = Modifier.padding(top = 8.dp).testTag("speaking_note")
        )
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
    val palette = LocalVibePalette.current
    val tag = "speaking_${t.dimension.name.lowercase()}"
    Column(modifier = Modifier.testTag("${tag}_row"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t.dimension.labelDe, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, modifier = Modifier.weight(1f))
            DsPill(text = if (t.dimension.measured) "Gemessen" else "Schätzung", mood = DsMood.NEUTRAL, modifier = Modifier.testTag("${tag}_label"))
        }
        val latest = t.series.points.lastOrNull { it.value != null }?.value
        val shown = t.recentMean ?: latest
        if (shown != null) {
            Text(
                (if (t.recentMean != null) "Ø 28 Tage: " else "Zuletzt: ") + speakingValueText(t.dimension, shown) +
                    (speakingTrendText(t)?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.testTag("${tag}_value")
            )
        }
        if (t.series.state == ProgressSeries.State.OK) {
            val firstLabel = weekLabel(t.series.points.first().weekStartEpochDay)
            SpeakingSparkline(
                t.series.points,
                "${t.dimension.labelDe} pro Woche, Wochenmittel. Zuletzt ${latest?.let { speakingValueText(t.dimension, it) } ?: "kein Wert"}; Woche ab $firstLabel bis aktuelle Woche.",
                Modifier.testTag("${tag}_chart")
            )
        } else {
            Text("Noch zu wenig Daten für den Verlauf (${t.attempts} Versuche).", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
                modifier = Modifier.testTag("${tag}_short"))
        }
    }
}

/** Small weekly line, auto-scaled to its own values; a null week breaks the line (nothing interpolated). */
@Composable
internal fun SpeakingSparkline(points: List<ProgressSeries.WeekPoint>, description: String, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    val line = palette.primaryAccent
    val grid = palette.textSecondary.copy(alpha = 0.25f)
    val values = points.mapNotNull { it.value }
    val lo = values.minOrNull() ?: 0.0
    val hi = values.maxOrNull() ?: 1.0
    val span = (hi - lo).takeIf { it > 1e-9 } ?: 1.0
    Canvas(modifier.fillMaxWidth().height(44.dp).semantics { contentDescription = description }) {
        val pad = 6.dp.toPx()
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad
        drawLine(grid, Offset(pad, size.height - pad), Offset(size.width - pad, size.height - pad), strokeWidth = 1.dp.toPx())
        fun x(i: Int) = pad + if (points.size <= 1) w / 2 else w * i / (points.size - 1)
        fun y(v: Double) = (pad + h * (1.0 - (v - lo) / span)).toFloat()
        var prev: Offset? = null
        points.forEachIndexed { i, p ->
            val v = p.value
            if (v == null) { prev = null; return@forEachIndexed }
            val o = Offset(x(i), y(v))
            prev?.let { drawLine(line, it, o, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round) }
            drawCircle(line, radius = 3.dp.toPx(), center = o)
            prev = o
        }
    }
}
