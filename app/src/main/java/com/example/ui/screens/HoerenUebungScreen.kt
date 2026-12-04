package com.example.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.ds.DsChip
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hören Übung (4 Dec 2026, Instinct; UNCOMPILED until CI). Practice with the 77 lane G questions
 * over the 9 real Spoken Wikipedia passages: play the recording as often as you like, answer, check,
 * then see the text. Shows both labels (questions written by Instinct; audio checked by script, not
 * by ear) and the credit line. Nothing is saved. [sets] and [passages] are injectable for tests.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HoerenUebungScreen(
    onBack: () -> Unit,
    sets: List<HoerenPracticeSet>? = null,
    passages: List<HoerenPassage>? = null,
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
    val body = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 22.sp)
    val small = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp)
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { player[0]?.release(); player[0] = null } }

    Box(modifier.fillMaxSize().background(PaletteB.BgBase).testTag("hoeren_uebung")) {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp)) {
            Text("Hören üben", style = daylightSerif(30.sp), color = PaletteB.TextPrimary)
            Spacer(Modifier.height(10.dp))
            if (set == null) {
                Text("Noch keine Aufgaben verfügbar.", style = body, color = PaletteB.TextSecondary, modifier = Modifier.testTag("hoeren_uebung_empty"))
            } else androidx.compose.runtime.key(set.passageId) {
                val picked = remember { mutableStateMapOf<Int, String>() }
                var checked by remember { mutableStateOf(false) }
                var showText by remember { mutableStateOf(false) }
                val transcript = loadedPassages.firstOrNull { it.id == set.passageId }?.transcriptDe
                Text("Aufnahme ${index % loadedSets.size + 1} von ${loadedSets.size}: ${set.article}", style = DaylightLabel, color = PaletteB.AccentVioletLight, modifier = Modifier.testTag("hoeren_uebung_head"))
                Spacer(Modifier.height(8.dp))
                DsButton("Aufnahme anhören", {
                    player[0]?.release()
                    player[0] = runCatching {
                        context.assets.openFd("${HoerenPassageLoader.AUDIO_DIR}/${set.audioFile}").use { fd ->
                            MediaPlayer().apply { setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); prepare(); start() }
                        }
                    }.getOrNull()
                }, tone = DsButtonTone.Secondary, tag = "hoeren_uebung_play")
                Spacer(Modifier.height(14.dp))
                set.items.forEach { it ->
                    Text("${it.n}. ${it.questionDe}", style = body, color = PaletteB.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        it.options.forEach { (k, v) ->
                            DsChip(text = "$k) $v", selected = picked[it.n] == k, onClick = { picked[it.n] = k; checked = false },
                                modifier = Modifier.heightIn(min = 48.dp), tag = "hoeren_uebung_opt_${it.n}_$k")
                        }
                    }
                    if (checked && picked[it.n] != it.answer) {
                        Spacer(Modifier.height(6.dp))
                        Text("Lösung: ${it.answer}) ${it.options[it.answer].orEmpty()}", style = body, color = PaletteB.TextSecondary.copy(alpha = 0.75f), modifier = Modifier.testTag("hoeren_uebung_solution_${it.n}"))
                    }
                    Spacer(Modifier.height(12.dp))
                }
                DsButton("Prüfen", { checked = true }, tone = DsButtonTone.Secondary, tag = "hoeren_uebung_check")
                if (checked) {
                    Spacer(Modifier.height(10.dp))
                    Text("${set.items.count { picked[it.n] == it.answer }} von ${set.items.size} richtig", style = daylightSerif(22.sp), color = PaletteB.TextPrimary, modifier = Modifier.testTag("hoeren_uebung_score"))
                    if (transcript != null) {
                        Spacer(Modifier.height(10.dp))
                        DsButton(if (showText) "Text ausblenden" else "Text zeigen", { showText = !showText }, tone = DsButtonTone.Text, tag = "hoeren_uebung_toggle")
                        if (showText) {
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PaletteB.CardSurface).padding(16.dp)) {
                                Text(transcript, style = body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("hoeren_uebung_text"))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (loadedSets.size > 1) {
                    DsButton("Nächste Aufnahme", { player[0]?.release(); player[0] = null; index = (index + 1) % loadedSets.size }, tone = DsButtonTone.Secondary, tag = "hoeren_uebung_next")
                    Spacer(Modifier.height(14.dp))
                }
                Text("Quelle: ${set.attributionDe}", style = small, color = PaletteB.TextSecondary.copy(alpha = 0.65f), modifier = Modifier.testTag("hoeren_uebung_source"))
                Spacer(Modifier.height(4.dp))
                Text("${set.itemsLabelDe}. ${set.audioLabelDe}.", style = small, color = PaletteB.TextSecondary.copy(alpha = 0.65f), modifier = Modifier.testTag("hoeren_uebung_labels"))
            }
            Spacer(Modifier.height(18.dp))
            DsButton("Zurück", onBack, tone = DsButtonTone.Text, tag = "hoeren_uebung_back")
        }
    }
}
