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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hören üben, redesigned 4 Dec 2026 (Instinct; UNCOMPILED until CI). One step per screen: listen,
 * then one question at a time with big answer tiles and instant feedback, then a score. Labels and
 * the credit sit behind an info row. Step 0 = listen, 1..n = questions, n+1 = result. [initialStep],
 * [previewPicks] and [infoOpen] let renders show a state. Nothing is saved.
 */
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
        player[0] = runCatching {
            context.assets.openFd("${HoerenPassageLoader.AUDIO_DIR}/${s.audioFile}").use { fd ->
                MediaPlayer().apply { setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); prepare(); start() }
            }
        }.getOrNull()
    }

    val ac = SkillAccent.Hoeren
    var sheet by remember { mutableStateOf(infoOpen) }
    Box(modifier.fillMaxSize().testTag("hoeren_uebung")) {
      ImmersiveBackdrop(ac, decor = HeroDecor.Waves) {
        if (set == null) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ImmersiveTopBar("Hören", 0, 1, onBack, "hoeren_uebung", accent = ac)
                Spacer(Modifier.height(48.dp))
                com.example.ui.ds.SkillScene(com.example.ui.ds.SceneKind.Hoeren, ac, Modifier.fillMaxWidth().height(170.dp))
                Spacer(Modifier.height(18.dp))
                Text("Noch keine Aufgaben", style = daylightSerif(30.sp).copy(fontWeight = FontWeight.Bold), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.testTag("hoeren_uebung_empty"))
                Spacer(Modifier.height(24.dp))
                ImmersiveButton("Zurück", onBack, "hoeren_uebung_empty_back", accent = ac)
            }
        } else androidx.compose.runtime.key(set.passageId) {
            val picked = remember { mutableStateMapOf<Int, String>().apply { putAll(previewPicks) } }
            var step by remember { mutableStateOf(initialStep) }
            var showText by remember { mutableStateOf(false) }
            val n = set.items.size
            val transcript = loadedPassages.firstOrNull { it.id == set.passageId }?.transcriptDe
            val label = when {
                step == 0 -> "Aufnahme ${index % loadedSets.size + 1} von ${loadedSets.size}"
                step <= n -> "Frage $step von $n"
                else -> "Ergebnis"
            }
            val rightCount = set.items.count { picked[it.n] == it.answer }
            if (step > n && rightCount * 2 >= n) ConfettiLayer(ac)
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                ImmersiveTopBar(label, step.coerceAtMost(n), n, onBack, "hoeren_uebung", onInfo = { sheet = true }, infoTag = "hoeren_uebung_info_btn", accent = ac)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        step == 0 -> {
                            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                                SoundRings(ac, Modifier.fillMaxSize())
                                GlowDisc(Icons.Rounded.PlayArrow, ac, { play(set) }, "hoeren_uebung_play", size = 136)
                            }
                            Text(set.article, style = daylightSerif(44.sp).copy(fontWeight = FontWeight.SemiBold, lineHeight = 46.sp), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("hoeren_uebung_head"), maxLines = 3)
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { GlassChip("$n Fragen"); GlassChip("Tippe zum Anhören") }
                        }
                        step <= n -> {
                            val item = set.items[step - 1]
                            val chosen = picked[item.n]
                            Text("%02d".format(step), style = daylightSerif(104.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 100.sp), color = ac.glow.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth())
                            Text(item.questionDe, style = daylightSerif(32.sp).copy(fontWeight = FontWeight.Bold, lineHeight = 36.sp), color = Color.White, modifier = Modifier.fillMaxWidth().testTag("hoeren_uebung_question"))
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
                            Spacer(Modifier.height(16.dp))
                        }
                        else -> {
                            com.example.ui.ds.SkillScene(com.example.ui.ds.SceneKind.Hoeren, ac, Modifier.fillMaxWidth().height(150.dp))
                            Text(if (rightCount * 2 >= n) "Stark gehört!" else "Weiter üben", style = daylightSerif(40.sp).copy(fontWeight = FontWeight.SemiBold), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("hoeren_uebung_hero"))
                            Spacer(Modifier.height(18.dp))
                            BigScore(rightCount, n, ac, "hoeren_uebung_score")
                            Spacer(Modifier.height(16.dp))
                            if (showText && transcript != null) {
                                Text(transcript, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp), color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF0B1020).copy(alpha = 0.74f)).padding(18.dp).testTag("hoeren_uebung_text"))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                when {
                    step == 0 -> ImmersiveButton("Zu den Fragen", { step = 1 }, "hoeren_uebung_start", accent = ac, icon = Icons.AutoMirrored.Rounded.ArrowForward)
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
