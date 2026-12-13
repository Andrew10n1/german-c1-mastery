package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.NativeSpeedClip
import com.example.audio.NativeSpeedClips
import com.example.audio.NativeSpeedClipsLoader
import com.example.audio.PublishedTranscriptCue
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** How many of the fastest clips the list offers: a short list to start, not a catalogue to browse. */
internal const val SCHNELL_HOEREN_LIST_SIZE = 12

internal fun schnellHoerenTempoLine(clip: NativeSpeedClip): String =
    "${clip.wordsPerMinute} Wörter/Min. · ${"%.1f".format(java.util.Locale.GERMAN, clip.syllablesPerSecond)} Silben/s"

internal fun schnellHoerenCues(clip: NativeSpeedClip): List<PublishedTranscriptCue> =
    clip.cues.map { PublishedTranscriptCue(it.text, it.startMs, it.endMs) }

/**
 * Schnell-Hören (13 Dec 2026, behind Feature.SCHNELL_HOEREN): stretches of real German talk podcasts, fastest first by
 * measured tempo, each trained as a speed-controlled dictation from the publisher's own audio. The text is a Whisper
 * machine transcript and says so; only confident cues become dictation lines.
 */
@Composable
fun SchnellHoerenScreen(
    onBack: () -> Unit,
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val loaded by produceState<NativeSpeedClips?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { NativeSpeedClipsLoader.load(context).getOrNull() ?: NativeSpeedClips.EMPTY }
    }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val uri = LocalUriHandler.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).testTag("schnell_hoeren"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppButton(text = "Zurück", onClick = { if (selectedId != null) selectedId = null else onBack() },
            style = AppButtonStyle.Tertiary, fullWidth = false, tag = "schnell_hoeren_back")
        Text("Schnell-Hören", style = MaterialTheme.typography.headlineMedium)
        val data = loaded
        val ranked = remember(data) {
            data?.let { NativeSpeedClipsLoader.byTempo(it.clips).take(SCHNELL_HOEREN_LIST_SIZE) }.orEmpty()
        }
        val selected = ranked.firstOrNull { it.id == selectedId }
        when {
            data == null -> Text("Wird geladen …", style = MaterialTheme.typography.bodyMedium)
            ranked.isEmpty() -> Text(
                "In diesem Build gibt es noch keine Schnell-Hören-Ausschnitte.",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("schnell_hoeren_empty")
            )
            selected == null -> {
                Text(
                    "Echte Talk-Podcasts, die schnellsten Ausschnitte zuerst. Das Tempo ist gemessen. " +
                        "Hör zu und tipp, was gesagt wurde.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(data.noticeDe, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("schnell_hoeren_notice"))
                ranked.forEach { clip ->
                    AppButton(
                        text = "${clip.show}: ${clip.episodeTitle.take(70)}\n${schnellHoerenTempoLine(clip)}",
                        onClick = { selectedId = clip.id },
                        style = AppButtonStyle.Secondary,
                        tag = "schnell_hoeren_clip_${clip.id}"
                    )
                }
            }
            else -> {
                Text("${selected.show} · ${selected.publisher}", style = MaterialTheme.typography.titleMedium)
                Text(selected.episodeTitle, style = MaterialTheme.typography.bodyMedium)
                Text(schnellHoerenTempoLine(selected), style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("schnell_hoeren_tempo"))
                FastSpeechDiktatSection(
                    audioUrl = selected.audioUrl,
                    cues = schnellHoerenCues(selected),
                    seedKey = "schnell:" + selected.id,
                    noteDe = "Die schnellsten Stellen dieses Ausschnitts, mit der Originalstimme. Hör zu, tipp, was gesagt wurde. " +
                        "Text: Whisper-Transkript, modellgeschätzt, nicht von Menschen geprüft.",
                    onMiss = onMiss
                )
                if (selected.episodeUrl.startsWith("https://")) {
                    Spacer(Modifier.height(4.dp))
                    AppButton(text = "Folge beim Anbieter öffnen", onClick = { uri.openUri(selected.episodeUrl) },
                        style = AppButtonStyle.Tertiary, fullWidth = false, tag = "schnell_hoeren_source")
                }
            }
        }
    }
}
