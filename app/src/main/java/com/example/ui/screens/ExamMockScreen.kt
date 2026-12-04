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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.ExamMock
import com.example.data.curriculum.ExamMockLoader
import com.example.data.curriculum.ExamSpeakingTask
import com.example.data.curriculum.ExamTask
import com.example.data.curriculum.ExamTaskResult
import com.example.data.curriculum.ExamWritingTask
import com.example.ui.components.ToolTile
import com.example.ui.components.ToolTileGrid
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Modelltest (4 Dec 2026, Instinct; UNCOMPILED until CI). Four fixed tests in the Goethe C1 layout:
 * Lesen, Hören, Schreiben, Sprechen. One switch, "Prüfungsmodus" (default off). Off: replay Hören as
 * often as you like, no clock. On: real rules (Hören einmal or zweimal, the clock runs, time up checks
 * the open part). Lesen and Hören reuse the Prüfungstraining player. Schreiben and Sprechen show the
 * task, then a model answer; no automatic grading. Nothing is saved. PaletteB only, du-form UI, Sie only
 * inside exam task instructions. Texts are machine-written, pending human German review.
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

    Box(modifier.fillMaxSize().background(PaletteB.BgBase).testTag("exam_mock")) {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp)) {
            when {
                mock == null -> MockList(loaded, results, examMode, { examMode = it }, { mockId = it }, onBack)
                section == null -> MockHub(mock, results, examMode, { examMode = it }, { section = it }, { mockId = null })
                else -> MockSection(
                    mock = mock, section = section!!, results = results, examMode = examMode, secondsLeft = secondsLeft,
                    openPartId = openPartId, onOpenPart = { openPartId = it }, onSpeak = onSpeak,
                    onBack = { openPartId = null; section = null }
                )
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

@Composable
private fun ExamModeSwitch(examMode: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PaletteB.CardSurface).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Prüfungsmodus", style = daylightSerif(19.sp), color = PaletteB.TextPrimary)
            Text(
                if (examMode) "An: Hören einmal oder zweimal, die Zeit läuft." else "Aus: beliebig oft hören, ohne Zeitdruck.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f),
                modifier = Modifier.testTag("mock_mode_label")
            )
        }
        Switch(
            checked = examMode, onCheckedChange = onChange, modifier = Modifier.testTag("mock_exam_mode"),
            colors = SwitchDefaults.colors(
                checkedThumbColor = PaletteB.TextPrimary, checkedTrackColor = PaletteB.PrimaryFill,
                uncheckedThumbColor = PaletteB.TextSecondary, uncheckedTrackColor = PaletteB.ElevatedSurface,
                uncheckedBorderColor = PaletteB.BorderStroke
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

@Composable
private fun MockList(
    mocks: List<ExamMock>, results: Map<String, ExamTaskResult>, examMode: Boolean,
    onExamMode: (Boolean) -> Unit, onOpen: (String) -> Unit, onBack: () -> Unit
) {
    Text("Modelltest", style = daylightSerif(30.sp), color = PaletteB.TextPrimary)
    Spacer(Modifier.height(6.dp))
    Text(
        "Vier Tests im Format von Goethe C1. Eigene Texte, keine Original-Prüfung, kürzer als in der echten Prüfung.",
        style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 20.sp), color = PaletteB.TextSecondary.copy(alpha = 0.75f)
    )
    Spacer(Modifier.height(18.dp))
    ExamModeSwitch(examMode, onExamMode)
    Spacer(Modifier.height(18.dp))
    if (mocks.isEmpty()) {
        Text("Gerade sind keine Modelltests geladen.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.testTag("mock_empty"))
    } else {
        val byTag = mocks.associateBy { "mock_tile_${it.id}" }
        ToolTileGrid(
            tiles = mocks.map { m ->
                val parts = listOfNotNull(scoreText(results, m.lesen)?.let { "Lesen" }, scoreText(results, m.hoeren)?.let { "Hören" })
                ToolTile("mock_tile_${m.id}", m.titleDe, Icons.Rounded.Assignment, if (parts.isEmpty()) null else parts.joinToString(" · ") + " gemacht")
            },
            onClick = { t -> byTag[t.tag]?.let { onOpen(it.id) } }
        )
    }
    Spacer(Modifier.height(18.dp))
    DsButton("Zurück", onBack, tone = DsButtonTone.Text, tag = "mock_back")
}

@Composable
private fun MockHub(
    mock: ExamMock, results: Map<String, ExamTaskResult>, examMode: Boolean,
    onExamMode: (Boolean) -> Unit, onSection: (String) -> Unit, onBack: () -> Unit
) {
    Text(mock.titleDe, style = daylightSerif(30.sp), color = PaletteB.TextPrimary, modifier = Modifier.testTag("mock_title"))
    Spacer(Modifier.height(18.dp))
    ExamModeSwitch(examMode, onExamMode)
    Spacer(Modifier.height(18.dp))
    ToolTileGrid(
        tiles = listOf(
            ToolTile("mock_skill_lesen", "Lesen", Icons.Rounded.Newspaper, scoreText(results, mock.lesen) ?: "${mock.lesenItemCount} Aufgaben"),
            ToolTile("mock_skill_hoeren", "Hören", Icons.Rounded.Hearing, scoreText(results, mock.hoeren) ?: "${mock.hoerenItemCount} Aufgaben"),
            ToolTile("mock_skill_schreiben", "Schreiben", Icons.Rounded.EditNote, "${mock.schreiben.size} Texte"),
            ToolTile("mock_skill_sprechen", "Sprechen", Icons.Rounded.Mic, "${mock.sprechen.size} Teile"),
        ),
        onClick = { onSection(it.tag.removePrefix("mock_skill_")) }
    )
    Spacer(Modifier.height(18.dp))
    DsButton("Zu den Modelltests", onBack, tone = DsButtonTone.Text, tag = "mock_hub_back")
}

@Composable
private fun ClockChip(secondsLeft: Int?) {
    if (secondsLeft == null) return
    Text(
        if (secondsLeft > 0) "Noch ${clockText(secondsLeft)}" else "Die Zeit ist um.",
        style = DaylightLabel, color = PaletteB.AccentVioletLight, modifier = Modifier.testTag("mock_timer")
    )
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun MockSection(
    mock: ExamMock, section: String, results: MutableMap<String, ExamTaskResult>, examMode: Boolean, secondsLeft: Int?,
    openPartId: String?, onOpenPart: (String?) -> Unit, onSpeak: ((String, String) -> Unit)?, onBack: () -> Unit
) {
    val tasks = if (section == "lesen") mock.lesen else mock.hoeren
    when (section) {
        "lesen", "hoeren" -> {
            val open = openPartId?.let { id -> tasks.firstOrNull { it.id == id } }
            ClockChip(secondsLeft)
            if (open == null) {
                Text(if (section == "lesen") "Lesen" else "Hören", style = daylightSerif(30.sp), color = PaletteB.TextPrimary)
                Spacer(Modifier.height(16.dp))
                val byTag = tasks.associateBy { "mock_part_${it.id}" }
                ToolTileGrid(
                    tiles = tasks.map { t ->
                        val label = if (section == "hoeren" && t.teil == 3) t.titleDe.removePrefix("Teil 3: ") .let { "Teil 3, $it" } else "Teil ${t.teil}"
                        ToolTile(
                            "mock_part_${t.id}", label,
                            if (section == "lesen") Icons.Rounded.Newspaper else Icons.Rounded.Hearing,
                            results[t.id]?.let { "${it.correctCount} von ${it.total} richtig" } ?: "${t.questions.size} Aufgaben"
                        )
                    },
                    onClick = { tile -> byTag[tile.tag]?.let { onOpenPart(it.id) } }
                )
                scoreText(results, tasks)?.let {
                    Spacer(Modifier.height(16.dp))
                    Text(it, style = daylightSerif(22.sp), color = PaletteB.TextPrimary, modifier = Modifier.testTag("mock_skill_score"))
                }
                Spacer(Modifier.height(18.dp))
                DsButton("Zurück", onBack, tone = DsButtonTone.Text, tag = "mock_section_back")
            } else {
                ExamTaskPlayer(
                    task = open, onSpeak = onSpeak, onClose = { onOpenPart(null) },
                    maxPlays = if (examMode && open.skill == com.example.data.curriculum.ExamTaskSkill.HOEREN) open.maxPlays else null,
                    forceCheck = examMode && secondsLeft == 0,
                    allowRetry = !examMode, closeLabel = "Zur Übersicht",
                    onChecked = { results[open.id] = it }
                )
            }
        }
        "schreiben" -> {
            ClockChip(secondsLeft)
            WritingSection(mock.schreiben, onBack)
        }
        else -> SpeakingSection(mock.sprechen, examMode, onBack)
    }
}

@Composable
private fun WritingSection(tasks: List<ExamWritingTask>, onBack: () -> Unit) {
    Text("Schreiben", style = daylightSerif(30.sp), color = PaletteB.TextPrimary)
    Spacer(Modifier.height(16.dp))
    tasks.forEach { t ->
        var text by remember(t.teil) { mutableStateOf("") }
        var showModel by remember(t.teil) { mutableStateOf(false) }
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        Text("Teil ${t.teil} · ${t.typeDe}", style = DaylightLabel, color = PaletteB.AccentVioletLight)
        Spacer(Modifier.height(8.dp))
        Text(t.taskDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp), color = PaletteB.TextSecondary, modifier = Modifier.testTag("mock_write_task_${t.teil}"))
        Spacer(Modifier.height(12.dp))
        BasicTextField(
            value = text, onValueChange = { text = it },
            textStyle = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 22.sp, color = PaletteB.TextPrimary),
            cursorBrush = SolidColor(PaletteB.AccentVioletLight),
            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)).background(PaletteB.CardSurface).padding(14.dp)
                .testTag("mock_write_input_${t.teil}")
        )
        Spacer(Modifier.height(6.dp))
        Text("$words von etwa ${t.words} Wörtern · ${t.minutes} Min.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.testTag("mock_write_count_${t.teil}"))
        Spacer(Modifier.height(10.dp))
        if (!showModel) {
            DsButton("Mustertext zeigen", { showModel = true }, tone = DsButtonTone.Secondary, tag = "mock_write_model_${t.teil}")
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PaletteB.ElevatedSurface).padding(16.dp).testTag("mock_write_model_text_${t.teil}")) {
                Text("Mustertext", style = DaylightLabel, color = PaletteB.AccentVioletLight)
                Spacer(Modifier.height(6.dp))
                Text(t.modelDe ?: "Für diese Aufgabe gibt es noch keinen Mustertext.", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp), color = PaletteB.TextSecondary)
                Spacer(Modifier.height(10.dp))
                Text("Darauf achtest du: ${t.criteriaDe}", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 20.sp), color = PaletteB.TextSecondary.copy(alpha = 0.8f))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    DsButton("Zurück", onBack, tone = DsButtonTone.Text, tag = "mock_section_back")
}

@Composable
private fun SpeakingSection(tasks: List<ExamSpeakingTask>, examMode: Boolean, onBack: () -> Unit) {
    Text("Sprechen", style = daylightSerif(30.sp), color = PaletteB.TextPrimary)
    Spacer(Modifier.height(16.dp))
    tasks.forEach { t ->
        var showModel by remember(t.teil) { mutableStateOf(false) }
        Text("Teil ${t.teil} · ${t.typeDe}", style = DaylightLabel, color = PaletteB.AccentVioletLight)
        Spacer(Modifier.height(8.dp))
        Text(t.taskDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp), color = PaletteB.TextSecondary, modifier = Modifier.testTag("mock_speak_task_${t.teil}"))
        Spacer(Modifier.height(8.dp))
        Text(
            buildString {
                append("${t.minutes} Min.")
                if (examMode && t.prepMinutes != null) append(" · ${t.prepMinutes} Min. Vorbereitung")
            },
            style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f)
        )
        if (t.noteDe.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(t.noteDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 20.sp), color = PaletteB.TextSecondary.copy(alpha = 0.75f))
        }
        Spacer(Modifier.height(10.dp))
        if (!showModel) {
            DsButton("Musterskizze zeigen", { showModel = true }, tone = DsButtonTone.Secondary, tag = "mock_speak_model_${t.teil}")
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PaletteB.ElevatedSurface).padding(16.dp).testTag("mock_speak_model_text_${t.teil}")) {
                Text("Musterskizze", style = DaylightLabel, color = PaletteB.AccentVioletLight)
                Spacer(Modifier.height(6.dp))
                Text(t.modelDe ?: "Für diesen Teil gibt es noch keine Musterskizze.", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp), color = PaletteB.TextSecondary)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    DsButton("Zurück", onBack, tone = DsButtonTone.Text, tag = "mock_section_back")
}
