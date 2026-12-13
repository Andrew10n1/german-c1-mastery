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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.SchreibenTask
import com.example.data.curriculum.SchreibenTaskLoader
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.DialogText
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveDialog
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
    modifier: Modifier = Modifier,
    /** 12 Dec 2026: opens the Fehler-Drill; corrections of the text feed it. */
    onOpenDrill: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val loaded by produceState(tasks ?: emptyList(), tasks) {
        if (tasks == null) value = withContext(Dispatchers.IO) { SchreibenTaskLoader.load(context) }
    }
    // 9 Dec 2026 (Instinct): phrase bank per Schreiben format (Lane S content train);
    // loaded on-device from assets, hidden when absent (previews pass tasks explicitly).
    val redemittel by produceState<Map<String, Map<String, List<String>>>?>(null, tasks) {
        if (tasks == null) value = withContext(Dispatchers.IO) { SchreibenTaskLoader.loadRedemittel(context.applicationContext) }
    }
    // 10 Dec 2026 (Instinct, item 7b): real model texts with provenance, loaded on-device from assets,
    // hidden when absent (previews pass tasks explicitly).
    val modeltexte by produceState<com.example.data.curriculum.SchreibenModelltexteReal?>(null, tasks) {
        if (tasks == null) value = withContext(Dispatchers.IO) { com.example.data.curriculum.SchreibenModelltexteRealLoader.load(context.applicationContext).getOrNull() }
    }
    var step by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initialStep) }
    var format by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initialFormat) }
    var index by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    val pool = loaded.filter { format == null || it.format == format }
    val task = pool.getOrNull(index % pool.size.coerceAtLeast(1))
    val body = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp)
    val stepLabel = when (step) { 0 -> "Schreiben"; 1 -> "Aufgabe"; else -> "Schreiben" }

    val ac = SkillAccent.Schreiben
    var sheetKind by remember { mutableStateOf(if (infoOpen) "info" else "") }
    // Ticked criteria (keys) per task; saveable so the self-check survives process death.
    val ticked = rememberSaveable(
        task?.id,
        saver = listSaver<SnapshotStateList<String>, String>(save = { it.toList() }, restore = { it.toMutableStateList() })
    ) { mutableStateListOf<String>() }
    // Leaving a written draft for the next task asks first (UX audit P0-4).
    var confirmNext by remember { mutableStateOf(false) }
    // "Eigenen Text prüfen" (8 Dec 2026): free writing on the learner's own text, opened from the first step.
    var ownText by rememberSaveable { mutableStateOf(false) }
    // Hoisted above the early returns so the draft survives a trip to the correction and back.
    var text by androidx.compose.runtime.saveable.rememberSaveable(task?.id) { mutableStateOf(initialText) }
    if (ownText) { OwnTextFeedbackScreen(onBack = { ownText = false }, modifier = modifier, onOpenDrill = onOpenDrill); return }
    // "Korrigieren lassen" (12 Dec 2026): the written task text, corrected against the task; slips feed the Fehler-Drill.
    var correcting by rememberSaveable { mutableStateOf<String?>(null) }
    correcting?.let { draft ->
        // System Back returns to the draft, not out of Schreiben.
        androidx.activity.compose.BackHandler { correcting = null }
        val t = task
        OwnTextFeedbackScreen(
            onBack = { correcting = null }, modifier = modifier, initialText = draft, onOpenDrill = onOpenDrill,
            task = t?.let { com.example.OwnTextTask(it.formatDe, it.topicDe, it.situationDe, it.leitpunkteDe, it.register) },
            title = "Korrektur",
        )
        return
    }
    Box(modifier.fillMaxSize().testTag("schreiben_aufgaben")) {
      ImmersiveBackdrop(ac, decor = HeroDecor.Dots) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
            ImmersiveTopBar(stepLabel, step + 1, 3, { if (step == 0) onBack() else step -= 1 }, "schreiben", onInfo = { sheetKind = "info" }, infoTag = "schreiben_info_btn", accent = ac)
            Spacer(Modifier.height(18.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (step == 0 || task == null) {
                    com.example.ui.ds.SkillScene(com.example.ui.ds.SceneKind.Schreiben, ac, Modifier.fillMaxWidth().height(96.dp))
                    Text("Was schreibst du heute?", style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 38.sp), color = Color.White, modifier = Modifier.testTag("schreiben_title"))
                    Spacer(Modifier.height(8.dp))
                    Text("Wähle eine Textsorte.", style = body.copy(fontSize = 15.sp), color = Color.White.copy(alpha = 0.78f))
                    Spacer(Modifier.height(24.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf(
                            Triple("FORUMSBEITRAG", "Forumsbeitrag", Icons.Rounded.Forum),
                            Triple("LESERBRIEF", "Leserbrief", Icons.Rounded.Email),
                            // 12 Dec 2026: real source and model texts (Wikipedia, with revision and licence).
                            Triple("EROERTERUNG", "Erörterung", Icons.Rounded.Balance),
                            Triple("ZUSAMMENFASSUNG", "Zusammenfassung", Icons.Rounded.Summarize),
                            Triple("UEBUNG_BRIEF_FREI", "Freier Brief", Icons.Rounded.Edit),
                            Triple("", "Zufällig", Icons.Rounded.CheckCircle)
                        ).forEach { (k, label, icon) ->
                            FormatTile(label, icon, "schreiben_filter_${if (k.isEmpty()) "alle" else k}") {
                                format = k.ifEmpty { null }; index = 0
                                if (loaded.any { format == null || it.format == format }) step = 1
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    FormatTile("Eigenen Text prüfen", Icons.Rounded.Edit, "schreiben_own_text") { ownText = true }
                    onOpenDrill?.let { open ->
                        Spacer(Modifier.height(14.dp))
                        FormatTile("Fehler-Drill", Icons.Rounded.CheckCircle, "schreiben_drill_tile", open)
                    }
                    modeltexte?.takeIf { it.texts.isNotEmpty() }?.let {
                        Spacer(Modifier.height(14.dp))
                        FormatTile("Echte Modelltexte ansehen", Icons.Rounded.Email, "schreiben_modelltexte_tile") { sheetKind = "modeltexte" }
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
                        Text(task.topicDe, style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 38.sp), color = Color.White)
                        Spacer(Modifier.height(14.dp))
                        Text(task.situationDe, style = body.copy(fontSize = 15.sp, lineHeight = 22.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("schreiben_situation"))
                        task.sourceTextDe?.let { src ->
                            Spacer(Modifier.height(14.dp))
                            Fold("Ausgangstext lesen (echter Text)", "schreiben_source") {
                                Text(src, style = body.copy(fontSize = 15.sp, lineHeight = 23.sp), color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("schreiben_source_text"))
                                task.modelSourceDe?.let {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Quelle: ${it.replace("Einleitung", "Auszug")}", style = body.copy(fontSize = 12.sp, lineHeight = 17.sp), color = PaletteB.TextSecondary)
                                }
                            }
                        }
                        task.inputDe?.let {
                            Spacer(Modifier.height(12.dp))
                            Text("Beginne so: $it", style = body.copy(fontSize = 17.sp), color = ac.glow, modifier = Modifier.testTag("schreiben_input_sentence"))
                        }
                        Spacer(Modifier.height(22.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            task.leitpunkteDe.forEachIndexed { i, p -> PointRow(i + 1, p) }
                        }
                        redemittel?.get(task.format)?.takeIf { it.isNotEmpty() }?.let { phases ->
                            Spacer(Modifier.height(14.dp))
                            Fold("Redemittel für dieses Format", "schreiben_redemittel") {
                                phases.forEach { (phase, phrases) ->
                                    Text(phase.replaceFirstChar { c -> c.uppercase() }, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 13.sp), color = PaletteB.TextSecondary)
                                    phrases.forEach { Text("· $it", style = body.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("schreiben_redemittel_$phase")) }
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                        }
                        modeltexte?.let { bank ->
                            schreibenGenreForFormat(task.format)?.let { genre ->
                                bank.byGenre(genre).takeIf { it.isNotEmpty() }?.let { texts ->
                                    Spacer(Modifier.height(14.dp))
                                    Fold("Echte Modelltexte (mit Quellenangabe)", "schreiben_modelltexte") {
                                        SchreibenModelltexteList(texts)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(task.topicDe, style = daylightSerif(22.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 28.sp), color = Color.White, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                Text("mindestens ${task.minWords} Wörter", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("schreiben_count"))
                            }
                            ExamWordRing(words, task.minWords, target, "schreiben_ring", accent = ac, diameter = 84)
                        }
                        Spacer(Modifier.height(16.dp))
                        BasicTextField(
                            value = text, onValueChange = { text = it },
                            textStyle = body.copy(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp), cursorBrush = SolidColor(ac.glow),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF0B1020).copy(alpha = 0.74f)).padding(18.dp)
                                .semantics { contentDescription = "Dein Text zur Aufgabe" }
                                .testTag("schreiben_input"),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (text.isEmpty()) {
                                        Text("Schreibe hier deinen Text …", style = body.copy(fontSize = 17.sp, lineHeight = 26.sp), color = Color.White.copy(alpha = 0.55f), modifier = Modifier.testTag("schreiben_placeholder"))
                                    }
                                    innerTextField()
                                }
                            }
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
                    // The self-check is the finishing action while writing, so it is the one primary button.
                    ImmersiveButton("Kriterien ${task.criteria.count { it.key in ticked }}/${task.criteria.size}", { sheetKind = "crit" }, "schreiben_fold_criteria", Modifier.weight(1f), accent = ac)
                }
                val draftWords = com.example.OwnTextFeedback.wordCount(text)
                Spacer(Modifier.height(10.dp))
                ImmersiveButton(
                    if (draftWords < com.example.OwnTextFeedback.MIN_WORDS) "Korrigieren ab ${com.example.OwnTextFeedback.MIN_WORDS} Wörtern" else "Korrigieren lassen",
                    { correcting = text }, "schreiben_correct", primary = false, accent = ac,
                    enabled = draftWords >= com.example.OwnTextFeedback.MIN_WORDS,
                )
                if (task.modelAnswer != null) {
                    Spacer(Modifier.height(10.dp))
                    ImmersiveButton(if (task.modelReal) "Echtes Vorbild" else "Musterantwort", { sheetKind = "model" }, "schreiben_fold_model", primary = false, accent = ac)
                }
                if (pool.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    // Tertiary: skipping must never look like the way to finish, and a written draft is confirmed away.
                    AppButton(
                        "Nächste Aufgabe",
                        {
                            if (text.isNotBlank()) {
                                confirmNext = true
                            } else {
                                index = (index + 1) % pool.size; step = 1
                            }
                        },
                        style = AppButtonStyle.Tertiary, tag = "schreiben_next"
                    )
                }
            }
        }
            if (task != null) {
            ImmersiveSheet(sheetKind == "task", "Aufgabe", { sheetKind = "" }, "schreiben_sheet_task") {
                SheetLine(task.taskDe, "schreiben_task_text")
                task.leitpunkteDe.forEachIndexed { i, p -> SheetLine("${i + 1}. $p", "schreiben_task_point_$i") }
                task.sourceTextDe?.let { SheetLine("Ausgangstext:\n$it", "schreiben_task_source") }
            }
            task.modelAnswer?.let { model ->
                ImmersiveSheet(sheetKind == "model", if (task.modelReal) "Echtes Vorbild" else "Musterantwort", { sheetKind = "" }, "schreiben_sheet_model") {
                    SheetLine(if (task.modelReal) SchreibenTaskLoader.REAL_MODEL_LABEL_DE else SchreibenTaskLoader.MODEL_LABEL_DE, "schreiben_model_label")
                    task.modelNoteDe?.let { SheetLine(it, "schreiben_model_note") }
                    SheetLine(model, "schreiben_model_text")
                    task.modelSourceDe?.let { src -> SheetLine("Quelle: $src ${task.modelSourceUrl.orEmpty()}".trim(), "schreiben_model_source") }
                }
            }
            ImmersiveSheet(sheetKind == "crit", "Kriterien", { sheetKind = "" }, "schreiben_sheet_criteria") {
                task.criteria.forEach { c ->
                    val on = c.key in ticked
                    Row(
                        Modifier.fillMaxWidth().testTag("schreiben_crit_${c.key}")
                            .toggleable(value = on, role = Role.Checkbox, onValueChange = { checked ->
                                if (checked) {
                                    if (c.key !in ticked) ticked.add(c.key)
                                } else {
                                    ticked.remove(c.key)
                                }
                            })
                            .heightIn(min = 52.dp).padding(vertical = 6.dp),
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
        modeltexte?.let { bank ->
            ImmersiveSheet(sheetKind == "modeltexte", "Echte Modelltexte", { sheetKind = "" }, "schreiben_sheet_modelltexte") {
                SchreibenModelltexteAlle(bank)
            }
        }
        ImmersiveSheet(sheetKind == "info", "Wer hat die Aufgaben geschrieben?", { sheetKind = "" }, "schreiben_info") {
            SheetLine(task?.labelDe ?: SchreibenTaskLoader.LABEL_DE, "schreiben_info_line_0")
            SheetLine("Du prüfst dich selbst mit den Kriterien. Auf Wunsch korrigiert die KI deinen Text (modellgeschätzt, keine Note); jeder gefundene Fehler kommt in deinen Fehler-Drill. Dein Text selbst wird nicht gespeichert.", "schreiben_info_line_1")
        }
        if (confirmNext && step == 2 && pool.size > 1) {
            ImmersiveDialog(title = "Zur nächsten Aufgabe?", onDismiss = { confirmNext = false }, tag = "schreiben_next_dialog", accent = ac) {
                Column {
                    DialogText("Dein Text zu dieser Aufgabe wird nicht gespeichert und geht verloren.")
                    Spacer(Modifier.height(20.dp))
                    ImmersiveButton("Weiterschreiben", { confirmNext = false }, "schreiben_next_stay", accent = ac)
                    Spacer(Modifier.height(10.dp))
                    ImmersiveButton("Text verwerfen, weiter", { confirmNext = false; index = (index + 1) % pool.size; step = 1 }, "schreiben_next_discard", primary = false, accent = ac)
                }
            }
        }
      }
    }
}

@Composable
internal fun FormatTile(label: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
    val ac = SkillAccent.Schreiben
    Row(
        Modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .pressScale(onClick).heightIn(min = 76.dp).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = ac.glow, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = daylightSerif(22.sp), color = Color.White)
    }
}

@Composable
internal fun PointRow(n: Int, text: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.06f)).padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$n", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold), color = SkillAccent.Schreiben.glow, modifier = Modifier.width(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp), color = Color.White)
    }
}

/** Collapsible row: a title line that opens a short body. */
@Composable
internal fun Fold(title: String, tag: String, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(PaletteB.CardSurface).testTag(tag)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextPrimary, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = PaletteB.TextSecondary.copy(alpha = 0.7f))
        }
        if (open) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) { content() }
    }
}
