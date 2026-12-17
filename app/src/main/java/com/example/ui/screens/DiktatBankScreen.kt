package com.example.ui.screens

import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.curriculum.DiktatBankLoader
import com.example.data.curriculum.DiktatItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Diktat from the human-sourced bank (4 Dec 2026, Instinct; UNCOMPILED until CI). Plays the real
 * recording, scores word by word with DiktatScreen's DictationScorer, shows the per-item credit line
 * after checking. Nothing is saved. [items] is injectable for tests.
 */
@Composable
fun DiktatBankScreen(
    onBack: () -> Unit,
    items: List<DiktatItem>? = null,
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(items ?: emptyList(), items) {
        if (items == null) value = withContext(Dispatchers.IO) { DiktatBankLoader.load(context) }
    }
    var index by remember { mutableStateOf(0) }
    val item = loaded.getOrNull(index % loaded.size.coerceAtLeast(1))
    val player = remember(item?.id) { arrayOfNulls<MediaPlayer>(1) }
    var heardFullClip by remember(item?.id) { mutableStateOf(false) }
    var playbackError by remember(item?.id) { mutableStateOf(false) }
    DisposableEffect(item?.id) { onDispose { runCatching { player[0]?.release() }; player[0] = null } }

    fun play(it: DiktatItem) {
        runCatching { player[0]?.release() }
        player[0] = null
        heardFullClip = false
        playbackError = false
        player[0] = playAssetAudio(context, "${DiktatBankLoader.AUDIO_DIR}/${it.audioFile}",
            onCompleted = { if (player[0] === it) heardFullClip = true },
            onPlaybackError = {
                if (player[0] === it) {
                    player[0] = null
                    heardFullClip = false
                    playbackError = true
                }
            })
        playbackError = player[0] == null
    }

    androidx.compose.runtime.key(item?.id) {
        DiktatScreen(
            reference = item?.referenceTextDe.orEmpty(),
            onBack = onBack,
            modifier = modifier,
            onPlayAudio = { item?.let { play(it) } },
            onMiss = onMiss,
            attributionDe = item?.attributionDe,
            recordedPracticeOnly = true,
            canCheck = heardFullClip,
            playbackNote = when {
                playbackError -> "Die Aufnahme konnte nicht abgespielt werden. Versuche es erneut."
                !heardFullClip && item != null -> "Höre den Satz bis zum Ende, bevor du deine Antwort prüfst."
                else -> null
            },
            onNext = if (loaded.size > 1) ({ index = (index + 1) % loaded.size }) else null
        )
    }
}
