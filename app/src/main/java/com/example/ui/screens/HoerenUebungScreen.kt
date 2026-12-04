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
import com.example.ui.ds.AccentButton
import com.example.ui.ds.AccentDisc
import com.example.ui.ds.ExamHero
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

    Box(modifier.fillMaxSize().background(PaletteB.BgBase).testTag("hoeren_uebung")) {
        if (set == null) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ExamTopBar("Hören üben", 0f, onBack, "hoeren_uebung")
                Spacer(Modifier.height(48.dp))
                ExamBadge(Icons.Rounded.Hearing)
                Spacer(Modifier.height(18.dp))
                Text("Noch keine Aufgaben", style = daylightSerif(26.sp), color = PaletteB.TextPrimary, modifier = Modifier.testTag("hoeren_uebung_empty"))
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
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
                ExamTopBar(label, step.toFloat() / (n + 1), onBack, "hoeren_uebung", accent = SkillAccent.Hoeren)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        step == 0 -> {
                            ExamHero(SkillAccent.Hoeren, Icons.Rounded.Hearing, set.article, "$n Fragen", HeroDecor.Waves, "hoeren_uebung_hero")
                            Spacer(Modifier.height(20.dp))
                            AccentDisc(Icons.Rounded.PlayArrow, SkillAccent.Hoeren, { play(set) }, "hoeren_uebung_play")
                            Spacer(Modifier.height(4.dp))
                            Text("Tippe zum Anhören", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp), color = PaletteB.TextSecondary.copy(alpha = 0.8f), modifier = Modifier.testTag("hoeren_uebung_head"))
                            Spacer(Modifier.height(20.dp))
                            AccentButton("Zu den Fragen", SkillAccent.Hoeren, { step = 1 }, "hoeren_uebung_start")
                        }
                        step <= n -> {
                            val item = set.items[step - 1]
                            val chosen = picked[item.n]
                            Text("${step}", style = daylightSerif(72.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = SkillAccent.Hoeren.bright.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth())
                            Text(item.questionDe, style = daylightSerif(28.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = PaletteB.TextPrimary, modifier = Modifier.fillMaxWidth().testTag("hoeren_uebung_question"))
                            Spacer(Modifier.height(22.dp))
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                item.options.forEach { (k, v) ->
                                    val st = when {
                                        chosen == null -> ExamTileState.Idle
                                        k == item.answer -> ExamTileState.Right
                                        k == chosen -> ExamTileState.Wrong
                                        else -> ExamTileState.Dim
                                    }
                                    ExamOptionTile(k, v, st, { if (chosen == null) picked[item.n] = k }, "hoeren_uebung_opt_${item.n}_$k", accent = SkillAccent.Hoeren)
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            Row2(
                                left = { DsButton("Nochmal hören", { play(set) }, tone = DsButtonTone.Secondary, tag = "hoeren_uebung_replay") },
                                right = if (chosen != null) ({ AccentButton(if (step == n) "Ergebnis" else "Weiter", SkillAccent.Hoeren, { step += 1 }, "hoeren_uebung_next_q", Modifier.width(160.dp)) }) else null
                            )
                        }
                        else -> {
                            val right = set.items.count { picked[it.n] == it.answer }
                            ExamHero(SkillAccent.Hoeren, Icons.Rounded.Hearing, if (right * 2 >= n) "Stark gehört" else "Weiter üben", "Ergebnis", HeroDecor.Waves, "hoeren_uebung_hero", height = 210)
                            Spacer(Modifier.height(18.dp))
                            Text("$right / $n", style = daylightSerif(72.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = SkillAccent.Hoeren.glow, modifier = Modifier.testTag("hoeren_uebung_score"))
                            Text("richtig", style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.75f))
                            Spacer(Modifier.height(24.dp))
                            if (transcript != null) {
                                DsButton(if (showText) "Text ausblenden" else "Text lesen", { showText = !showText }, modifier = Modifier.fillMaxWidth(), tone = DsButtonTone.Secondary, tag = "hoeren_uebung_toggle")
                                if (showText) {
                                    Spacer(Modifier.height(14.dp))
                                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(PaletteB.CardSurface).padding(18.dp)) {
                                        Text(transcript, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp), color = PaletteB.TextPrimary, modifier = Modifier.testTag("hoeren_uebung_text"))
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                            }
                            DsButton("Nochmal", { picked.clear(); showText = false; step = 0 }, modifier = Modifier.fillMaxWidth(), tone = DsButtonTone.Secondary, tag = "hoeren_uebung_again")
                            if (loadedSets.size > 1) {
                                Spacer(Modifier.height(12.dp))
                                AccentButton("Nächste Aufnahme", SkillAccent.Hoeren, { player[0]?.release(); player[0] = null; index = (index + 1) % loadedSets.size }, "hoeren_uebung_next")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                ExamInfoRow(
                    "Quelle und Hinweise",
                    listOf(
                        "Fragen: ${set.itemsLabelDe}.",
                        "Audio: ${set.audioLabelDe}.",
                        "Quelle: ${set.attributionDe}"
                    ),
                    "hoeren_uebung_info", initiallyOpen = infoOpen
                )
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
