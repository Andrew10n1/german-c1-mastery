package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.local.AppDatabase
import com.example.data.local.SavedWordReviewItem
import com.example.domain.reviewforecast.ReviewCapacity
import com.example.domain.reviewforecast.ReviewForecast
import com.example.domain.reviewforecast.ReviewForecastDay
import com.example.domain.reviewforecast.ReviewForecastEngine
import com.example.ui.ds.AppButton
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import com.example.ui.ds.SonareColor
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.screenHeading
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay

internal interface ForecastData {
    val savedWords: kotlinx.coroutines.flow.Flow<List<SavedWordReviewItem>>
    suspend fun savedReviewTimes(): List<Long>
}

internal class LocalForecastData(private val db: AppDatabase) : ForecastData {
    override val savedWords = db.savedVocabularyDao().observeWords()
    override suspend fun savedReviewTimes() = db.diagnosticDao().getAllObservationsForTask("PERSONAL_VOCAB_SELF_REVIEW")
        .filter { it.evaluatorVersion == "self-report-v1" }.map { it.createdAt }
}

internal data class ForecastRead(val forecast: ReviewForecast, val capacity: ReviewCapacity?, val zone: TimeZone)
private sealed interface ForecastLoad {
    data object Loading : ForecastLoad
    data object Error : ForecastLoad
    data class Ready(val read: ForecastRead) : ForecastLoad
}

@Composable
internal fun ReviewForecastRoute(onBack: () -> Unit, onOpenWords: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val source = remember(context) { LocalForecastData(AppDatabase.getInstance(context)) }
    ForecastRoom(source, onBack, onOpenWords)
}

@Composable
internal fun ForecastRoom(source: ForecastData, onBack: () -> Unit, onOpenWords: () -> Unit,
    nowMs: () -> Long = System::currentTimeMillis, timeZone: () -> TimeZone = TimeZone::getDefault) {
    var reload by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by produceState<ForecastLoad>(ForecastLoad.Loading, source, reload, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            value = ForecastLoad.Loading
            try {
                source.savedWords.collectLatest { words ->
                    val history = try { source.savedReviewTimes() }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { null }
                    val dues = words.mapNotNull { it.nextReviewAt }.filter { it > 0 }
                    while (true) {
                        val now = nowMs()
                        val zone = timeZone()
                        val capacity = history?.let { ReviewForecastEngine.capacity(it.filter { ts -> ts <= now }, now / 1000, zone = zone) }
                        val forecast = ReviewForecastEngine.forecastMillis(dues, now,
                            dailyCapacity = capacity?.count ?: ReviewForecastEngine.DEFAULT_DAILY_CAPACITY, zone = zone)
                        value = ForecastLoad.Ready(ForecastRead(forecast, capacity, zone))
                        val nextDue = dues.filter { it > now }.minOrNull()?.minus(now) ?: Long.MAX_VALUE
                        val midnight = forecast.days[1].startEpochSec * 1000 - now
                        delay(minOf(60_000L, nextDue, midnight).coerceAtLeast(1L))
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { value = ForecastLoad.Error }
        }
    }
    val ready = (state as? ForecastLoad.Ready)?.read
    ForecastFrame(ready?.forecast, onBack, Modifier, onOpenWords, ready?.capacity, ready?.zone ?: timeZone(),
        failure = state == ForecastLoad.Error, onRetry = { reload++ })
}

@Composable
fun ReviewForecastScreen(forecast: ReviewForecast, onBack: () -> Unit, modifier: Modifier = Modifier,
    onStartReview: () -> Unit = {}) {
    ForecastFrame(forecast, onBack, modifier, onStartReview, ReviewCapacity(forecast.dailyCapacity, false), TimeZone.getDefault())
}

@Composable
private fun ForecastFrame(forecast: ReviewForecast?, onBack: () -> Unit, modifier: Modifier, onOpenWords: () -> Unit,
    capacity: ReviewCapacity?, zone: TimeZone, failure: Boolean = false, onRetry: () -> Unit = {}) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val compact = LocalDensity.current.fontScale > 1.25f
    val chapter = rememberSonareCinematicChapter(when { failure -> .17f; forecast == null -> .23f; else -> .32f + selected * .095f })
    val picked = forecast?.days?.firstOrNull { it.dayOffset == selected }
    val labels = remember(zone) { SimpleDateFormat("EEE, d. MMM", Locale.GERMANY).apply { timeZone = zone } }
    Box(modifier.fillMaxSize().testTag("forecast-screen")) {
        EditorialPinnedPracticeRoom("laneh-back", onBack, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 145.dp else 228.dp, if (compact) .52f else .83f,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 42.dp),
                    surfaceTag = "forecast-scene", textLegibilityFade = if (compact) .94f else .82f)
            }
        }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 620.dp).fillMaxSize()) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(start = 21.dp, end = 21.dp, top = 10.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("GESPEICHERTE WÖRTER", style = DaylightLabel, color = SonareColor.AccentText)
                        Text("Die nächsten 7 Tage", style = daylightSerif(if (compact) 30.sp else 39.sp, lineHeightEm = 1.08f), color = SonareColor.TextPrimary,
                            modifier = Modifier.screenHeading())
                        when {
                            failure -> InsightError("Termine nicht geladen", "Die gespeicherten Termine konnten nicht gelesen werden.", onRetry, tag = "forecast-error")
                            forecast == null -> InsightLoading("Termine werden geladen …", "forecast-loading")
                            else -> {
                                val shape = RoundedCornerShape(22.dp)
                                Column(Modifier.fillMaxWidth().clip(shape).background(Immersive.Glass)
                                    .progressFolio(SonareColor.Accent).border(1.dp, SonareColor.Hairline, shape).padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("${forecast.dueToday} jetzt fällig", style = daylightSerif(29.sp), color = SonareColor.TextPrimary,
                                        modifier = Modifier.testTag("forecast-due-now"))
                                    val later = (forecast.days.firstOrNull { it.dayOffset == 0 }?.dueCount ?: 0) - forecast.dueToday
                                    if (later > 0) Text("$later später heute", style = InsightBodyStyle, color = SonareColor.TextSecondary,
                                        modifier = Modifier.testTag("forecast-later-today"))
                                    Text(if (forecast.weekTotal == 0) "Keine gespeicherten Termine in diesem Zeitraum."
                                        else "${forecast.weekTotal} Termine in 7 Tagen. Aufgerundet: ${forecast.suggestedDailyPace} pro Tag.",
                                        style = InsightBodyStyle, color = SonareColor.TextSecondary, modifier = Modifier.testTag("forecast-week-total"))
                                }
                                if (forecast.weekTotal > 0) {
                                    val peak = forecast.days.maxOf { it.dueCount }.coerceAtLeast(1)
                                    Text("Termine pro Tag", style = daylightSerif(24.sp), color = SonareColor.TextPrimary, modifier = Modifier.screenHeading())
                                    forecast.days.forEach { day ->
                                        ForecastDayRow(day, day.dayOffset == selected, day.overloaded && capacity != null, peak) {
                                            selected = day.dayOffset
                                        }
                                    }
                                    InsightNote(when {
                                        capacity == null -> "Keine Schätzung zum Tempo. Der Abrufverlauf ist nicht verfügbar."
                                        capacity.basedOnHistory -> "Richtwert: ${capacity.count} pro Tag, aus deinen Wiederholungen gespeicherter Wörter."
                                        else -> "Richtwert: ${capacity.count} pro Tag. Noch zu wenig eigener Verlauf für eine persönliche Schätzung."
                                    }, modifier = Modifier.testTag("forecast-capacity"))
                                }
                            }
                        }
                    }
                    if (forecast != null && (picked != null && forecast.weekTotal > 0 || forecast.dueToday > 0)) {
                        Column(Modifier.fillMaxWidth().background(Immersive.Base).padding(start = 21.dp, end = 21.dp, top = 6.dp, bottom = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (picked != null && forecast.weekTotal > 0) {
                                val date = labels.format(Date(picked.startEpochSec * 1000))
                                Text("$date · ${picked.dueCount} ${if (picked.dueCount == 1) "Termin" else "Termine"}", style = InsightCaptionStyle,
                                    color = SonareColor.TextSecondary, modifier = Modifier.testTag("forecast-selected-day"))
                            }
                            if (forecast.dueToday > 0) AppButton("Meine Wörter öffnen", onOpenWords, tag = "forecast-start-review")
                        }
                    }
                }
            }
        }
    }
}

/** One selectable row: text is the accessible data; the bar is relative to the busiest day. */
@Composable
private fun ForecastDayRow(day: ReviewForecastDay, current: Boolean, overGuide: Boolean, peak: Int, onSelect: () -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    val accent = SonareColor.AccentText
    val hairline = SonareColor.Hairline
    Column(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).background(Immersive.Glass)
            .border(1.dp, if (current) accent else hairline, shape)
            .selectable(selected = current, role = Role.Button, onClick = onSelect)
            .testTag("forecast-day-${day.dayOffset}")
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val suffix = if (overGuide) " · über Richtwert" else ""
        Text("${dayLabel(day.dayOffset)} · ${day.dueCount}$suffix", style = InsightBodyStyle, color = SonareColor.TextPrimary)
        Canvas(Modifier.fillMaxWidth().height(3.dp)) {
            val y = size.height / 2f
            // Butt caps give zero-length bars no painted mark and avoid touching the rounded edge.
            drawLine(hairline, Offset(0f, y), Offset(size.width, y), size.height, cap = StrokeCap.Butt)
            if (day.dueCount > 0) drawLine(accent, Offset(0f, y), Offset(size.width * (day.dueCount.toFloat() / peak), y),
                size.height, cap = StrokeCap.Butt)
        }
    }
}

internal fun dayLabel(offset: Int): String = when (offset) {
    0 -> "Heute"
    1 -> "Morgen"
    else -> "+$offset Tage"
}
