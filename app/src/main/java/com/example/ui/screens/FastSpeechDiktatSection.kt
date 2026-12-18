package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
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
import com.example.ui.theme.renderAnimationsStatic
import kotlinx.coroutines.delay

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
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> }
) {
    val lines = remember(cues) { FastSpeechDictation.lines(cues) }
    if (lines.isEmpty()) return
    val context = LocalContext.current
    var ready by remember(audioUrl) { mutableStateOf(false) }
    var failed by remember(audioUrl) { mutableStateOf(false) }
    val player = remember(audioUrl) { HoerbuchPlayer(context, onError = { failed = true }) }
    DisposableEffect(player) { onDispose { player.release() } }
    var started by rememberSaveable(seedKey) { mutableStateOf(false) }
    var index by rememberSaveable(seedKey) { mutableIntStateOf(0) }
    var retry by remember(audioUrl) { mutableIntStateOf(0) }
    var playbackStarted by remember(seedKey, index, audioUrl) { mutableStateOf(false) }
    var speed by rememberSaveable(seedKey) { mutableFloatStateOf(1.0f) }
    var answer by rememberSaveable(seedKey, index) { mutableStateOf("") }
    var result by remember(seedKey, index) { mutableStateOf<DictationResult?>(null) }
    val line = lines[index % lines.size]

    LaunchedEffect(started, retry, player) {
        if (started) {
            ready = false
            failed = false
            player.loadUrl(audioUrl) { ready = true }
        }
    }

    if (started && !renderAnimationsStatic) {
        LaunchedEffect(player) {
            while (true) {
                delay(60)
                player.tickSegment()
            }
        }
    }

    Column(modifier.fillMaxWidth().testTag("fast_diktat"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val ink = MaterialTheme.colorScheme.onSurface
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Text("Schnell-Diktat", color = ink, style = MaterialTheme.typography.titleMedium)
        Text(
            noteDe ?: ("Die schnellsten Stellen dieser Folge, mit der Originalstimme. Hör zu, tipp, was gesagt wurde. " +
                "Text: Transkript des Anbieters."),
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
                FilterChip(
                    selected = speed == s,
                    onClick = { speed = s; player.setSpeed(s) },
                    label = { Text(if (s == 1.0f) "Original" else "${s}×".replace('.', ',')) },
                    modifier = Modifier.testTag("fast_diktat_speed_$s")
                )
            }
        }
        when {
            failed -> {
                Text("Die Aufnahme lässt sich gerade nicht laden.", color = muted,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("fast_diktat_error"))
                AppButton(text = "Erneut versuchen", style = AppButtonStyle.Secondary, onClick = {
                    playbackStarted = false
                    retry += 1
                }, tag = "fast_diktat_retry")
            }
            !ready -> Text("Aufnahme lädt …", color = muted,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            else -> AppButton(
                text = "Abspielen",
                style = AppButtonStyle.Secondary,
                onClick = {
                    player.setSpeed(speed)
                    if (player.playSegment(line.startMs, line.endMs)) playbackStarted = true else failed = true
                },
                tag = "fast_diktat_play"
            )
        }
        OutlinedTextField(
            value = answer,
            onValueChange = { answer = it },
            label = { Text("Was hast du gehört?") },
            modifier = Modifier.fillMaxWidth().testTag("fast_diktat_input")
        )
        val r = result
        if (r == null) {
            AppButton(
                text = "Prüfen",
                enabled = ready && !failed && playbackStarted && answer.isNotBlank(),
                onClick = {
                    if (!ready || failed || !playbackStarted || answer.isBlank()) return@AppButton
                    val scored = DictationScorer.score(line.text, answer, DictationScorer.Options(umlautTolerant = true))
                    result = scored
                    // Weekly recap (12 Dec 2026): counts only, so the Wochenbrief can show fast speech understood.
                    com.example.FastSpeechLog.record(
                        context,
                        com.example.domain.weeklyletter.WeeklyRecapComposer.FastSpeechAttempt(
                            System.currentTimeMillis(), speed, scored.correctWords, scored.referenceWordCount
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
                if (r.perfect) "Alles verstanden." else "${r.correctWords} von ${r.referenceWordCount} Wörtern.",
                color = ink,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.testTag("fast_diktat_result")
            )
            Text("Gesagt wurde: „${line.text}“", color = ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("fast_diktat_reference"))
            if (lines.size > 1) {
                AppButton(text = "Nächster Satz", onClick = { player.pause(); index = (index + 1) % lines.size }, tag = "fast_diktat_next")
            }
        }
    }
}
