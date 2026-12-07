package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.data.curriculum.HoerbuchClip
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchLoader
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassChip
import com.example.ui.ds.GlowDisc
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveLoading
import com.example.ui.ds.ImmersiveSheet
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SheetLine
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Hörbuch (7 Dec 2026; UNCOMPILED until CI). Real human audio with the real public-domain text:
 * LibriVox volunteer readings of Project Gutenberg books, cut on sentence boundaries. Flow: a
 * library of clips, then one clip with a blind first listen (text hidden), then the text with the
 * spoken sentence marked, one-sentence repeat, 0.8x speed and tap-a-word vocabulary. Source, voice
 * and the automatic-alignment caveat are always one tap away (info button). Nothing is saved yet
 * except the word the learner chooses to keep.
 */
@Composable
fun HoerbuchScreen(
    onBack: () -> Unit,
    wordLookupState: WordLookupUiState = WordLookupUiState.Idle,
    sentenceTranslationState: SentenceTranslationUiState? = null,
    onWordTapped: (word: String, sentence: String, sourceTitle: String) -> Unit = { _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> },
    onPronunciationResult: (line: String, accuracyPercent: Int) -> Unit = { _, _ -> },
    library: HoerbuchLibrary? = null,
    initialClipId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(library, library) {
        if (library == null) value = withContext(Dispatchers.IO) { HoerbuchLoader.load(context) }
    }
    val lib = loaded
    var selectedId by rememberSaveable { mutableStateOf(initialClipId) }
    var dictation by rememberSaveable { mutableStateOf(false) }
    var shadowing by rememberSaveable { mutableStateOf(false) }
    val selected = lib?.clips?.firstOrNull { it.id == selectedId }
    val ac = SkillAccent.Hoeren
    // System back steps out of a clip / Diktat / Nachsprechen into the library before it leaves the screen.
    androidx.activity.compose.BackHandler(enabled = selected != null || dictation || shadowing) {
        if (selected != null) selectedId = null else { dictation = false; shadowing = false }
    }

    Box(modifier.fillMaxSize().testTag("hoerbuch")) {
        ImmersiveBackdrop(ac, decor = HeroDecor.Waves) {
            when {
                lib == null -> Box(Modifier.fillMaxSize()) {
                    ImmersiveLoading(ac, "hoerbuch_loading", Modifier.fillMaxSize(), label = "Hörbuch wird geladen …")
                    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(24.dp)) {
                        ImmersiveTopBar("Hörbuch", 0, 1, onBack, "hoerbuch", accent = ac, showProgress = false)
                    }
                }
                lib.clips.isEmpty() -> Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    ImmersiveTopBar("Hörbuch", 0, 1, onBack, "hoerbuch", accent = ac, showProgress = false)
                    Spacer(Modifier.height(64.dp))
                    Text("Noch keine Aufnahmen", style = daylightSerif(30.sp), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.testTag("hoerbuch_empty"))
                    Spacer(Modifier.height(10.dp))
                    Text("Die Hörbuch-Clips sind in diesem Build nicht enthalten.", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp), color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    ImmersiveButton("Zurück", onBack, "hoerbuch_empty_back", accent = ac)
                }
                selected == null && dictation -> HoerbuchDiktatScreen(onBack = { dictation = false }, library = lib, onMiss = onMiss)
                selected == null && shadowing -> HoerbuchShadowingScreen(onBack = { shadowing = false }, library = lib, onPronunciationResult = onPronunciationResult)
                selected == null -> HoerbuchLibraryView(lib, onBack, { selectedId = it.id }, { dictation = true }, { shadowing = true })
                else -> androidx.compose.runtime.key(selected.id) {
                    HoerbuchPlayerView(
                        lib = lib,
                        clip = selected,
                        onBack = { selectedId = null },
                        onWordTapped = onWordTapped
                    )
                }
            }
        }
        WordMeaningSheet(
            state = wordLookupState,
            onSave = onSaveTappedWord,
            onDismiss = onDismissWordSheet,
            sentenceTranslationState = sentenceTranslationState,
            onTranslateSentence = onTranslateSentence,
            onSpeakWord = onSpeakWord
        )
    }
}

@Composable
private fun HoerbuchLibraryView(lib: HoerbuchLibrary, onBack: () -> Unit, onOpen: (HoerbuchClip) -> Unit, onDictation: () -> Unit, onShadowing: () -> Unit) {
    val ac = SkillAccent.Hoeren
    var info by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
        ImmersiveTopBar("Hörbuch", 0, 1, onBack, "hoerbuch", onInfo = { info = true }, infoTag = "hoerbuch_info_btn", accent = ac, showProgress = false)
        LazyColumn(Modifier.weight(1f).testTag("hoerbuch_list"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Spacer(Modifier.height(20.dp))
                Text("Echte Stimmen,\nechter Text", style = daylightSerif(36.sp, lineHeightEm = 1.05f), color = Color.White, modifier = Modifier.testTag("hoerbuch_head"))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Freiwillige lesen gemeinfreie Bücher vor. Du hörst zuerst ohne Text, liest dann mit und tippst Wörter an, die du behalten willst.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ImmersiveButton("Nachsprechen", onShadowing, "hoerbuch_shadowing_open", Modifier.weight(1f), primary = false, accent = ac)
                    ImmersiveButton("Diktat", onDictation, "hoerbuch_diktat", Modifier.weight(1f), primary = false, accent = ac)
                }
                Spacer(Modifier.height(6.dp))
            }
            lib.works.forEach { work ->
                val clips = lib.clipsOf(work.id)
                if (clips.isNotEmpty()) {
                    item(key = "work_${work.id}") {
                        Column(Modifier.padding(top = 14.dp, bottom = 2.dp)) {
                            Text(work.author.uppercase(), style = DaylightLabel, color = ac.glow)
                            Text(work.title, style = daylightSerif(26.sp), color = Color.White)
                            Text(work.register, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f))
                        }
                    }
                    itemsIndexed(clips, key = { _, c -> c.id }) { i, c ->
                        HoerbuchClipRow(i + 1, c, onOpen)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    ImmersiveSheet(info, "Quelle und Hinweise", { info = false }, "hoerbuch_info") {
        SheetLine("Stimme: ${lib.labels.audioDe}.", "hoerbuch_info_line_0")
        SheetLine("Text: ${lib.labels.textDe}.", "hoerbuch_info_line_1")
        SheetLine("Zeiten: ${lib.labels.alignDe}.", "hoerbuch_info_line_2")
        if (lib.labels.textNoteDe.isNotBlank()) SheetLine(lib.labels.textNoteDe, "hoerbuch_info_line_3")
    }
}

@Composable
private fun HoerbuchClipRow(number: Int, clip: HoerbuchClip, onOpen: (HoerbuchClip) -> Unit) {
    val ac = SkillAccent.Hoeren
    val minutes = (clip.durationSec / 60).toInt()
    val seconds = (clip.durationSec % 60).toInt()
    Row(
        Modifier.fillMaxWidth().testTag("hoerbuch_clip_${clip.id}").clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1)
            .clickable { onOpen(clip) }.heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("%02d".format(number), style = daylightSerif(28.sp), color = ac.glow, modifier = Modifier.width(44.dp))
        Column(Modifier.weight(1f)) {
            Text(clip.sectionTitle.ifBlank { "Ausschnitt $number" }, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 16.sp), color = Color.White, maxLines = 2)
            Text("${clip.reader} · $minutes:%02d".format(seconds), style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f))
        }
        if (clip.hintsDe.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            GlassChip(clip.hintsDe.first())
        }
    }
}

@Composable
private fun HoerbuchPlayerView(
    lib: HoerbuchLibrary,
    clip: HoerbuchClip,
    onBack: () -> Unit,
    onWordTapped: (word: String, sentence: String, sourceTitle: String) -> Unit
) {
    val context = LocalContext.current
    val ac = SkillAccent.Hoeren
    val work = lib.work(clip.workId)
    var failed by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf((clip.durationSec * 1000).toLong()) }
    var showText by rememberSaveable { mutableStateOf(false) }
    var slow by rememberSaveable { mutableStateOf(false) }
    var info by rememberSaveable { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val player = remember(clip.id) {
        HoerbuchPlayer(context, onCompleted = { }, onError = { })
    }
    DisposableEffect(clip.id) {
        val ok = player.load("${HoerbuchLoader.DIR}/${clip.audioFile}")
        failed = !ok
        if (ok) durationMs = player.durationMs().takeIf { it > 0 } ?: durationMs
        onDispose { player.release() }
    }
    // Pause when the app leaves the foreground: a forgotten clip must not keep talking.
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner, clip.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) { player.pause(); playing = false }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }
    // Follow the player: position for the bar and the marked sentence, end of clip, end of a repeated sentence.
    LaunchedEffect(playing, clip.id) {
        while (playing) {
            positionMs = player.positionMs()
            val end = player.segmentEndMs
            if (end > 0 && positionMs >= end) {
                player.pause()
                player.clearSegment()
                playing = false
            } else if (!player.isPlaying()) {
                playing = false
                if (positionMs >= durationMs - 400) positionMs = durationMs
            }
            delay(80)
        }
    }

    fun togglePlay() {
        if (failed) return
        if (player.isPlaying()) {
            player.pause(); playing = false
        } else {
            if (positionMs >= durationMs - 300) player.seekTo(0L)
            player.clearSegment()
            playing = player.play()
        }
    }

    val active = HoerbuchLoader.activeSentenceIndex(clip.sentences, positionMs)
    val listState = rememberLazyListState()
    LaunchedEffect(active, showText) {
        if (showText && active >= 0) runCatching { listState.animateScrollToItem(active) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
        ImmersiveTopBar("Hörbuch", 0, 1, onBack, "hoerbuch_player", onInfo = { info = true }, infoTag = "hoerbuch_info_btn", accent = ac, showProgress = false)
        Spacer(Modifier.height(14.dp))
        Text(
            "${work?.author.orEmpty()} · ${work?.title.orEmpty()}".uppercase(),
            style = DaylightLabel, color = ac.glow, maxLines = 1, modifier = Modifier.testTag("hoerbuch_work")
        )
        Text(clip.sectionTitle.ifBlank { "Ausschnitt" }, style = daylightSerif(30.sp), color = Color.White, maxLines = 2, modifier = Modifier.testTag("hoerbuch_title"))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassChip(clip.reader)
            GlassChip(formatClock((clip.durationSec * 1000).toLong()))
            clip.hintsDe.forEach { GlassChip(it) }
        }
        Spacer(Modifier.height(18.dp))

        if (failed) {
            Text(
                "Diese Aufnahme lässt sich gerade nicht abspielen.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp),
                color = Color.White, modifier = Modifier.testTag("hoerbuch_failed")
            )
            Spacer(Modifier.height(12.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            GlowDisc(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, ac, { togglePlay() }, "hoerbuch_play",
                description = if (playing) "Pause" else "Abspielen"
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                Slider(
                    value = if (dragging) dragFraction else fraction,
                    onValueChange = { dragging = true; dragFraction = it },
                    onValueChangeFinished = {
                        player.clearSegment()
                        player.seekTo((dragFraction * durationMs).toLong())
                        positionMs = (dragFraction * durationMs).toLong()
                        dragging = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Immersive.Violet, activeTrackColor = Immersive.Violet, inactiveTrackColor = Immersive.Hairline
                    ),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Position in der Aufnahme" }.testTag("hoerbuch_seek")
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatClock(positionMs), style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("hoerbuch_clock"))
                    Text(formatClock(durationMs), style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ImmersiveButton(
                if (slow) "Tempo: langsam" else "Tempo: normal",
                { slow = !slow; player.setSpeed(if (slow) 0.8f else 1f) },
                "hoerbuch_speed", Modifier.weight(1f), primary = false, accent = ac
            )
            ImmersiveButton(
                if (showText) "Text ausblenden" else "Text einblenden",
                { showText = !showText }, "hoerbuch_text_toggle", Modifier.weight(1f), accent = ac
            )
        }
        Spacer(Modifier.height(14.dp))

        if (!showText) {
            Text(
                "Hör den Ausschnitt zuerst ohne Text. Verstehst du, worum es geht? Dann blende den Text ein, lies mit und tippe Wörter an.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
                color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("hoerbuch_blind_hint")
            )
        } else {
            LazyColumn(Modifier.weight(1f).testTag("hoerbuch_transcript"), state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(clip.sentences) { i, s ->
                    val isActive = i == active
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (isActive) Immersive.Violet.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp)
                            .testTag("hoerbuch_sentence_$i"),
                        verticalAlignment = Alignment.Top
                    ) {
                        TappableGermanText(
                            text = s.text,
                            onWordTapped = { word, sentence -> onWordTapped(word, sentence, "${work?.author.orEmpty()}: ${work?.title.orEmpty()}") },
                            modifier = Modifier.weight(1f),
                            style = daylightReading(18.sp),
                            color = Color.White.copy(alpha = if (isActive) 1f else 0.62f)
                        )
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                .clickable(onClickLabel = "Diesen Satz noch einmal hören") {
                                    if (!failed) {
                                        positionMs = s.startMs
                                        playing = player.playSegment(s.startMs, s.endMs)
                                    }
                                }
                                .testTag("hoerbuch_repeat_$i"),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Icon(Icons.Rounded.Replay, contentDescription = "Satz ${i + 1} wiederholen", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
        if (!showText) Spacer(Modifier.weight(1f))
    }
    ImmersiveSheet(info, "Quelle und Hinweise", { info = false }, "hoerbuch_info") {
        SheetLine("Stimme: ${lib.labels.audioDe}.", "hoerbuch_info_line_0")
        SheetLine("Text: ${lib.labels.textDe}.", "hoerbuch_info_line_1")
        SheetLine("Zeiten: ${lib.labels.alignDe}.", "hoerbuch_info_line_2")
        if (lib.labels.textNoteDe.isNotBlank()) SheetLine(lib.labels.textNoteDe, "hoerbuch_info_line_3")
        SheetLine(lib.attributionDe(clip), "hoerbuch_info_line_4")
    }
}
