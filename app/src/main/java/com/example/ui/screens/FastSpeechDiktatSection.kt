package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.example.ui.ds.Immersive
import com.example.ui.ds.daylightSerif
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.PublishedTranscriptCue
import com.example.domain.dictation.DictationResult
import com.example.domain.dictation.DictationScorer
import com.example.domain.dictation.DictationWordStatus
import com.example.domain.engine.FastSpeechDictation
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

private enum class DictationListenPhase { Idle, Seeking, Playing, Heard }

/**
 * "Schnell-Diktat" (12 Dec 2026, owner focus: understanding fast informal speech): the fastest timed lines of a real
 * podcast transcript, played from the episode's own audio at 0.75x / 1x / 1.25x. The learner types what was said and
 * gets the word-by-word result of [DictationScorer]. The line is the publisher's transcript cue; nothing is written by
 * the app. Misses go to [onMiss] (the host journals them as listening mistakes).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FastSpeechDiktatSection(
    audioUrl: String,
    cues: List<PublishedTranscriptCue>,
    seedKey: String,
    modifier: Modifier = Modifier,
    /** Provenance line under the title; null keeps the publisher-transcript wording. */
    noteDe: String? = null,
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> },
    publisherEvidence: Boolean = true,
    onCheckedOriginal: () -> Unit = {},
    audioPort: FastDictationAudio? = null,
) {
    val lines = remember(cues) { FastSpeechDictation.lines(cues) }
    if (lines.isEmpty()) return
    val context = LocalContext.current
    var ready by remember(audioUrl) { mutableStateOf(false) }
    var problem by remember(audioUrl) { mutableStateOf<String?>(null) }
    val failed = problem != null
    val incomplete = "Ausschnitt nicht vollständig abgespielt. Hör ihn noch einmal an."
    val inaccessible = "Die Aufnahme lässt sich gerade nicht laden."
    val player = remember(audioUrl, audioPort) { audioPort ?: AndroidFastDictationAudio(context) }
    var started by rememberSaveable(seedKey) { mutableStateOf(false) }
    var index by rememberSaveable(seedKey) { mutableIntStateOf(0) }
    var retry by remember(audioUrl) { mutableIntStateOf(0) }
    var phase by remember(seedKey, index, audioUrl) { mutableStateOf(DictationListenPhase.Idle) }
    var generation by remember(audioUrl, seedKey) { mutableStateOf(0L) }
    var loadGeneration by remember(audioUrl, seedKey) { mutableStateOf(0L) }
    var receipt by remember(seedKey, index, audioUrl) { mutableStateOf<TempoCueReceipt?>(null) }
    var speed by rememberSaveable(seedKey) { mutableFloatStateOf(1.0f) }
    var playedSpeed by remember(seedKey, index, audioUrl) { mutableFloatStateOf(1.0f) }
    var answer by rememberSaveable(seedKey, index) { mutableStateOf("") }
    var result by remember(seedKey, index) { mutableStateOf<DictationResult?>(null) }
    var scoredSpeed by remember(seedKey, index, audioUrl) { mutableFloatStateOf(1.0f) }
    val line = lines[index % lines.size]
    fun stopListen() {
        generation++
        phase = DictationListenPhase.Idle
        receipt = null
        player.stopCue()
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_STOP || e == Lifecycle.Event.ON_DESTROY) stopListen()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); loadGeneration++; stopListen(); player.release() }
    }
    LaunchedEffect(problem) { if (problem != null) stopListen() }
    LaunchedEffect(started, retry, player) {
        if (started) {
            ready = false
            problem = null
            val ticket = ++loadGeneration
            player.prepare(audioUrl, ready = { if (loadGeneration == ticket) ready = true },
                error = { if (loadGeneration == ticket) problem = inaccessible })
            delay(15_000)
            if (loadGeneration == ticket && !ready && !failed) { loadGeneration++; player.release(); problem = inaccessible }
        }
    }

    LaunchedEffect(phase, player, index) {
        if (phase == DictationListenPhase.Seeking) {
            delay(7_500)
            if (phase == DictationListenPhase.Seeking) { stopListen(); problem = incomplete }
        } else if (phase == DictationListenPhase.Playing) {
            var checks = 0
            val maxChecks = ((line.endMs - line.startMs) / 35L + 165L).coerceAtMost(Int.MAX_VALUE.toLong())
            while (phase == DictationListenPhase.Playing) {
                delay(60)
                val sample = player.sample()
                // Decoder completion is allowed only at the selected end, and only if the earlier
                // continuous samples would still pass. A rewind or late callback is not a receipt.
                val exactEof = sample.naturalEndMs?.takeIf { it in line.endMs..(line.endMs + 140) }
                val complete = receipt?.sample(exactEof ?: sample.positionMs, sample.playing || exactEof != null) == true
                if (complete) { player.stopCue(); phase = DictationListenPhase.Heard }
                else if ((!sample.playing && checks >= 8) || sample.positionMs >= line.endMs || ++checks >= maxChecks) {
                    stopListen(); problem = incomplete
                }
            }
        }
    }

    Column(modifier.fillMaxWidth().testTag("fast_diktat"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val ink = MaterialTheme.colorScheme.onSurface
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Text("Schnell-Diktat", color = ink, style = daylightSerif(25.sp, lineHeightEm = 1.12f))
        Text(
            noteDe ?: if (publisherEvidence) "Originalaudio. Vergleich mit dem Transkript des Anbieters, nicht von Sonare überprüft."
                else "Originalaudio. Vergleich mit einer automatischen Mitschrift, kein Hörergebnis.",
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            modifier = Modifier.testTag("fast_diktat_note")
        )
        if (!started) {
            AppButton(
                text = if (lines.size == 1) "Einen schnellen Satz üben" else "${lines.size} schnelle Sätze üben",
                onClick = { started = true },
                tag = "fast_diktat_start"
            )
            return@Column
        }
        Text("Satz ${index % lines.size + 1} von ${lines.size}", color = muted, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FastSpeechDictation.SPEEDS.forEach { s ->
                Text(if (s == 1f) "1×" else "${s}×".replace('.', ','), color = ink,
                    style = MaterialTheme.typography.labelLarge, modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (speed == s) Immersive.Surface2 else Immersive.Surface1)
                        .then(if (speed == s) Modifier.border(1.dp, Immersive.Violet, RoundedCornerShape(50)) else Modifier)
                        .selectable(selected = speed == s, enabled = phase != DictationListenPhase.Seeking && phase != DictationListenPhase.Playing,
                            role = Role.RadioButton) { speed = s }.heightIn(min = 48.dp).padding(horizontal = 13.dp, vertical = 11.dp)
                        .testTag("fast_diktat_speed_$s"))
            }
        }
        when {
            failed -> {
                Text(problem ?: inaccessible, color = muted,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("fast_diktat_error"))
                AppButton(text = "Erneut versuchen", style = AppButtonStyle.Secondary, onClick = {
                    stopListen()
                    retry += 1
                }, tag = "fast_diktat_retry")
            }
            !ready -> Text("Aufnahme lädt …", color = muted,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            else -> AppButton(
                text = when (phase) {
                    DictationListenPhase.Seeking -> "Ausschnitt wird gesucht …"
                    DictationListenPhase.Playing -> "Stopp"
                    else -> "Abspielen"
                },
                style = AppButtonStyle.Secondary,
                onClick = {
                    if (phase == DictationListenPhase.Playing || phase == DictationListenPhase.Seeking) stopListen()
                    else {
                        val ticket = ++generation
                        phase = DictationListenPhase.Seeking
                        playedSpeed = speed
                        player.playCue(line.startMs, line.endMs, playedSpeed) { ok ->
                            if (generation == ticket && phase == DictationListenPhase.Seeking) {
                                val first = player.sample()
                                if (ok && first.positionMs in (line.startMs - 260).coerceAtLeast(0)..(line.startMs + 420)) {
                                    receipt = TempoCueReceipt(line.startMs, line.endMs).also { it.sample(first.positionMs, first.playing) }
                                    phase = DictationListenPhase.Playing
                                } else { stopListen(); problem = incomplete }
                            }
                        }
                    }
                },
                tag = "fast_diktat_play"
            )
        }
        if (phase != DictationListenPhase.Heard && result == null && !failed)
            Text("Hör den ganzen Ausschnitt, bevor du prüfst.", color = muted, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = answer,
            onValueChange = { answer = it },
            label = { Text("Was hast du gehört?") },
            readOnly = result != null,
            modifier = Modifier.fillMaxWidth().testTag("fast_diktat_input")
        )
        val r = result
        if (r == null) {
            AppButton(
                text = "Prüfen",
                enabled = ready && !failed && phase == DictationListenPhase.Heard && answer.isNotBlank(),
                onClick = {
                    if (!ready || failed || phase != DictationListenPhase.Heard || result != null || answer.isBlank()) return@AppButton
                    val scored = DictationScorer.score(line.text, answer, DictationScorer.Options(umlautTolerant = true))
                    scoredSpeed = playedSpeed
                    result = scored
                    if (!publisherEvidence) return@AppButton
                    onCheckedOriginal()
                    // Weekly recap records only a completed original excerpt checked against publisher text.
                    com.example.FastSpeechLog.record(
                        context,
                        com.example.domain.weeklyletter.WeeklyRecapComposer.FastSpeechAttempt(
                            System.currentTimeMillis(), scoredSpeed, scored.correctWords, scored.referenceWordCount
                        )
                    )
                    scored.wordResults.forEach { w ->
                        when (w.status) {
                            DictationWordStatus.WRONG -> onMiss(w.answer.orEmpty(), w.reference.orEmpty())
                            DictationWordStatus.MISSING -> onMiss("(fehlt)", w.reference.orEmpty())
                            else -> {}
                        }
                    }
                },
                tag = "fast_diktat_check"
            )
        } else {
            Text(
                if (!publisherEvidence) "${r.correctWords} von ${r.referenceWordCount} Wörtern stimmen mit der automatischen Mitschrift überein."
                else "${r.correctWords} von ${r.referenceWordCount} Wörtern stimmen mit dem Anbietertranskript überein.",
                color = ink,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.testTag("fast_diktat_result")
            )
            Text("Gehört bei ${if (scoredSpeed == 1f) "1" else scoredSpeed.toString().replace('.', ',')}×", color = muted, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("fast_diktat_played_speed"))
            Text((if (publisherEvidence) "Im Anbietertranskript" else "In der automatischen Mitschrift") + ": „${line.text}“", color = ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("fast_diktat_reference"))
            if (lines.size > 1) {
                AppButton(text = "Nächster Satz", onClick = { stopListen(); index = (index + 1) % lines.size }, tag = "fast_diktat_next")
            }
        }
    }
}
