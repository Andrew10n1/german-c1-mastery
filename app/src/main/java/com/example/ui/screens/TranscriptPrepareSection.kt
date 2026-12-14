package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.work.PodcastTranscriptWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

/** What the "Transkript vorbereiten" block shows; derived from WorkManager state, never from guesses. */
internal sealed interface PrepareUi {
    /** Nothing running. [resumeFraction] is the already finished share of an interrupted run, if any. */
    data class Idle(val resumeFraction: Float? = null) : PrepareUi
    /** Queued, waiting for the chosen network/charging conditions. */
    data object Waiting : PrepareUi
    data class Running(val phase: String, val fraction: Float?) : PrepareUi
    data class Failed(val messageDe: String) : PrepareUi
    data object Done : PrepareUi
}

/** Pure mapping from WorkManager state + the worker's progress data. [sawActive]: this screen watched it run. */
internal fun prepareUiOf(
    state: WorkInfo.State?,
    phase: String?,
    progress: Float?,
    errorDe: String?,
    resumeFraction: Float?,
    sawActive: Boolean
): PrepareUi = when (state) {
    WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> PrepareUi.Waiting
    WorkInfo.State.RUNNING -> PrepareUi.Running(phase ?: "TRANSCRIBING", progress?.takeIf { it >= 0f })
    WorkInfo.State.SUCCEEDED -> if (sawActive) PrepareUi.Done else PrepareUi.Idle(resumeFraction)
    WorkInfo.State.FAILED -> PrepareUi.Failed(errorDe ?: "Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
    WorkInfo.State.CANCELLED, null -> PrepareUi.Idle(resumeFraction)
}

internal fun prepareStatusDe(ui: PrepareUi): String? = when (ui) {
    is PrepareUi.Idle -> ui.resumeFraction?.let { "Angefangen: ${(it * 100).toInt()} % sind schon transkribiert. Es geht dort weiter." }
    PrepareUi.Waiting -> "Wartet auf die gewählten Bedingungen (WLAN bzw. Ladegerät). Es startet dann von selbst."
    is PrepareUi.Running -> when (ui.phase) {
        "MODEL_DOWNLOAD" -> "Sprachmodell wird geladen …"
        "AUDIO_DOWNLOAD" -> "Folge wird geladen …"
        "DECODING", "PUBLISHER_CHECK" -> "Audio wird vorbereitet …"
        else -> ui.fraction?.let { "Transkribiert: ${(it * 100).toInt()} %" } ?: "Transkribiert …"
    }
    is PrepareUi.Failed -> ui.messageDe
    PrepareUi.Done -> "Fertig. Das Transkript ist auf diesem Gerät gespeichert."
}

/**
 * Explicit, durable "Transkript vorbereiten" (8 Dec 2026): hands the episode to [PodcastTranscriptWorker] on the
 * learner's tap, with Wi-Fi-only (default) and charging-only options, visible progress and cancel. The work survives
 * leaving the screen and resumes after interruption. [onFinished] fires only when the run completed while watched.
 */
@Composable
internal fun TranscriptPrepareSection(
    episode: PodcastEpisodeItem,
    enabled: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    var wifiOnly by rememberSaveable { mutableStateOf(true) }
    var chargingOnly by rememberSaveable { mutableStateOf(false) }
    val manager = remember { runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() }
    val name = remember(episode.audioUrl) { PodcastTranscriptWorker.uniqueName(episode.audioUrl) }
    val infos by remember(manager, name) {
        manager?.getWorkInfosForUniqueWorkFlow(name) ?: flowOf(emptyList())
    }.collectAsState(initial = emptyList())
    val info = infos.firstOrNull { !it.state.isFinished } ?: infos.lastOrNull()
    var sawActive by remember(episode.audioUrl) { mutableStateOf(false) }
    val resume = produceState<Float?>(null, episode.audioUrl, info?.state) {
        value = withContext(Dispatchers.IO) { PodcastLocalAsrRepository(context).resumableFraction(episode.audioUrl) }
    }.value
    val ui = prepareUiOf(
        state = info?.state,
        phase = info?.progress?.getString(PodcastTranscriptWorker.KEY_PHASE),
        progress = info?.progress?.getFloat(PodcastTranscriptWorker.KEY_PROGRESS, -1f),
        errorDe = info?.outputData?.getString(PodcastTranscriptWorker.KEY_ERROR),
        resumeFraction = resume,
        sawActive = sawActive
    )
    LaunchedEffect(ui) {
        if (ui is PrepareUi.Waiting || ui is PrepareUi.Running) sawActive = true
        if (ui is PrepareUi.Done) onFinished()
    }
    val busy = ui is PrepareUi.Waiting || ui is PrepareUi.Running
    var notified by remember { mutableStateOf(PodcastTranscriptWorker.notificationsVisible(context)) }
    val notificationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notified = PodcastTranscriptWorker.notificationsVisible(context)
    }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("podcast_transcript_prepare"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "Auf diesem Gerät vorbereiten, erst nach deinem Tippen. Fehlt das Modell, lade es zuerst im Profil über WLAN.",
            style = DaylightLabel.copy(fontSize = 14.sp, lineHeight = 20.sp), color = SbeColors.TextSecondary
        )
        PrepareToggle("Nur im WLAN", wifiOnly, !busy, "podcast_transcript_wifi_only") { wifiOnly = it }
        PrepareToggle("Nur beim Laden", chargingOnly, !busy, "podcast_transcript_charging_only") { chargingOnly = it }
        prepareStatusDe(ui)?.let {
            Text(
                it, style = DaylightLabel.copy(fontSize = 14.sp, lineHeight = 20.sp), color = SbeColors.TextPrimary,
                modifier = Modifier.testTag("podcast_transcript_prepare_status")
            )
        }
        if (ui is PrepareUi.Running) {
            val fraction = ui.fraction
            if (fraction != null && ui.phase == "TRANSCRIBING") {
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().testTag("podcast_transcript_prepare_progress"))
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().testTag("podcast_transcript_prepare_progress"))
            }
        }
        if (!busy && enabled && !notified && Build.VERSION.SDK_INT >= 33) {
            AppButton(
                text = "Benachrichtigung erlauben",
                onClick = { notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS) },
                style = AppButtonStyle.Tertiary,
                tag = "podcast_transcript_notifications",
            )
        }
        if (!notified) {
            Text("Ohne Benachrichtigung siehst du den Fortschritt hier.",
                style = DaylightLabel, color = SbeColors.TextSecondary)
        }
        if (busy) {
            AppButton(
                text = "Abbrechen",
                onClick = { info?.id?.let { PodcastTranscriptWorker.cancel(context, episode.audioUrl, it) } },
                style = AppButtonStyle.Tertiary,
                tag = "podcast_transcript_prepare_cancel"
            )
        } else {
            AppButton(
                text = if (ui is PrepareUi.Idle && ui.resumeFraction != null) "Transkript fortsetzen" else "Transkript vorbereiten",
                onClick = { PodcastTranscriptWorker.enqueue(context, episode, wifiOnly, chargingOnly) },
                enabled = enabled && manager != null,
                style = AppButtonStyle.Secondary,
                tag = "podcast_transcript_prepare_start"
            )
        }
    }
}

@Composable
private fun PrepareToggle(label: String, checked: Boolean, enabled: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Text(label, style = DaylightLabel.copy(fontSize = 15.sp), color = SbeColors.TextPrimary, modifier = Modifier.padding(start = 8.dp))
    }
}
