package com.example.ui.screens

import androidx.compose.foundation.border
import com.example.ui.ds.sonareGlow
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.curriculum.HoerbuchClip
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchLoader
import com.example.data.curriculum.HoerbuchWork
import com.example.data.settings.PodcastSpeedPrefs
import com.example.data.settings.podcastDataStore
import com.example.ui.components.LoopSegment
import com.example.ui.components.SentenceLoopController
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hörbuch. Real human audio with the real public-domain text:
 * LibriVox volunteer readings of Project Gutenberg books, cut on sentence boundaries. Flow: a
 * library of clips, then one clip with a blind first listen (text hidden), then the text with the
 * spoken sentence marked, one-sentence repeat and tap-a-word vocabulary. Source, voice
 * and the automatic-alignment caveat are always one tap away (info button). Nothing is saved yet
 * except the word the learner chooses to keep.
 *
 * Editorial pass (7 Dec 2026, UX audit A7/B4): the player is a cover (work, section, reader, a
 * strip of the real sentence timeline) over a live-sentence transcript in the serif reading face,
 * with the [AudioTransportBar] below (speed 0,75-1,25x, 5 s skips, previous/next sentence,
 * loop the current sentence).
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
    var retelling by rememberSaveable { mutableStateOf(false) }
    val selected = lib?.clips?.firstOrNull { it.id == selectedId }
    val catalogueScroll = rememberLazyListState()
    var chapterExposure by remember(selected?.id) { androidx.compose.runtime.mutableFloatStateOf(.61f) }
    val exposure = when {
        selected != null -> chapterExposure
        dictation || shadowing || retelling -> .66f
        else -> 0f
    }
    val ac = SkillAccent.Hoeren
    // System back steps out of a clip / Diktat / Nachsprechen into the library before it leaves the screen.
    androidx.activity.compose.BackHandler(enabled = selected != null || dictation || shadowing || retelling) {
        if (selected != null) selectedId = null else { dictation = false; shadowing = false; retelling = false }
    }

    Box(modifier.fillMaxSize().testTag("hoerbuch")) {
        EditorialCatalogueInterior(ac, exposure) {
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
                selected == null && retelling -> HoerbuchRetellScreen(onBack = { retelling = false }, library = lib)
                selected == null -> HoerbuchLibraryView(lib, catalogueScroll, onBack, { selectedId = it.id }, { dictation = true }, { shadowing = true }, { retelling = true })
                else -> androidx.compose.runtime.key(selected.id) {
                    HoerbuchPlayerView(
                        lib = lib,
                        clip = selected,
                        onBack = { selectedId = null },
                        onWordTapped = onWordTapped,
                        onExposure = { chapterExposure = it }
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

/** Total length of a work's clips as "N Ausschnitt(e) · M Min." (plural-correct). */
internal fun workSummaryDe(clipCount: Int, totalSec: Double): String {
    val minutes = ((totalSec / 60.0) + 0.5).toInt().coerceAtLeast(1)
    val clips = if (clipCount == 1) "1 Ausschnitt" else "$clipCount Ausschnitte"
    return "$clips · $minutes Min."
}

@Composable
private fun HoerbuchLibraryView(
    lib: HoerbuchLibrary,
    catalogueScroll: androidx.compose.foundation.lazy.LazyListState,
    onBack: () -> Unit,
    onOpen: (HoerbuchClip) -> Unit,
    onDictation: () -> Unit,
    onShadowing: () -> Unit,
    onRetell: () -> Unit = {}
) {
    val ac = SkillAccent.Hoeren
    var info by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
        ImmersiveTopBar("Hörbuch", 0, 1, onBack, "hoerbuch", onInfo = { info = true }, infoTag = "hoerbuch_info_btn", accent = ac, showProgress = false)
        LazyColumn(Modifier.weight(1f).testTag("hoerbuch_list"), state = catalogueScroll, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Spacer(Modifier.height(20.dp))
                Text("Echte Stimmen,\nechter Text", style = daylightSerif(40.sp, lineHeightEm = 1.02f), color = Color.White, modifier = Modifier.semantics { heading() }.testTag("hoerbuch_head"))
                Spacer(Modifier.height(10.dp))
                Text(
                    "Freiwillige lesen gemeinfreie Bücher vor. Du hörst zuerst ohne Text, liest dann mit und tippst Wörter an, die du behalten willst.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(Modifier.height(16.dp))
                Text("DIE SAMMLUNG", style = DaylightLabel, color = AccentText)
            }
            lib.works.forEach { work ->
                val clips = lib.clipsOf(work.id)
                if (clips.isNotEmpty()) {
                    item(key = "work_${work.id}") {
                        Column(Modifier.padding(top = 20.dp, bottom = 4.dp)) {
                            Text(work.author.uppercase(), style = DaylightLabel, color = com.example.ui.ds.SonareRooms.Hoeren.ink)
                            Spacer(Modifier.height(2.dp))
                            Text(work.title, style = daylightSerif(28.sp), color = Color.White, modifier = Modifier.semantics { heading() })
                            Spacer(Modifier.height(2.dp))
                            val meta = listOf(work.register, workSummaryDe(clips.size, clips.sumOf { it.durationSec })).filter { it.isNotBlank() }.joinToString(" · ")
                            Text(meta, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp), color = Color.White.copy(alpha = 0.64f))
                        }
                    }
                    itemsIndexed(clips, key = { _, c -> c.id }) { i, c ->
                        HoerbuchClipRow(i + 1, c, onOpen)
                    }
                }
            }
            item(key = "book-practice") {
                Column(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 30.dp)) {
                    Text("MIT DEN AUFNAHMEN ÜBEN", style = DaylightLabel, color = AccentText, modifier = Modifier.semantics { heading() })
                    com.example.ui.ds.SonareIndexRow("Nachsprechen", "Satz für Satz mit der echten Stimme", "hoerbuch_shadowing_open", onShadowing, ink = com.example.ui.ds.SonareRooms.Hoeren.ink)
                    com.example.ui.ds.SonareIndexRow("Diktat", "Hören und schreiben, was du verstehst", "hoerbuch_diktat", onDictation, ink = com.example.ui.ds.SonareRooms.Hoeren.ink)
                    com.example.ui.ds.SonareIndexRow("Nacherzählen", "Den Ausschnitt in eigenen Worten", "hoerbuch_retell_open", onRetell, ink = com.example.ui.ds.SonareRooms.Hoeren.ink)
                }
            }
        }
    }
    ImmersiveSheet(info, "Quelle und Hinweise", { info = false }, "hoerbuch_info") {
        SheetLine("Stimme: ${lib.labels.audioDe}.", "hoerbuch_info_line_0")
        SheetLine("Text: ${lib.labels.textDe}.", "hoerbuch_info_line_1")
        SheetLine("Zeiten: ${lib.labels.alignDe}.", "hoerbuch_info_line_2")
        if (lib.labels.textNoteDe.isNotBlank()) SheetLine(lib.labels.textNoteDe, "hoerbuch_info_line_3")
    }
}

/**
 * One clip: a quiet number, the section title as the headline, reader and length as the second
 * line (plus the difficulty hints when the text has any), and a play affordance on the right.
 * The whole row is one tap target.
 */
@Composable
private fun HoerbuchClipRow(number: Int, clip: HoerbuchClip, onOpen: (HoerbuchClip) -> Unit) {
    val minutes = (clip.durationSec / 60).toInt()
    val seconds = (clip.durationSec % 60).toInt()
    val large = LocalDensity.current.fontScale > 1.35f
    val meta = buildString {
        if (large) append("Ausschnitt $number · ")
        append("${clip.reader} · $minutes:%02d".format(seconds))
        if (clip.hintsDe.isNotEmpty()) append(" · ${clip.hintsDe.joinToString(", ")}")
    }
    Row(
        Modifier.fillMaxWidth().testTag("hoerbuch_clip_${clip.id}").clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1)
            .clickable(role = Role.Button, onClickLabel = "Ausschnitt anhören") { onOpen(clip) }
            .heightIn(min = 72.dp).padding(start = if (large) 10.dp else 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!large) Text("%02d".format(number), style = daylightSerif(26.sp), color = com.example.ui.ds.SonareRooms.Hoeren.ink.copy(alpha = 0.85f), modifier = Modifier.width(40.dp))
        Column(Modifier.weight(1f)) {
            Text(
                clip.sectionTitle.ifBlank { "Ausschnitt $number" },
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 16.sp, lineHeight = 21.sp), color = Color.White,
                maxLines = if (large) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                meta,
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
                color = Color.White.copy(alpha = 0.66f), maxLines = if (large) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = AccentText, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun HoerbuchPlayerView(
    lib: HoerbuchLibrary,
    clip: HoerbuchClip,
    onBack: () -> Unit,
    onWordTapped: (word: String, sentence: String, sourceTitle: String) -> Unit,
    onExposure: (Float) -> Unit
) {
    val context = LocalContext.current
    val ac = SkillAccent.Hoeren
    val work = lib.work(clip.workId)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val smallRoom = LocalDensity.current.fontScale > 1.35f || androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 690
    var activeWindow by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var failed by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var seekPending by remember { mutableStateOf(false) }
    var loadAttempt by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf((clip.durationSec * 1000).toLong()) }
    var showText by rememberSaveable { mutableStateOf(false) }
    var speedIndex by rememberSaveable { mutableIntStateOf(AudioTransportLogic.DEFAULT_SPEED_INDEX) }
    var info by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(failed, showText, playing) {
        onExposure(when {
            failed -> .42f
            showText -> .96f
            playing -> .80f
            else -> .61f
        })
    }
    // Loop-current-sentence: the shared SentenceLoopController owns the state machine; these mirror it for Compose.
    var loopOn by remember { mutableStateOf(false) }
    var loopPass by remember { mutableIntStateOf(0) }
    var loopRepeats by remember { mutableIntStateOf(SentenceLoopController.UNLIMITED) }
    val scope = rememberCoroutineScope()

    val player = remember(clip.id) {
        HoerbuchPlayer(context, onCompleted = { playing = false; positionMs = durationMs },
            onError = { failed = true; playing = false; seekPending = false })
    }
    val loop = remember(clip.id) {
        SentenceLoopController { ms -> player.seekTo(ms); positionMs = ms }.also { c ->
            c.setSegments(clip.sentences.mapIndexed { i, s -> LoopSegment(i, s.startMs, s.endMs) })
        }
    }
    fun syncLoop() { loopOn = loop.enabled; loopPass = loop.pass; loopRepeats = loop.repeatLimit }
    // One speed for every audio player: read the saved value once, unless the learner already picked one.
    var speedTouched by remember { mutableStateOf(false) }
    LaunchedEffect(clip.id) {
        val saved = PodcastSpeedPrefs.read(context.podcastDataStore)
        if (!speedTouched) {
            speedIndex = AudioTransportLogic.indexOfSpeed(saved)
            player.setSpeed(AudioTransportLogic.speedAt(speedIndex))
        }
    }
    DisposableEffect(clip.id, loadAttempt) {
        seekPending = false
        playing = false
        positionMs = 0L
        loop.disable()
        syncLoop()
        val ok = player.load("${HoerbuchLoader.DIR}/${clip.audioFile}")
        failed = !ok
        if (ok) {
            durationMs = player.durationMs().takeIf { it > 0 } ?: durationMs
            player.setSpeed(AudioTransportLogic.speedAt(speedIndex))
        }
        onDispose { player.release() }
    }
    DisposableEffect(lifecycle, clip.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) activeWindow = true
            if (event == Lifecycle.Event.ON_PAUSE) {
                activeWindow = false; player.pause(); player.clearSegment(); seekPending = false; playing = false
                loop.disable(); syncLoop()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(seekPending) {
        if (seekPending) {
            delay(3_000)
            if (seekPending) {
                player.clearSegment(); player.release(); seekPending = false; failed = true
            }
        }
    }
    // Follow the player: position for the bar and the marked sentence, end of clip, end (or loop) of a repeated sentence.
    LaunchedEffect(playing, clip.id) {
        while (playing) {
            positionMs = player.positionMs()
            if (loop.enabled) {
                loop.tick(positionMs)
                syncLoop()
            }
            val action = AudioTransportLogic.segmentAction(positionMs, player.segmentEndMs, false)
            if (action == SegmentAction.STOP && !loop.enabled) {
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
        if (failed || !activeWindow || seekPending) return
        if (player.isPlaying()) {
            player.pause(); playing = false
        } else {
            if (positionMs >= durationMs - 300) { player.seekTo(0L); positionMs = 0L; loop.disable(); syncLoop() }
            if (!loopOn) player.clearSegment()
            playing = player.play()
        }
    }

    /** Plays one sentence from its start; with the loop on, the loop moves to that sentence. */
    fun playSentence(i: Int) {
        if (failed || !activeWindow || seekPending) return
        val s = clip.sentences.getOrNull(i) ?: return
        positionMs = s.startMs
        if (loop.enabled) {
            loop.enableAt(s.startMs) // re-lock to this sentence, pass count starts again
            syncLoop()
            player.clearSegment()
            player.seekTo(s.startMs)
            playing = player.play()
        } else {
            player.pause(); player.clearSegment(); playing = false
            seekPending = true
            player.playSegmentAfterSeek(s.startMs, minOf(s.endMs, durationMs)) { started ->
                seekPending = false
                playing = started
                if (!started) { player.release(); failed = true }
            }
        }
    }

    fun jumpToSentence(i: Int) {
        if (failed || !activeWindow || seekPending || i < 0) return
        val s = clip.sentences.getOrNull(i) ?: return
        if (loopOn) {
            playSentence(i)
        } else {
            player.clearSegment()
            player.seekTo(s.startMs)
            positionMs = s.startMs
            if (!player.isPlaying()) playing = player.play()
        }
    }

    fun seekTo(ms: Long) {
        if (failed || !activeWindow || seekPending) return
        loop.disable(); syncLoop()
        player.clearSegment()
        player.seekTo(ms)
        positionMs = ms
    }

    fun toggleLoop() {
        if (failed || !activeWindow || seekPending) return
        if (loop.enabled) {
            loop.disable(); syncLoop()
            player.clearSegment() // keep playing on from here
        } else {
            if (!loop.enableAt(positionMs)) return
            syncLoop()
            val s = loop.segments.getOrNull(loop.lockedIndex) ?: return
            positionMs = s.startMs
            player.clearSegment() // the controller restarts the sentence, the player must not stop at its end
            player.seekTo(s.startMs)
            playing = player.play()
        }
    }

    val active = if (failed || seekPending) -1 else HoerbuchLoader.activeSentenceIndex(clip.sentences, positionMs)
    val listState = rememberLazyListState()
    LaunchedEffect(active, showText) {
        if (showText && active >= 0) runCatching { listState.animateScrollToItem(active) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp).padding(top = 14.dp, bottom = 8.dp)) {
        ImmersiveTopBar("Hörbuch", 0, 1, onBack, "hoerbuch_player", onInfo = { info = true }, infoTag = "hoerbuch_info_btn", accent = ac, showProgress = false)
        Spacer(Modifier.height(8.dp))
        PlayerCover(work, clip, compact = showText || smallRoom || failed, positionMs = positionMs, durationMs = durationMs)
        Spacer(Modifier.height(8.dp))
        val audioFailure: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BeatStatusNote("Audio nicht verfügbar. Der Text bleibt lesbar.",
                    isError = true, modifier = Modifier.testTag("hoerbuch_failed"))
                ImmersiveButton("Erneut laden", { loadAttempt += 1 }, "hoerbuch_retry", primary = false, accent = ac)
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (!showText) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (failed) audioFailure() else {
                        Text("ERST NUR HÖREN", style = DaylightLabel, color = AccentText)
                        Text(
                            "Hör den Ausschnitt zuerst ohne Text. Verstehst du, worum es geht? Dann blende den Text ein, lies mit und tippe Wörter an.",
                            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
                            color = Color.White.copy(alpha = 0.82f), modifier = Modifier.testTag("hoerbuch_blind_hint")
                        )
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize().testTag("hoerbuch_transcript"), state = listState, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(clip.sentences, key = { _, sentence -> sentence.startMs }) { i, s ->
                        val isActive = i == active
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) Immersive.Violet.copy(alpha = 0.16f) else Color.Transparent)
                                .drawBehind { if (isActive) drawRect(Immersive.Violet, Offset.Zero, Size(3.dp.toPx(), size.height)) }
                                .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 2.dp)
                                .testTag("hoerbuch_sentence_$i"),
                            verticalAlignment = Alignment.Top
                        ) {
                            // The live sentence is set larger and brighter in the serif reading face.
                            TappableGermanText(
                                text = s.text,
                                onWordTapped = { word, sentence -> onWordTapped(word, sentence, "${work?.author.orEmpty()}: ${work?.title.orEmpty()}") },
                                modifier = Modifier.weight(1f),
                                style = daylightReading(if (isActive) 22.sp else 17.sp),
                                color = Color.White.copy(alpha = if (isActive) 1f else 0.62f)
                            )
                            if (!failed) Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !seekPending && activeWindow, role = Role.Button, onClickLabel = "Diesen Satz noch einmal hören") { playSentence(i) }
                                    .testTag("hoerbuch_repeat_$i"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = "Satz ${i + 1} wiederholen", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        com.example.ui.ds.AppButton(
            if (showText) "Text ausblenden" else "Text einblenden",
            { showText = !showText },
            style = if (showText) com.example.ui.ds.AppButtonStyle.Tertiary else com.example.ui.ds.AppButtonStyle.Primary,
            tag = "hoerbuch_text_toggle"
        )
        Spacer(Modifier.height(8.dp))
        if (failed && showText) audioFailure()
        if (!failed) AudioTransportBar(
            modifier = if (smallRoom && loopOn) Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState()) else Modifier,
            playing = playing,
            positionMs = positionMs,
            durationMs = durationMs,
            speedIndex = speedIndex,
            looping = loopOn,
            enabled = activeWindow && !seekPending,
            onTogglePlay = { togglePlay() },
            onSeek = { seekTo(it) },
            onSkip = { seekTo(AudioTransportLogic.skipBy(positionMs, it, durationMs)) },
            onPreviousSentence = { jumpToSentence(AudioTransportLogic.previousSentence(clip.sentences, positionMs)) },
            onNextSentence = { jumpToSentence(AudioTransportLogic.nextSentence(clip.sentences, positionMs)) },
            onToggleLoop = { toggleLoop() },
            onSpeedIndex = {
                speedTouched = true
                speedIndex = it
                player.setSpeed(AudioTransportLogic.speedAt(it))
                scope.launch { PodcastSpeedPrefs.write(context.podcastDataStore, AudioTransportLogic.speedAt(it)) }
            },
            sentencesAvailable = clip.sentences.isNotEmpty(),
            loopRepeats = loopRepeats,
            loopPass = loopPass,
            onLoopRepeats = { loop.setRepeatLimit(it); syncLoop() }
        )
        Spacer(Modifier.height(4.dp))
    }
    ImmersiveSheet(info, "Quelle und Hinweise", { info = false }, "hoerbuch_info") {
        SheetLine("Stimme: ${lib.labels.audioDe}.", "hoerbuch_info_line_0")
        SheetLine("Text: ${lib.labels.textDe}.", "hoerbuch_info_line_1")
        SheetLine("Zeiten: ${lib.labels.alignDe}.", "hoerbuch_info_line_2")
        if (lib.labels.textNoteDe.isNotBlank()) SheetLine(lib.labels.textNoteDe, "hoerbuch_info_line_3")
        SheetLine(lib.attributionDe(clip), "hoerbuch_info_line_4")
    }
}

/**
 * The player's cover: a flat panel with a 2 dp violet rule, the work as kicker, the section as a
 * serif headline, the reader and length, and a strip of the real sentence timeline (played
 * sentences filled, the live one bright). [compact] shrinks it to two lines while the text shows.
 * The length chip comes before the transport clock on purpose (tools/emulator/rc_walk.py reads
 * the first m:ss label after play).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PlayerCover(work: HoerbuchWork?, clip: HoerbuchClip, compact: Boolean, positionMs: Long, durationMs: Long) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1)
            // Premium redesign: a violet aurora blooms from the top-left of the cover and the rim is top-lit.
            .sonareGlow(color = Immersive.Violet, alpha = 0.34f, centerX = 0.1f, centerY = 0f, radiusFraction = 1.0f)
            .border(1.dp, com.example.ui.ds.SonareCinema.rimBrush(), RoundedCornerShape(16.dp))
            .drawBehind { drawRect(Immersive.Violet.copy(alpha = 0.75f), Offset.Zero, Size(size.width, 2.dp.toPx())) }
            .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 18.dp)
    ) {
        Text(
            if (compact) work?.title.orEmpty() else listOfNotNull(work?.author, work?.title).joinToString(" · ").uppercase(),
            style = DaylightLabel, color = AccentText, maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("hoerbuch_work")
        )
        Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
        Text(
            clip.sectionTitle.ifBlank { "Ausschnitt" },
            style = daylightSerif(if (compact) 22.sp else 32.sp, lineHeightEm = if (compact) 1.1f else 1.05f), color = Color.White,
            maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() }.testTag("hoerbuch_title")
        )
        if (!compact) {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                GlassChip(clip.reader)
                GlassChip(formatClock((clip.durationSec * 1000).toLong()))
            }
            if (clip.hintsDe.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    clip.hintsDe.joinToString(" · "),
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.66f)
                )
            }
        }
        // With the text open the seek bar below is the only progress indicator; the strip would stack a second one.
        if (!compact) {
            Spacer(Modifier.height(16.dp))
            SentenceStrip(clip, positionMs, durationMs, 10.dp)
        }
    }
}

/**
 * The clip's real sentence timeline as a strip: one segment per sentence, as wide as the
 * sentence is long. Played sentences are dim violet, the live one full violet, the rest faint.
 * Decorative (no semantics); the seek slider below carries the accessible position.
 */
@Composable
internal fun SentenceStrip(clip: HoerbuchClip, positionMs: Long, durationMs: Long, height: Dp, modifier: Modifier = Modifier) {
    val fractions = remember(clip.id, durationMs) { AudioTransportLogic.segmentFractions(clip.sentences, durationMs) }
    val active = HoerbuchLoader.activeSentenceIndex(clip.sentences, positionMs)
    Canvas(modifier.fillMaxWidth().height(height).testTag("hoerbuch_strip")) {
        val gap = 2.dp.toPx()
        fractions.forEachIndexed { i, f ->
            val x = f.start * size.width
            val w = ((f.end - f.start) * size.width - gap).coerceAtLeast(1.dp.toPx())
            val color = when {
                i == active -> Immersive.Violet
                i < active -> Immersive.Violet.copy(alpha = 0.45f)
                else -> Color.White.copy(alpha = 0.14f)
            }
            drawRoundRect(color, Offset(x, 0f), Size(w, size.height), CornerRadius(size.height / 2f))
        }
    }
}
