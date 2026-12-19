package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.AlltagUseReader
import com.example.FastSpeechLog
import com.example.data.local.MistakeLedgerEntity
import com.example.domain.engine.SkillAbilityEstimator
import com.example.domain.weeklyletter.WeeklyBriefWindow
import com.example.domain.weeklyletter.WeeklyLetter
import com.example.domain.weeklyletter.WeeklyRecapComposer
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.Immersive
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareType
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.screenHeading
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private sealed interface WeeklyPart<out T> {
    data object Loading : WeeklyPart<Nothing>
    data object Unavailable : WeeklyPart<Nothing>
    data object NotProvided : WeeklyPart<Nothing>
    data class Ready<T>(val value: T) : WeeklyPart<T>
}

private suspend fun <T> weeklyPart(action: suspend () -> T): WeeklyPart<T> = try { WeeklyPart.Ready(action()) }
catch (e: CancellationException) { throw e }
catch (_: Exception) { WeeklyPart.Unavailable }

@Composable
internal fun WochenBriefRoute(
    onBack: () -> Unit,
    recapInputs: suspend () -> Pair<List<SkillAbilityEstimator.Observation>, List<MistakeLedgerEntity>>,
) {
    val context = LocalContext.current.applicationContext
    val source = remember(context) { LocalWeeklyBriefData(context) }
    WeeklyBriefRoom(onBack, source::readLetter, readRecap = { window ->
        withContext(Dispatchers.IO) {
            val (observations, ledger) = recapInputs()
            WeeklyRecapComposer.compose(observations, FastSpeechLog.loadStrict(context), AlltagUseReader.loadStrict(context), ledger,
                window.startMs, window.asOfMs, previousWeekStartMs = window.previousStartMs)
        }
    })
}

@Composable
internal fun WeeklyBriefRoom(
    onBack: () -> Unit,
    readLetter: suspend (WeeklyBriefWindow) -> WeeklyLetter,
    readRecap: suspend (WeeklyBriefWindow) -> WeeklyRecapComposer.Recap,
    now: () -> Long = System::currentTimeMillis,
    zone: () -> TimeZone = TimeZone::getDefault,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val window by produceState<WeeklyBriefWindow?>(null, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val fresh = WeeklyBriefWindow.current(now(), zone())
                value = fresh
                delay((fresh.endsBeforeMs - fresh.asOfMs).coerceAtLeast(1L))
            }
        }
    }
    var reloadLetter by remember { mutableIntStateOf(0) }
    var reloadRecap by remember { mutableIntStateOf(0) }
    val letter by produceState<WeeklyPart<WeeklyLetter>>(WeeklyPart.Loading, window, reloadLetter) {
        value = WeeklyPart.Loading
        val current = window ?: return@produceState
        value = weeklyPart { readLetter(current) }
    }
    val recap by produceState<WeeklyPart<WeeklyRecapComposer.Recap>>(WeeklyPart.Loading, window, reloadRecap) {
        value = WeeklyPart.Loading
        val current = window ?: return@produceState
        value = weeklyPart { readRecap(current) }
    }
    WeeklyBriefFrame(letter, recap, onBack, Modifier, window?.label, { reloadLetter++ }, { reloadRecap++ })
}

@Composable
fun WochenBriefScreen(
    letter: WeeklyLetter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    recap: WeeklyRecapComposer.Recap? = null,
) = WeeklyBriefFrame(WeeklyPart.Ready(letter), recap?.let { WeeklyPart.Ready(it) } ?: WeeklyPart.NotProvided, onBack, modifier, null, {}, {})

/** Letter and measured recap are separate pages with independently retained reading positions. */
@Composable
private fun WeeklyBriefFrame(
    letter: WeeklyPart<WeeklyLetter>,
    recap: WeeklyPart<WeeklyRecapComposer.Recap>,
    onBack: () -> Unit,
    modifier: Modifier,
    weekLabel: String?,
    reloadLetter: () -> Unit,
    reloadRecap: () -> Unit,
) {
    val loaded = (letter as? WeeklyPart.Ready)?.value
    val week = weekLabel ?: loaded?.subject?.let { Regex("""\(KW (\d+)\)""").find(it)?.groupValues?.get(1) }?.let { "KW $it" }
    var measured by rememberSaveable { mutableStateOf(false) }
    val holder = rememberSaveableStateHolder()
    val compact = LocalDensity.current.fontScale > 1.25f
    val chapter = rememberSonareCinematicChapter(when {
        measured && recap == WeeklyPart.Unavailable || !measured && letter == WeeklyPart.Unavailable -> .22f
        measured -> .78f
        letter is WeeklyPart.Ready -> .47f
        else -> .16f
    })
    Box(modifier.fillMaxSize().testTag("weekly_brief_room")) {
        EditorialPinnedPracticeRoom("laneh-back", onBack, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 148.dp else 229.dp, if (compact) .51f else .82f,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 42.dp),
                    photoRes = DaylightPlaces.hamburg, surfaceTag = "weekly_brief_scene",
                    textLegibilityFade = if (compact) .94f else .83f)
            }
        }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 620.dp).fillMaxSize()) {
                    // Do not attach a saved reader scroll to a short loading/error page: it would clamp the old offset.
                    val page: @Composable () -> Unit = {
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(start = 21.dp, end = 21.dp, top = 10.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(week ?: "DIESE WOCHE", style = DaylightLabel, color = SonareColor.AccentText)
                            val title = if (measured) "Deine Nachweise" else loaded?.subject?.substringBefore(" (KW")?.trim() ?: "Dein Wochenbrief"
                            Text(title, style = daylightSerif(39.sp, lineHeightEm = 1.08f), color = SonareColor.TextPrimary, modifier = Modifier.screenHeading())
                            if (measured) when (recap) {
                                WeeklyPart.Loading -> InsightLoading("Nachweise werden geladen …", "weekly_recap_loading")
                                WeeklyPart.Unavailable -> InsightError("Nachweise nicht geladen", "Die gespeicherten Ergebnisse konnten nicht gelesen werden.", reloadRecap, tag = "weekly_recap_error")
                                WeeklyPart.NotProvided -> Unit
                                is WeeklyPart.Ready -> WeeklyRecapSection(recap.value)
                            } else when (letter) {
                                WeeklyPart.Loading -> InsightLoading("Wochenbrief wird geladen …", "weekly_letter_loading")
                                WeeklyPart.Unavailable -> InsightError("Wochenbrief nicht geladen", "Die Aktivitätsdaten oder das Journal sind unvollständig.", reloadLetter, tag = "weekly_letter_error")
                                WeeklyPart.NotProvided -> Unit
                                is WeeklyPart.Ready -> {
                                    val provenance = if (letter.value.offlineFallback) "Lokal erstellt, ohne KI." else "Von deinem KI-Coach geschrieben."
                                    Text(provenance, style = InsightCaptionStyle,
                                        color = SonareColor.TextSecondary, modifier = Modifier.testTag("weekly_letter_provenance"))
                                    if (letter.value.body.isBlank()) InsightEmpty("Dieser Brief ist leer.", "Hier stehen nur tatsächlich erfasste Aktivitäten.")
                                    else {
                                        HorizontalDivider(color = SonareColor.HairlineStrong)
                                        Text(letter.value.body, style = if (compact) SonareType.readingSm else SonareType.readingLg, color = SonareColor.TextPrimary,
                                            modifier = Modifier.testTag("weekly_letter_body"))
                                    }
                                }
                            }
                        }
                    }
                    if (if (measured) recap is WeeklyPart.Ready else letter is WeeklyPart.Ready) {
                        holder.SaveableStateProvider(if (measured) "recap" else "letter", content = page)
                    } else page()
                    if (recap != WeeklyPart.NotProvided) {
                        Row(Modifier.fillMaxWidth().background(Immersive.Base).padding(start = 21.dp, end = 21.dp, top = 7.dp, bottom = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppButton("Brief", { measured = false }, Modifier.weight(1f).semantics { selected = !measured },
                                style = if (!measured) AppButtonStyle.Secondary else AppButtonStyle.Tertiary, tag = "weekly_tab_letter")
                            AppButton("Belege", { measured = true }, Modifier.weight(1f).semantics { selected = measured },
                                style = if (measured) AppButtonStyle.Secondary else AppButtonStyle.Tertiary, tag = "weekly_tab_recap")
                        }
                    }
                }
            }
        }
    }
}
