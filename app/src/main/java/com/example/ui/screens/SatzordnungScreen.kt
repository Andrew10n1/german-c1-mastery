package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.SpokenClip
import com.example.data.curriculum.SpokenClipLoader
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsChip
import com.example.ui.ds.ExamInfoRow
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

internal fun shuffledWords(clip: SpokenClip): List<String> {
    val words = clip.textDe.trim().split(Regex("\\s+"))
    if (words.toSet().size < 2) return words
    var out = words.shuffled(Random(clip.id.hashCode()))
    var salt = 1
    while (out == words && salt < 8) { out = words.shuffled(Random(clip.id.hashCode() + salt)); salt++ }
    return if (out == words) {
        val swap = words.indexOfFirst { it != words.first() }
        words.toMutableList().apply { this[0] = words[swap]; this[swap] = words[0] }
    } else out
}

/** Hear the original Spoken Wikipedia clip, then arrange its own words. */
@Composable
fun SatzordnungScreen(onBack: () -> Unit, clips: List<SpokenClip>? = null, modifier: Modifier = Modifier) =
    SatzordnungRoom(onBack, clips, modifier)

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun SatzordnungRoom(
    onBack: () -> Unit,
    clips: List<SpokenClip>? = null,
    modifier: Modifier = Modifier,
    audio: DiktatAudio? = null,
) {
    val context = LocalContext.current
    val bundled by produceState<List<SpokenClip>?>(null, context, clips == null) {
        if (clips == null) value = withContext(Dispatchers.IO) { SpokenClipLoader.load(context) }
    }
    val library = clips ?: bundled
    var index by rememberSaveable { mutableIntStateOf(0) }
    val clip = library?.getOrNull(index)
    // A refreshed source using the same catalogue id must not inherit a
    // built sentence, checked result or playback from its previous revision.
    key(clip?.id, clip?.textDe, clip?.audioFile, clip?.durationSec, clip?.audioSourceUrl) {
        val cue = remember(clip) { clip?.let { DiktatAudioCue("${SpokenClipLoader.AUDIO_DIR}/${it.audioFile}") } }
        val transport = rememberDiktatTransport(cue, audio)
        val visibleIndex = index
        fun next() {
            val size = library?.size ?: return
            if (size <= 1 || index != visibleIndex) return
            transport.stop(reset = true)
            index = (index + 1) % size
        }
        val pool = remember(clip) { clip?.let(::shuffledWords).orEmpty() }
        var picked by rememberSaveable { mutableStateOf(intArrayOf()) }
        var checked by rememberSaveable { mutableStateOf(false) }
        val audioHeading = remember { BringIntoViewRequester() }
        val resultHeading = remember { BringIntoViewRequester() }
        var jump by remember { mutableIntStateOf(0) }
        LaunchedEffect(jump) {
            when (jump) {
                1 -> audioHeading.bringIntoView()
                2 -> resultHeading.bringIntoView()
            }
            if (jump != 0) jump = 0
        }
        val haptic = rememberResultHaptics()
        fun selectedWords() = picked.filter { it in pool.indices }.distinct().map(pool::get)
        val built = selectedWords()
        fun canCheckNow() = !checked && transport.heard && transport.state !in setOf(
            DiktatAudioState.Loading, DiktatAudioState.Playing
        ) && selectedWords().size == pool.size && pool.isNotEmpty()
        val reference = clip?.textDe?.trim()?.split(Regex("\\s+")).orEmpty()
        val correct = reference == built
        val state = transport.state
        val phase = when {
            checked -> .81f
            state == DiktatAudioState.Playing -> .53f
            transport.heard -> .62f
            else -> .22f
        }
        EditorialDiktatRoom(phase, { transport.stop(reset = true); onBack() }, modifier, "satzordnung-scene") {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 9.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(if (clip != null) "SATZORDNUNG · Auszug ${index + 1} von ${library?.size}" else "SATZORDNUNG",
                    style = DaylightLabel, color = DaylightColors.Cream)
                Text("Ordne, was du hörst.", style = daylightSerif(40.sp), color = DaylightColors.Ivory,
                    modifier = Modifier.semantics { heading() })
                if (clip == null) {
                    GlassPanel { Text(if (library == null) "Aufnahmen werden geladen …" else "Keine Aufnahme verfügbar.",
                        style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory) }
                    return@Column
                }
                Column(Modifier.bringIntoViewRequester(audioHeading), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tippe die Wörter in der Reihenfolge der Aufnahme.", color = DaylightColors.Ivory)
                    AppButton(when (state) {
                        DiktatAudioState.Loading -> "Laden abbrechen"
                        DiktatAudioState.Playing -> "Wiedergabe stoppen"
                        DiktatAudioState.Heard -> "Noch einmal anhören"
                        DiktatAudioState.Failed -> "Erneut anhören"
                        else -> "Aufnahme anhören"
                    }, { transport.toggle() }, style = AppButtonStyle.Secondary, tag = "satzordnung-play")
                    val status = when (state) {
                        DiktatAudioState.Loading -> "Die Aufnahme wird geladen."
                        DiktatAudioState.Playing -> "Die Aufnahme wird abgespielt."
                        DiktatAudioState.Heard -> "Wiedergabe beendet."
                        DiktatAudioState.Failed -> if (transport.heard || checked) "Die Wiederholung ist nicht verfügbar." else "Die Aufnahme konnte nicht vollständig abgespielt werden. Kein Ergebnis."
                        DiktatAudioState.Idle -> if (checked) "Abgeschlossene Runde. Du kannst die Aufnahme erneut anhören."
                            else "Hör die Aufnahme an, bevor du die Reihenfolge prüfst."
                    }
                    Text(status, style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory,
                        modifier = Modifier.testTag("satzordnung-audio-state").semantics { liveRegion = LiveRegionMode.Polite })
                }
                if (!checked && !transport.heard && state == DiktatAudioState.Failed && library.orEmpty().size > 1) {
                    AppButton("Ohne Wertung weiter", { if (!checked && !transport.heard && transport.state == DiktatAudioState.Failed) next() }, style = AppButtonStyle.Tertiary, tag = "satzordnung-skip")
                }
                ExamInfoRow("Quelle", listOfNotNull(clip.attributionDe,
                    if (clip.audioChecked == "script only, not by ear") "Schnitt nicht nach Gehör geprüft." else null,
                    "Foto: Frank Schulenburg · CC BY-SA 4.0"), "satzordnung-attribution")
                GlassPanel {
                    Text("DEINE REIHENFOLGE", style = MaterialTheme.typography.labelSmall, color = DaylightColors.Cream)
                    Text(if (built.isEmpty()) "Tippe unten auf Wörter." else built.joinToString(" "),
                        style = MaterialTheme.typography.bodyLarge, color = DaylightColors.Ivory,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).testTag("satzordnung-built"))
                    if (picked.isNotEmpty() && !checked) AppButton("Letztes Wort zurück", {
                        if (!checked && picked.isNotEmpty()) picked = picked.copyOf(picked.size - 1)
                    }, style = AppButtonStyle.Tertiary, tag = "satzordnung-undo")
                    if (!checked) FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        pool.forEachIndexed { i, word ->
                            val used = picked.indexOf(i)
                            DsChip(if (used < 0) word else "${used + 1} · $word", selected = used >= 0, onClick = {
                                if (!checked) {
                                    picked = if (i in picked) picked.filterNot { it == i }.toIntArray() else picked + i
                                }
                            }, modifier = Modifier.heightIn(min = 48.dp).semantics { selected = used >= 0 }, tag = "satzordnung-word-$i")
                        }
                    }
                }
                if (!checked) {
                    AppButton("Prüfen", {
                        if (canCheckNow()) {
                            val matched = reference == selectedWords()
                            checked = true
                            jump = 2
                            haptic(if (matched) ResultHaptic.CONFIRM else ResultHaptic.TICK)
                        }
                    }, enabled = canCheckNow(), tag = "satzordnung-check")
                } else {
                    GlassPanel {
                        Text(if (correct) "Wie im Begleittext." else "Im Begleittext ist die Reihenfolge anders.",
                            style = MaterialTheme.typography.titleMedium, color = DaylightColors.Ivory,
                            modifier = Modifier.bringIntoViewRequester(resultHeading).testTag("satzordnung-result")
                                .semantics { heading(); liveRegion = LiveRegionMode.Polite })
                        if (!correct) Text("Reihenfolge laut Quelle: ${clip.textDe}", style = MaterialTheme.typography.bodyMedium,
                            color = DaylightColors.Ivory, modifier = Modifier.testTag("satzordnung-solution"))
                    }
                    AppButton("Nochmal", {
                        if (checked) { transport.stop(reset = true); picked = intArrayOf(); checked = false; jump = 1 }
                    },
                        style = AppButtonStyle.Secondary, tag = "satzordnung-retry")
                    if (library.orEmpty().size > 1) AppButton("Nächster Auszug", { if (checked) next() }, tag = "satzordnung-next")
                }
            }
        }
    }
}
