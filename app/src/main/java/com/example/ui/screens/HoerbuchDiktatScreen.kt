package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.curriculum.HoerbuchClip
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchLoader
import com.example.data.curriculum.HoerbuchSentence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** One dictation sentence: its clip (for the audio file) and the sentence with its time span. */
internal data class HoerbuchDiktatItem(val clip: HoerbuchClip, val sentence: HoerbuchSentence)

/**
 * Sentences of the Hörbuch clips that suit dictation: 5-24 words and at most 14 s long. The order is a
 * fixed shuffle (seed 7) so neighbouring sentences of one clip do not follow each other. The text is
 * the book's own sentence; nothing is written by us.
 */
internal fun hoerbuchDiktatItems(lib: HoerbuchLibrary): List<HoerbuchDiktatItem> =
    lib.clips.flatMap { c ->
        c.sentences.filter { s ->
            val words = s.text.trim().split(Regex("\\s+")).size
            words in 5..24 && (s.endMs - s.startMs) <= 14_000L
        }.map { HoerbuchDiktatItem(c, it) }
    }.shuffled(Random(7))

/** Original sentence, recording and alignment from the bundled audiobook catalogue. */
@Composable
fun HoerbuchDiktatScreen(
    onBack: () -> Unit,
    library: HoerbuchLibrary? = null,
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) = HoerbuchDiktatRoom(onBack, library, onMiss, modifier)

@Composable
internal fun HoerbuchDiktatRoom(
    onBack: () -> Unit,
    library: HoerbuchLibrary? = null,
    onMiss: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    audio: DiktatAudio? = null,
) {
    val context = LocalContext.current
    val lib by produceState(library, library) {
        if (library == null) value = withContext(Dispatchers.IO) { HoerbuchLoader.load(context) }
    }
    val items = remember(lib) { lib?.let { hoerbuchDiktatItems(it) }.orEmpty() }
    var index by rememberSaveable { mutableStateOf(0) }
    val item = items.getOrNull(index % items.size.coerceAtLeast(1))
    val cue = remember(item) { item?.let {
        DiktatAudioCue("${HoerbuchLoader.DIR}/${it.clip.audioFile}", it.sentence.startMs, it.sentence.endMs)
    } }
    val transport = rememberDiktatTransport(cue, audio)
    androidx.compose.runtime.key(cue) {
        DiktatScreen(
            reference = item?.sentence?.text.orEmpty(),
            onBack = { transport.stop(reset = true); onBack() },
            modifier = modifier,
            onMiss = onMiss,
            attributionDe = item?.let { lib?.attributionDe(it.clip) },
            onNext = if (items.size > 1) ({ transport.stop(reset = true); index = (index + 1) % items.size }) else null,
            emptyMessage = if (lib == null) "Hörbuch wird geladen …" else "In diesem Hörbuch ist kein Diktatsatz verfügbar.",
            sourceLabel = if (item != null) "Hörbuch · ${item.clip.reader} · LibriVox" else "Hörbuch",
            sourceNote = lib?.labels?.alignDe,
            transport = transport,
            sentencePosition = if (item != null) "Satz ${index + 1} von ${items.size}" else null,
        )
    }
}
