package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.random.Random
import com.example.ui.theme.renderAnimationsStatic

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

/**
 * Diktat with real voices (7 Dec 2026; UNCOMPILED until CI): plays one sentence cut from a LibriVox
 * clip, the learner types it, DiktatScreen scores it word by word. Misses go to [onMiss].
 */
@Composable
fun HoerbuchDiktatScreen(
    onBack: () -> Unit,
    library: HoerbuchLibrary? = null,
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lib by produceState(library, library) {
        if (library == null) value = withContext(Dispatchers.IO) { HoerbuchLoader.load(context) }
    }
    val items = remember(lib) { lib?.let { hoerbuchDiktatItems(it) }.orEmpty() }
    var index by rememberSaveable { mutableStateOf(0) }
    val item = items.getOrNull(index % items.size.coerceAtLeast(1))
    val player = remember { HoerbuchPlayer(context) }
    var loadedClipId by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { player.release() } }
    // Parked under Robolectric (10 Dec 2026): the endless 60 ms ticker keeps the main
    // scheduler busy forever, so Compose never idles and the fork hangs for the next test.
    if (!renderAnimationsStatic) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(player.tickDelayMs())
                player.tickSegment()
            }
        }
    }

    fun play(it: HoerbuchDiktatItem) {
        if (loadedClipId != it.clip.id) {
            if (!player.load("${HoerbuchLoader.DIR}/${it.clip.audioFile}")) return
            loadedClipId = it.clip.id
        }
        player.playSegment(it.sentence.startMs, it.sentence.endMs)
    }

    androidx.compose.runtime.key(item?.sentence?.text) {
        DiktatScreen(
            reference = item?.sentence?.text.orEmpty(),
            onBack = onBack,
            modifier = modifier,
            onPlayAudio = { item?.let { play(it) } },
            onMiss = onMiss,
            attributionDe = item?.let { lib?.attributionDe(it.clip) },
            onNext = if (items.size > 1) ({ index = (index + 1) % items.size }) else null
        )
    }
}
