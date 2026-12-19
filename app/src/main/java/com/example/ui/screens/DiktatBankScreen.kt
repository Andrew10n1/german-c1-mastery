package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.curriculum.DiktatBankLoader
import com.example.data.curriculum.DiktatItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The bundled Tatoeba recordings and sentence credits; no generated replacement. */
@Composable
fun DiktatBankScreen(
    onBack: () -> Unit,
    items: List<DiktatItem>? = null,
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(items, items) {
        if (items == null) value = withContext(Dispatchers.IO) { DiktatBankLoader.load(context) }
    }
    var index by rememberSaveable { mutableStateOf(0) }
    val item = loaded?.getOrNull(index)
    val cue = remember(item) { item?.let { DiktatAudioCue("${DiktatBankLoader.AUDIO_DIR}/${it.audioFile}") } }
    val transport = rememberDiktatTransport(cue)
    androidx.compose.runtime.key(item?.id) {
        DiktatScreen(
            reference = item?.referenceTextDe.orEmpty(),
            onBack = { transport.stop(reset = true); onBack() },
            modifier = modifier,
            onMiss = onMiss,
            attributionDe = item?.attributionDe,
            onNext = loaded?.size?.takeIf { it > 1 }?.let { size ->
                { transport.stop(reset = true); index = (index + 1) % size }
            },
            emptyMessage = if (loaded == null) "Aufnahmen werden geladen …" else "In diesem Build wurde keine Diktataufnahme gefunden.",
            sourceLabel = "Tatoeba · menschliche Aufnahme",
            transport = transport,
            sentencePosition = if (item != null) "Satz ${index + 1} von ${loaded?.size}" else null,
        )
    }
}
