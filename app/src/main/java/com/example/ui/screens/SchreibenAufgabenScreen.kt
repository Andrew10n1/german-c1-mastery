package com.example.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.SchreibenTask
import com.example.data.curriculum.SchreibenTaskLoader
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.DsChip
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Schreibaufgaben (4 Dec 2026, Instinct; UNCOMPILED until CI). 40 tasks (v2) from lane S, written by
 * Instinct and labelled so on screen. Pick a Textsorte, get a task with 3 Leitpunkte, write, watch
 * the word count, then tick your own four criteria. No model answer, no grading, nothing saved.
 * [tasks] is injectable for tests. PaletteB only, du-form UI, Sie only inside the task wording.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchreibenAufgabenScreen(
    onBack: () -> Unit,
    tasks: List<SchreibenTask>? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(tasks ?: emptyList(), tasks) {
        if (tasks == null) value = withContext(Dispatchers.IO) { SchreibenTaskLoader.load(context) }
    }
    var format by remember { mutableStateOf<String?>(null) }
    var index by remember { mutableStateOf(0) }
    val pool = loaded.filter { format == null || it.format == format }
    val task = pool.getOrNull(index % pool.size.coerceAtLeast(1))
    val body = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 22.sp)
    Box(modifier.fillMaxSize().background(PaletteB.BgBase).testTag("schreiben_aufgaben")) {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp)) {
            Text("Schreibaufgaben", style = daylightSerif(30.sp), color = PaletteB.TextPrimary)
            Spacer(Modifier.height(10.dp))
            Text(
                "Wähle eine Textsorte, schreibe und prüfe dich selbst. Die Aufgaben schreibt Instinct, sie sind nicht von Menschen geprüft.",
                style = body, color = PaletteB.TextSecondary.copy(alpha = 0.75f), modifier = Modifier.testTag("schreiben_label")
            )
            Spacer(Modifier.height(14.dp))
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "Alle", "FORUMSBEITRAG" to "Forumsbeitrag", "LESERBRIEF" to "Leserbrief", "UEBUNG_BRIEF_FREI" to "Brief, freie Übung").forEach { (k, label) ->
                    DsChip(text = label, selected = format == k, onClick = { format = k; index = 0 },
                        modifier = Modifier.heightIn(min = 48.dp), tag = "schreiben_filter_${k ?: "alle"}")
                }
            }
            Spacer(Modifier.height(16.dp))
            if (task == null) {
                Text("Noch keine Aufgaben verfügbar.", style = body, color = PaletteB.TextSecondary, modifier = Modifier.testTag("schreiben_empty"))
            } else {
                androidx.compose.runtime.key(task.id) {
                    var text by remember { mutableStateOf("") }
                    val ticked = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
                    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                    Text("${task.formatDe} · ${task.topicDe} · ${task.register}", style = DaylightLabel, color = PaletteB.AccentVioletLight, modifier = Modifier.testTag("schreiben_head"))
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PaletteB.CardSurface).padding(16.dp)) {
                        Text(task.situationDe, style = body, color = PaletteB.TextSecondary, modifier = Modifier.testTag("schreiben_situation"))
                        Spacer(Modifier.height(8.dp))
                        Text(task.taskDe, style = body, color = PaletteB.TextPrimary)
                        task.inputDe?.let { Text("Ausgangssatz: $it", style = body, color = PaletteB.TextSecondary, modifier = Modifier.testTag("schreiben_input_sentence")) }
                        task.leitpunkteDe.forEachIndexed { i, p -> Text("${i + 1}. $p", style = body, color = PaletteB.TextPrimary) }
                    }
                    Spacer(Modifier.height(12.dp))
                    BasicTextField(
                        value = text, onValueChange = { text = it },
                        textStyle = body.copy(color = PaletteB.TextPrimary), cursorBrush = SolidColor(PaletteB.AccentVioletLight),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp).clip(RoundedCornerShape(12.dp)).background(PaletteB.ElevatedSurface).padding(12.dp).testTag("schreiben_input")
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("$words von mindestens ${task.minWords} Wörtern (Ziel ${task.targetWords})", style = body, color = PaletteB.TextSecondary.copy(alpha = 0.75f), modifier = Modifier.testTag("schreiben_count"))
                    Spacer(Modifier.height(14.dp))
                    Text("Prüfe dich selbst", style = DaylightLabel, color = PaletteB.AccentVioletLight)
                    Spacer(Modifier.height(6.dp))
                    task.criteria.forEach { c ->
                        DsChip(text = "${c.labelDe}: ${c.descriptorDe}", selected = ticked[c.key] == true,
                            onClick = { ticked[c.key] = ticked[c.key] != true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), tag = "schreiben_crit_${c.key}")
                        Spacer(Modifier.height(6.dp))
                    }
                    Text("${ticked.values.count { it }} von ${task.criteria.size} Kriterien für dich erfüllt", style = body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("schreiben_selfcount"))
                    Spacer(Modifier.height(6.dp))
                    Text(task.labelDe, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = PaletteB.TextSecondary.copy(alpha = 0.65f), modifier = Modifier.testTag("schreiben_authorship"))
                    Spacer(Modifier.height(14.dp))
                    if (pool.size > 1) DsButton("Nächste Aufgabe", { index = (index + 1) % pool.size }, tone = DsButtonTone.Secondary, tag = "schreiben_next")
                }
            }
            Spacer(Modifier.height(18.dp))
            DsButton("Zurück", onBack, tone = DsButtonTone.Text, tag = "schreiben_back")
        }
    }
}
