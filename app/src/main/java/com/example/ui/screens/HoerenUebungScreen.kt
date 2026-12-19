package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.HoerenPassage
import com.example.data.curriculum.HoerenPassageLoader
import com.example.data.curriculum.HoerenPracticeLoader
import com.example.data.curriculum.HoerenPracticeSet
import com.example.data.curriculum.HoerenQuestionType
import com.example.data.curriculum.HOEREN_MODEL_DRAFTED_CHIP_DE
import com.example.domain.engine.AiReportKind
import com.example.domain.engine.AiReportReason
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.ImmersiveLoading
import com.example.ui.ds.GlassChip
import com.example.ui.ds.GlassState
import com.example.ui.ds.GlassTile
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveSheet
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SheetLine
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.sonareSettle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * A passage, individual questions with their textual evidence, and a result that counts answers.
 * Finishing the recording is optional and kept separate from the answer tally. Step 0 = listen,
 * 1..n = questions, n+1 = result. [initialStep],
 * [previewPicks] and [infoOpen] let renders show a state. Nothing is saved.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HoerenUebungScreen(
    onBack: () -> Unit,
    sets: List<HoerenPracticeSet>? = null,
    passages: List<HoerenPassage>? = null,
    initialStep: Int = 0,
    previewPicks: Map<Int, String> = emptyMap(),
    infoOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val catalogue by produceState(sets, sets) {
        if (sets == null) value = withContext(Dispatchers.IO) { HoerenPracticeLoader.load(context) }
    }
    val loadedSets = catalogue.orEmpty()
    val loadedPassages by produceState(passages ?: emptyList(), passages) {
        if (passages == null) value = withContext(Dispatchers.IO) { HoerenPassageLoader.load(context) }
    }
    var index by remember { mutableStateOf(0) }
    val set = loadedSets.getOrNull(index % loadedSets.size.coerceAtLeast(1))
    val ac = SkillAccent.Hoeren
    Box(modifier.fillMaxSize().background(Immersive.Base).navigationBarsPadding().testTag("hoeren_uebung")) {
        if (catalogue == null) {
            ImmersiveLoading(ac, "hoeren_uebung_loading", Modifier.fillMaxSize(), label = "Hörübung wird geladen …")
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(22.dp)) {
                ImmersiveTopBar("Hören üben", 0, 1, onBack, "hoeren_uebung", accent = ac, showProgress = false)
            }
        } else if (set == null) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ImmersiveTopBar("Hören", 0, 1, onBack, "hoeren_uebung", accent = ac, showProgress = false)
                Spacer(Modifier.height(48.dp))
                com.example.ui.ds.SkillScene(com.example.ui.ds.SceneKind.Hoeren, ac, Modifier.fillMaxWidth().height(96.dp))
                Spacer(Modifier.height(18.dp))
                Text("Noch keine Aufgaben", style = daylightSerif(30.sp), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.testTag("hoeren_uebung_empty"))
                Spacer(Modifier.height(24.dp))
                ImmersiveButton("Zurück", onBack, "hoeren_uebung_empty_back", accent = ac)
            }
        } else androidx.compose.runtime.key(set.passageId) {
            val picked = remember { mutableStateMapOf<Int, String>().apply { putAll(previewPicks) } }
            var step by remember { mutableStateOf(initialStep) }
            var showText by remember { mutableStateOf(false) }
            var reportOpen by remember { mutableStateOf(false) }
            var sheet by remember { mutableStateOf(infoOpen) }
            var audioState by remember { mutableStateOf(HoerenPracticeAudioState.Idle) }
            var fullPlayback by remember { mutableStateOf(false) }
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            var foreground by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
            val audio = remember(set.passageId) {
                HoerenPracticeAudio(context) { state ->
                    audioState = state
                    if (state == HoerenPracticeAudioState.Ended) fullPlayback = true
                }
            }
            DisposableEffect(audio) { onDispose { audio.release() } }
            DisposableEffect(lifecycle, audio) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) foreground = true
                    if (event == Lifecycle.Event.ON_PAUSE) { foreground = false; audio.stop() }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }
            LaunchedEffect(audioState) {
                if (audioState == HoerenPracticeAudioState.Preparing) {
                    delay(8_000)
                    if (audioState == HoerenPracticeAudioState.Preparing) audio.fail()
                }
            }
            fun playOrStop() {
                if (!foreground || sheet || reportOpen) return
                if (audioState == HoerenPracticeAudioState.Preparing || audioState == HoerenPracticeAudioState.Playing) audio.stop()
                else audio.start("${HoerenPassageLoader.AUDIO_DIR}/${set.audioFile}")
            }
            fun audioLabel(fresh: String) = when (audioState) {
                HoerenPracticeAudioState.Preparing -> "Laden abbrechen"
                HoerenPracticeAudioState.Playing -> "Anhalten"
                HoerenPracticeAudioState.Failed -> "Audio erneut laden"
                else -> fresh
            }
            BackHandler(enabled = !sheet && !reportOpen) { audio.stop(); onBack() }
            val displayedIndex = index
            val n = set.items.size
            val transcript = loadedPassages.firstOrNull { it.id == set.passageId }?.transcriptDe
            val label = when {
                step == 0 -> "Aufnahme ${index % loadedSets.size + 1} von ${loadedSets.size}"
                step <= n -> "Frage $step von $n"
                else -> "Ergebnis"
            }
            val rightCount = set.rightCount(picked)
            val renderedStep = step
            val large = LocalDensity.current.fontScale > 1.3f
            val depth = rememberSonareCinematicChapter(when {
                step > n -> .87f
                step > 0 -> .59f + .18f * step / n.coerceAtLeast(1)
                audioState == HoerenPracticeAudioState.Playing -> .38f
                audioState == HoerenPracticeAudioState.Failed -> .12f
                else -> .23f
            })
            SonareCinematicBay(depth, if (large) 166.dp else 245.dp, if (large || step > 0) .47f else .76f,
                Modifier.padding(start = 10.dp, end = 10.dp, top = 36.dp), photoRes = DaylightPlaces.hamburg,
                surfaceTag = "hoeren_uebung_harbour", textLegibilityFade = if (step > 0) .92f else .62f)
            val phaseScroll = key(step) { rememberScrollState() }
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                ImmersiveTopBar(label, step.coerceAtMost(n), n, { audio.stop(); onBack() }, "hoeren_uebung",
                    onInfo = { audio.stop(); sheet = true }, infoTag = "hoeren_uebung_info_btn", accent = ac, showProgress = step > 0)
                val audioStatus = when (audioState) {
                    HoerenPracticeAudioState.Preparing -> "Aufnahme wird geladen …"
                    HoerenPracticeAudioState.Playing -> "Aufnahme spielt."
                    HoerenPracticeAudioState.Failed -> "Audio nicht verfügbar. Du kannst ohne Audio weitermachen."
                    HoerenPracticeAudioState.Ended -> "Aufnahme bis zum Ende abgespielt."
                    else -> null
                }
                val statusLine: @Composable () -> Unit = {
                    if (audioStatus != null) Text(audioStatus, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
                    color = if (audioState == HoerenPracticeAudioState.Failed) Color(0xFFFFAA98) else Color.White.copy(alpha = .8f),
                    modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }.testTag("hoeren_uebung_audio_status"))
                }
                Column(Modifier.weight(1f).verticalScroll(phaseScroll).padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        step == 0 -> {
                            Spacer(Modifier.height(24.dp))
                            Text(set.article, style = daylightSerif(38.sp, lineHeightEm = 1.03f), color = Color.White,
                                modifier = Modifier.fillMaxWidth().semantics { heading() }.testTag("hoeren_uebung_head"))
                            Spacer(Modifier.height(14.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // 7 Dec 2026: owner rule, model-drafted items are always labelled on the screen itself.
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) { GlassChip("$n Fragen"); GlassChip("Fragen modellgeschätzt, Audio echt") }
                            }
                            Spacer(Modifier.height(24.dp))
                            ImmersiveButton(audioLabel(if (fullPlayback) "Noch einmal hören" else "Anhören"), ::playOrStop, "hoeren_uebung_play",
                                primary = true, accent = ac,
                                icon = if (audioState == HoerenPracticeAudioState.Playing || audioState == HoerenPracticeAudioState.Preparing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                enabled = foreground)
                            statusLine()
                            Spacer(Modifier.height(10.dp))
                            ImmersiveButton(if (fullPlayback) "Zu den Fragen" else "Fragen auch ohne Audio", {
                                if (step == 0) { audio.stop(); step = 1 }
                            }, "hoeren_uebung_start", primary = false, accent = ac, icon = Icons.AutoMirrored.Rounded.ArrowForward)
                        }
                        step <= n -> {
                            val item = set.items[step - 1]
                            val chosen = picked[item.n]
                            // The step is already shown in the top bar. Lead with the question, not a second counter.
                            // 7 Dec 2026: question type and the per-question "modellgeschätzt" label (owner rule).
                            FlowRow(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassChip(HoerenQuestionType.labelDe(item.type), Modifier.testTag("hoeren_uebung_q_type"))
                                if (item.modelDrafted) GlassChip(HOEREN_MODEL_DRAFTED_CHIP_DE, Modifier.testTag("hoeren_uebung_q_drafted"))
                            }
                            Text(item.questionDe, style = daylightSerif(26.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 32.sp), color = Color.White, modifier = Modifier.fillMaxWidth().semantics { heading() }.testTag("hoeren_uebung_question"))
                            Spacer(Modifier.height(22.dp))
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                item.options.forEach { (k, v) ->
                                    val st = when {
                                        chosen == null -> GlassState.Idle
                                        k == item.answer -> GlassState.Right
                                        k == chosen -> GlassState.Wrong
                                        else -> GlassState.Dim
                                    }
                                    GlassTile(k, v, st, ac, { if (step == renderedStep && picked[item.n] == null) picked[item.n] = k }, "hoeren_uebung_opt_${item.n}_$k")
                                }
                            }
                            if (chosen != null && item.evidence.isNotBlank()) {
                                Spacer(Modifier.height(14.dp))
                                val evidenceLine = if (item.type == HoerenQuestionType.JNN && item.answer == "c") {
                                    "Dazu sagt der Text nichts. Nächstliegende Stelle: \u201E${item.evidence}\u201C"
                                } else {
                                    "Beleg im Text: \u201E${item.evidence}\u201C"
                                }
                                Text(evidenceLine, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp), color = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.fillMaxWidth().sonareSettle().testTag("hoeren_uebung_evidence"))
                            }
                            Spacer(Modifier.height(12.dp))
                            // Reuses the in-app report path (Profil > KI-Inhalte melden); stored on the device, no backend.
                            // Quiet text action (11 Dec 2026): reporting must not compete with Nochmal/Weiter.
                            Text("Frage melden", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { audio.stop(); reportOpen = true }.padding(vertical = 14.dp).testTag("hoeren_uebung_report"))
                            Spacer(Modifier.height(16.dp))
                        }
                        else -> {
                            Text("Deine Antworten", style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { heading() }.testTag("hoeren_uebung_hero"))
                            Spacer(Modifier.height(18.dp))
                            Text("$rightCount", style = daylightSerif(56.sp).copy(fontWeight = FontWeight.Normal), color = Color.White, modifier = Modifier.testTag("hoeren_uebung_score"))
                            Text("von $n", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp), color = Color.White.copy(alpha = 0.64f))
                            Spacer(Modifier.height(8.dp))
                            Text(if (fullPlayback) "Die Aufnahme wurde bis zum Ende abgespielt." else "Die Aufnahme wurde nicht vollständig abgespielt.",
                                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                                color = Color.White.copy(alpha = .83f), textAlign = TextAlign.Center, modifier = Modifier.testTag("hoeren_uebung_result_audio"))
                            Spacer(Modifier.height(8.dp))
                            Text("Die Fragen sind modellgeschätzt und nicht von Menschen geprüft.", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.64f), textAlign = TextAlign.Center, modifier = Modifier.testTag("hoeren_uebung_result_note"))
                            Spacer(Modifier.height(16.dp))
                            if (showText && transcript != null) {
                                Text(transcript, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp), color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF0B1020).copy(alpha = 0.74f)).padding(18.dp).testTag("hoeren_uebung_text"))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                when {
                    step == 0 -> Unit
                    step <= n -> {
                        val item = set.items[step - 1]
                        statusLine()
                        if (audioStatus != null) Spacer(Modifier.height(6.dp))
                        PracticeActions(large, first = { slot ->
                            ImmersiveButton(audioLabel("Nochmal hören"), ::playOrStop, "hoeren_uebung_replay", slot, primary = false, accent = ac, enabled = foreground)
                        }, second = if (picked[item.n] != null) ({ slot ->
                            ImmersiveButton(if (step == n) "Ergebnis" else "Weiter", {
                                if (step == renderedStep && picked[item.n] != null) { audio.stop(); step += 1 }
                            }, "hoeren_uebung_next_q", slot, accent = ac)
                        }) else null)
                    }
                    else -> {
                        if (transcript != null) ImmersiveButton(if (showText) "Text ausblenden" else "Text lesen", { showText = !showText }, "hoeren_uebung_toggle", primary = false, accent = ac)
                        Spacer(Modifier.height(10.dp))
                        PracticeActions(large, first = { slot ->
                            ImmersiveButton("Nochmal", { if (index == displayedIndex && step == renderedStep) { audio.stop(); fullPlayback = false; picked.clear(); showText = false; step = 0 } }, "hoeren_uebung_again", slot, primary = false, accent = ac)
                        }, second = if (loadedSets.size > 1) ({ slot ->
                            ImmersiveButton("Nächste", { if (index == displayedIndex && step == renderedStep) { audio.stop(); index = (index + 1) % loadedSets.size } }, "hoeren_uebung_next", slot, accent = ac)
                        }) else null)
                    }
                }
            }
            ImmersiveSheet(sheet, "Quelle und Hinweise", { sheet = false }, "hoeren_uebung_info") {
                SheetLine("Fragen: ${set.itemsLabelDe}.", "hoeren_uebung_info_line_0")
                SheetLine("Audio: ${set.audioLabelDe}.", "hoeren_uebung_info_line_1")
                SheetLine("Quelle: ${set.attributionDe}", "hoeren_uebung_info_line_2")
                SheetLine("Das sind Übungsfragen zu echten Aufnahmen, kein Prüfungsformat. Zu jeder Antwort zeigen wir die Stelle im Text.", "hoeren_uebung_info_line_3")
            }
            if (reportOpen) {
                val reported = set.items.getOrNull(step - 1)
                AiContentReportDialog(
                    onDismiss = { reportOpen = false },
                    initialKind = AiReportKind.OTHER,
                    initialReason = AiReportReason.MISLEADING,
                    initialNote = "Hören üben, Frage ${reported?.id.orEmpty()} (${set.passageId})"
                )
            }
        }
    }
}

@Composable
private fun PracticeActions(large: Boolean, first: @Composable (Modifier) -> Unit, second: (@Composable (Modifier) -> Unit)?) {
    if (large) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        first(Modifier.fillMaxWidth())
        second?.invoke(Modifier.fillMaxWidth())
    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        first(Modifier.weight(1f))
        second?.invoke(Modifier.weight(1f))
    }
}
