package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.SchreibenTask
import com.example.data.curriculum.SchreibenTaskLoader
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.AccentButton
import com.example.ui.ds.ExamHero
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.ExamBadge
import com.example.ui.ds.ExamInfoRow
import com.example.ui.ds.ExamTopBar
import com.example.ui.ds.ExamWordRing
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Schreibaufgaben, redesigned 4 Dec 2026 (Instinct; UNCOMPILED until CI). Three steps, one idea each:
 * choose a Textsorte (big tiles), read the task (short briefing), write (word-count ring, task and
 * criteria as collapsible rows). The authorship label sits behind an info row. No model answer, no
 * grading, nothing saved. [initialStep] (0 pick, 1 briefing, 2 write), [initialText] and [infoOpen]
 * let renders show a state. Du-form UI, Sie only inside the task wording.
 */
@Composable
fun SchreibenAufgabenScreen(
    onBack: () -> Unit,
    tasks: List<SchreibenTask>? = null,
    initialStep: Int = 0,
    initialFormat: String? = null,
    initialText: String = "",
    infoOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(tasks ?: emptyList(), tasks) {
        if (tasks == null) value = withContext(Dispatchers.IO) { SchreibenTaskLoader.load(context) }
    }
    var step by remember { mutableStateOf(initialStep) }
    var format by remember { mutableStateOf(initialFormat) }
    var index by remember { mutableStateOf(0) }
    val pool = loaded.filter { format == null || it.format == format }
    val task = pool.getOrNull(index % pool.size.coerceAtLeast(1))
    val body = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp)
    val stepLabel = when (step) { 0 -> "Schreiben"; 1 -> "Aufgabe"; else -> "Schreiben" }

    Box(modifier.fillMaxSize().background(PaletteB.BgBase).testTag("schreiben_aufgaben")) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            ExamTopBar(stepLabel, (step + 1) / 3f, { if (step == 0) onBack() else step -= 1 }, "schreiben", accent = SkillAccent.Schreiben)
            Spacer(Modifier.height(20.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (step == 0 || task == null) {
                    ExamHero(SkillAccent.Schreiben, Icons.Rounded.Edit, "Was möchtest du schreiben?", null, HeroDecor.Pages, "schreiben_title", height = 230)
                    Spacer(Modifier.height(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(
                            Triple("FORUMSBEITRAG", "Forumsbeitrag", Icons.Rounded.Forum),
                            Triple("LESERBRIEF", "Leserbrief", Icons.Rounded.Email),
                            Triple("UEBUNG_BRIEF_FREI", "Freier Brief", Icons.Rounded.Edit),
                            Triple("", "Zufällig", Icons.Rounded.CheckCircle)
                        ).forEach { (k, label, icon) ->
                            FormatTile(label, icon, "schreiben_filter_${if (k.isEmpty()) "alle" else k}") {
                                format = k.ifEmpty { null }; index = 0
                                if (loaded.any { format == null || it.format == format }) step = 1
                            }
                        }
                    }
                    if (loaded.isEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text("Noch keine Aufgaben verfügbar.", style = body, color = PaletteB.TextSecondary, modifier = Modifier.testTag("schreiben_empty"))
                    }
                } else androidx.compose.runtime.key(task.id) {
                    var text by remember { mutableStateOf(initialText) }
                    val ticked = remember { mutableStateMapOf<String, Boolean>() }
                    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                    val target = Regex("\\d+").findAll(task.targetWords).lastOrNull()?.value?.toIntOrNull() ?: task.minWords
                    if (step == 1) {
                        ExamHero(SkillAccent.Schreiben, Icons.Rounded.Edit, task.topicDe, "${task.formatDe} · ${task.register}", HeroDecor.Pages, "schreiben_head", height = 270)
                        Spacer(Modifier.height(12.dp))
                        Text(task.situationDe, style = body, color = PaletteB.TextSecondary.copy(alpha = 0.8f), modifier = Modifier.testTag("schreiben_situation"))
                        task.inputDe?.let {
                            Spacer(Modifier.height(10.dp))
                            Text("Beginne so: $it", style = body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("schreiben_input_sentence"))
                        }
                        Spacer(Modifier.height(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            task.leitpunkteDe.forEachIndexed { i, p -> PointRow(i + 1, p) }
                        }
                        Spacer(Modifier.height(24.dp))
                        AccentButton("Schreiben", SkillAccent.Schreiben, { step = 2 }, "schreiben_start")
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(task.topicDe, style = daylightSerif(24.sp), color = PaletteB.TextPrimary, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                Text("mindestens ${task.minWords} Wörter", style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.testTag("schreiben_count"))
                            }
                            ExamWordRing(words, task.minWords, target, "schreiben_ring", accent = SkillAccent.Schreiben)
                        }
                        Spacer(Modifier.height(16.dp))
                        Fold("Aufgabe ansehen", "schreiben_fold_task") {
                            Text(task.taskDe, style = body, color = PaletteB.TextSecondary)
                            Spacer(Modifier.height(8.dp))
                            task.leitpunkteDe.forEachIndexed { i, p -> Text("${i + 1}. $p", style = body, color = PaletteB.TextPrimary) }
                        }
                        Spacer(Modifier.height(12.dp))
                        BasicTextField(
                            value = text, onValueChange = { text = it },
                            textStyle = body.copy(color = PaletteB.TextPrimary, lineHeight = 24.sp), cursorBrush = SolidColor(SkillAccent.Schreiben.glow),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).clip(RoundedCornerShape(18.dp)).background(PaletteB.ElevatedSurface).padding(16.dp).testTag("schreiben_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        Fold("Kriterien: ${ticked.values.count { it }} von ${task.criteria.size}", "schreiben_fold_criteria") {
                            task.criteria.forEach { c ->
                                val on = ticked[c.key] == true
                                Row(
                                    Modifier.fillMaxWidth().testTag("schreiben_crit_${c.key}").clickable { ticked[c.key] = !on }.heightIn(min = 48.dp).padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(if (on) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = null,
                                        tint = if (on) PaletteB.PrimaryFill else PaletteB.TextSecondary.copy(alpha = 0.5f), modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(c.labelDe, style = body.copy(fontSize = 15.sp), color = PaletteB.TextPrimary)
                                        Text(c.descriptorDe, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = PaletteB.TextSecondary.copy(alpha = 0.65f))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        if (pool.size > 1) DsButton("Nächste Aufgabe", { index = (index + 1) % pool.size; step = 1 }, tone = DsButtonTone.Secondary, tag = "schreiben_next")
                    }
                }
                Spacer(Modifier.height(20.dp))
                ExamInfoRow(
                    "Wer hat die Aufgaben geschrieben?",
                    listOf(task?.labelDe ?: "Die Aufgaben schreibt Instinct, sie sind nicht von Menschen geprüft.", "Du prüfst dich selbst. Es gibt keine Bewertung und nichts wird gespeichert."),
                    "schreiben_info", initiallyOpen = infoOpen
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
internal fun FormatTile(label: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(22.dp)).background(PaletteB.ElevatedSurface)
            .clickable(onClick = onClick).heightIn(min = 76.dp).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(SkillAccent.Schreiben.deep, SkillAccent.Schreiben.bright))), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(16.dp))
        Text(label, style = daylightSerif(22.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = PaletteB.TextPrimary)
    }
}

@Composable
internal fun PointRow(n: Int, text: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(PaletteB.CardSurface).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(15.dp)).background(SkillAccent.Schreiben.deep), contentAlignment = Alignment.Center) {
            Text("$n", style = DaylightLabel.copy(letterSpacing = 0.sp), color = androidx.compose.ui.graphics.Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp), color = PaletteB.TextPrimary)
    }
}

/** Collapsible row: a title line that opens a short body. */
@Composable
internal fun Fold(title: String, tag: String, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(PaletteB.CardSurface).testTag(tag)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextPrimary, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = PaletteB.TextSecondary.copy(alpha = 0.7f))
        }
        if (open) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) { content() }
    }
}
