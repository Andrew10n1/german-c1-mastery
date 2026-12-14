package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.audio.PodcastLocalAsrRepository
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.SkillAccent
import com.example.ui.theme.LocalVibePalette
import com.example.work.WhisperPrefetchWorker
import kotlinx.coroutines.delay

/** Size shown before the learner decides; matches the model the repository downloads (Whisper Small, quantised). */
internal const val WHISPER_MODEL_SIZE_LABEL = "ca. 190 MB"

/** Which line and action the Whisper group offers; pure so it can be tested without Compose. */
internal enum class WhisperModelState { READY, NEEDS_CONSENT, OFFER, QUEUED }

internal fun whisperModelState(ready: Boolean, consent: Boolean, queued: Boolean): WhisperModelState = when {
    ready -> WhisperModelState.READY
    !consent -> WhisperModelState.NEEDS_CONSENT
    queued -> WhisperModelState.QUEUED
    else -> WhisperModelState.OFFER
}

/**
 * Profil / Einstellungen: the offline speech model. Nothing downloads on its own (owner decision, 14 Dec 2026):
 * the size is shown, the download starts with one explicit tap, and it waits for Wi-Fi.
 */
@Composable
internal fun WhisperModelGroup(voiceConsent: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val palette = LocalVibePalette.current
    val repo = remember { PodcastLocalAsrRepository(context.applicationContext) }
    var ready by remember { mutableStateOf(repo.modelReady) }
    var queued by remember { mutableStateOf(false) }
    LaunchedEffect(queued) {
        while (queued && !ready) {
            delay(3_000)
            ready = repo.modelReady
        }
    }
    val state = whisperModelState(ready, voiceConsent, queued)
    SettingsGroup(
        title = "Offline-Spracherkennung",
        accent = SkillAccent.Sprechen,
        modifier = modifier.testTag("whisper_model_group")
    ) {
        Text(
            when (state) {
                WhisperModelState.READY -> "Geladen. Die Erkennung läuft auf dem Gerät."
                WhisperModelState.NEEDS_CONSENT -> "Erst „Sprachaufnahme“ oben erlauben, dann kannst du das Modell laden ($WHISPER_MODEL_SIZE_LABEL)."
                WhisperModelState.QUEUED -> "Wird im Hintergrund geladen, sobald WLAN da ist ($WHISPER_MODEL_SIZE_LABEL)."
                WhisperModelState.OFFER -> "Modell $WHISPER_MODEL_SIZE_LABEL, nur über WLAN. Es lädt nichts von selbst."
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.testTag("whisper_model_status")
        )
        if (state == WhisperModelState.OFFER) {
            DsGhostAction(
                text = "Modell laden ($WHISPER_MODEL_SIZE_LABEL)",
                onClick = {
                    WhisperPrefetchWorker.enqueue(context.applicationContext)
                    queued = true
                },
                testTag = "whisper_model_download",
                background = palette.elevatedSurface
            )
        }
    }
}
