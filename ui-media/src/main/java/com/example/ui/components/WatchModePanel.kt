package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.example.audio.AudioClipCutter
import com.example.audio.PublishedTranscriptCue
import com.example.domain.vocabulary.SentenceTranslator
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsSpace
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.LocalVibePalette
import com.example.watch.SentenceCard
import com.example.watch.SentenceCardStore
import com.example.watch.SentenceMining
import com.example.watch.TranscriptOrigin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Folder of the sentence-card store inside the app's private files. */
fun sentenceCardStore(context: android.content.Context): SentenceCardStore =
    SentenceCardStore(File(context.filesDir, "sentence_cards"))

/**
 * Watch mode under the video (10 Dec 2026, item 6): second caption line with the English translation of the
 * sentence on screen (the German line is the tappable caption above), sentence loop with previous/next, and
 * "Satz speichern", which cuts the sentence's audio and stores a card carrying it.
 *
 * Needs timed cues: without them it shows one honest line and nothing else. Translations are machine output and
 * labelled so; they are fetched for the sentence on screen only and cached for the session.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun WatchModePanel(
    cues: List<PublishedTranscriptCue>,
    playheadMs: State<Int>,
    isPlaying: Boolean,
    canSeek: Boolean,
    onSeek: (Int) -> Unit,
    mediaUrl: String,
    clipSourceUrl: String?,
    title: String,
    origin: TranscriptOrigin = TranscriptOrigin.PUBLISHER_CAPTIONS,
    modifier: Modifier = Modifier,
) {
    val palette = LocalVibePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val segments = remember(cues) { SentenceLooper.segments(cues) }
    if (segments.isEmpty()) {
        Text(
            "Watch-Modus nicht verfügbar: dieses Transkript hat keine Satzzeiten.",
            style = daylightSerif(14.sp),
            color = palette.textSecondary,
            modifier = modifier.padding(horizontal = DsSpace.md).testTag("watch_unavailable")
        )
        return
    }
    val playing by rememberUpdatedState(isPlaying)
    val seek by rememberUpdatedState(onSeek)
    val controller = remember(cues) { SentenceLoopController { ms -> seek(ms.toInt()) } }
    var loopOn by remember(cues) { mutableStateOf(false) }
    var loopPass by remember(cues) { mutableIntStateOf(0) }
    var loopRepeats by remember(cues) { mutableIntStateOf(SentenceLoopController.UNLIMITED) }
    fun sync() { loopOn = controller.enabled; loopPass = controller.pass; loopRepeats = controller.repeatLimit }
    LaunchedEffect(segments) { controller.setSegments(segments); sync() }
    LaunchedEffect(controller) {
        snapshotFlow { playheadMs.value }.collect { pos ->
            if (playing && controller.tick(pos.toLong())) sync() else if (!controller.enabled && loopOn) sync()
        }
    }

    var showTranslation by remember { mutableStateOf(true) }
    val translations = remember(cues) { mutableStateMapOf<Int, String>() }
    val translator = remember { SentenceTranslator() }
    val activeCueState = remember(cues) { derivedStateOf { SentenceMining.cueIndexAt(cues, playheadMs.value.toLong()) } }
    val activeCue by activeCueState
    LaunchedEffect(activeCue, showTranslation) {
        val i = activeCue
        if (!showTranslation || i < 0 || translations.containsKey(i)) return@LaunchedEffect
        val text = cues[i].text.trim()
        translator.translate(text).onSuccess { translations[i] = it }
    }

    var saveStatus by remember(cues) { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth().testTag("watch_panel"), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        val tr = translations[activeCue]
        if (showTranslation && activeCue >= 0) {
            Text(
                tr ?: "Übersetzung wird geladen …",
                style = daylightSerif(16.sp),
                color = if (tr != null) DaylightColors.Cream else palette.textSecondary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.md).testTag("watch_translation_line")
            )
            if (tr != null) Text(
                "Übersetzung maschinell",
                style = DaylightLabel,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = DsSpace.md)
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.md),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DsButton(
                text = if (showTranslation) "Übersetzung · an" else "Übersetzung · aus",
                onClick = { showTranslation = !showTranslation },
                tone = if (showTranslation) DsButtonTone.Primary else DsButtonTone.Secondary,
                tag = "watch_translation_toggle"
            )
            if (canSeek) {
                DsButton(
                    text = "Vorheriger Satz",
                    onClick = { controller.previous(playheadMs.value.toLong()); sync() },
                    tone = DsButtonTone.Secondary, tag = "watch_prev"
                )
                DsButton(
                    text = if (loopOn) "Satz wiederholen · an" else "Satz wiederholen",
                    onClick = {
                        if (controller.enabled) controller.disable() else controller.enableAt(playheadMs.value.toLong())
                        sync()
                    },
                    tone = if (loopOn) DsButtonTone.Primary else DsButtonTone.Secondary, tag = "watch_loop"
                )
                DsButton(
                    text = "Nächster Satz",
                    onClick = { controller.next(playheadMs.value.toLong()); sync() },
                    tone = DsButtonTone.Secondary, tag = "watch_next"
                )
                if (loopOn) DsButton(
                    text = "Wiederholungen: ${SentenceLoopController.limitLabel(loopRepeats)} · ${SentenceLoopController.passLabel(loopPass, loopRepeats)}",
                    onClick = { controller.cycleRepeatLimit(); sync() },
                    tone = DsButtonTone.Secondary, tag = "watch_repeats"
                )
            }
            DsButton(
                text = if (saving) "Speichere …" else "Satz speichern",
                onClick = {
                    val i = activeCue
                    if (i >= 0 && !saving) {
                        saving = true
                        scope.launch {
                            val translation = translations[i]
                            val result = withContext(Dispatchers.IO) {
                                saveSentenceCard(context, cues, i, mediaUrl, clipSourceUrl, title, translation, origin)
                            }
                            saveStatus = result
                            saving = false
                        }
                    }
                },
                tone = DsButtonTone.Primary, tag = "watch_save"
            )
        }
        saveStatus?.let {
            Text(it, style = DaylightLabel, color = DaylightColors.Cream, modifier = Modifier.padding(horizontal = DsSpace.md).testTag("watch_save_status"))
        }
    }
}

/** Builds the card, cuts its audio when the source allows it and stores it. Returns the status line. */
private fun saveSentenceCard(
    context: android.content.Context,
    cues: List<PublishedTranscriptCue>,
    cueIndex: Int,
    mediaUrl: String,
    clipSourceUrl: String?,
    title: String,
    translation: String?,
    origin: TranscriptOrigin,
): String {
    val base = SentenceMining.buildCard(cues, cueIndex, clipSourceUrl ?: mediaUrl, title, translation, origin)
        ?: return "Dieser Satz lässt sich nicht speichern (keine Zeitangaben)."
    val store = sentenceCardStore(context)
    val clip = store.clipFile(base.id)
    val cut = clipSourceUrl != null && AudioClipCutter.cut(clipSourceUrl, base.clipStartMs, base.clipEndMs, clip)
    store.put(base.copy(audioClipPath = if (cut) clip.absolutePath else null))
    return if (cut) "Gespeichert · mit Audio-Ausschnitt" else "Gespeichert · nur Zeitbereich (Audio ließ sich nicht ausschneiden)"
}

/** Saved sentence cards with play buttons for their audio clip. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SentenceCardsSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val cards = remember { mutableStateListOf<SentenceCard>() }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) {
        val loaded = withContext(Dispatchers.IO) { sentenceCardStore(context).all() }
        cards.clear(); cards.addAll(loaded)
    }
    val player = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) { onDispose { player.release() } }
    if (cards.isEmpty()) return
    DsCard(modifier = modifier.testTag("sentence_cards")) {
        Text("Gespeicherte Sätze", style = DaylightLabel, color = DaylightColors.Cream)
        cards.forEach { card ->
            Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(card.sentence, style = daylightSerif(17.sp), color = LocalVibePalette.current.textPrimary)
                card.translation?.let { Text(it, style = daylightSerif(15.sp), color = LocalVibePalette.current.textSecondary) }
                Text(card.provenanceDe, style = DaylightLabel, color = LocalVibePalette.current.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DsButton(text = "Anhören", tone = DsButtonTone.Secondary, tag = "card_play_${card.id}", onClick = {
                        val item = if (card.audioClipPath != null && File(card.audioClipPath!!).exists())
                            MediaItem.fromUri(Uri.fromFile(File(card.audioClipPath!!)))
                        else MediaItem.Builder().setUri(card.mediaUrl).setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(card.clipStartMs).setEndPositionMs(card.clipEndMs).build()
                        ).build()
                        player.setMediaItem(item); player.prepare(); player.play()
                    })
                    DsButton(text = "Löschen", tone = DsButtonTone.Text, tag = "card_delete_${card.id}", onClick = {
                        sentenceCardStore(context).delete(card.id); tick++
                    })
                }
            }
        }
    }
}
