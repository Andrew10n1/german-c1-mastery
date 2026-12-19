package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.datastore.preferences.core.edit
import com.example.audio.NativeSpeedClip
import com.example.audio.NativeSpeedClips
import com.example.audio.NativeSpeedClipsLoader
import com.example.audio.PublishedTranscriptCue
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.FastSpeechDictation
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How many of the fastest clips the picker offers: a short list to start, not a catalogue to browse. */
internal const val SCHNELL_HOEREN_LIST_SIZE = 12

/** Lines per clip: the fastest few, so one round stays a few minutes. */
internal const val SCHNELL_HOEREN_LINES = 8

internal fun schnellHoerenCues(clip: NativeSpeedClip): List<PublishedTranscriptCue> =
    clip.cues.map { PublishedTranscriptCue(it.text, it.startMs, it.endMs) }

/** (words heard, words in the line); punctuation-only tokens do not count. */
internal fun schnellHoerenHeard(marks: List<MarkedWord>): Pair<Int, Int> {
    val words = marks.filter { it.mark != WordMark.NEUTRAL }
    return words.count { it.mark == WordMark.HEARD } to words.size
}

private val SchnellMuted = Color.White.copy(alpha = 0.62f)
private fun sLabel(size: Int, weight: FontWeight = FontWeight.Normal) =
    DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = weight, fontSize = size.sp)

/**
 * Schnell-Hören (13 Dec 2026, behind Feature.SCHNELL_HOEREN): the fastest stretches of real German talk podcasts. The
 * loop is: the line plays at native speed, you say it back, the sentence shows which words the recogniser heard and
 * which it did not, one tap tries again. The text is a Whisper machine transcript and is labelled as such; a word the
 * recogniser did not hear is "nicht erkannt", never "falsch", because the recogniser can be the one that is wrong.
 */
@Composable
fun SchnellHoerenScreen(
    onBack: () -> Unit,
    onMiss: (wrong: String, correct: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val loaded by produceState<NativeSpeedClips?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { NativeSpeedClipsLoader.load(context).getOrNull() ?: NativeSpeedClips.EMPTY }
    }
    SchnellHoerenRoom(data = loaded, onBack = onBack, onMiss = onMiss)
}

/** No provider fetch occurs while browsing this shelf. Selecting a clip enters the original player. */
@Composable
internal fun SchnellHoerenRoom(data: NativeSpeedClips?, onBack: () -> Unit, onMiss: (String, String) -> Unit) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var typing by rememberSaveable { mutableStateOf(false) }
    val ranked = remember(data) {
        data?.let { NativeSpeedClipsLoader.byTempo(it.clips).take(SCHNELL_HOEREN_LIST_SIZE) }.orEmpty()
    }
    val selected = ranked.firstOrNull { it.id == selectedId }
    BackHandler(enabled = selected != null) { if (typing) typing = false else selectedId = null }

    val chapter = rememberSonareCinematicChapter(when {
        data == null -> .10f
        selected == null -> .27f
        typing -> .86f
        else -> .59f
    })
    val listScroll = rememberScrollState()
    val compact = LocalDensity.current.fontScale > 1.20f || LocalConfiguration.current.screenHeightDp < 645
    val bayHeight = if (compact) 143.dp else 196.dp
    Box(Modifier.fillMaxSize().background(Immersive.Base)) {
        SonareCinematicBay(chapter, if (selected == null) if (compact) 218.dp else 275.dp else if (compact) 172.dp else 222.dp,
            theatreAlpha = if (selected != null) .41f else if (compact) .71f else .92f,
            modifier = Modifier.statusBarsPadding().padding(top = 56.dp, start = 14.dp, end = 14.dp),
            textLegibilityFade = if (compact) .78f else .58f)
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 680.dp).fillMaxSize().statusBarsPadding()
            .imePadding().padding(horizontal = 22.dp, vertical = 14.dp).testTag("schnell_hoeren")) {
            when {
                data == null -> {
                    ImmersiveTopBar("Schnell-Hören", 0, 0, onBack, "schnell_hoeren", accent = SkillAccent.Sprechen, showProgress = false)
                    TempoShelfHeading(bayHeight, compact)
                    Text("Ausschnitte werden geladen …", style = sLabel(15), color = Color.White,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("schnell_hoeren_loading"))
                }
                ranked.isEmpty() -> {
                    ImmersiveTopBar("Schnell-Hören", 0, 0, onBack, "schnell_hoeren", accent = SkillAccent.Sprechen, showProgress = false)
                    TempoShelfHeading(bayHeight, compact)
                    Text("Noch keine Ausschnitte.", style = daylightSerif(30.sp), color = Color.White, modifier = Modifier.testTag("schnell_hoeren_empty"))
                }
                selected == null -> ClipPicker(ranked, onBack, listScroll, bayHeight, compact) { selectedId = it.id }
                typing -> {
                    ImmersiveTopBar("Schnell-Hören", 0, 0, { typing = false }, "schnell_hoeren_typing", accent = SkillAccent.Sprechen, showProgress = false)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
                        Text("Als Diktat", style = daylightSerif(if (compact) 28.sp else 35.sp), color = Color.White,
                            modifier = Modifier.padding(bottom = 12.dp).testTag("schnell_hoeren_typing_title"))
                        FastSpeechDiktatSection(
                            audioUrl = selected.audioUrl,
                            cues = schnellHoerenCues(selected),
                            seedKey = "schnell:" + selected.id,
                            noteDe = "Text: Whisper-Transkript, modellgeschätzt. Der Vergleich zählt nicht als Hörergebnis.",
                            publisherEvidence = false,
                            onMiss = onMiss
                        )
                    }
                }
                else -> MirrorPane(selected, onClose = { selectedId = null }, onTyping = { typing = true }, paused = false)
            }
        }
    }
}

@Composable
private fun TempoShelfHeading(height: Dp, compact: Boolean) {
    Box(Modifier.fillMaxWidth().height(height)) {
        Column(Modifier.align(Alignment.BottomStart).padding(bottom = 11.dp, start = 4.dp)) {
            Text("Echtes Tempo", style = daylightSerif(if (compact) 34.sp else 46.sp, lineHeightEm = .97f),
                color = Color.White, modifier = Modifier.testTag("schnell_hoeren_title"))
            Text("Die schnellsten Stellen zuerst.", style = sLabel(13), color = SchnellMuted)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ClipPicker(
    clips: List<NativeSpeedClip>, onBack: () -> Unit, scroll: androidx.compose.foundation.ScrollState,
    bayHeight: Dp, compact: Boolean, onPick: (NativeSpeedClip) -> Unit
) {
    ImmersiveTopBar("Schnell-Hören", 0, 0, onBack, "schnell_hoeren", accent = SkillAccent.Sprechen, showProgress = false)
    Column(Modifier.weight(1f).verticalScroll(scroll).testTag("schnell_hoeren_picker"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TempoShelfHeading(bayHeight, compact)
        clips.forEach { clip ->
            val card = Modifier.fillMaxWidth().heightIn(min = 76.dp)
                .clip(RoundedCornerShape(18.dp)).background(Immersive.Surface1)
                .clickable(onClickLabel = "Ausschnitt öffnen", role = Role.Button) { onPick(clip) }
                .padding(horizontal = 16.dp, vertical = 12.dp).testTag("schnell_hoeren_clip_${clip.id}")
            if (compact) {
                Column(card, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(clip.show, style = sLabel(12, FontWeight.SemiBold), color = Immersive.Violet)
                    Text(clip.episodeTitle, style = sLabel(15), color = Color.White)
                    Text("${clip.wordsPerMinute} Wörter pro Minute", style = sLabel(12), color = SchnellMuted,
                        modifier = Modifier.testTag("schnell_hoeren_tempo_${clip.id}"))
                }
            } else {
                Row(card, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.width(66.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${clip.wordsPerMinute}", style = daylightSerif(32.sp), color = Immersive.Violet)
                        Text("Wörter/Min.", style = sLabel(10), color = SchnellMuted, maxLines = 1)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(clip.show, style = sLabel(12, FontWeight.SemiBold), color = Immersive.Violet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(clip.episodeTitle, style = sLabel(15), color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        // The one honesty line the list needs: the text is machine-made.
        Text("Maschinell transkribiert · modellgeschätzt", style = sLabel(12), color = SchnellMuted,
            modifier = Modifier.padding(vertical = 8.dp).testTag("schnell_hoeren_notice"))
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun androidx.compose.foundation.layout.ColumnScope.MirrorPane(
    clip: NativeSpeedClip,
    onClose: () -> Unit,
    onTyping: () -> Unit,
    embedded: Boolean = false,
    lineLimit: Int = SCHNELL_HOEREN_LINES,
    paused: Boolean = false,
    onStage: ((TempoEchoStage) -> Unit)? = null,
    onFinish: ((heard: Int, total: Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val lines = remember(clip.id, lineLimit) { FastSpeechDictation.lines(schnellHoerenCues(clip), max = lineLimit) }
    var index by rememberSaveable(clip.id) { mutableIntStateOf(0) }
    var heardSum by rememberSaveable(clip.id) { mutableIntStateOf(0) }
    var totalSum by rememberSaveable(clip.id) { mutableIntStateOf(0) }
    var comparedLines by rememberSaveable(clip.id) { mutableIntStateOf(0) }
    var speed by rememberSaveable { mutableFloatStateOf(1.0f) }
    var marks by remember(clip.id, index) { mutableStateOf<List<MarkedWord>>(emptyList()) }
    var armedFor by remember(clip.id) { mutableIntStateOf(-1) }
    var permissionRequestedFor by remember { mutableStateOf<TempoMicCue?>(null) }
    val mountedCue = remember(clip.id, clip.audioUrl) { Any() }
    var captureEpoch by remember(mountedCue) { mutableIntStateOf(0) }
    var ready by remember(clip.id) { mutableStateOf(false) }
    var failed by remember(clip.id) { mutableStateOf(false) }
    var preparing by remember(clip.id) { mutableStateOf(true) }
    var playing by remember(clip.id) { mutableStateOf(false) }
    var seeking by remember(clip.id) { mutableStateOf(false) }
    var playbackReachedCue by remember(clip.id, index) { mutableStateOf(false) }
    var tempoReceipt by remember(clip.id, index) { mutableStateOf<TempoCueReceipt?>(null) }
    var consent by remember { mutableStateOf<Boolean?>(null) }
    var consentError by remember { mutableStateOf(false) }
    var captureError by remember(clip.id, index) { mutableStateOf<String?>(null) }
    var micNotice by remember(clip.id, index) { mutableStateOf<String?>(null) }
    var active by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    var requestedReload by remember(clip.id) { mutableIntStateOf(0) }
    val haptic = rememberResultHaptics()
    val speech = rememberGermanSpeechRecognizerController(onDeviceOnly = embedded)
    val player = remember(clip.id) { HoerbuchPlayer(context, onError = { failed = true; ready = false; preparing = false; playing = false; seeking = false }) }
    val shownIndex = index
    val line = lines.getOrNull(shownIndex)
    val audioPlayable = ready && !failed && line != null && player.durationMs() >= line.endMs
    val activeRoom = active && !paused

    fun cancelCapture() {
        val hadCapture = armedFor >= 0 || speech.isListening || speech.awaitingResult
        armedFor = -1
        captureEpoch++
        micNotice = null
        speech.cancelListening()
        if (hadCapture) captureError = "Aufnahme beendet. Du kannst es erneut versuchen."
    }
    fun pauseOriginal() { player.pause(); player.clearSegment(); playing = false; seeking = false; tempoReceipt = null }
    DisposableEffect(player) { onDispose { player.release() } }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) active = true
            if (event == Lifecycle.Event.ON_STOP) { active = false; cancelCapture(); pauseOriginal() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(paused, consent) {
        if (paused) { cancelCapture(); pauseOriginal() }
        else if (consent == false) cancelCapture()
    }
    LaunchedEffect(clip.id, requestedReload) {
        ready = false; failed = false; preparing = true
        player.loadUrl(clip.audioUrl) { ready = true; preparing = false }
        delay(15_000)
        if (preparing) {
            player.release()
            preparing = false
            failed = true
        }
    }
    LaunchedEffect(context) {
        context.applicationContext.contentDataStore.data
            .map { it[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false }
            .catch { error -> if (error is java.io.IOException) emit(false) else throw error }
            .collect { consent = it }
    }

    fun playLine() {
        if (!activeRoom || !audioPlayable || armedFor >= 0 || seeking) return
        tempoReceipt = TempoCueReceipt(line.startMs, line.endMs)
        player.setSpeed(speed)
        seeking = true
        player.playSegmentAfterSeek(line.startMs, line.endMs) { started ->
            seeking = false
            playing = started
            if (!started) { ready = false; failed = true; preparing = false }
        }
    }
    // Daily playback needs a deliberate tap. Standalone can start a new cue as before.
    LaunchedEffect(ready, index) {
        if (!embedded && audioPlayable && marks.isEmpty()) playLine()
    }
    LaunchedEffect(seeking) {
        if (seeking) {
            delay(6_000)
            if (seeking) { pauseOriginal(); ready = false; failed = true }
        }
    }
    // Only steady playback across this actual cue can unlock recognition. A
    // late seek, premature stop or a jump to the end does not count.
    LaunchedEffect(player, playing, index) {
        while (playing) {
            val activePlayback = player.isPlaying()
            val reachedEnd = tempoReceipt?.sample(player.positionMs(), activePlayback) == true
            if (player.tickSegment()) {
                playbackReachedCue = playbackReachedCue || reachedEnd
                playing = false
                tempoReceipt = null
                if (!playbackReachedCue) captureError = "Die Zeile wurde nicht vollständig abgespielt. Hör sie noch einmal an."
            } else if (!activePlayback) {
                pauseOriginal()
            }
            if (playing) delay(60)
        }
    }

    val canCapture = activeRoom && audioPlayable && playbackReachedCue && !playing && !seeking && consent == true && speech.isAvailable
    fun micTarget() = TempoMicCue(mountedCue, index, captureEpoch)
    fun startCapture() {
        if (!canCapture || !active || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) || armedFor >= 0) return
        captureError = null
        micNotice = null
        armedFor = index
        speech.startListening()
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val request = permissionRequestedFor
        permissionRequestedFor = null
        if (request != micTarget() || !active || paused || consent != true || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            return@rememberLauncherForActivityResult
        }
        // This callback grants access, not a new capture action. Android may
        // deliver it after a room, playback or visible cue transition.
        micNotice = if (granted) "Mikrofon bereit. Tippe erneut auf ${if (marks.isNotEmpty()) "Nochmal" else "Sprechen"}."
            else "Mikrofon nicht erlaubt. Du kannst die Berechtigung in Android ändern oder ohne Wertung weitergehen."
    }
    fun toggleRecord() {
        if (speech.isListening) { speech.stopListening(); return }
        if (!canCapture || !active || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) ||
            armedFor >= 0 || permissionRequestedFor != null) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startCapture()
        else {
            captureError = null
            micNotice = null
            permissionRequestedFor = micTarget()
            try { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            catch (_: IllegalStateException) {
                permissionRequestedFor = null
                micNotice = "Die Mikrofon-Abfrage konnte nicht geöffnet werden. Tippe erneut auf Sprechen."
            }
        }
    }
    LaunchedEffect(speech.isListening, speech.awaitingResult, speech.finalTranscription, speech.errorMessage, armedFor, activeRoom, consent) {
        val target = line ?: return@LaunchedEffect
        if (!activeRoom || consent != true || armedFor != index || speech.isListening || speech.awaitingResult) return@LaunchedEffect
        val spoken = speech.finalTranscription.trim()
        armedFor = -1
        if (spoken.isBlank()) {
            captureError = speech.errorMessage ?: "Kein verwertbarer Text erkannt. Versuch es noch einmal."
            return@LaunchedEffect
        }
        // A transcript comparison, not a pronunciation estimate. No output is saved from silence or partial recognition.
        val m = ShadowingResultLogic.markWords(target.text, spoken, emptyList())
        marks = m
        val (heard, total) = schnellHoerenHeard(m)
        if (total > 0) {
            val dir = com.example.domain.engine.ListeningTime.progressDir(context.applicationContext.filesDir)
            val now = System.currentTimeMillis()
            kotlin.concurrent.thread(name = "speech-coverage") {
                runCatching { com.example.domain.engine.SpeechCoverageStore(dir).append(now, "schnell_hoeren", heard, total) }
            }
            haptic(ShadowingResultLogic.hapticFor(heard * 100 / total))
        }
    }
    fun next(expectedIndex: Int) {
        if (index != expectedIndex || !activeRoom || armedFor >= 0) return
        val (heard, total) = schnellHoerenHeard(marks)
        cancelCapture(); pauseOriginal()
        if (total > 0) comparedLines += 1
        heardSum += heard; totalSum += total
        index += 1
    }
    fun restart() {
        cancelCapture(); pauseOriginal()
        index = 0; heardSum = 0; totalSum = 0; comparedLines = 0
        if (failed) requestedReload += 1
    }

    val finished = line == null
    val stage = when {
        !activeRoom -> TempoEchoStage.Paused
        finished -> TempoEchoStage.Recap
        marks.isNotEmpty() -> TempoEchoStage.Compared
        speech.isListening || armedFor >= 0 -> TempoEchoStage.Recording
        failed || (ready && !audioPlayable) -> TempoEchoStage.Limited
        playing -> TempoEchoStage.Playing
        playbackReachedCue -> TempoEchoStage.ReadyToSpeak
        else -> TempoEchoStage.Waiting
    }
    if (onStage != null) LaunchedEffect(stage) { onStage(stage) }
    if (!embedded) {
        ImmersiveTopBar(clip.show, if (finished) lines.size else index + 1, lines.size.coerceAtLeast(1), onClose,
            "schnell_hoeren_mirror", accent = SkillAccent.Sprechen)
    }
    if (finished) {
        val recorded = totalSum > 0
        val stem = if (embedded) "tempo_step" else "schnell_hoeren"
        Column(if (embedded) Modifier.fillMaxWidth().heightIn(min = 170.dp) else Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
            Text(if (recorded) "Was erkannt wurde" else "Keine Aufnahme ausgewertet", style = daylightSerif(34.sp), color = Color.White,
                modifier = Modifier.semantics { heading() }.testTag("${stem}_done_title"))
            if (recorded) {
                GlassChip("$heardSum von $totalSum Wörtern erkannt", Modifier.testTag("${stem}_done_score"))
                if (embedded) {
                    Text("$comparedLines von ${lines.size} Zeilen abgeglichen", style = sLabel(14), color = SchnellMuted,
                        modifier = Modifier.testTag("tempo_step_recap_line_coverage"))
                }
                Text("Abgleich mit dem maschinellen Transkript, keine Aussprachebewertung.", style = sLabel(14), color = SchnellMuted)
            } else {
                Text("Dieser Durchgang zählt nicht als Nachsprech-Übung.", style = sLabel(14), color = SchnellMuted,
                    modifier = Modifier.testTag("${stem}_no_evidence"))
            }
        }
        if (embedded) Text("Original: ${clip.show}", style = sLabel(13), color = SchnellMuted,
            modifier = Modifier.testTag("tempo_step_recap_source"))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ImmersiveButton("Nochmal", ::restart, if (embedded) "tempo_step_restart" else "schnell_hoeren_again",
                Modifier.fillMaxWidth(), primary = false, accent = SkillAccent.Sprechen)
            ImmersiveButton(if (embedded && !recorded) "Ohne Wertung weiter" else if (embedded) "Weiter" else "Fertig",
                { if (embedded) onFinish?.invoke(heardSum, totalSum) else onClose() },
                if (embedded) "tempo_step_continue" else "schnell_hoeren_close", Modifier.fillMaxWidth(), accent = SkillAccent.Sprechen)
        }
        return
    }

    val originalCaption = if (seeking) "Abbrechen" else if (playing) "Pause" else "Original"
    val originalIcon = if (playing || seeking) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
    val originalEnabled = activeRoom && audioPlayable && armedFor < 0
    val recordCaption = when {
        speech.isListening -> "Stopp"
        !embedded && permissionRequestedFor != null -> "Mikrofon-Abfrage"
        marks.isNotEmpty() -> "Nochmal"
        else -> "Sprechen"
    }
    val recordIcon = when { speech.isListening -> Icons.Rounded.Stop; marks.isNotEmpty() -> Icons.Rounded.Refresh; else -> Icons.Rounded.Mic }
    val recordEnabled = speech.isListening || (canCapture && armedFor < 0 && permissionRequestedFor == null)
    val nextCaption = if (marks.isNotEmpty()) "Weiter" else "Auslassen"
    val nextEnabled = activeRoom && armedFor < 0
    val original = { if (playing || seeking) pauseOriginal() else { captureError = null; playLine() } }

    val heroModifier = if (embedded) Modifier.fillMaxWidth()
        else Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
    Column(heroModifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (embedded) {
            Text("ZEILE ${index + 1} VON ${lines.size}", style = DaylightLabel, color = SchnellMuted,
                modifier = Modifier.testTag("tempo_step_line_count"))
            // Keep the cue controls above variable receipts, permissions and transcripts.
            // A short status or a full result should not put the next action below the fold.
            DailyTempoActionBank(
                original = TempoAction(originalCaption, originalIcon, originalEnabled,
                    originalEnabled && (!playbackReachedCue || playing || seeking), original),
                record = TempoAction(recordCaption, recordIcon, recordEnabled,
                    recordEnabled && (marks.isEmpty() || speech.isListening), ::toggleRecord),
                next = TempoAction(nextCaption, null, nextEnabled,
                    marks.isNotEmpty() && nextEnabled && !speech.isListening && !playing && !seeking, { next(shownIndex) })
            )
            if (permissionRequestedFor != null) {
                Text("Android fragt nach dem Mikrofonzugriff.", style = sLabel(14), color = SchnellMuted,
                    modifier = Modifier.testTag("tempo_mic_permission_wait").semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        val headline = when {
            marks.isNotEmpty() -> "Was erkannt wurde"
            failed || ready && !audioPlayable -> "Original nicht verfügbar"
            speech.isListening -> "Jetzt nachsprechen"
            armedFor >= 0 -> "Aufnahme wird ausgewertet"
            playbackReachedCue -> "Sprich die Zeile nach"
            preparing -> "Original wird geladen …"
            seeking -> "Der Ausschnitt wird gesucht …"
            playing -> "Hör dir das Original an"
            else -> "Spiel zuerst das Original ab"
        }
        Text(headline, style = daylightSerif(if (LocalDensity.current.fontScale > 1.2f) 28.sp else 33.sp), color = Color.White,
            modifier = Modifier.testTag("schnell_hoeren_stage").semantics { heading(); liveRegion = LiveRegionMode.Polite })
        if (marks.isNotEmpty()) {
            MarkedSentenceText(marks, Modifier.testTag("schnell_hoeren_line"), fontSize = 28.sp)
            val (heard, total) = schnellHoerenHeard(marks)
            GlassChip("$heard von $total Wörtern erkannt", Modifier.testTag("schnell_hoeren_result"))
            Text("Das ist ein Wortabgleich, keine Aussprachebewertung.", style = sLabel(13), color = SchnellMuted)
        } else if (playbackReachedCue) {
            Text(line.text, style = daylightReading(24.sp, 1.32f), color = Color.White, modifier = Modifier.testTag("schnell_hoeren_line"))
        }
        captureError?.let { Text(it, style = sLabel(14), color = SchnellMuted, modifier = Modifier.testTag("schnell_hoeren_mic_error")) }
        micNotice?.let { Text(it, style = sLabel(14), color = SchnellMuted,
            modifier = Modifier.testTag("schnell_hoeren_mic_notice").semantics { liveRegion = LiveRegionMode.Polite }) }
        if (failed || ready && !audioPlayable) {
            Text("Die Aufnahme lässt sich gerade nicht abspielen. Ohne Original gibt es hier keine Wertung.",
                style = sLabel(14), color = SchnellMuted, modifier = Modifier.testTag("schnell_hoeren_error"))
            ImmersiveButton("Original erneut laden", { requestedReload += 1 }, "schnell_hoeren_retry_audio",
                primary = false, accent = SkillAccent.Sprechen)
            if (embedded && totalSum == 0 && marks.isEmpty() && onFinish != null) {
                ImmersiveButton("Ohne Wertung weiter", { onFinish(0, 0) }, "tempo_step_skip_unavailable",
                    primary = false, accent = SkillAccent.Sprechen)
            }
        }
        if (consent == false && audioPlayable && speech.isAvailable) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(16.dp).testTag("schnell_hoeren_consent_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mikrofon zum Nachsprechen erlauben?", style = sLabel(16, FontWeight.SemiBold), color = Color.White)
                Text(if (embedded) "Die Spracherkennung für diesen Schritt läuft auf deinem Gerät. Du kannst deine Zustimmung unter Profil → Datenschutz zurücknehmen."
                    else "Android erkennt, was du sagst. Du kannst deine Zustimmung unter Profil → Datenschutz zurücknehmen.",
                    style = sLabel(14), color = SchnellMuted)
                if (consentError) Text("Deine Einstellung konnte nicht gespeichert werden.", style = sLabel(14), color = SchnellMuted)
                ImmersiveButton("Erlauben", {
                    scope.launch {
                        consentError = false
                        try { context.applicationContext.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true } }
                        catch (_: java.io.IOException) { consentError = true }
                    }
                }, "schnell_hoeren_consent", accent = SkillAccent.Sprechen)
            }
        } else if (audioPlayable && !speech.isAvailable) {
            Text(if (embedded) "Spracherkennung auf dem Gerät ist nicht verfügbar. Du kannst ohne Wertung weitergehen."
                else "Android-Spracherkennung ist auf diesem Gerät nicht verfügbar.", style = sLabel(14), color = SchnellMuted,
                modifier = Modifier.testTag("schnell_hoeren_mic_unavailable"))
        }
    }
    if (embedded) Text("Maschinell transkribiert · modellgeschätzt · ${clip.show}", style = sLabel(12), color = SchnellMuted,
        modifier = Modifier.padding(vertical = 8.dp).testTag("tempo_step_notice"))
    if (speech.isListening) MicLevelMeter(speech.rmsLevel, true)
    FlowRow(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (audioPlayable) SchnellPill(if (speed == 1.0f) "1×" else "0,75×", "Tempo wechseln", "schnell_hoeren_speed") {
            speed = if (speed == 1.0f) .75f else 1.0f
            if (playing) player.setSpeed(speed)
        }
        if (!embedded) SchnellPill("Tippen", "Als Diktat tippen", "schnell_hoeren_typing_btn") { cancelCapture(); pauseOriginal(); onTyping() }
        if (clip.episodeUrl.startsWith("https://")) {
            SchnellPill("Quelle", "Folge beim Anbieter öffnen", "schnell_hoeren_source") { cancelCapture(); pauseOriginal(); uri.openUri(clip.episodeUrl) }
        }
    }
    if (!embedded) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            SchnellRoundAction(originalIcon, originalCaption, 56.dp, "schnell_hoeren_original", enabled = originalEnabled, onClick = original)
            SchnellRoundAction(recordIcon, recordCaption, 80.dp, "schnell_hoeren_record", primary = true, enabled = recordEnabled) { toggleRecord() }
            SchnellRoundAction(Icons.AutoMirrored.Rounded.ArrowForward, nextCaption, 56.dp, "schnell_hoeren_next", enabled = nextEnabled) { next(shownIndex) }
        }
    }
}

private data class TempoAction(
    val text: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector?,
    val enabled: Boolean,
    val primary: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun DailyTempoActionBank(original: TempoAction, record: TempoAction, next: TempoAction) {
    val spacing = 8.dp
    val button: @Composable (TempoAction, String, Modifier, Boolean) -> Unit = { action, tag, modifier, forward ->
        AppButton(action.text, action.onClick, modifier = modifier,
            style = if (action.primary) AppButtonStyle.Primary else AppButtonStyle.Secondary,
            icon = action.icon, trailingIcon = if (forward) Icons.AutoMirrored.Rounded.ArrowForward else null,
            enabled = action.enabled, tag = tag)
    }
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("tempo_step_action_bank")) {
        val twoColumns = maxWidth >= 316.dp && LocalDensity.current.fontScale <= 1.12f
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            if (twoColumns) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                    button(original, "schnell_hoeren_original", Modifier.weight(1f), false)
                    button(record, "schnell_hoeren_record", Modifier.weight(1f), false)
                }
            } else {
                button(original, "schnell_hoeren_original", Modifier, false)
                button(record, "schnell_hoeren_record", Modifier, false)
            }
            button(next, "schnell_hoeren_next", Modifier, true)
        }
    }
}

/** A round icon button with a one-word caption underneath; the mic is the big violet one. */
@Composable
private fun SchnellRoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, caption: String, size: Dp, tag: String,
                        primary: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(size).clip(CircleShape)
                .background(if (primary && enabled) Immersive.Violet else Immersive.Surface2)
                .clickable(enabled = enabled, onClickLabel = caption, role = Role.Button, onClick = onClick)
                .testTag(tag),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = caption,
                tint = if (primary && enabled) Immersive.OnViolet else Color.White.copy(alpha = if (enabled) 1f else 0.4f),
                modifier = Modifier.size(size * 0.42f))
        }
        Text(caption, style = sLabel(12), color = SchnellMuted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SchnellPill(text: String, description: String, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50)).background(Immersive.Glass)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp).testTag(tag),
        contentAlignment = Alignment.Center
    ) { Text(text, style = sLabel(13, FontWeight.Medium), color = Color.White) }
}

/** A pending Android permission dialog belongs to one particular visible cue and room visit. */
private data class TempoMicCue(val mount: Any, val index: Int, val visit: Int)
