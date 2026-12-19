package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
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
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveSheet
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SheetLine
import com.example.ui.ds.pressScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.ExamWordRing
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A fixed writing desk from task choice to self-check. The draft is kept in this route, not graded or exported. */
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
    val tasksRead by produceState<List<SchreibenTask>?>(tasks, tasks) {
        value = tasks ?: withContext(Dispatchers.IO) { SchreibenTaskLoader.load(context) }
    }
    val loaded = tasksRead.orEmpty()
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
    var activeId by rememberSaveable { mutableStateOf<String?>(null) }
    var text by rememberSaveable { mutableStateOf(initialText) }
    val pool = loaded.filter { format == null || it.format == format }
    val task = activeId?.let { id -> loaded.firstOrNull { it.id == id } } ?: if (activeId == null) pool.firstOrNull() else null
    LaunchedEffect(step, task?.id) { if (step > 0 && activeId == null) activeId = task?.id }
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
    var confirmExit by remember { mutableStateOf(false) }
    var confirmNewId by remember { mutableStateOf<String?>(null) }
    var confirmNewFormat by remember { mutableStateOf<String?>(null) }
    val shelfScroll = rememberScrollState()
    val briefingScroll = rememberScrollState()
    val draftScroll = rememberScrollState()
    val compact = LocalDensity.current.fontScale > 1.20f
    val focus = LocalFocusManager.current
    val depth = rememberSonareCinematicChapter(when (step) { 0 -> .17f; 1 -> .46f; else -> .77f })
    fun select(next: SchreibenTask, filter: String?) {
        if (activeId != next.id) { text = ""; ticked.clear() }
        activeId = next.id; format = filter; step = 1
    }
    val upcoming = task?.let { current -> pool.indexOfFirst { it.id == current.id }.takeIf { it >= 0 && pool.size > 1 }
        ?.let { pool[(it + 1) % pool.size] } }
    fun back() {
        focus.clearFocus()
        if (step > 0) step--
        else if (text.isNotBlank()) confirmExit = true
        else onBack()
    }
    LaunchedEffect(activeId) {
        briefingScroll.scrollTo(0)
        draftScroll.scrollTo(0)
    }
    // "Eigenen Text prüfen" (8 Dec 2026): free writing on the learner's own text, opened from the first step.
    var ownText by rememberSaveable { mutableStateOf(false) }
    if (ownText) { OwnTextFeedbackScreen(onBack = { ownText = false }, modifier = modifier); return }
    BackHandler(onBack = ::back)
    Box(modifier.fillMaxSize().background(Immersive.Base).testTag("schreiben_aufgaben")) {
        val stageHeight = if (compact) 143.dp else 203.dp
        Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 65.dp, start = 12.dp, end = 12.dp)) {
            SonareCinematicBay(depth, stageHeight, if (compact) .47f else .76f,
                photoRes = com.example.uicomponents.R.drawable.topic_gesellschaft,
                surfaceTag = "schreiben_aufgaben_room_art", textLegibilityFade = .92f)
            WritingDeskPlanes(depth, Modifier.matchParentSize(), compact)
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
            ImmersiveTopBar(stepLabel, step + 1, 3, ::back, "schreiben", onInfo = { sheetKind = "info" }, infoTag = "schreiben_info_btn", accent = ac)
            Spacer(Modifier.height(18.dp))
            val draftTools: @Composable (SchreibenTask) -> Unit = { active ->
                val criteria = "Kriterien ${active.criteria.count { it.key in ticked }}/${active.criteria.size}"
                if (compact) {
                    ImmersiveButton(criteria, { focus.clearFocus(); sheetKind = "crit" }, "schreiben_fold_criteria", Modifier.fillMaxWidth(), accent = ac)
                    Spacer(Modifier.height(8.dp))
                    ImmersiveButton("Aufgabe", { focus.clearFocus(); sheetKind = "task" }, "schreiben_fold_task", Modifier.fillMaxWidth(), primary = false, accent = ac)
                } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ImmersiveButton("Aufgabe", { focus.clearFocus(); sheetKind = "task" }, "schreiben_fold_task", Modifier.weight(1f), primary = false, accent = ac)
                    ImmersiveButton(criteria, { focus.clearFocus(); sheetKind = "crit" }, "schreiben_fold_criteria", Modifier.weight(1f), accent = ac)
                }
                if (active.modelAnswer != null) {
                    Spacer(Modifier.height(8.dp))
                    ImmersiveButton("Musterantwort", { focus.clearFocus(); sheetKind = "model" }, "schreiben_fold_model", Modifier.fillMaxWidth(), primary = false, accent = ac)
                }
                if (upcoming != null) {
                    Spacer(Modifier.height(8.dp))
                    AppButton("Nächste Aufgabe", {
                        focus.clearFocus()
                        if (text.isNotBlank()) confirmNext = true else select(upcoming, format)
                    }, style = AppButtonStyle.Tertiary, tag = "schreiben_next")
                }
            }
            Column(Modifier.weight(1f).verticalScroll(when (step) { 0 -> shelfScroll; 1 -> briefingScroll; else -> draftScroll })
                .testTag("schreiben_content")) {
                if (step == 0 || task == null) {
                    Text("Was schreibst du heute?", style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 38.sp), color = Color.White, modifier = Modifier.testTag("schreiben_title").semantics { heading() })
                    Spacer(Modifier.height(8.dp))
                    Text("Wähle eine Textsorte.", style = body.copy(fontSize = 15.sp), color = Color.White.copy(alpha = 0.78f))
                    Spacer(Modifier.height(14.dp))
                    if (text.isNotBlank() && task != null) {
                        ImmersiveButton("Entwurf fortsetzen", { step = 2 }, "schreiben_resume", accent = ac)
                        Spacer(Modifier.height(10.dp))
                    }
                    FormatTile("Eigenen Text prüfen", Icons.Rounded.Edit, "schreiben_own_text") { ownText = true }
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(
                            Triple("FORUMSBEITRAG", "Forumsbeitrag", Icons.Rounded.Forum),
                            Triple("LESERBRIEF", "Leserbrief", Icons.Rounded.Email),
                            Triple("UEBUNG_BRIEF_FREI", "Freier Brief", Icons.Rounded.Edit),
                            Triple("", "Zufällig", Icons.Rounded.CheckCircle)
                        ).forEach { (k, label, icon) ->
                            val available = if (k.isEmpty()) loaded else loaded.filter { it.format == k }
                            FormatTile(label, icon, "schreiben_filter_${if (k.isEmpty()) "alle" else k}", enabled = available.isNotEmpty()) {
                                val next = if (k.isEmpty()) available.filter { it.id != task?.id }.ifEmpty { available }.randomOrNull() else available.firstOrNull()
                                if (next != null) {
                                    val target = k.ifEmpty { null }
                                    if (text.isNotBlank() && next.id != activeId) { confirmNewId = next.id; confirmNewFormat = target }
                                    else select(next, target)
                                }
                            }
                        }
                    }
                    modeltexte?.takeIf { it.texts.isNotEmpty() }?.let {
                        Spacer(Modifier.height(14.dp))
                        FormatTile("Echte Modelltexte ansehen", Icons.Rounded.Email, "schreiben_modelltexte_tile") { sheetKind = "modeltexte" }
                    }
                    if (loaded.isEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text(if (tasksRead == null) "Aufgaben werden geladen …" else "Die Aufgaben konnten nicht geladen werden.", style = body, color = Color.White.copy(alpha = 0.92f), modifier = Modifier.testTag("schreiben_empty"))
                    }
                } else androidx.compose.runtime.key(task.id) {
                    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                    val target = Regex("\\d+").findAll(task.targetWords).lastOrNull()?.value?.toIntOrNull() ?: task.minWords
                    if (step == 1) {
                        if (compact) Column(Modifier.testTag("schreiben_head"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassChip(task.formatDe); GlassChip(task.register)
                        } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("schreiben_head")) {
                            GlassChip(task.formatDe); GlassChip(task.register)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(task.topicDe, style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 38.sp), color = Color.White,
                            modifier = Modifier.semantics { heading() })
                        Spacer(Modifier.height(14.dp))
                        Text(task.situationDe, style = body.copy(fontSize = 15.sp, lineHeight = 22.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("schreiben_situation"))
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
                        val draftTitle: @Composable (Modifier) -> Unit = { titleModifier ->
                            Column(titleModifier) {
                                Text(task.topicDe, style = daylightSerif(22.sp, lineHeightEm = 1.20f), color = Color.White,
                                    modifier = Modifier.semantics { heading() })
                                Spacer(Modifier.height(4.dp))
                                Text("mindestens ${task.minWords} Wörter", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("schreiben_count"))
                            }
                        }
                        if (compact) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            draftTitle(Modifier.fillMaxWidth())
                            Text("$words Wörter", style = body, color = ac.glow, modifier = Modifier.testTag("schreiben_word_count_text"))
                        } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            draftTitle(Modifier.weight(1f))
                            ExamWordRing(words, task.minWords, target, "schreiben_ring", accent = ac, diameter = 84)
                        }
                        Spacer(Modifier.height(16.dp))
                        BasicTextField(
                            value = text, onValueChange = { text = it },
                            textStyle = body.copy(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp), cursorBrush = SolidColor(ac.glow),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.fillMaxWidth().heightIn(min = if (compact) 172.dp else 282.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF0B1020).copy(alpha = 0.74f)).padding(18.dp)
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
                        // At large font sizes, the IME and navigation must not leave a pinned
                        // stack of controls with no measured height for the editor.
                        if (compact) {
                            draftTools(task)
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
            if (step == 1 && task != null) {
                Spacer(Modifier.height(10.dp))
                ImmersiveButton("Schreiben", { step = 2 }, "schreiben_start", accent = ac, icon = Icons.Rounded.Edit)
            } else if (step == 2 && task != null && !compact) {
                Spacer(Modifier.height(10.dp))
                draftTools(task)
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
            SheetLine("Du prüfst dich selbst und erhältst keine Note. Der Entwurf bleibt in dieser Übung; als Datei wird er nicht gespeichert.", "schreiben_info_line_1")
        }
        val change = if (confirmNext) upcoming else confirmNewId?.let { id -> loaded.firstOrNull { it.id == id } }
        ImmersiveSheet(change != null || confirmExit, if (confirmExit) "Übung verlassen?" else "Aufgabe wechseln?", {
            confirmNext = false; confirmNewId = null; confirmExit = false
        }, "schreiben_next_dialog") {
            SheetLine(if (change == null) "Dein Entwurf wird beim Verlassen verworfen." else "Dein Entwurf wird verworfen. Danach öffnet sich: ${change.topicDe}.", "schreiben_discard_notice")
            ImmersiveButton("Entwurf behalten", { confirmNext = false; confirmNewId = null; confirmExit = false }, "schreiben_next_stay", accent = ac)
            Spacer(Modifier.height(8.dp))
            ImmersiveButton(if (confirmExit) "Entwurf verwerfen und verlassen" else "Entwurf verwerfen und wechseln", {
                val filter = if (confirmNext) format else confirmNewFormat
                confirmNext = false; confirmNewId = null
                if (confirmExit) { confirmExit = false; onBack() }
                else if (change != null) select(change, filter)
            }, "schreiben_next_discard", primary = false, accent = ac)
        }
    }
}

@Composable
internal fun FormatTile(label: String, icon: ImageVector, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    val ac = SkillAccent.Schreiben
    Row(
        Modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .then(if (enabled) Modifier.pressScale(onClick) else Modifier.clickable(enabled = false, onClick = {}))
            .heightIn(min = 68.dp).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = ac.glow, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = daylightSerif(22.sp, lineHeightEm = 1.16f), color = Color.White.copy(alpha = if (enabled) 1f else .53f))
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
    var open by rememberSaveable(tag) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(PaletteB.CardSurface).testTag(tag)) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }
            .semantics { stateDescription = if (open) "Geöffnet" else "Geschlossen" }
            .heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextPrimary, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = PaletteB.TextSecondary.copy(alpha = 0.7f))
        }
        if (open) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) { content() }
    }
}
