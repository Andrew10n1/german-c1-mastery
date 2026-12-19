package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.FsrsPersonalizationStore
import com.example.domain.engine.LevelHistoryStore
import com.example.domain.engine.ListeningTime
import com.example.domain.engine.ListeningTimeStore
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.ProgressSeries
import com.example.domain.engine.SpeakingAttemptStore
import com.example.domain.engine.SpeakingProgress
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/**
 * "Verlauf" (8 Dec 2026): weekly charts of vocabulary retention, listening minutes and the estimated level, drawn on a
 * Compose Canvas (no chart library). All numbers come from [ProgressSeries]; this file only loads and draws. Every chart
 * carries its label ("Schätzung" where a value is inferred) and a data note. Under the minimum sample no chart is drawn,
 * only an honest empty state with the note.
 */

/** Everything the Verlauf section shows, loaded once. */
internal data class VerlaufData(
    val retention: ProgressSeries.Retention?,
    val listening: ProgressSeries.Series,
    val level: ProgressSeries.Series,
    val latestLevel: ProgressSeries.LevelMeasurement?,
    val speaking: SpeakingProgress.Summary = SpeakingProgress.EMPTY
) {
    companion object {
        /** Reads the three history sources under [filesDir]. Blocking file IO: call off the main thread. */
        fun load(filesDir: File, nowMs: Long, tz: TimeZone): VerlaufData {
            // A thrown read failure is not a week with zero recorded reviews.
            val retention = try {
                ProgressSeries.retention(FsrsPersonalizationStore(File(filesDir, "fsrs")).loadReviews(), nowMs, tz)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val dir = ListeningTime.progressDir(filesDir)
            val level = LevelHistoryStore(dir).load()
            return VerlaufData(
                retention = retention,
                listening = ProgressSeries.listening(ListeningTimeStore(dir).load(), nowMs, tz),
                level = ProgressSeries.level(level, nowMs, tz),
                latestLevel = level.lastOrNull { it.calibrated },
                speaking = SpeakingProgress.summarize(SpeakingAttemptStore(dir).load(), nowMs, tz)
            )
        }
    }
}

/** "d.M." of a week start, for the chart's time axis. Pure; uses UTC because [epochDay] is already a local calendar day. */
internal fun weekLabel(epochDay: Long): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.timeInMillis = epochDay * ProgressSeries.DAY_MS
    return "${cal.get(Calendar.DAY_OF_MONTH)}.${cal.get(Calendar.MONTH) + 1}."
}

internal fun percentText(share: Double): String = "${Math.round(share * 100)} %"

internal fun weekDate(epochDay: Long): String {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    calendar.timeInMillis = epochDay * ProgressSeries.DAY_MS
    return "${weekLabel(epochDay)}${calendar.get(Calendar.YEAR)}"
}

private fun listeningDuration(seconds: Int): String = when {
    seconds == 0 -> "0 Min."
    seconds < 60 -> "$seconds Sek."
    seconds % 60 == 0 -> "${seconds / 60} Min."
    else -> "${seconds / 60} Min. ${seconds % 60} Sek."
}

@Composable
internal fun VerlaufSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }
    val result by produceState<Result<VerlaufData>?>(null, context, reload) {
        value = null
        value = withContext(Dispatchers.IO) {
            runCatching { VerlaufData.load(context.applicationContext.filesDir, System.currentTimeMillis(), TimeZone.getDefault()) }
        }
    }
    val loaded = result
    when {
        loaded == null -> InsightLoading(label = "Verlauf wird geladen.", tag = "verlauf_loading", modifier = modifier)
        loaded.isFailure -> InsightError(
            title = "Der Verlauf lässt sich nicht laden.",
            body = "Die gespeicherten Lernspuren konnten nicht gelesen werden. Deine Daten sind unverändert.",
            onRetry = { reload++ },
            modifier = modifier,
            tag = "verlauf_error",
        )
        else -> VerlaufContent(loaded.getOrThrow(), modifier, onRetry = { reload++ })
    }
}

@Composable
internal fun VerlaufContent(data: VerlaufData, modifier: Modifier = Modifier, onRetry: () -> Unit = {}) {
    Column(modifier = modifier.testTag("verlauf_section"), verticalArrangement = Arrangement.spacedBy(SonareSpace.xxl)) {
        if (data.retention == null) {
            InsightError("Wortverlauf nicht geladen", "Deine gespeicherten Wiederholungen konnten nicht gelesen werden.",
                onRetry, tag = "verlauf_retention_unavailable")
        } else {
            RetentionPanel(data.retention)
        }
        ListeningPanel(data.listening)
        LevelPanel(data.level, data.latestLevel)
        SpeakingTrendCard(data.speaking)
    }
}

/** One chart section, flat: title over a hairline, a quiet type label, the headline reading, the chart, the data note. */
@Composable
private fun ChartPanel(
    title: String,
    label: String,
    tag: String,
    series: ProgressSeries.Series,
    summary: String?,
    extra: String? = null,
    valueText: (ProgressSeries.WeekPoint) -> String,
    chart: @Composable () -> Unit
) {
    var showWeeks by rememberSaveable(tag) { mutableStateOf(false) }
    val largeText = LocalDensity.current.fontScale > 1.2f
    InsightSection(title, modifier = Modifier.testTag("verlauf_${tag}_panel")) {
        Column(verticalArrangement = Arrangement.spacedBy(SonareSpace.sm), modifier = Modifier.padding(top = SonareSpace.xs)) {
            Text(
                label, style = InsightCaptionStyle.copy(fontWeight = FontWeight.SemiBold), color = SonareColor.TextTertiary,
                modifier = Modifier.testTag("verlauf_${tag}_label")
            )
            if (summary != null) {
                Text(summary, style = SonareType.uiHeading, color = SonareColor.TextPrimary, modifier = Modifier.testTag("verlauf_${tag}_summary"))
            }
            if (extra != null) {
                Text(extra, style = InsightBodyStyle, color = SonareColor.TextSecondary, modifier = Modifier.testTag("verlauf_${tag}_range"))
            }
            if (series.state == ProgressSeries.State.OK) {
                chart()
                val firstLabel = weekLabel(series.points.first().weekStartEpochDay)
                if (largeText) Text("Von $firstLabel bis zur aktuellen Woche", style = InsightCaptionStyle, color = SonareColor.TextSecondary)
                else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Woche ab $firstLabel", style = InsightCaptionStyle, color = SonareColor.TextTertiary, modifier = Modifier.weight(1f))
                    Text("aktuelle Woche", style = InsightCaptionStyle, color = SonareColor.TextTertiary)
                }
                DsGhostAction(if (showWeeks) "Wochenwerte ausblenden" else "Wochenwerte lesen",
                    { showWeeks = !showWeeks }, testTag = "verlauf_${tag}_weeks_toggle")
                if (showWeeks) Column(Modifier.testTag("verlauf_${tag}_weeks"), verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)) {
                    series.points.asReversed().forEach { point ->
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Woche ab ${weekDate(point.weekStartEpochDay)}", style = InsightCaptionStyle, color = SonareColor.TextTertiary)
                            Text(if (point.value == null) "Kein Wert" else valueText(point), style = InsightBodyStyle,
                                color = SonareColor.TextPrimary, modifier = Modifier.testTag("verlauf_${tag}_value_${point.weekStartEpochDay}"))
                        }
                    }
                }
            } else {
                Text(
                    if (series.state == ProgressSeries.State.NO_DATA) "Noch keine Daten" else "Noch zu wenig Daten",
                    style = SonareType.title3,
                    color = SonareColor.TextPrimary,
                    modifier = Modifier.testTag("verlauf_${tag}_empty")
                )
            }
            InsightNote(series.noteDe, modifier = Modifier.testTag("verlauf_${tag}_note"))
        }
    }
}

@Composable
private fun RetentionPanel(r: ProgressSeries.Retention) {
    fun line(w: ProgressSeries.RetentionWindow): String = w.share?.let { "Letzte ${w.days} Tage: ${percentText(it)} erinnert (${w.recalls} Wiederholungen)" }
        ?: "Letzte ${w.days} Tage: zu wenig Daten (${w.recalls} von ${ProgressSeries.MIN_WINDOW_RECALLS} nötigen Wiederholungen)"
    ChartPanel(
        title = "Wörter behalten",
        label = "Schätzung",
        tag = "retention",
        series = r.series,
        summary = if (r.series.state == ProgressSeries.State.NO_DATA) null else line(r.last30) + "\n" + line(r.last90),
        valueText = { "${percentText(requireNotNull(it.value))} geschätzt · ${it.sample} Wiederholungen" }
    ) {
        WeeklyLineChart(
            points = r.series.points,
            yMin = 0.0,
            yMax = 1.0,
            gridLines = listOf(0.0 to "0 %", 0.5 to "50 %", 1.0 to "100 %"),
            description = "Anteil erinnerter Wiederholungen pro Woche, Schätzung. " + describe(r.series.points) { percentText(it) },
            modifier = Modifier.testTag("verlauf_retention_chart")
        )
    }
}

@Composable
private fun ListeningPanel(s: ProgressSeries.Series) {
    val thisWeek = s.points.lastOrNull()?.takeIf { it.value != null }
    ChartPanel(
        title = "Hörzeit pro Woche",
        label = "Gemessen",
        tag = "listening",
        series = s,
        summary = if (s.state == ProgressSeries.State.OK && thisWeek != null) "Diese Woche: ${listeningDuration(thisWeek.sample)}" else null,
        valueText = { listeningDuration(it.sample) }
    ) {
        WeeklyBarChart(
            points = s.points,
            description = "Hörzeit pro Woche. " + describe(s.points) { listeningDuration(Math.round(it * 60).toInt()) },
            modifier = Modifier.testTag("verlauf_listening_chart")
        )
    }
}

@Composable
private fun LevelPanel(s: ProgressSeries.Series, latest: ProgressSeries.LevelMeasurement?) {
    val grid = PlacementCat.Band.entries.filter { it.lowerTheta.isFinite() && it.lowerTheta in LEVEL_Y_MIN..LEVEL_Y_MAX }
        .map { it.lowerTheta to it.labelDe }
    ChartPanel(
        title = "Geschätztes Niveau",
        label = "Schätzung",
        tag = "level",
        series = s,
        summary = latest?.let { "Letzte Einstufung: ${ProgressSeries.bandLabelFor(it.theta)} (Schätzung)" },
        extra = latest?.let { com.example.domain.engine.CheckIn.rangeSentence(it.theta, it.standardError) },
        valueText = { "${ProgressSeries.bandLabelFor(requireNotNull(it.value))} (Schätzung)" }
    ) {
        WeeklyLineChart(
            points = s.points,
            yMin = LEVEL_Y_MIN,
            yMax = LEVEL_Y_MAX,
            gridLines = grid,
            description = "Geschätztes Niveau pro Woche aus der Einstufung, Schätzung. " + describe(s.points) { ProgressSeries.bandLabelFor(it) },
            modifier = Modifier.testTag("verlauf_level_chart")
        )
    }
}

private const val LEVEL_Y_MIN = -2.0
private const val LEVEL_Y_MAX = 2.0

private fun describe(points: List<ProgressSeries.WeekPoint>, fmt: (Double) -> String): String {
    val filled = points.filter { it.value != null }
    if (filled.isEmpty()) return "Keine Werte."
    val last = filled.last()
    return "${filled.size} Wochen mit Werten, zuletzt ${fmt(last.value!!)} in der Woche ab ${weekLabel(last.weekStartEpochDay)}."
}

/**
 * Line over weeks. A null point is a gap: the line breaks, nothing is interpolated. [gridLines] are y values with their label.
 */
@Composable
internal fun WeeklyLineChart(
    points: List<ProgressSeries.WeekPoint>,
    yMin: Double,
    yMax: Double,
    gridLines: List<Pair<Double, String>>,
    description: String,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 12.sp, color = SonareColor.TextTertiary)
    val line = SonareColor.Accent
    val grid = SonareColor.Hairline
    val labels = gridLines.map { (value, text) -> value to measurer.measure(text, labelStyle) }
    val chartHeight = if (LocalDensity.current.fontScale > 1.2f) 175.dp else 150.dp
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .semantics { contentDescription = description }
    ) {
        val left = maxOf(44.dp.toPx(), (labels.maxOfOrNull { it.second.size.width } ?: 0) + 8.dp.toPx())
        val pad = 8.dp.toPx()
        val w = size.width - left - pad
        if (w <= 0) return@Canvas
        val h = size.height - 2 * pad
        fun y(v: Double): Float = (pad + h * (1.0 - ((v - yMin) / (yMax - yMin)).coerceIn(0.0, 1.0))).toFloat()
        fun x(i: Int): Float = left + if (points.size <= 1) w / 2 else w * i / (points.size - 1)
        labels.forEach { (v, m) ->
            val gy = y(v)
            drawLine(grid, Offset(left, gy), Offset(size.width - pad, gy), strokeWidth = 1.dp.toPx())
            drawText(m, topLeft = Offset(0f, (gy - m.size.height / 2f).coerceIn(0f, (size.height - m.size.height).coerceAtLeast(0f))))
        }
        var prev: Offset? = null
        val lastIndex = points.indexOfLast { it.value != null }
        points.forEachIndexed { i, p ->
            val v = p.value
            if (v == null) { prev = null; return@forEachIndexed }
            val o = Offset(x(i), y(v))
            prev?.let { drawLine(line, it, o, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round) }
            drawCircle(line, radius = 4.dp.toPx(), center = o)
            if (i == lastIndex) drawCircle(SonareColor.AccentText, radius = 7.dp.toPx(), center = o, style = Stroke(width = 2.dp.toPx()))
            prev = o
        }
    }
}

/** Bars over weeks; a null point (before the counter existed) draws a short tick, a real zero draws no bar. */
@Composable
internal fun WeeklyBarChart(
    points: List<ProgressSeries.WeekPoint>,
    description: String,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 12.sp, color = SonareColor.TextTertiary)
    val bar = SonareColor.Accent.copy(alpha = 0.55f)
    val barLatest = SonareColor.AccentText
    val grid = SonareColor.Hairline
    val maxValue = niceMax(points.mapNotNull { it.value }.maxOrNull() ?: 0.0)
    val labels = listOf(0.0, maxValue).map { v -> v to measurer.measure("${v.toInt()} min", labelStyle) }
    val largeText = LocalDensity.current.fontScale > 1.2f
    val chartHeight = if (largeText) 175.dp else 150.dp
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .semantics { contentDescription = description }
    ) {
        val left = maxOf(44.dp.toPx(), labels.maxOf { it.second.size.width } + 8.dp.toPx())
        val pad = 8.dp.toPx()
        val w = size.width - left - pad
        if (w <= 0) return@Canvas
        val h = size.height - 2 * pad
        val base = pad + h
        labels.forEach { (v, m) ->
            val gy = (base - h * (v / maxValue)).toFloat()
            drawLine(grid, Offset(left, gy), Offset(size.width - pad, gy), strokeWidth = 1.dp.toPx())
            drawText(m, topLeft = Offset(0f, (gy - m.size.height / 2f).coerceIn(0f, (size.height - m.size.height).coerceAtLeast(0f))))
        }
        val slot = w / points.size.coerceAtLeast(1)
        val barW = slot * 0.6f
        val lastIndex = points.indexOfLast { (it.value ?: 0.0) > 0 }
        points.forEachIndexed { i, p ->
            val bx = left + slot * i + (slot - barW) / 2
            val v = p.value
            if (v == null) {
                drawLine(grid, Offset(bx, base), Offset(bx + barW, base), strokeWidth = 2.dp.toPx())
            } else if (v > 0) {
                val bh = (h * (v / maxValue)).toFloat().coerceAtLeast(2.dp.toPx())
                drawRoundRect(if (i == lastIndex) barLatest else bar, Offset(bx, base - bh), Size(barW, bh), CornerRadius(3.dp.toPx()))
                if (i == lastIndex && !largeText) {
                    val m = measurer.measure(listeningDuration(p.sample), labelStyle.copy(color = SonareColor.TextPrimary))
                    val far = size.width - pad - m.size.width
                    if (far >= left) drawText(m, topLeft = Offset(
                        (bx + barW / 2 - m.size.width / 2f).coerceIn(left, far),
                        (base - bh - m.size.height - 2.dp.toPx()).coerceAtLeast(0f)
                    ))
                }
            }
        }
    }
}

/** Axis maximum: the next of 10, 20, 30, 60, 120 ... that holds [value]; at least 10. */
internal fun niceMax(value: Double): Double {
    val steps = listOf(10.0, 20.0, 30.0, 60.0, 120.0, 180.0, 300.0, 600.0)
    return steps.firstOrNull { value <= it } ?: (Math.ceil(value / 600.0) * 600.0)
}
