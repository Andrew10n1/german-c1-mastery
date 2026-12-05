package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.ExamMock
import com.example.data.curriculum.ExamMockLoader
import com.example.data.curriculum.ExamSpeakingTask
import com.example.data.curriculum.ExamTask
import com.example.data.curriculum.ExamTaskResult
import com.example.data.curriculum.ExamTaskSkill
import com.example.data.curriculum.ExamWritingTask
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SceneKind
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SkillScene
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.pressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Modelltest, rebuilt on the Immersive system (4 Dec 2026, Instinct, redesign worker 1;
 * UNCOMPILED until CI). Signature scene: the target. List, hub and sections sit on the Pruefung
 * backdrop; inside a skill section the backdrop takes that skill's accent (like the Goethe
 * Modelltest). Four fixed tests in the Goethe C1 layout: Lesen, Hören, Schreiben, Sprechen. One
 * switch, "Prüfungsmodus" (default off). Off: replay Hören as often as you like, no clock. On:
 * real rules (Hören einmal or zweimal, the clock runs, time up checks the open part). Lesen and
 * Hören reuse the Prüfungstraining player. Schreiben and Sprechen show the task, then a model
 * answer; no automatic grading. Nothing is saved. Du-form UI, Sie only inside exam task
 * instructions. Texts are machine-written, pending human German review. All test tags and texts
 * are kept.
 */
@Composable
fun ExamMockScreen(
    onBack: () -> Unit,
    onSpeak: ((transcript: String, taskId: String) -> Unit)? = null,
    mocks: List<ExamMock>? = null,
    initialMockId: String? = null,
    initialSection: String? = null,
    initialExamMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(mocks ?: emptyList(), mocks) {
        if (mocks == null) value = withContext(Dispatchers.IO) { ExamMockLoader.load(context) }
    }
    var examMode by remember { mutableStateOf(initialExamMode) }
    var mockId by remember { mutableStateOf(initialMockId) }
    var section by remember { mutableStateOf(initialSection) }
    var openPartId by remember { mutableStateOf<String?>(null) }
    val results = remember { mutableStateMapOf<String, ExamTaskResult>() }
    val remaining = remember { mutableStateMapOf<String, Int>() }
    val mock = mockId?.let { id -> loaded.firstOrNull { it.id == id } }

    // The clock: one budget per mock and skill, ticking only while that skill is open in Prüfungsmodus.
    val clockKey = if (examMode && mock != null && section != null) "${mock.id}:$section" else null
    LaunchedEffect(clockKey) {
        val key = clockKey ?: return@LaunchedEffect
        if (remaining[key] == null) remaining[key] = budgetSeconds(mock!!, section!!)
        while ((remaining[key] ?: 0) > 0) {
            delay(1000)
            remaining[key] = (remaining[key] ?: 0) - 1
        }
    }
    val secondsLeft = clockKey?.let { remaining[it] ?: budgetSeconds(mock!!, section!!) }

    val ac = when (section) {
        "lesen" -> SkillAccent.Lesen
        "hoeren" -> SkillAccent.Hoeren
        "sprechen" -> SkillAccent.Sprechen
        "schreiben" -> SkillAccent.Schreiben
        else -> SkillAccent.Pruefung
    }
    val label = when {
        mock == null -> "Modelltest"
        section == null -> "Modelltest"
        else -> section!!.replaceFirstChar { it.uppercase() }
    }

    Box(modifier.fillMaxSize().testTag("exam_mock")) {
        ImmersiveBackdrop(ac, decor = HeroDecor.Pages) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                ImmersiveTopBar(
                    label = label,
                    current = if (mock == null) 1 else if (section == null) 2 else 3,
                    total = 3,
                    onBack = {
                        when {
                            openPartId != null -> openPartId = null
                            section != null -> section = null
                            mock != null -> mockId = null
                            else -> onBack()
                        }
                    },
                    tag = "mock",
                    accent = ac
                )
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp)) {
                    when {
                        mock == null -> MockList(loaded, results, examMode, { examMode = it }, { mockId = it })
                        section == null -> MockHub(mock, results, examMode, { examMode = it }, { section = it })
                        else -> MockSection(
                            mock = mock, section = section!!, results = results, examMode = examMode, secondsLeft = secondsLeft,
                            openPartId = openPartId, onOpenPart = { openPartId = it }, onSpeak = onSpeak,
                            onBack = { openPartId = null; section = null }, ac = ac
                        )
                    }
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
    }
}

private fun budgetSeconds(mock: ExamMock, section: String): Int = when (section) {
    "lesen" -> ExamMockLoader.LESEN_MINUTES * 60
    "hoeren" -> ExamMockLoader.HOEREN_MINUTES * 60
    "schreiben" -> mock.schreiben.sumOf { it.minutes } * 60
    else -> (mock.sprechen.firstOrNull()?.prepMinutes ?: 20) * 60
}

private fun clockText(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

private val MockBody = androidx.compose.ui.text.TextStyle(
    fontFamily = com.example.ui.ds.InterDaylightFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 22.sp
)

@Composable
private fun ExamModeSwitch(examMode: Boolean, onChange: (Boolean) -> Unit, ac: SkillAccent) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Immersive.Glass).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Prüfungsmodus", style = daylightSerif(20.sp).copy(fontWeight = FontWeight.Bold), color = Color.White)
            Spacer(Modifier.height(2.dp))
            Text(
                if (examMode) "An: Hören einmal oder zweimal, die Zeit läuft." else "Aus: beliebig oft hören, ohne Zeitdruck.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp),
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.testTag("mock_mode_label")
            )
        }
        Switch(
            checked = examMode, onCheckedChange = onChange, modifier = Modifier.testTag("mock_exam_mode"),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = ac.bright,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f), uncheckedTrackColor = Immersive.Glass,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

private fun scoreText(results: Map<String, ExamTaskResult>, tasks: List<ExamTask>): String? {
    val done = tasks.mapNotNull { results[it.id] }
    if (done.isEmpty()) return null
    val total = tasks.sumOf { it.questions.size }
    return "${done.sumOf { it.correctCount }} von $total richtig"
}

/** Big glass row: icon disc in the accent hue, serif title, quiet subtitle. */
@Composable
private fun MockRow(title: String, sub: String, icon: ImageVector, tag: String, accent: SkillAccent, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.07f))))
            .pressScale(onClick).heightIn(min = 88.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(listOf(accent.deep, accent.bright))), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = daylightSerif(24.sp).copy(fontWeight = FontWeight.Bold), color = Color.White)
            Spacer(Modifier.height(2.dp))
            Text(sub, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun MockList(
    mocks: List<ExamMock>, results: Map<String, ExamTaskResult>, examMode: Boolean,
    onExamMode: (Boolean) -> Unit, onOpen: (String) -> Unit
) {
    val ac = SkillAccent.Pruefung
    SkillScene(SceneKind.Pruefung, ac, Modifier.fillMaxWidth().height(150.dp))
    Spacer(Modifier.height(10.dp))
    Text("Modelltest", style = daylightSerif(40.sp).copy(fontWeight = FontWeight.Black, lineHeight = 42.sp), color = Color.White)
    Spacer(Modifier.height(8.dp))
    Text(
        "Vier Tests im Format von Goethe C1. Eigene Texte, keine Original-Prüfung, kürzer als in der echten Prüfung.",
        style = MockBody, color = Color.White.copy(alpha = 0.8f)
    )
    Spacer(Modifier.height(18.dp))
    ExamModeSwitch(examMode, onExamMode, ac)
    Spacer(Modifier.height(18.dp))
    if (mocks.isEmpty()) {
        Text("Gerade sind keine Modelltests geladen.", style = MockBody, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("mock_empty"))
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            mocks.forEach { m ->
                val parts = listOfNotNull(scoreText(results, m.lesen)?.let { "Lesen" }, scoreText(results, m.hoeren)?.let { "Hören" })
                MockRow(m.titleDe, if (parts.isEmpty()) "Lesen, Hören, Schreiben, Sprechen" else parts.joinToString(" · ") + " gemacht",
                    Icons.Rounded.Assignment, "mock_tile_${m.id}", ac) { onOpen(m.id) }
            }
        }
    }
}

@Composable
private fun MockHub(
    mock: ExamMock, results: Map<String, ExamTaskResult>, examMode: Boolean,
    onExamMode: (Boolean) -> Unit, onSection: (String) -> Unit
) {
    Text(mock.titleDe, style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Black), color = Color.White, modifier = Modifier.testTag("mock_title"))
    Spacer(Modifier.height(18.dp))
    ExamModeSwitch(examMode, onExamMode, SkillAccent.Pruefung)
    Spacer(Modifier.height(18.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MockRow("Lesen", scoreText(results, mock.lesen) ?: "${mock.lesenItemCount} Aufgaben", Icons.Rounded.Newspaper, "mock_skill_lesen", SkillAccent.Lesen) { onSection("lesen") }
        MockRow("Hören", scoreText(results, mock.hoeren) ?: "${mock.hoerenItemCount} Aufgaben", Icons.Rounded.Hearing, "mock_skill_hoeren", SkillAccent.Hoeren) { onSection("hoeren") }
        MockRow("Schreiben", "${mock.schreiben.size} Texte", Icons.Rounded.EditNote, "mock_skill_schreiben", SkillAccent.Schreiben) { onSection("schreiben") }
        MockRow("Sprechen", "${mock.sprechen.size} Teile", Icons.Rounded.Mic, "mock_skill_sprechen", SkillAccent.Sprechen) { onSection("sprechen") }
    }
}

@Composable
private fun ClockChip(secondsLeft: Int?, ac: SkillAccent) {
    if (secondsLeft == null) return
    Text(
        if (secondsLeft > 0) "Noch ${clockText(secondsLeft)}" else "Die Zeit ist um.",
        style = DaylightLabel, color = if (secondsLeft > 0) ac.glow else Immersive.Bad,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp)).background(Immersive.Glass)
            .padding(horizontal = 14.dp, vertical = 8.dp).testTag("mock_timer")
    )
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun MockSection(
    mock: ExamMock, section: String, results: MutableMap<String, ExamTaskResult>, examMode: Boolean, secondsLeft: Int?,
    openPartId: String?, onOpenPart: (String?) -> Unit, onSpeak: ((String, String) -> Unit)?, onBack: () -> Unit, ac: SkillAccent
) {
    val tasks = if (section == "lesen") mock.lesen else mock.hoeren
    when (section) {
        "lesen", "hoeren" -> {
            val open = openPartId?.let { id -> tasks.firstOrNull { it.id == id } }
            ClockChip(secondsLeft, ac)
            if (open == null) {
                Text(if (section == "lesen") "Lesen" else "Hören", style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Black), color = Color.White)
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    tasks.forEach { t ->
                        val label = if (section == "hoeren" && t.teil == 3) t.titleDe.removePrefix("Teil 3: ").let { "Teil 3, $it" } else "Teil ${t.teil}"
                        MockRow(
                            label,
                            results[t.id]?.let { "${it.correctCount} von ${it.total} richtig" } ?: "${t.questions.size} Aufgaben",
                            if (section == "lesen") Icons.Rounded.Newspaper else Icons.Rounded.Hearing,
                            "mock_part_${t.id}", ac
                        ) { onOpenPart(t.id) }
                    }
                }
                scoreText(results, tasks)?.let {
                    Spacer(Modifier.height(16.dp))
                    Text(it, style = daylightSerif(24.sp).copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.testTag("mock_skill_score"))
                }
                Spacer(Modifier.height(18.dp))
                ImmersiveButton("Zurück", onBack, "mock_section_back", primary = false, accent = ac)
            } else {
                ExamTaskPlayer(
                    task = open, onSpeak = onSpeak, onClose = { onOpenPart(null) },
                    maxPlays = if (examMode && open.skill == ExamTaskSkill.HOEREN) open.maxPlays else null,
                    forceCheck = examMode && secondsLeft == 0,
                    allowRetry = !examMode, closeLabel = "Zur Übersicht",
                    onChecked = { results[open.id] = it }
                )
            }
        }
        "schreiben" -> {
            ClockChip(secondsLeft, ac)
            WritingSection(mock.schreiben, onBack, ac)
        }
        else -> {
            ClockChip(secondsLeft, ac)
            SpeakingSection(mock.sprechen, examMode, onBack, ac)
        }
    }
}

@Composable
private fun WritingSection(tasks: List<ExamWritingTask>, onBack: () -> Unit, ac: SkillAccent) {
    Text("Schreiben", style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Black), color = Color.White)
    Spacer(Modifier.height(16.dp))
    tasks.forEach { t ->
        var text by remember(t.teil) { mutableStateOf("") }
        var showModel by remember(t.teil) { mutableStateOf(false) }
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        Text("Teil ${t.teil} · ${t.typeDe}", style = DaylightLabel, color = ac.glow)
        Spacer(Modifier.height(8.dp))
        Text(t.taskDe, style = MockBody, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("mock_write_task_${t.teil}"))
        Spacer(Modifier.height(12.dp))
        BasicTextField(
            value = text, onValueChange = { text = it },
            textStyle = MockBody.copy(color = Color.White), cursorBrush = SolidColor(ac.glow),
            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(22.dp)).background(Immersive.Glass).padding(16.dp)
                .testTag("mock_write_input_${t.teil}")
        )
        Spacer(Modifier.height(6.dp))
        Text("$words von etwa ${t.words} Wörtern · ${t.minutes} Min.", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("mock_write_count_${t.teil}"))
        Spacer(Modifier.height(10.dp))
        if (!showModel) {
            ImmersiveButton("Mustertext zeigen", { showModel = true }, "mock_write_model_${t.teil}", primary = false, accent = ac)
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Immersive.Glass).padding(18.dp).testTag("mock_write_model_text_${t.teil}")) {
                Text("Mustertext", style = DaylightLabel, color = ac.glow)
                Spacer(Modifier.height(6.dp))
                Text(t.modelDe ?: "Für diese Aufgabe gibt es noch keinen Mustertext.", style = MockBody, color = Color.White.copy(alpha = 0.9f))
                Spacer(Modifier.height(10.dp))
                Text("Darauf achtest du: ${t.criteriaDe}", style = MockBody.copy(fontSize = 15.sp, lineHeight = 20.sp), color = Color.White.copy(alpha = 0.8f))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    ImmersiveButton("Zurück", onBack, "mock_section_back", primary = false, accent = ac)
}

@Composable
private fun SpeakingSection(tasks: List<ExamSpeakingTask>, examMode: Boolean, onBack: () -> Unit, ac: SkillAccent) {
    Text("Sprechen", style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Black), color = Color.White)
    Spacer(Modifier.height(16.dp))
    tasks.forEach { t ->
        var showModel by remember(t.teil) { mutableStateOf(false) }
        Text("Teil ${t.teil} · ${t.typeDe}", style = DaylightLabel, color = ac.glow)
        Spacer(Modifier.height(8.dp))
        Text(t.taskDe, style = MockBody, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("mock_speak_task_${t.teil}"))
        Spacer(Modifier.height(8.dp))
        Text(
            buildString {
                append("${t.minutes} Min.")
                if (examMode && t.prepMinutes != null) append(" · ${t.prepMinutes} Min. Vorbereitung")
            },
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f)
        )
        if (t.noteDe.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(t.noteDe, style = MockBody.copy(fontSize = 15.sp, lineHeight = 20.sp), color = Color.White.copy(alpha = 0.75f))
        }
        Spacer(Modifier.height(10.dp))
        if (!showModel) {
            ImmersiveButton("Musterskizze zeigen", { showModel = true }, "mock_speak_model_${t.teil}", primary = false, accent = ac)
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Immersive.Glass).padding(18.dp).testTag("mock_speak_model_text_${t.teil}")) {
                Text("Musterskizze", style = DaylightLabel, color = ac.glow)
                Spacer(Modifier.height(6.dp))
                Text(t.modelDe ?: "Für diesen Teil gibt es noch keine Musterskizze.", style = MockBody, color = Color.White.copy(alpha = 0.9f))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    ImmersiveButton("Zurück", onBack, "mock_section_back", primary = false, accent = ac)
}
