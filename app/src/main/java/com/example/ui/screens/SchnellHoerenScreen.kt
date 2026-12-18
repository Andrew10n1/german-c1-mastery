package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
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
import androidx.datastore.preferences.core.edit
import com.example.audio.GermanPhonemeAnalyzer
import com.example.audio.NativeSpeedClip
import com.example.audio.NativeSpeedClips
import com.example.audio.NativeSpeedClipsLoader
import com.example.audio.PublishedTranscriptCue
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.FastSpeechDictation
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.renderAnimationsStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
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
                            noteDe = "Text: Whisper-Transkript, modellgeschätzt.",
                            onMiss = onMiss
                        )
                    }
                }
                else -> MirrorPane(selected, onClose = { selectedId = null }, onTyping = { typing = true })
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
internal fun androidx.compose.foundation.layout.ColumnScope.MirrorPane(
    clip: NativeSpeedClip,
    onClose: () -> Unit,
    onTyping: () -> Unit,
    // "Echtes Tempo" daily step (14 Dec 2026): the same loop inside the session player. Embedded = no top bar, no inner
    // scrolling (the session body scrolls), a few lines, the machine-transcript label, and "Weiter" with the score at the end.
    embedded: Boolean = false,
    lineLimit: Int = SCHNELL_HOEREN_LINES,
    onFinish: ((heard: Int, total: Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val lines = remember(clip.id) { FastSpeechDictation.lines(schnellHoerenCues(clip), max = lineLimit) }
    var index by rememberSaveable(clip.id) { mutableIntStateOf(0) }
    var heardSum by rememberSaveable(clip.id) { mutableIntStateOf(0) }
    var totalSum by rememberSaveable(clip.id) { mutableIntStateOf(0) }
    var speed by rememberSaveable { mutableFloatStateOf(1.0f) }
    var marks by remember(clip.id, index) { mutableStateOf<List<MarkedWord>>(emptyList()) }
    var armedFor by remember(clip.id) { mutableIntStateOf(-1) }
    var ready by remember(clip.id) { mutableStateOf(false) }
    var failed by remember(clip.id) { mutableStateOf(false) }
    var consent by remember { mutableStateOf<Boolean?>(null) }
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val haptic = rememberResultHaptics()
    val speech = rememberGermanSpeechRecognizerController()
    val player = remember(clip.id) { HoerbuchPlayer(context, onError = { failed = true }) }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(clip.id) { player.loadUrl(clip.audioUrl) { ready = true } }
    LaunchedEffect(Unit) {
        consent = try {
            context.applicationContext.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        } catch (error: java.io.IOException) { false }
    }
    // Parked under Robolectric: an endless ticker keeps the test scheduler busy forever.
    if (!renderAnimationsStatic) {
        LaunchedEffect(player) { while (true) { delay(60); player.tickSegment() } }
    }
    val line = lines.getOrNull(index)

    // Step 1 of the loop: the line plays by itself at native speed as soon as it is ready; a retry never replays it.
    LaunchedEffect(ready, index) {
        if (ready && line != null && marks.isEmpty()) { player.setSpeed(speed); player.playSegment(line.startMs, line.endMs) }
    }
    // Step 3: score once the recogniser has delivered its final text for the line that was armed.
    LaunchedEffect(speech.isListening, speech.finalTranscription, armedFor) {
        val target = line ?: return@LaunchedEffect
        val spoken = speech.finalTranscription
        if (armedFor == index && !speech.isListening && spoken.isNotBlank()) {
            val report = GermanPhonemeAnalyzer.analyzeTranscriptAndAudio(transcript = spoken, targetReference = target.text)
            val m = ShadowingResultLogic.markWords(target.text, spoken, report.wordBreakdown)
            armedFor = -1
            marks = m
            val (heard, total) = schnellHoerenHeard(m)
            // 14 Dec 2026: transcript coverage of this attempt, kept locally for "Verstehen und Nachsprechen" (Check-in, Fortschritt).
            run {
                val dir = com.example.domain.engine.ListeningTime.progressDir(context.applicationContext.filesDir)
                val now = System.currentTimeMillis()
                // Plain thread, not a suspend call: this effect restarts when armedFor changes, which would cancel the write.
                kotlin.concurrent.thread(name = "speech-coverage") {
                    runCatching { com.example.domain.engine.SpeechCoverageStore(dir).append(now, "schnell_hoeren", heard, total) }
                }
            }
            haptic(ShadowingResultLogic.hapticFor(if (total == 0) 0 else heard * 100 / total))
        }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        if (granted && line != null) { armedFor = index; marks = emptyList(); speech.startListening() }
    }
    fun playLine() { line?.let { player.setSpeed(speed); player.playSegment(it.startMs, it.endMs) } }
    fun toggleRecord() {
        when {
            speech.isListening -> speech.stopListening()
            consent != true -> Unit
            hasPerm -> { player.pause(); marks = emptyList(); armedFor = index; speech.startListening() }
            else -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    fun next() {
        if (speech.isListening) speech.stopListening()
        val (h, t) = schnellHoerenHeard(marks)
        heardSum += h; totalSum += t
        armedFor = -1
        index += 1
    }

    val finished = line == null
    if (!embedded) {
        ImmersiveTopBar(
            clip.show, if (finished) lines.size else index + 1, lines.size.coerceAtLeast(1), onClose,
            "schnell_hoeren_mirror", accent = SkillAccent.Sprechen
        )
    }
    if (finished && embedded) {
        Column(Modifier.fillMaxWidth().heightIn(min = 180.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Geschafft.", style = daylightSerif(40.sp), color = Color.White, modifier = Modifier.testTag("tempo_step_done_title"))
            Spacer(Modifier.height(14.dp))
            if (totalSum > 0) GlassChip("$heardSum von $totalSum Wörtern erkannt", Modifier.testTag("tempo_step_done_score"))
        }
        ImmersiveButton("Weiter", { onFinish?.invoke(heardSum, totalSum) }, "tempo_step_continue",
            Modifier.fillMaxWidth(), accent = SkillAccent.Sprechen)
        return
    }
    if (finished) {
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Geschafft.", style = daylightSerif(48.sp), color = Color.White, modifier = Modifier.testTag("schnell_hoeren_done_title"))
            Spacer(Modifier.height(14.dp))
            if (totalSum > 0) GlassChip("$heardSum von $totalSum Wörtern erkannt", Modifier.testTag("schnell_hoeren_done_score"))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ImmersiveButton("Nochmal", { index = 0; heardSum = 0; totalSum = 0; marks = emptyList() }, "schnell_hoeren_again",
                Modifier.weight(1f), accent = SkillAccent.Sprechen)
            ImmersiveButton("Fertig", onClose, "schnell_hoeren_close", Modifier.weight(1f), primary = false, accent = SkillAccent.Sprechen)
        }
        return
    }

    // Hero: the line itself, large. After an attempt each word shows what the recogniser heard.
    val heroModifier = if (embedded) Modifier.fillMaxWidth().heightIn(min = 180.dp)
        else Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
    Column(heroModifier, verticalArrangement = Arrangement.Center) {
        if (marks.isEmpty()) {
            Text(line!!.text, style = daylightReading(30.sp, 1.45f), color = Color.White, modifier = Modifier.testTag("schnell_hoeren_line"))
        } else {
            MarkedSentenceText(marks, Modifier.testTag("schnell_hoeren_line"), fontSize = 30.sp)
            val (heard, total) = schnellHoerenHeard(marks)
            Spacer(Modifier.height(16.dp))
            GlassChip("$heard von $total gehört", Modifier.testTag("schnell_hoeren_result"))
        }
        speech.errorMessage?.takeIf { armedFor == index }?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = sLabel(13), color = SchnellMuted)
        }
        if (failed) {
            Spacer(Modifier.height(10.dp))
            Text("Die Aufnahme lässt sich gerade nicht laden.", style = sLabel(13), color = SchnellMuted, modifier = Modifier.testTag("schnell_hoeren_error"))
        }
        if (consent == false) {
            Spacer(Modifier.height(18.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(16.dp).testTag("schnell_hoeren_consent_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Mikrofon zum Nachsprechen erlauben?", style = sLabel(16, FontWeight.SemiBold), color = Color.White)
                ImmersiveButton("Erlauben", {
                    consent = true
                    scope.launch { context.applicationContext.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true } }
                }, "schnell_hoeren_consent", accent = SkillAccent.Sprechen)
            }
        }
    }
    if (embedded) {
        Text("Maschinell transkribiert · modellgeschätzt · ${clip.show}", style = sLabel(12), color = SchnellMuted,
            modifier = Modifier.padding(vertical = 8.dp).testTag("tempo_step_notice"))
    }
    MicLevelMeter(speech.rmsLevel, speech.isListening)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        SchnellPill(if (speed == 1.0f) "1×" else "0,75×", "Tempo wechseln", "schnell_hoeren_speed") { speed = if (speed == 1.0f) 0.75f else 1.0f }
        if (!embedded) {
            Spacer(Modifier.width(10.dp))
            SchnellPill("Tippen", "Als Diktat tippen", "schnell_hoeren_typing_btn") { player.pause(); onTyping() }
        }
        if (clip.episodeUrl.startsWith("https://")) {
            Spacer(Modifier.width(10.dp))
            SchnellPill("Quelle", "Folge beim Anbieter öffnen", "schnell_hoeren_source") { uri.openUri(clip.episodeUrl) }
        }
    }
    Spacer(Modifier.height(14.dp))
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        SchnellRoundAction(Icons.Rounded.PlayArrow, "Original", 60.dp, "schnell_hoeren_original", enabled = ready) { playLine() }
        SchnellRoundAction(
            when { speech.isListening -> Icons.Rounded.Stop; marks.isNotEmpty() -> Icons.Rounded.Refresh; else -> Icons.Rounded.Mic },
            when { speech.isListening -> "Stopp"; marks.isNotEmpty() -> "Nochmal"; else -> "Sprechen" },
            92.dp, "schnell_hoeren_record", primary = true, enabled = consent == true || speech.isListening
        ) { toggleRecord() }
        SchnellRoundAction(Icons.AutoMirrored.Rounded.ArrowForward, "Weiter", 60.dp, "schnell_hoeren_next") { next() }
    }
}

/** A round icon button with a one-word caption underneath; the mic is the big violet one. */
@Composable
private fun SchnellRoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, caption: String, size: Dp, tag: String,
                        primary: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(size).clip(CircleShape)
                .background(if (primary) Immersive.Violet else Immersive.Surface2)
                .clickable(enabled = enabled, onClickLabel = caption, role = Role.Button, onClick = onClick)
                .testTag(tag),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = caption,
                tint = if (primary) Immersive.OnViolet else Color.White.copy(alpha = if (enabled) 1f else 0.4f),
                modifier = Modifier.size(size * 0.42f))
        }
        Text(caption, style = sLabel(12), color = SchnellMuted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SchnellPill(text: String, description: String, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(50)).background(Immersive.Glass)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp).testTag(tag),
        contentAlignment = Alignment.Center
    ) { Text(text, style = sLabel(13, FontWeight.Medium), color = Color.White) }
}
