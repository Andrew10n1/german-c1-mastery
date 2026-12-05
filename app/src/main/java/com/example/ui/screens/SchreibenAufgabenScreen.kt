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
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveSheet
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SheetLine
import com.example.ui.ds.pressScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
 * criteria as collapsible rows). The authorship label sits behind an info row. The Musterantwort (when the bank has one) opens in a sheet on tap, with its authorship label. No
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

    val ac = SkillAccent.Schreiben
    var sheetKind by remember { mutableStateOf(if (infoOpen) "info" else "") }
    val ticked = remember { mutableStateMapOf<String, Boolean>() }
    Box(modifier.fillMaxSize().testTag("schreiben_aufgaben")) {
      ImmersiveBackdrop(ac, decor = HeroDecor.Dots) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
            ImmersiveTopBar(stepLabel, step + 1, 3, { if (step == 0) onBack() else step -= 1 }, "schreiben", onInfo = { sheetKind = "info" }, infoTag = "schreiben_info_btn", accent = ac)
            Spacer(Modifier.height(18.dp))
            var text by remember(task?.id) { mutableStateOf(initialText) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (step == 0 || task == null) {
                    com.example.ui.ds.SkillScene(com.example.ui.ds.SceneKind.Schreiben, ac, Modifier.fillMaxWidth().height(200.dp))
                    Text("Was schreibst du heute?", style = daylightSerif(44.sp).copy(fontWeight = FontWeight.Black, lineHeight = 46.sp), color = Color.White, modifier = Modifier.testTag("schreiben_title"))
                    Spacer(Modifier.height(8.dp))
                    Text("Wähle eine Textsorte.", style = body.copy(fontSize = 17.sp), color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(24.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        Text("Noch keine Aufgaben verfügbar.", style = body, color = Color.White.copy(alpha = 0.92f), modifier = Modifier.testTag("schreiben_empty"))
                    }
                } else androidx.compose.runtime.key(task.id) {
                    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                    val target = Regex("\\d+").findAll(task.targetWords).lastOrNull()?.value?.toIntOrNull() ?: task.minWords
                    if (step == 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("schreiben_head")) { GlassChip(task.formatDe); GlassChip(task.register) }
                        Spacer(Modifier.height(16.dp))
                        Text(task.topicDe, style = daylightSerif(44.sp).copy(fontWeight = FontWeight.Black, lineHeight = 46.sp), color = Color.White)
                        Spacer(Modifier.height(14.dp))
                        Text(task.situationDe, style = body.copy(fontSize = 17.sp, lineHeight = 25.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("schreiben_situation"))
                        task.inputDe?.let {
                            Spacer(Modifier.height(12.dp))
                            Text("Beginne so: $it", style = body.copy(fontSize = 17.sp), color = ac.glow, modifier = Modifier.testTag("schreiben_input_sentence"))
                        }
                        Spacer(Modifier.height(22.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            task.leitpunkteDe.forEachIndexed { i, p -> PointRow(i + 1, p) }
                        }
                        Spacer(Modifier.height(16.dp))
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(task.topicDe, style = daylightSerif(30.sp).copy(fontWeight = FontWeight.Black, lineHeight = 32.sp), color = Color.White, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                Text("mindestens ${task.minWords} Wörter", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("schreiben_count"))
                            }
                            ExamWordRing(words, task.minWords, target, "schreiben_ring", accent = ac, diameter = 84)
                        }
                        Spacer(Modifier.height(16.dp))
                        BasicTextField(
                            value = text, onValueChange = { text = it },
                            textStyle = body.copy(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp), cursorBrush = SolidColor(ac.glow),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF0B1020).copy(alpha = 0.74f)).padding(18.dp).testTag("schreiben_input")
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (step == 1 && task != null) {
                ImmersiveButton("Schreiben", { step = 2 }, "schreiben_start", accent = ac, icon = Icons.Rounded.Edit)
            } else if (step == 2 && task != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ImmersiveButton("Aufgabe", { sheetKind = "task" }, "schreiben_fold_task", Modifier.weight(1f), primary = false, accent = ac)
                    ImmersiveButton("Kriterien ${ticked.values.count { it }}/${task.criteria.size}", { sheetKind = "crit" }, "schreiben_fold_criteria", Modifier.weight(1f), primary = false, accent = ac)
                }
                if (task.modelAnswer != null) {
                    Spacer(Modifier.height(10.dp))
                    ImmersiveButton("Musterantwort", { sheetKind = "model" }, "schreiben_fold_model", primary = false, accent = ac)
                }
                if (pool.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    ImmersiveButton("Nächste Aufgabe", { index = (index + 1) % pool.size; step = 1 }, "schreiben_next", accent = ac)
                }
            }
        }
            if (task != null) {
            ImmersiveSheet(sheetKind == "task", "Aufgabe", { sheetKind = "" }, "schreiben_sheet_task") {
                SheetLine(task.taskDe, "schreiben_task_text")
                task.leitpunkteDe.forEachIndexed { i, p -> SheetLine("${i + 1}. $p", "schreiben_task_point_$i") }
            }
            task.modelAnswer?.let { model ->
                ImmersiveSheet(sheetKind == "model", "Musterantwort", { sheetKind = "" }, "schreiben_sheet_model") {
                    SheetLine(SchreibenTaskLoader.MODEL_LABEL_DE, "schreiben_model_label")
                    SheetLine(model, "schreiben_model_text")
                }
            }
            ImmersiveSheet(sheetKind == "crit", "Kriterien", { sheetKind = "" }, "schreiben_sheet_criteria") {
                task.criteria.forEach { c ->
                    val on = ticked[c.key] == true
                    Row(
                        Modifier.fillMaxWidth().testTag("schreiben_crit_${c.key}").pressScale { ticked[c.key] = !on }.heightIn(min = 52.dp).padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (on) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = null,
                            tint = if (on) Immersive.Good else Color.White.copy(alpha = 0.5f), modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(c.labelDe, style = body.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
                            Text(c.descriptorDe, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = Color.White.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
        ImmersiveSheet(sheetKind == "info", "Wer hat die Aufgaben geschrieben?", { sheetKind = "" }, "schreiben_info") {
            SheetLine(task?.labelDe ?: "Die Aufgaben schreibt Instinct, sie sind nicht von Menschen geprüft.", "schreiben_info_line_0")
            SheetLine("Du prüfst dich selbst. Es gibt keine Bewertung und nichts wird gespeichert.", "schreiben_info_line_1")
        }
      }
    }
}

@Composable
internal fun FormatTile(label: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
    val ac = SkillAccent.Schreiben
    Row(
        Modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(28.dp))
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.07f))))
            .pressScale(onClick).heightIn(min = 92.dp).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(58.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color.White, ac.glow))), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = ac.deep, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(16.dp))
        Text(label, style = daylightSerif(26.sp).copy(fontWeight = FontWeight.Black), color = Color.White)
    }
}

@Composable
internal fun PointRow(n: Int, text: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF0B1020).copy(alpha = 0.74f)).padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            Text("$n", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Bold), color = SkillAccent.Schreiben.deep)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp), color = Color.White)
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
