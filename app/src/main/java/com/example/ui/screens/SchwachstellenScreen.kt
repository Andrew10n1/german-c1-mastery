package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.ErrorJournalStore.WeakSpotChange
import com.example.data.settings.ErrorJournalStore.WeakSpotWrite
import com.example.data.resource.LiveTextPool
import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.SessionExercisePicker
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.WeakSpot
import com.example.domain.errorjournal.WeakSpotGroup
import com.example.domain.errorjournal.WeakSpotQueue
import com.example.domain.errorjournal.WeakSpotRound
import com.example.domain.errorjournal.WeakSpotRoundItem
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.SonareColor
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val WEAK_SPOT_ROUND_SIZE = 5

internal sealed interface WeakSpotStep {
    val spot: WeakSpot
    data class Pair(override val spot: WeakSpot) : WeakSpotStep
    data class Gap(override val spot: WeakSpot, val exercise: ArticleExercise, val source: RealTextAttachment? = null) : WeakSpotStep
}

internal fun weakSpotSteps(items: List<WeakSpotRoundItem>, sources: Map<String, RealTextAttachment> = emptyMap()): List<WeakSpotStep> =
    items.flatMap { item ->
        listOfNotNull(WeakSpotStep.Pair(item.spot), item.exercise?.let { WeakSpotStep.Gap(item.spot, it, sources[it.id]) })
    }

private fun sourcedRound(spots: List<WeakSpot>, texts: List<RealTextAttachment>, picker: SessionExercisePicker?): List<WeakSpotStep> {
    val byText = texts.filter { it.title.isNotBlank() && it.sourceName.isNotBlank() }.distinctBy { it.text }.associateBy { it.text }
    val sources = mutableMapOf<String, RealTextAttachment>()
    val credited = picker?.let { source -> SessionExercisePicker { text, max ->
        val attachment = byText.getValue(text)
        LiveTextPool.exercisesFor(text, source, max).onEach { sources.putIfAbsent(it.id, attachment) }
    } }
    return weakSpotSteps(WeakSpotRound.build(spots, byText.keys.toList(), credited), sources)
}

private data class WeakSpotPending(val record: MistakeRecord, val change: WeakSpotChange)

/** A round works on captured records. Its answer tally is independent of changes saved to the journal. */
@Composable
internal fun SchwachstellenScreen(
    groups: List<WeakSpotGroup>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    texts: List<RealTextAttachment> = emptyList(),
    picker: SessionExercisePicker? = null,
    persist: suspend (MistakeRecord, WeakSpotChange) -> WeakSpotWrite = { _, _ -> WeakSpotWrite.Unavailable },
) {
    val scope = rememberCoroutineScope()
    var round by remember { mutableStateOf<List<WeakSpotStep>?>(null) }
    var building by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<WeakSpotPending?>(null) }
    var failure by remember { mutableStateOf<WeakSpotPending?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var unsavedPairs by remember { mutableIntStateOf(0) }
    var savedPairs by remember { mutableIntStateOf(0) }
    var confirmKey by remember { mutableStateOf<String?>(null) }
    val known = remember { mutableStateMapOf<String, MistakeRecord?>() }
    val visibleGroups = groups.map { group ->
        group.copy(spots = group.spots.mapNotNull { spot ->
            val key = spot.record.key
            val latest = if (known.containsKey(key)) known[key] else spot.record
            latest?.takeIf { !it.mastered }?.let { spot.copy(record = it, reasonDe = WeakSpotQueue.reasonDe(it, spot.fsrsLapses)) }
        })
    }.filter { it.spots.isNotEmpty() }
    val shelf = rememberLazyListState()
    fun save(request: WeakSpotPending) {
        if (pending != null) return
        pending = request; failure = null; status = null
        scope.launch {
            try {
                val result = try { persist(request.record, request.change) }
                    catch (cancel: CancellationException) { throw cancel }
                    catch (_: Exception) { WeakSpotWrite.Unavailable }
                when (result) {
                    is WeakSpotWrite.Saved -> {
                        known[request.record.key] = result.record
                        if (request.change != WeakSpotChange.MarkMastered) savedPairs += 1
                        when {
                            request.change == WeakSpotChange.MarkMastered -> status = "Als gemeistert markiert."
                            result.record.mastered -> status = "Dritte richtige Wiederholung gespeichert."
                            else -> Unit
                        }
                    }
                    is WeakSpotWrite.Changed -> {
                        known[request.record.key] = result.current
                        if (request.change != WeakSpotChange.MarkMastered) unsavedPairs += 1
                        status = "Der Eintrag hat sich geändert. Diese Antwort wurde nicht gespeichert."
                    }
                    WeakSpotWrite.Unavailable -> failure = request
                }
            } finally { pending = null }
        }
    }
    fun leaveUnstored() {
        if (failure?.change?.let { it != WeakSpotChange.MarkMastered } == true) unsavedPairs += 1
        failure = null
    }
    fun close() {
        if (pending != null) return
        leaveUnstored(); status = null; confirmKey = null
        if (round != null) round = null else onBack()
    }
    BackHandler(enabled = round != null || pending != null, onBack = ::close)
    val large = LocalDensity.current.fontScale > 1.3f
    val chapter = rememberSonareCinematicChapter(if (round == null) .22f else .70f)
    Box(modifier.fillMaxSize().testTag("weakspot_screen")) {
        EditorialPinnedPracticeRoom("laneh-back", ::close, artwork = {
            SonareCinematicBay(chapter, if (large) 150.dp else 225.dp, if (large) .42f else .64f,
                Modifier.padding(start = 10.dp, end = 10.dp, top = 22.dp), photoRes = DaylightPlaces.heidelberg,
                surfaceTag = "weakspot_study_window", textLegibilityFade = .85f)
        }) {
            val steps = round
            val saveNote: @Composable () -> Unit = {
                when {
                    pending != null -> InsightNote("Wird gespeichert …", modifier = Modifier.testTag("weakspot_saving").semantics { liveRegion = LiveRegionMode.Polite })
                    failure != null -> {
                        InsightNote("Nicht im Fehler-Journal gespeichert.", modifier = Modifier.testTag("weakspot_save_failed").semantics { liveRegion = LiveRegionMode.Polite })
                        AppButton("Speichern wiederholen", { failure?.let(::save) }, style = AppButtonStyle.Secondary, tag = "weakspot_retry_save")
                    }
                    status != null -> InsightNote(requireNotNull(status), modifier = Modifier.testTag("weakspot_saved_status").semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
            if (steps != null) {
                WeakSpotRoundView(steps, pending != null, failure != null, savedPairs, unsavedPairs, saveNote,
                    onPair = { spot, correct ->
                        val original = spot.record
                        save(WeakSpotPending(original, if (correct) WeakSpotChange.CorrectPair else WeakSpotChange.IncorrectPair))
                    }, onAdvance = { leaveUnstored(); status = null }, onClose = ::close)
            } else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp).testTag("weakspot_shelf"), state = shelf) {
                item(key = "cover") {
                    Column(Modifier.padding(top = 10.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("SCHWACHSTELLEN", style = DaylightLabel, color = SonareColor.AccentText)
                        WeakSpotHeading("Das übst du jetzt.")
                        if (visibleGroups.isEmpty()) InsightEmpty("Keine offenen Schwachstellen", "Hier stehen Fehler aus den letzten ${WeakSpotQueue.RECENT_DAYS} Tagen, die mindestens zweimal vorkamen.", tag = "weakspot_empty")
                        else {
                            val total = visibleGroups.sumOf { it.spots.size }
                            InsightNote(if (total == 1) "1 offener Eintrag aus deinem Fehler-Journal" else "$total offene Einträge aus deinem Fehler-Journal")
                            AppButton(if (building) "Runde wird vorbereitet …" else "Üben", {
                                if (!building && pending == null) {
                                    leaveUnstored(); status = null; confirmKey = null; unsavedPairs = 0; savedPairs = 0; building = true
                                    val top = WeakSpotQueue.top(visibleGroups, WEAK_SPOT_ROUND_SIZE)
                                    scope.launch {
                                        try { round = withContext(Dispatchers.Default) { sourcedRound(top, texts, picker) } }
                                        finally { building = false }
                                    }
                                }
                            }, enabled = !building && pending == null, tag = "weakspot_start")
                        }
                        if (pending?.change != WeakSpotChange.MarkMastered && failure?.change != WeakSpotChange.MarkMastered) saveNote()
                    }
                }
                var position = 0
                visibleGroups.forEach { group ->
                    item(key = "weak-kind-${group.category}") { Text(group.labelDe, style = DaylightLabel, color = SonareColor.AccentText, modifier = Modifier.padding(top = 16.dp)) }
                    val start = position
                    position += group.spots.size
                    items(group.spots, key = { it.record.key }) { spot ->
                        val i = start + group.spots.indexOf(spot)
                        Column(Modifier.fillMaxWidth().testTag("weakspot_card_$i").padding(vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("„${spot.record.wrongForm}“ → „${spot.record.correctForm}“", style = daylightSerif(22.sp), color = SonareColor.TextPrimary)
                            Text(spot.reasonDe, style = InsightBodyStyle, color = SonareColor.TextSecondary, modifier = Modifier.testTag("weakspot_reason_$i"))
                            if (confirmKey == spot.record.key) {
                                InsightNote("Damit verschwindet der Eintrag aus dieser Übungsliste.")
                                AppButton("Als gemeistert bestätigen", {
                                    confirmKey = null
                                    save(WeakSpotPending(spot.record, WeakSpotChange.MarkMastered))
                                }, style = AppButtonStyle.Secondary, enabled = pending == null, tag = "weakspot_confirm_mastered_$i")
                                AppButton("Abbrechen", { confirmKey = null }, style = AppButtonStyle.Tertiary, tag = "weakspot_cancel_mastered_$i")
                            } else AppButton("Als gemeistert markieren", { confirmKey = spot.record.key },
                                style = AppButtonStyle.Tertiary, enabled = pending == null && !building, fullWidth = false, tag = "weakspot_mastered_$i")
                            if ((failure?.record?.key == spot.record.key && failure?.change == WeakSpotChange.MarkMastered) ||
                                (pending?.record?.key == spot.record.key && pending?.change == WeakSpotChange.MarkMastered)) saveNote()
                            Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(1.dp).background(SonareColor.TextPrimary.copy(alpha = .13f)))
                        }
                    }
                }
                item(key = "end") { Box(Modifier.height(18.dp)) }
            }
        }
    }
}

@Composable
private fun WeakSpotRoundView(
    steps: List<WeakSpotStep>, saving: Boolean, failed: Boolean, savedPairs: Int, unsavedPairs: Int, saveNote: @Composable () -> Unit,
    onPair: (WeakSpot, Boolean) -> Unit, onAdvance: () -> Unit, onClose: () -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    var picked by remember { mutableIntStateOf(-1) }
    var correctCount by remember { mutableIntStateOf(0) }
    val haptic = rememberResultHaptics()
    val rendered = index
    val stepScroll = androidx.compose.runtime.key(index) { rememberScrollState() }
    var linkFailed by remember(index) { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).testTag(if (index >= steps.size) "weakspot_done" else "weakspot_step")) {
        if (index >= steps.size) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(stepScroll).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("RUNDE BEENDET", style = DaylightLabel, color = SonareColor.AccentText)
                WeakSpotHeading(if (steps.isEmpty()) "Nichts zu üben." else "$correctCount von ${steps.size} richtig")
                if (savedPairs > 0) InsightNote("Im Journal gespeichert: $savedPairs", modifier = Modifier.testTag("weakspot_saved_count"))
                if (unsavedPairs > 0) InsightNote("Nicht im Journal gespeichert: $unsavedPairs", modifier = Modifier.testTag("weakspot_unsaved_count"))
                AppButton("Zurück zur Liste", onClose, tag = "weakspot_close")
            }
            return@Column
        }
        val step = steps[index]
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(stepScroll).padding(top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightSteps(total = steps.size, reached = index + 1)
            Text("Schritt ${index + 1} von ${steps.size} · ${step.spot.reasonDe}", style = InsightCaptionStyle, color = SonareColor.TextSecondary)
            val options: List<String>
            val rightIndex: Int
            val optionTag: String
            when (step) {
                is WeakSpotStep.Pair -> {
                    WeakSpotHeading("Welche Form ist richtig?")
                    if (step.spot.record.exampleContext.isNotBlank()) Text("Aus deiner Übung: ${step.spot.record.exampleContext}", style = InsightBodyStyle, color = SonareColor.TextSecondary)
                    val first = step.spot.record.key.hashCode() % 2 == 0
                    options = if (first) listOf(step.spot.record.wrongForm, step.spot.record.correctForm) else listOf(step.spot.record.correctForm, step.spot.record.wrongForm)
                    rightIndex = if (first) 1 else 0
                    optionTag = "weakspot_pair_option"
                }
                is WeakSpotStep.Gap -> {
                    WeakSpotHeading("Ergänze den Satz.")
                    InsightNote("Originalsatz, Lücke regelbasiert gebildet.")
                    step.source?.let { source ->
                        InsightNote("Quelle: ${source.title} · ${source.sourceName}", modifier = Modifier.testTag("weakspot_gap_source"))
                        source.noticeDe?.let { InsightNote(it) }
                    }
                    Text(step.exercise.gapSentence, style = daylightReading(22.sp), color = SonareColor.TextPrimary, modifier = Modifier.testTag("weakspot_gap_sentence"))
                    options = step.exercise.options
                    rightIndex = step.exercise.answerIndex
                    optionTag = "weakspot_ex_option"
                }
            }
            options.forEachIndexed { i, option ->
                if (picked < 0) AppButton(option, {
                    if (!saving && index == rendered && picked < 0) {
                        picked = i
                        val right = i == rightIndex
                        if (right) correctCount += 1
                        haptic(if (right) ResultHaptic.CONFIRM else ResultHaptic.TICK)
                        if (step is WeakSpotStep.Pair) onPair(step.spot, right)
                    }
                }, style = AppButtonStyle.Secondary, enabled = !saving, tag = "${optionTag}_$i")
                else Text(when (i) { rightIndex -> "Richtig: $option"; picked -> "Gewählt: $option"; else -> option },
                    style = InsightBodyStyle, color = if (i == rightIndex) SonareColor.AccentText else SonareColor.TextSecondary,
                    modifier = Modifier.fillMaxWidth().background(SonareColor.TextPrimary.copy(alpha = if (i == rightIndex) .095f else .04f),
                        RoundedCornerShape(12.dp)).padding(vertical = 10.dp, horizontal = 14.dp))
            }
            if (picked >= 0) {
                Text(if (picked == rightIndex) "Richtig." else "Die richtige Form ist markiert.", style = InsightBodyStyle, color = SonareColor.AccentText,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                if (step is WeakSpotStep.Gap) {
                    Text(step.exercise.sentence, style = daylightReading(18.sp), color = SonareColor.TextPrimary, modifier = Modifier.testTag("weakspot_gap_solution"))
                    step.source?.sourceUrl?.takeIf { it.startsWith("https://") }?.let { url ->
                        AppButton("Originalquelle öffnen", { linkFailed = runCatching { uri.openUri(url) }.isFailure },
                            style = AppButtonStyle.Tertiary, fullWidth = false, tag = "weakspot_gap_source_link")
                        if (linkFailed) InsightNote("Die Originalquelle konnte nicht geöffnet werden.")
                    }
                }
                saveNote()
            }
        }
        if (picked >= 0) AppButton(if (failed) "Weiter ohne Speichern" else if (index + 1 == steps.size) "Fertig" else "Weiter", {
            if (!saving && index == rendered && picked >= 0) { onAdvance(); index += 1; picked = -1 }
        }, enabled = !saving, tag = "weakspot_next")
        Box(Modifier.height(10.dp))
    }
}

@Composable
private fun WeakSpotHeading(text: String) {
    Text(text, style = daylightSerif(32.sp, lineHeightEm = 1.08f), color = SonareColor.TextPrimary, modifier = Modifier.semantics { heading() })
}
