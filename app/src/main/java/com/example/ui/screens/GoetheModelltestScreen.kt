package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material3.Text
import android.media.MediaPlayer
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.GoetheMock
import com.example.data.curriculum.GoetheHoerenPassage
import com.example.data.curriculum.GoetheMockLoader
import com.example.data.curriculum.HoerenPassage
import com.example.data.curriculum.HoerenPassageLoader
import com.example.ui.components.ToolTile
import com.example.ui.components.ToolTileGrid
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.DsChip
import com.example.ui.ds.ExamInfoRow
import com.example.ui.ds.ExamOptionTile
import com.example.ui.ds.ExamHero
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.ExamTileState
import com.example.ui.ds.ExamTopBar
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modelltest nach Goethe-Aufbau (4 Dec 2026, Instinct; UNCOMPILED at app level until CI). Second
 * Modelltest format next to the old 4-part one. Real C1 layout: Lesen 3 Aufgaben, Schreiben 2,
 * Sprechen 2 (Hören: no file yet, said so on the hub). Lesen texts are human Wikipedia excerpts with
 * their credit line; the questions are written by Instinct and labelled as not human-checked.
 * Lesen and Schreiben 2 are scored here (exact spelling counts); Schreiben 1 and Sprechen show the
 * task only, no grading. Nothing is saved. PaletteB only, du-form UI, Sie only inside task wording.
 */
@Composable
fun GoetheModelltestScreen(
    onBack: () -> Unit,
    mocks: List<GoetheMock>? = null,
    passages: List<HoerenPassage>? = null,
    initialMockId: String? = null,
    initialSection: String? = null,
    initialSub: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(mocks ?: emptyList(), mocks) {
        if (mocks == null) value = withContext(Dispatchers.IO) { GoetheMockLoader.load(context) }
    }
    val loadedPassages by produceState(passages ?: emptyList(), passages) {
        if (passages == null) value = withContext(Dispatchers.IO) { HoerenPassageLoader.load(context) }
    }
    var mockId by remember { mutableStateOf(initialMockId) }
    var section by remember { mutableStateOf(initialSection) }
    val mock = mockId?.let { id -> loaded.firstOrNull { it.id == id } }
    val gAccent = when (section) { "lesen" -> SkillAccent.Lesen; "hoeren" -> SkillAccent.Hoeren; "sprechen" -> SkillAccent.Sprechen; else -> SkillAccent.Schreiben }
    Box(modifier.fillMaxSize().testTag("goethe_mock")) {
      com.example.ui.ds.ImmersiveBackdrop(gAccent, decor = com.example.ui.ds.HeroDecor.Dots) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            val label = when { mock == null -> "Modelltests"; section == null -> "Modelltest"; else -> section!!.replaceFirstChar { it.uppercase() } }
            com.example.ui.ds.ImmersiveTopBar(label, if (mock == null) 1 else if (section == null) 2 else 3, 3,
                { if (section != null) section = null else if (mock != null) mockId = null else onBack() }, "goethe", accent = gAccent)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 24.dp)) {
                when {
                    mock == null -> GList(loaded, { mockId = it }, onBack)
                    section == null -> GHub(mock, loadedPassages.isNotEmpty() || mock.hoerenNotes != null || mock.hoerenMc != null, { section = it }, { mockId = null })
                    else -> GSection(mock, section!!, loadedPassages, initialSub) { section = null }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
      }
    }
}

private val Body = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp)

private fun accentFor(tag: String): SkillAccent = when {
    tag.contains("lesen") -> SkillAccent.Lesen
    tag.contains("hoeren") -> SkillAccent.Hoeren
    tag.contains("sprechen") -> SkillAccent.Sprechen
    else -> SkillAccent.Schreiben
}

@Composable private fun GRow(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tag: String, onClick: () -> Unit) {
    val ac = accentFor(tag)
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(24.dp))
            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(ac.deep.copy(alpha = 0.55f), PaletteB.ElevatedSurface)))
            .clickable(onClick = onClick).heightIn(min = 88.dp).padding(horizontal = 18.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Box(Modifier.size(54.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(ac.deep, ac.bright))), contentAlignment = androidx.compose.ui.Alignment.Center) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(28.dp))
        }
        androidx.compose.foundation.layout.Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = daylightSerif(24.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = PaletteB.TextPrimary)
            Text(sub, style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.8f))
        }
    }
}
@Composable private fun GTitle(t: String, tag: String? = null) {
    Text(t, style = daylightSerif(34.sp), color = PaletteB.TextPrimary, modifier = if (tag != null) Modifier.testTag(tag) else Modifier)
    Spacer(Modifier.height(10.dp))
}
@Composable private fun GKicker(t: String) { Text(t, style = DaylightLabel, color = PaletteB.AccentVioletLight); Spacer(Modifier.height(8.dp)) }
@Composable private fun GBody(t: String, tag: String? = null, dim: Boolean = false) {
    Text(t, style = Body, color = if (dim) PaletteB.TextSecondary.copy(alpha = 0.75f) else PaletteB.TextSecondary,
        modifier = if (tag != null) Modifier.testTag(tag) else Modifier)
    Spacer(Modifier.height(10.dp))
}
@Composable private fun GPanel(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(com.example.ui.ds.Immersive.Glass).padding(18.dp)) { content() }
    Spacer(Modifier.height(12.dp))
}
@Composable private fun GCredit(attribution: String, authorship: String, tag: String) {
    ExamInfoRow("Quelle und Hinweise", listOfNotNull("Quelle des Textes: $attribution", authorship.takeIf { it.isNotBlank() }), "${tag}_info")
    Spacer(Modifier.height(20.dp))
}
@Composable private fun GInput(value: String, tag: String, minHeight: Int = 44, onChange: (String) -> Unit) {
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = minHeight <= 44,
        textStyle = Body.copy(color = androidx.compose.ui.graphics.Color.White, fontSize = 17.sp, lineHeight = 26.sp), cursorBrush = SolidColor(androidx.compose.ui.graphics.Color.White),
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight.dp).clip(RoundedCornerShape(20.dp))
            .background(com.example.ui.ds.Immersive.Glass).padding(16.dp).testTag(tag)
    )
    Spacer(Modifier.height(8.dp))
}
@Composable private fun GScore(text: String, tag: String) {
    Text(text, style = daylightSerif(22.sp), color = PaletteB.TextPrimary, modifier = Modifier.testTag(tag))
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun GList(mocks: List<GoetheMock>, onOpen: (String) -> Unit, onBack: () -> Unit) {
    ExamHero(SkillAccent.Schreiben, Icons.Rounded.Assignment, "Modelltest nach Goethe-Aufbau", "Wähle einen Modelltest.", HeroDecor.Dots, "goethe_list_hero", height = 240)
    Spacer(Modifier.height(16.dp))
    ExamInfoRow("So ist er aufgebaut", listOf("Wie im Goethe-Zertifikat C1: Lesen 3 Aufgaben, Schreiben 2, Sprechen 2.", "Die Lesetexte sind echte Wikipedia-Texte. Die Fragen schreibt Instinct, sie sind nicht von Menschen geprüft."), "goethe_list_info")
    Spacer(Modifier.height(18.dp))
    if (mocks.isEmpty()) {
        GBody("Gerade sind keine Modelltests geladen.", tag = "goethe_empty")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            mocks.forEachIndexed { i, m ->
                GRow("Modelltest ${i + 1}", if (m.schreiben1 != null) "Lesen, Hören, Schreiben, Sprechen" else "Nur Lesen", Icons.Rounded.Assignment, "goethe_tile_${m.id}") { onOpen(m.id) }
            }
        }
    }
}

@Composable
private fun GHub(mock: GoetheMock, hasHoeren: Boolean, onSection: (String) -> Unit, onBack: () -> Unit) {
    ExamHero(SkillAccent.Schreiben, Icons.Rounded.Assignment, "Modelltest", "Vier Fertigkeiten", HeroDecor.Dots, "goethe_title", height = 220)
    Spacer(Modifier.height(18.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (mock.lesen1 != null || mock.lesen2 != null || mock.lesen3 != null) GRow("Lesen", "3 Aufgaben", Icons.Rounded.Newspaper, "goethe_skill_lesen") { onSection("lesen") }
        if (hasHoeren) GRow("Hören", if (mock.hoerenNotes != null) "2 Aufgaben" else "Echte Aufnahmen", Icons.Rounded.Hearing, "goethe_skill_hoeren") { onSection("hoeren") }
        if (mock.schreiben1 != null || mock.schreiben2 != null) GRow("Schreiben", "2 Aufgaben", Icons.Rounded.EditNote, "goethe_skill_schreiben") { onSection("schreiben") }
        if (mock.sprechen1 != null || mock.sprechen2 != null) GRow("Sprechen", "2 Teile", Icons.Rounded.Mic, "goethe_skill_sprechen") { onSection("sprechen") }
    }
}

@Composable
private fun GSection(mock: GoetheMock, section: String, passages: List<HoerenPassage>, initialSub: String?, onBack: () -> Unit) {
    when (section) {
        "hoeren" -> if (mock.hoerenNotes != null || mock.hoerenMc != null) GHoerenMock(mock) else GHoeren(passages)
        "lesen" -> GLesen(mock)
        "schreiben" -> GSchreiben(mock, initialSub)
        else -> GSprechen(mock)
    }
}

@Composable
private fun GLesen(mock: GoetheMock) {
    GTitle("Lesen")
    mock.lesen1?.let { t ->
        val ans = remember(mock.id) { mutableStateMapOf<Int, String>() }
        var checked by remember(mock.id) { mutableStateOf(false) }
        GKicker("Aufgabe 1 · ${t.minutes} Min. · Lückentext")
        GBody(t.instructionDe)
        GPanel { Text(t.textDe, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_l1_text")) }
        t.items.forEach { it ->
            GBody("${it.n}. ${it.gapDe}")
            GInput(ans[it.n].orEmpty(), "goethe_l1_input_${it.n}") { v -> ans[it.n] = v; checked = false }
            if (checked && !GoetheMockLoader.isCorrect(ans[it.n].orEmpty(), listOf(it.answer))) {
                GBody("Lösung: ${it.answer}", tag = "goethe_l1_solution_${it.n}", dim = true)
            }
        }
        DsButton("Prüfen", { checked = true }, tone = DsButtonTone.Secondary, tag = "goethe_l1_check")
        if (checked) GScore("${t.items.count { GoetheMockLoader.isCorrect(ans[it.n].orEmpty(), listOf(it.answer)) }} von ${t.items.size} richtig", "goethe_l1_score")
        Spacer(Modifier.height(8.dp))
        GCredit(t.source.attributionDe, t.authorship, "goethe_l1")
    }
    mock.lesen2?.let { t -> GLesen2(mock.id, t) }
    mock.lesen3?.let { t ->
        val picked = remember(mock.id) { mutableStateMapOf<Int, String>() }
        var checked by remember(mock.id) { mutableStateOf(false) }
        GKicker("Aufgabe 3 · ${t.minutes} Min. · Lückentext mit Auswahl")
        GBody(t.instructionDe)
        GPanel { Text(t.textDe, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_l3_text")) }
        t.items.forEach { it -> GMc(it, picked, checked) { checked = false } }
        DsButton("Prüfen", { checked = true }, tone = DsButtonTone.Secondary, tag = "goethe_l3_check")
        if (checked) GScore("${t.items.count { picked[it.n] == it.answer }} von ${t.items.size} richtig", "goethe_l3_score")
        Spacer(Modifier.height(8.dp))
        GCredit(t.source.attributionDe, t.authorship, "goethe_l3")
    }
}

@Composable
private fun GMc(item: com.example.data.curriculum.GoetheMcItem, picked: MutableMap<Int, String>, checked: Boolean, onChanged: () -> Unit) {
    GBody("${item.n}. ${item.sentenceDe}")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item.options.forEach { (k, v) ->
            val st = when {
                checked && k == item.answer -> ExamTileState.Right
                checked && picked[item.n] == k -> ExamTileState.Wrong
                checked -> ExamTileState.Dim
                picked[item.n] == k -> ExamTileState.Selected
                else -> ExamTileState.Idle
            }
            ExamOptionTile(k, v, st, { picked[item.n] = k; onChanged() }, "goethe_l3_opt_${item.n}_$k")
        }
    }
    Spacer(Modifier.height(18.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GLesen2(mockId: String, t: com.example.data.curriculum.GoetheLesen2) {
    val sel = remember(mockId) { mutableStateMapOf<String, Boolean>() }
    var checked by remember(mockId) { mutableStateOf(false) }
    fun chosen(n: Int) = t.texts.keys.filter { sel["$n$it"] == true }.toSet()
    GKicker("Aufgabe 2 · ${t.minutes} Min. · Zuordnung")
    GBody(t.instructionDe)
    t.texts.forEach { (k, v) ->
        GPanel {
            Text("Text $k", style = DaylightLabel, color = PaletteB.AccentVioletLight)
            Spacer(Modifier.height(6.dp))
            Text(v, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_l2_text_$k"))
        }
    }
    t.items.forEach { it ->
        GBody("${it.n}. ${it.themeDe}")
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            t.texts.keys.forEach { k ->
                DsChip(text = k, selected = sel["${it.n}$k"] == true, onClick = { sel["${it.n}$k"] = sel["${it.n}$k"] != true; checked = false },
                    modifier = Modifier.heightIn(min = 48.dp), tag = "goethe_l2_opt_${it.n}_$k")
            }
        }
        if (checked && chosen(it.n) != it.answers) GBody("Lösung: ${it.answers.sorted().joinToString(", ")}", tag = "goethe_l2_solution_${it.n}", dim = true)
        Spacer(Modifier.height(10.dp))
    }
    DsButton("Prüfen", { checked = true }, tone = DsButtonTone.Secondary, tag = "goethe_l2_check")
    if (checked) GScore("${t.items.count { chosen(it.n) == it.answers }} von ${t.items.size} Themen richtig", "goethe_l2_score")
    if (t.noteDe.isNotBlank()) GBody(t.noteDe, dim = true)
    GCredit(t.source.attributionDe, t.authorship, "goethe_l2")
}

@Composable
private fun GSchreiben(mock: GoetheMock, initialSub: String? = null) {
    // sub: "" chooser, "t1_pick", "t1_brief", "t1_write", "t2"
    var sub by remember(mock.id) { mutableStateOf(initialSub ?: if (mock.schreiben1 == null) "t2" else "") }
    if (sub == "") {
        GTitle("Welche Aufgabe?")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            mock.schreiben1?.let { t -> GRow("Stellungnahme", "${t.minutes} Min. · mindestens ${t.minWords} Wörter", Icons.Rounded.EditNote, "goethe_s1_card") { sub = "t1_pick" } }
            mock.schreiben2?.let { t -> GRow("Brief mit Lücken", "${t.minutes} Min. · ${t.items.size} Lücken", Icons.Rounded.Assignment, "goethe_s2_card") { sub = "t2" } }
        }
        return
    }
    if (sub != "t2") mock.schreiben1?.let { t ->
        var topicId by remember(mock.id) { mutableStateOf(t.topics.firstOrNull()?.id) }
        var text by remember(mock.id) { mutableStateOf(if (initialSub == "t1_write") "Ich finde, dass dieses Thema wichtig ist, weil viele Menschen davon betroffen sind. " .repeat(4) else "") }
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val topic = t.topics.firstOrNull { it.id == topicId }
        when (sub) {
            "t1_pick" -> {
                GTitle("Wähle ein Thema")
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    t.topics.forEach { tp ->
                        GRow(tp.titleDe, "Stellungnahme", Icons.Rounded.EditNote, "goethe_s1_topic_${tp.id}") { topicId = tp.id; sub = "t1_brief" }
                    }
                }
                Spacer(Modifier.height(12.dp))
                DsButton("Andere Aufgabe", { sub = "" }, tone = DsButtonTone.Text, tag = "goethe_s1_back")
            }
            "t1_brief" -> topic?.let { tp ->
                GKicker("Aufgabe 1 · ${t.minutes} Min.")
                GTitle(tp.titleDe)
                Text(tp.contextDe, style = Body, color = PaletteB.TextSecondary.copy(alpha = 0.85f), modifier = Modifier.testTag("goethe_s1_context"))
                Spacer(Modifier.height(10.dp))
                Text(tp.taskDe, style = Body, color = PaletteB.TextPrimary)
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { tp.points.forEachIndexed { i, p -> com.example.ui.screens.PointRow(i + 1, p) } }
                Spacer(Modifier.height(20.dp))
                DsButton("Schreiben", { sub = "t1_write" }, tag = "goethe_s1_start")
                Spacer(Modifier.height(8.dp))
                DsButton("Anderes Thema", { sub = "t1_pick" }, tone = DsButtonTone.Text, tag = "goethe_s1_other")
            }
            else -> topic?.let { tp ->
                androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tp.titleDe, style = daylightSerif(24.sp), color = PaletteB.TextPrimary, maxLines = 2)
                        Text("mindestens ${t.minWords} Wörter", style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.testTag("goethe_s1_count"))
                    }
                    com.example.ui.ds.ExamWordRing(words, t.minWords, t.minWords + 50, "goethe_s1_ring")
                }
                Spacer(Modifier.height(14.dp))
                Fold("Aufgabe ansehen", "goethe_s1_fold_task") {
                    Text(tp.taskDe, style = Body, color = PaletteB.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    tp.points.forEachIndexed { i, p -> Text("${i + 1}. $p", style = Body, color = PaletteB.TextPrimary) }
                }
                Spacer(Modifier.height(12.dp))
                GInput(text, "goethe_s1_input", minHeight = 240) { text = it }
                if (t.checklist.isNotEmpty()) {
                    Fold("Checkliste für dich", "goethe_s1_fold_checklist") {
                        t.checklist.forEach { Text(it, style = Body, color = PaletteB.TextSecondary) }
                        Spacer(Modifier.height(6.dp))
                        Text(t.checklistNoteDe, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = PaletteB.TextSecondary.copy(alpha = 0.65f))
                    }
                    Spacer(Modifier.height(12.dp))
                }
                ExamInfoRow("Hinweis", listOf(t.authorship), "goethe_s1_info")
                Spacer(Modifier.height(12.dp))
                DsButton("Anderes Thema", { sub = "t1_pick" }, tone = DsButtonTone.Text, tag = "goethe_s1_other")
            }
        }
        return
    }
    mock.schreiben2?.let { t ->
        val ans = remember(mock.id) { mutableStateMapOf<Int, String>() }
        var checked by remember(mock.id) { mutableStateOf(false) }
        GKicker("Aufgabe 2 · ${t.minutes} Min. · Brief mit Lücken")
        GBody(t.instructionDe)
        GPanel { Text(t.letter1De, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_s2_letter1")) }
        GPanel { Text(t.letter2De, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_s2_letter2")) }
        if (t.exampleAnswer.isNotBlank()) GBody("Beispiel (0): ${t.exampleAnswer}", dim = true)
        t.items.forEach { it ->
            GBody("Lücke ${it.n}")
            GInput(ans[it.n].orEmpty(), "goethe_s2_input_${it.n}") { v -> ans[it.n] = v; checked = false }
            if (checked && !GoetheMockLoader.isCorrect(ans[it.n].orEmpty(), it.answers)) {
                GBody("Lösung: ${it.answers.joinToString(" / ")}", tag = "goethe_s2_solution_${it.n}", dim = true)
            }
        }
        DsButton("Prüfen", { checked = true }, tone = DsButtonTone.Secondary, tag = "goethe_s2_check")
        if (checked) GScore("${t.items.count { GoetheMockLoader.isCorrect(ans[it.n].orEmpty(), it.answers) }} von ${t.items.size} richtig", "goethe_s2_score")
        if (t.scoringNoteDe.isNotBlank()) GBody(t.scoringNoteDe, dim = true)
        GBody(t.authorship, tag = "goethe_s2_authorship", dim = true)
    }
}

@Composable
private fun GSprechen(mock: GoetheMock) {
    GTitle("Sprechen")
    mock.sprechen1?.let { t ->
        var cand by remember(mock.id) { mutableStateOf(t.prompts.firstOrNull()?.candidate) }
        GKicker("Teil 1 · ${t.formatDe}")
        GBody("Vorbereitung: ${t.prepMinutes} Min.", dim = true)
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            t.prompts.forEach { p ->
                DsChip(text = "Kandidat/-in ${p.candidate}", selected = p.candidate == cand, onClick = { cand = p.candidate },
                    modifier = Modifier.heightIn(min = 48.dp), tag = "goethe_sp1_cand_${p.candidate}")
            }
        }
        Spacer(Modifier.height(10.dp))
        t.prompts.firstOrNull { it.candidate == cand }?.let { p ->
            GPanel {
                Text(p.stimulusDe, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_sp1_stimulus"))
                Spacer(Modifier.height(8.dp))
                p.points.forEachIndexed { i, pt -> Text("${i + 1}. $pt", style = Body, color = PaletteB.TextSecondary) }
            }
        }
        GBody(t.authorship, tag = "goethe_sp1_authorship", dim = true)
    }
    mock.sprechen2?.let { t ->
        GKicker("Teil 2 · ${t.formatDe}")
        GPanel {
            Text(t.situationDe, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_sp2_situation"))
            Spacer(Modifier.height(8.dp))
            t.options.forEachIndexed { i, o -> Text("${i + 1}. $o", style = Body, color = PaletteB.TextSecondary) }
            Spacer(Modifier.height(8.dp))
            Text(t.instructionDe, style = Body, color = PaletteB.TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text("Sprich über: ${t.contentPoints.joinToString(", ")}", style = Body, color = PaletteB.TextSecondary)
        }
        GBody(t.authorship, tag = "goethe_sp2_authorship", dim = true)
    }
}

@Composable
private fun GHoeren(passages: List<HoerenPassage>) {
    val context = LocalContext.current
    var index by remember { mutableStateOf(0) }
    var showText by remember { mutableStateOf(false) }
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { player[0]?.release(); player[0] = null } }
    GTitle("Hören")
    val p = passages.getOrNull(index % passages.size.coerceAtLeast(1))
    if (p == null) { GBody("Noch keine Aufnahme verfügbar.", tag = "goethe_h_empty"); return }
    GBody("Aufnahme ${index % passages.size + 1} von ${passages.size} · etwa ${(p.durationSec / 60).let { "%.1f".format(it) }} Min. Eine echte Wikipedia-Aufnahme. Fragen dazu kommen noch.", tag = "goethe_h_info", dim = true)
    DsButton("Aufnahme anhören", {
        player[0]?.release()
        player[0] = runCatching {
            context.assets.openFd("${HoerenPassageLoader.AUDIO_DIR}/${p.audioFile}").use { fd ->
                MediaPlayer().apply { setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); prepare(); start() }
            }
        }.getOrNull()
    }, tone = DsButtonTone.Secondary, tag = "goethe_h_play")
    Spacer(Modifier.height(12.dp))
    DsButton(if (showText) "Text ausblenden" else "Text zeigen", { showText = !showText }, tone = DsButtonTone.Text, tag = "goethe_h_toggle")
    if (showText) GPanel { Text(p.transcriptDe, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_h_text")) }
    if (passages.size > 1) {
        DsButton("Nächste Aufnahme", { player[0]?.release(); player[0] = null; showText = false; index = (index + 1) % passages.size }, tone = DsButtonTone.Secondary, tag = "goethe_h_next")
    }
    Spacer(Modifier.height(12.dp))
    GCredit(p.attributionDe, "Audio nur per Skript geprüft, nicht gehört.", "goethe_h")
}

@Composable
private fun GPlayer(p: GoetheHoerenPassage, tag: String) {
    val context = LocalContext.current
    val player = remember(p.id) { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(p.id) { onDispose { player[0]?.release(); player[0] = null } }
    DsButton("Aufnahme anhören (${"%.1f".format(p.durationSec / 60)} Min.)", {
        player[0]?.release()
        player[0] = runCatching {
            context.assets.openFd("${HoerenPassageLoader.AUDIO_DIR}/${p.audioFile}").use { fd ->
                MediaPlayer().apply { setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); prepare(); start() }
            }
        }.getOrNull()
    }, tone = DsButtonTone.Secondary, tag = "${tag}_play")
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun GHoerenCredit(p: GoetheHoerenPassage, tag: String) {
    GCredit(p.attributionDe, "${p.audioCheckDe}. ${p.noteDe}".trim(), tag)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GHoerenMock(mock: GoetheMock) {
    GTitle("Hören")
    mock.hoerenNotes?.let { t ->
        val ans = remember(mock.id) { mutableStateMapOf<Int, String>() }
        var checked by remember(mock.id) { mutableStateOf(false) }
        var showText by remember(mock.id) { mutableStateOf(false) }
        GKicker("Aufgabe 1 · ${t.minutes} Min. · Notizen")
        GBody(t.instructionDe)
        GBody("Im Original hörst du den Text einmal. Hier kannst du die Aufnahme so oft anhören, wie du willst.", dim = true)
        GPlayer(t.passage, "goethe_h1")
        t.items.forEach { it ->
            GBody("${it.n}. ${it.promptDe}")
            GInput(ans[it.n].orEmpty(), "goethe_h1_input_${it.n}") { v -> ans[it.n] = v; checked = false }
            if (checked && !GoetheMockLoader.isCorrect(ans[it.n].orEmpty(), listOf(it.answer))) {
                GBody("Lösung: ${it.answer}", tag = "goethe_h1_solution_${it.n}", dim = true)
            }
        }
        DsButton("Prüfen", { checked = true }, tone = DsButtonTone.Secondary, tag = "goethe_h1_check")
        if (checked) GScore("${t.items.count { GoetheMockLoader.isCorrect(ans[it.n].orEmpty(), listOf(it.answer)) }} von ${t.items.size} richtig", "goethe_h1_score")
        if (checked) {
            DsButton(if (showText) "Text ausblenden" else "Text zeigen", { showText = !showText }, tone = DsButtonTone.Text, tag = "goethe_h1_toggle")
            if (showText) GPanel { Text(t.passage.transcriptDe, style = Body, color = PaletteB.TextPrimary, modifier = Modifier.testTag("goethe_h1_text")) }
        }
        GBody(t.deviationDe, dim = true)
        GHoerenCredit(t.passage, "goethe_h1")
        GBody(t.authorship, tag = "goethe_h1_authorship", dim = true)
    }
    mock.hoerenMc?.let { t ->
        val picked = remember(mock.id) { mutableStateMapOf<Int, String>() }
        var checked by remember(mock.id) { mutableStateOf(false) }
        GKicker("Aufgabe 2 · ${t.minutes} Min. · Multiple Choice")
        GBody(t.instructionDe)
        GBody("Im Original hörst du jeden Text zweimal. Hier kannst du ihn so oft anhören, wie du willst.", dim = true)
        t.passages.forEachIndexed { pi, p ->
            GKicker("Text ${pi + 1}: ${p.article}")
            GPlayer(p, "goethe_h2_$pi")
            t.items.filter { it.passageId == p.id }.forEach { it ->
                GBody("${it.n}. ${it.questionDe}")
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    it.options.forEach { (k, v) ->
                        DsChip(text = "$k) $v", selected = picked[it.n] == k, onClick = { picked[it.n] = k; checked = false },
                            modifier = Modifier.heightIn(min = 48.dp), tag = "goethe_h2_opt_${it.n}_$k")
                    }
                }
                if (checked && picked[it.n] != it.answer) GBody("Lösung: ${it.answer}) ${it.options[it.answer].orEmpty()}", tag = "goethe_h2_solution_${it.n}", dim = true)
                Spacer(Modifier.height(10.dp))
            }
            GHoerenCredit(p, "goethe_h2_$pi")
        }
        DsButton("Prüfen", { checked = true }, tone = DsButtonTone.Secondary, tag = "goethe_h2_check")
        if (checked) GScore("${t.items.count { picked[it.n] == it.answer }} von ${t.items.size} richtig", "goethe_h2_score")
        GBody(t.deviationDe, dim = true)
        GBody(t.authorship, tag = "goethe_h2_authorship", dim = true)
    }
}
