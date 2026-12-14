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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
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
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var typing by rememberSaveable { mutableStateOf(false) }
    val data = loaded
    val ranked = remember(data) {
        data?.let { NativeSpeedClipsLoader.byTempo(it.clips).take(SCHNELL_HOEREN_LIST_SIZE) }.orEmpty()
    }
    val selected = ranked.firstOrNull { it.id == selectedId }
    BackHandler(enabled = selected != null) { if (typing) typing = false else selectedId = null }

    ImmersiveBackdrop(SkillAccent.Sprechen, decor = HeroDecor.Waves) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp).testTag("schnell_hoeren")) {
            when {
                data == null -> {
                    ImmersiveTopBar("Schnell-Hören", 0, 0, onBack, "schnell_hoeren", accent = SkillAccent.Sprechen, showProgress = false)
                }
                ranked.isEmpty() -> {
                    ImmersiveTopBar("Schnell-Hören", 0, 0, onBack, "schnell_hoeren", accent = SkillAccent.Sprechen, showProgress = false)
                    Spacer(Modifier.height(40.dp))
                    Text("Noch keine Ausschnitte.", style = daylightSerif(30.sp), color = Color.White, modifier = Modifier.testTag("schnell_hoeren_empty"))
                }
                selected == null -> ClipPicker(ranked, data.noticeDe, onBack) { selectedId = it.id }
                typing -> {
                    ImmersiveTopBar("Schnell-Hören", 0, 0, { typing = false }, "schnell_hoeren_typing", accent = SkillAccent.Sprechen, showProgress = false)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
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
private fun androidx.compose.foundation.layout.ColumnScope.ClipPicker(clips: List<NativeSpeedClip>, noticeDe: String, onBack: () -> Unit, onPick: (NativeSpeedClip) -> Unit) {
    ImmersiveTopBar("Schnell-Hören", 0, 0, onBack, "schnell_hoeren", accent = SkillAccent.Sprechen, showProgress = false)
    Spacer(Modifier.height(20.dp))
    Text("Echtes Tempo", style = daylightSerif(42.sp), color = Color.White, modifier = Modifier.testTag("schnell_hoeren_title"))
    Spacer(Modifier.height(4.dp))
    Text("Die schnellsten Stellen zuerst.", style = sLabel(15), color = SchnellMuted)
    Spacer(Modifier.height(18.dp))
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        clips.forEach { clip ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 76.dp)
                    .clip(RoundedCornerShape(18.dp)).background(Immersive.Surface1)
                    .clickable(onClickLabel = "Ausschnitt öffnen", role = Role.Button) { onPick(clip) }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("schnell_hoeren_clip_${clip.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(Modifier.width(66.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${clip.wordsPerMinute}", style = daylightSerif(32.sp), color = Immersive.Violet)
                    Text("Wörter/Min.", style = sLabel(10), color = SchnellMuted, maxLines = 1)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(clip.show, style = sLabel(12, FontWeight.SemiBold), color = Immersive.Violet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(clip.episodeTitle, style = sLabel(15), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
    var originalPlaying by remember(clip.id) { mutableStateOf(false) }
    var transcriptVisible by rememberSaveable(clip.id, index) { mutableStateOf(false) }
    var showMicConsent by remember(clip.id, index) { mutableStateOf(false) }
    var consent by remember { mutableStateOf<Boolean?>(null) }
    var consentSaving by remember { mutableStateOf(false) }
    var consentWriteFailed by remember { mutableStateOf(false) }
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
        LaunchedEffect(player) {
            while (true) {
                delay(60)
                player.tickSegment()
                originalPlaying = player.isPlaying()
            }
        }
    }
    val line = lines.getOrNull(index)

    // Step 1 of the loop: the line plays by itself at native speed as soon as it is ready; a retry never replays it.
    fun pauseOriginal() {
        player.pause()
        originalPlaying = false
    }
    fun playLine() {
        val target = line ?: return
        if (!ready || failed || speech.isListening) return
        player.setSpeed(speed)
        originalPlaying = player.playSegment(target.startMs, target.endMs)
    }
    LaunchedEffect(ready, index) {
        if (marks.isEmpty()) playLine()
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
            com.example.SpeechCoverageRecording.record(context.applicationContext.filesDir, "schnell_hoeren", heard, total)
            haptic(ShadowingResultLogic.hapticFor(if (total == 0) 0 else heard * 100 / total))
        }
    }
    var pendingMicLine by rememberSaveable(clip.id) { mutableIntStateOf(-1) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        val requestedLine = pendingMicLine
        pendingMicLine = -1
        if (granted && consent == true && line != null && requestedLine == index) {
            pauseOriginal()
            armedFor = index
            marks = emptyList()
            speech.startListening()
        }
    }
    fun toggleRecord() {
        when {
            speech.isListening -> speech.stopListening()
            consent == false -> { showMicConsent = true }
            consent == null -> Unit
            hasPerm -> { pauseOriginal(); marks = emptyList(); armedFor = index; speech.startListening() }
            else -> {
                pauseOriginal()
                pendingMicLine = index
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
    fun next() {
        pauseOriginal()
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

    // Keep transport first and in the same location when optional text or permission is revealed.
    val deskModifier = if (embedded) Modifier.fillMaxWidth()
        else Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
    Column(deskModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NativeListeningDeskControls(
            speed = speed,
            ready = ready && !failed,
            consent = consent,
            listening = speech.isListening,
            originalPlaying = originalPlaying,
            audioFailed = failed,
            hasMarks = marks.isNotEmpty(),
            micLevel = speech.rmsLevel,
            onReplay = { if (player.isPlaying()) pauseOriginal() else playLine() },
            onRecord = ::toggleRecord,
            onNext = ::next,
            onSpeed = { speed = if (speed == 1.0f) 0.75f else 1.0f },
            onTyping = if (embedded) null else ({ pauseOriginal(); onTyping() }),
            onSource = if (!clip.episodeUrl.startsWith("https://")) null else ({ pauseOriginal(); uri.openUri(clip.episodeUrl) }),
        )
        if (showMicConsent && consent == false) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1)
                    .padding(16.dp).testTag("schnell_hoeren_consent_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Mikrofon zum Nachsprechen erlauben?", style = sLabel(16, FontWeight.SemiBold), color = Color.White)
                Text("Nur zum Aufnehmen. Du kannst die Zustimmung im Profil widerrufen.", color = SchnellMuted)
                ImmersiveButton("Erlauben", {
                    if (!consentSaving) {
                        consentSaving = true
                        consentWriteFailed = false
                        scope.launch {
                            try {
                                context.applicationContext.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true }
                                consent = true
                                showMicConsent = false
                            } catch (_: java.io.IOException) {
                                consentWriteFailed = true
                            } finally {
                                consentSaving = false
                            }
                        }
                    }
                }, "schnell_hoeren_consent", accent = SkillAccent.Sprechen, enabled = !consentSaving)
                ImmersiveButton("Nicht jetzt", { showMicConsent = false }, "schnell_hoeren_consent_dismiss",
                    primary = false, accent = SkillAccent.Sprechen, enabled = !consentSaving)
                if (consentWriteFailed) Text("Zustimmung konnte nicht gespeichert werden. Versuch es erneut.", color = SchnellMuted,
                    modifier = Modifier.testTag("schnell_hoeren_consent_write_error"))
            }
        }
        NativeListeningDeskLine(
            text = requireNotNull(line).text,
            marks = marks,
            show = clip.show,
            embedded = embedded,
            error = speech.errorMessage?.takeIf { armedFor == index },
            audioFailed = failed,
            transcriptVisible = transcriptVisible,
            onToggleTranscript = { transcriptVisible = !transcriptVisible },
        )
    }
}
