package com.example.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.ConfettiLayer
import com.example.ui.ds.BigScore
import com.example.ui.ds.GlassChip
import com.example.ui.ds.GlassState
import com.example.ui.ds.GlassTile
import com.example.ui.ds.GlowDisc
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveSheet
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SheetLine
import com.example.ui.ds.SoundRings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.ExamBadge
import com.example.ui.ds.ExamInfoRow
import com.example.ui.ds.ExamOptionTile
import com.example.ui.ds.ExamTileState
import com.example.ui.ds.ExamTopBar
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.sonareSettle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hören üben, redesigned 4 Dec 2026 (Instinct; UNCOMPILED until CI). One step per screen: listen,
 * then one question at a time with big answer tiles and instant feedback, then a score. Labels and
 * the credit sit behind an info row. Step 0 = listen, 1..n = questions, n+1 = result. [initialStep],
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
    val loadedSets by produceState(sets ?: emptyList(), sets) {
        if (sets == null) value = withContext(Dispatchers.IO) { HoerenPracticeLoader.load(context) }
    }
    val loadedPassages by produceState(passages ?: emptyList(), passages) {
        if (passages == null) value = withContext(Dispatchers.IO) { HoerenPassageLoader.load(context) }
    }
    var index by remember { mutableStateOf(0) }
    val set = loadedSets.getOrNull(index % loadedSets.size.coerceAtLeast(1))
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { player[0]?.release(); player[0] = null } }
    fun play(s: HoerenPracticeSet) {
        player[0]?.release()
        player[0] = playAssetAudio(context, "${HoerenPassageLoader.AUDIO_DIR}/${s.audioFile}")
    }

    val ac = SkillAccent.Hoeren
    var sheet by remember { mutableStateOf(infoOpen) }
    Box(modifier.fillMaxSize().testTag("hoeren_uebung")) {
      ImmersiveBackdrop(ac, decor = HeroDecor.Waves) {
        if (set == null) {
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
            val n = set.items.size
            val transcript = loadedPassages.firstOrNull { it.id == set.passageId }?.transcriptDe
            val label = when {
                step == 0 -> "Aufnahme ${index % loadedSets.size + 1} von ${loadedSets.size}"
                step <= n -> "Frage $step von $n"
                else -> "Ergebnis"
            }
            val rightCount = set.rightCount(picked)
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                ImmersiveTopBar(label, step.coerceAtMost(n), n, onBack, "hoeren_uebung", onInfo = { sheet = true }, infoTag = "hoeren_uebung_info_btn", accent = ac)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        step == 0 -> {
                            Spacer(Modifier.height(24.dp))
                            Text(set.article, style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 38.sp), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("hoeren_uebung_head"), maxLines = 3)
                            Spacer(Modifier.height(14.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // 7 Dec 2026: owner rule, model-drafted items are always labelled on the screen itself.
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) { GlassChip("$n Fragen"); GlassChip("Fragen modellgeschätzt, Audio echt") }
                            }
                            Spacer(Modifier.height(24.dp))
                            ImmersiveButton("Anhören", { play(set) }, "hoeren_uebung_play", primary = true, accent = ac, icon = Icons.Rounded.PlayArrow)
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
                            Text(item.questionDe, style = daylightSerif(26.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 32.sp), color = Color.White, modifier = Modifier.fillMaxWidth().testTag("hoeren_uebung_question"))
                            Spacer(Modifier.height(22.dp))
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                item.options.forEach { (k, v) ->
                                    val st = when {
                                        chosen == null -> GlassState.Idle
                                        k == item.answer -> GlassState.Right
                                        k == chosen -> GlassState.Wrong
                                        else -> GlassState.Dim
                                    }
                                    GlassTile(k, v, st, ac, { if (chosen == null) picked[item.n] = k }, "hoeren_uebung_opt_${item.n}_$k")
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
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { reportOpen = true }.padding(vertical = 14.dp).testTag("hoeren_uebung_report"))
                            Spacer(Modifier.height(16.dp))
                        }
                        else -> {
                            Text(if (rightCount * 2 >= n) "Stark gehört!" else "Weiter üben", style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("hoeren_uebung_hero"))
                            Spacer(Modifier.height(18.dp))
                            Text("$rightCount", style = daylightSerif(56.sp).copy(fontWeight = FontWeight.Normal), color = Color.White, modifier = Modifier.testTag("hoeren_uebung_score"))
                            Text("von $n", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp), color = Color.White.copy(alpha = 0.64f))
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
                    // Listening is the primary action here. Questions remain available without a playback prerequisite.
                    step == 0 -> ImmersiveButton("Zu den Fragen", { step = 1 }, "hoeren_uebung_start", primary = false, accent = ac, icon = Icons.AutoMirrored.Rounded.ArrowForward)
                    step <= n -> {
                        val item = set.items[step - 1]
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ImmersiveButton("Nochmal", { play(set) }, "hoeren_uebung_replay", Modifier.weight(1f), primary = false, accent = ac)
                            if (picked[item.n] != null) ImmersiveButton(if (step == n) "Ergebnis" else "Weiter", { step += 1 }, "hoeren_uebung_next_q", Modifier.weight(1f), accent = ac)
                        }
                    }
                    else -> {
                        if (transcript != null) ImmersiveButton(if (showText) "Text ausblenden" else "Text lesen", { showText = !showText }, "hoeren_uebung_toggle", primary = false, accent = ac)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ImmersiveButton("Nochmal", { picked.clear(); showText = false; step = 0 }, "hoeren_uebung_again", Modifier.weight(1f), primary = false, accent = ac)
                            if (loadedSets.size > 1) ImmersiveButton("Nächste", { player[0]?.release(); player[0] = null; index = (index + 1) % loadedSets.size }, "hoeren_uebung_next", Modifier.weight(1f), accent = ac)
                        }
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
}

@Composable
private fun Row2(left: @Composable () -> Unit, right: (@Composable () -> Unit)?) {
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        left()
        if (right != null) right()
    }
}
