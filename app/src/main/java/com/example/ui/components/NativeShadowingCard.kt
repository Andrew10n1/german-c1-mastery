package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PodcastRssClient
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.audio.rememberHybridC1AudioController
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.ShadowingCoverageScorer
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.flow.first

/**
 * Native podcast listen → record → compare (feature review #2).
 *
 * The reference is the REAL episode's published (or explicitly local) transcript cue
 * and its native MP3 — not Gemini TTS. The comparison is honest text coverage via
 * [ShadowingCoverageScorer]; it explicitly is NOT a pronunciation/acoustic score.
 * No fake waveform similarity is claimed.
 */
@Composable
fun NativeShadowingCard(
    feedId: String,
    titleDe: String,
    onCoverageResult: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val context = LocalContext.current
    val audio = rememberHybridC1AudioController()
    val speech = rememberGermanSpeechRecognizerController()
    val asr = remember(context) { PodcastLocalAsrRepository(context.applicationContext) }

    var consent by remember { mutableStateOf(false) }
    var hasPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPerm = granted
        if (granted) speech.startListening()
    }
    LaunchedEffect(Unit) {
        consent = context.applicationContext.contentDataStore.data
            .first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
    }

    var episode by remember { mutableStateOf<com.example.audio.PodcastEpisodeItem?>(null) }
    var cueIndex by remember { mutableIntStateOf(0) }
    var transcript by remember { mutableStateOf<NativeTranscript?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedId) {
        PodcastRssClient.fetchEpisodes(context.applicationContext, feedId).fold(
            onSuccess = { list ->
                val ep = list.firstOrNull()
                episode = ep
                if (ep != null) {
                    asr.loadAvailable(ep).fold(
                        onSuccess = { published ->
                            transcript = NativeTranscript(
                                cues = published.cues.map { NativeCue(it.text, it.startMs, it.endMs) },
                                provenanceDe = published.noticeDe
                            )
                        },
                        onFailure = { loadError = "Für diese Folge liegt kein Transkript vor." }
                    )
                }
            },
            onFailure = { loadError = it.localizedMessage ?: "Feed nicht erreichbar." }
        )
    }

    val cues = transcript?.cues.orEmpty()
    val cue = cues.getOrNull(cueIndex.coerceIn(0, (cues.size - 1).coerceAtLeast(0)))
    val coverage = remember(speech.finalTranscription, cue?.text) {
        val spoken = speech.finalTranscription
        if (cue != null && spoken.isNotBlank()) ShadowingCoverageScorer.score(cue.text, spoken) else null
    }
    LaunchedEffect(coverage) {
        coverage?.let { onCoverageResult(it.coveragePercent) }
    }

    DsCard(modifier = modifier.testTag("native_shadowing_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsSectionHeader(title = titleDe)
            DsPill(
                text = "ECHTES AUDIO · ${episode?.sourceName ?: "Feed"}",
                mood = DsMood.PRIMARY,
                icon = com.example.ui.icons.AppIcon.LISTENING
            )
            if (loadError != null) {
                Text(loadError!!, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            if (cue != null) {
                Text(
                    text = cue.text,
                    style = com.example.ui.theme.DsReadingBody,
                    color = palette.textPrimary
                )
                transcript?.provenanceDe?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    DsGlowButton(
                        text = "Original abspielen",
                        icon = com.example.ui.icons.AppIcon.PLAY,
                        onClick = {
                            val startSec = (cue.startMs ?: 0L) / 1000
                            episode?.let { audio.playPodcastFrom(it, startSec.toInt()) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DsGlowButton(
                        text = if (speech.isListening) "Aufnahme stoppen" else "Selbst sprechen",
                        icon = com.example.ui.icons.AppIcon.SPEAK,
                        mood = DsMood.SECONDARY,
                        onClick = {
                            when {
                                speech.isListening -> speech.stopListening()
                                hasPerm -> speech.startListening()
                                consent -> permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                else -> loadError = "Bitte zuerst in Profil → Datenschutz der Sprachaufnahme zustimmen."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (cues.size > 1) {
                    DsGhostAction(text = "Nächste Textstelle (${cueIndex + 1}/${cues.size})", onClick = {
                        audio.stop()
                        cueIndex = (cueIndex + 1) % cues.size
                    })
                }
                coverage?.let { report ->
                    Text(
                        text = "Textabdeckung: ${report.coveragePercent}% · ${report.matchedTokenCount}/${report.referenceTokenCount} Wörter erkannt",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    if (report.missedWords.isNotEmpty()) {
                        Text("Ausgelassen: ${report.missedWords.take(6).joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Text(report.noteDe, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            } else if (loadError == null) {
                Text("Original und Transkript werden geladen …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }
    }
}

private data class NativeCue(val text: String, val startMs: Long?, val endMs: Long?)
private data class NativeTranscript(val cues: List<NativeCue>, val provenanceDe: String)
