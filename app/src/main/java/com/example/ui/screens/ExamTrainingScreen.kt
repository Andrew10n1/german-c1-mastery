package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.ExamTask
import com.example.data.curriculum.ExamTaskBankLoader
import com.example.data.curriculum.ExamTaskFormat
import com.example.data.curriculum.ExamTaskScoring
import com.example.data.curriculum.ExamTaskResult
import com.example.data.curriculum.ExamTaskSkill
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif
import com.example.ui.components.ToolTile
import com.example.ui.components.ToolTileGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lesen and Hören Prüfungstraining (4 Dec 2026, Instinct): pick a task, answer it, check it, read
 * why each answer is right or wrong. Training simulation, not exam material (the banks say so).
 * Hören transcripts are spoken by [onSpeak] (the app's KI-Stimme); with no [onSpeak] the transcript
 * is shown after the check instead. Nothing is saved. PaletteB only, du-form, flat.
 */
@Composable
fun ExamTrainingScreen(
    onBack: () -> Unit,
    onSpeak: ((transcript: String, taskId: String) -> Unit)? = null,
    lesenTasks: List<ExamTask>? = null,
    hoerenTasks: List<ExamTask>? = null,
    initialSkill: ExamTaskSkill = ExamTaskSkill.LESEN,
    initialTaskId: String? = null,
    onOpenModelltest: (() -> Unit)? = null,
    onOpenModelltestGoethe: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lesen by produceState(lesenTasks ?: emptyList(), lesenTasks) {
        if (lesenTasks == null) value = withContext(Dispatchers.IO) { ExamTaskBankLoader.loadLesen(context) }
    }
    val hoeren by produceState(hoerenTasks ?: emptyList(), hoerenTasks) {
        if (hoerenTasks == null) value = withContext(Dispatchers.IO) { ExamTaskBankLoader.loadHoeren(context) }
    }
    var skill by remember { mutableStateOf(initialSkill) }
    var openId by remember { mutableStateOf(initialTaskId) }
    val tasks = if (skill == ExamTaskSkill.LESEN) lesen else hoeren
    val open = openId?.let { id -> (lesen + hoeren).firstOrNull { it.id == id } }

    Box(modifier.fillMaxSize().testTag("exam_training")) {
      com.example.ui.ds.ImmersiveBackdrop(com.example.ui.ds.SkillAccent.Lesen) {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp)) {
            if (open == null) {
                Text("Prüfungstraining", style = daylightSerif(44.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Black, lineHeight = 46.sp), color = androidx.compose.ui.graphics.Color.White)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Übungen im Format von Goethe C1. Eigens verfasste Texte, keine Original-Prüfung.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 20.sp), color = PaletteB.TextSecondary.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(20.dp))
                if (onOpenModelltest != null) {
                    ToolTileGrid(
                        tiles = listOf(ToolTile("exam_open_modelltest", "Modelltest", Icons.Rounded.Assignment, "Ganze Prüfung, 4 Fertigkeiten")),
                        onClick = { onOpenModelltest() },
                        columns = 1
                    )
                    Spacer(Modifier.height(20.dp))
                }
                if (onOpenModelltestGoethe != null) {
                    ToolTileGrid(
                        tiles = listOf(ToolTile("exam_open_modelltest_goethe", "Modelltest nach Goethe-Aufbau", Icons.Rounded.Assignment, "Lesen 3 Aufgaben, Schreiben 2, Sprechen 2")),
                        onClick = { onOpenModelltestGoethe() },
                        columns = 1
                    )
                    Spacer(Modifier.height(20.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkillChip("Lesen", skill == ExamTaskSkill.LESEN, "exam_skill_lesen") { skill = ExamTaskSkill.LESEN }
                    SkillChip("Hören", skill == ExamTaskSkill.HOEREN, "exam_skill_hoeren") { skill = ExamTaskSkill.HOEREN }
                }
                Spacer(Modifier.height(18.dp))
                if (tasks.isEmpty()) {
                    Text("Gerade sind keine Aufgaben geladen.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.testTag("exam_empty"))
                }
                tasks.sortedWith(compareBy({ it.teil }, { it.id })).forEach { t ->
                    TaskRow(t) { openId = t.id }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(14.dp))
                DsButton("Zurück", onBack, tone = DsButtonTone.Text, tag = "exam_back")
            } else {
                ExamTaskPlayer(open, onSpeak, onClose = { openId = null })
            }
        }
      }
    }
}

@Composable
private fun TaskRow(t: ExamTask, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(com.example.ui.ds.Immersive.Glass)
            .clickable(onClick = onClick).semantics { role = Role.Button }
            .padding(horizontal = 16.dp, vertical = 14.dp).testTag("exam_task_${t.id}")
    ) {
        Text(t.titleDe, style = daylightSerif(22.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = androidx.compose.ui.graphics.Color.White)
        Spacer(Modifier.height(4.dp))
        Text(
            "Teil ${t.teil} · ${ExamTaskScoring.formatLabelDe(t.format)} · ${t.questions.size} ${if (t.questions.size == 1) "Aufgabe" else "Aufgaben"}",
            style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun SkillChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(20.dp))
            .background(if (selected) androidx.compose.ui.graphics.Color.White else com.example.ui.ds.Immersive.Glass)
            .clickable(onClick = onClick).semantics { role = Role.Tab }
            .padding(horizontal = 18.dp, vertical = 10.dp).testTag(tag)
    ) {
        Text(label, style = DaylightLabel.copy(letterSpacing = 0.sp), color = if (selected) com.example.ui.ds.Immersive.Ink else androidx.compose.ui.graphics.Color.White)
    }
}

@Composable
internal fun ExamTaskPlayer(
    task: ExamTask,
    onSpeak: ((String, String) -> Unit)?,
    onClose: () -> Unit,
    /** Prüfungsmodus: the text may be played this often (null = as often as you like). */
    maxPlays: Int? = null,
    /** Prüfungsmodus: the time is up, so the task is checked now. */
    forceCheck: Boolean = false,
    allowRetry: Boolean = true,
    closeLabel: String = "Zur Liste",
    onChecked: ((ExamTaskResult) -> Unit)? = null
) {
    val answers = remember(task.id) { mutableStateMapOf<String, Int>() }
    var checked by remember(task.id) { mutableStateOf(false) }
    var plays by remember(task.id) { mutableStateOf(0) }
    LaunchedEffect(forceCheck) { if (forceCheck) checked = true }
    LaunchedEffect(checked) { if (checked) onChecked?.invoke(ExamTaskScoring.score(task, answers.toMap())) }
    val result = if (checked) ExamTaskScoring.score(task, answers.toMap()) else null

    val ac = if (task.skill == ExamTaskSkill.LESEN) com.example.ui.ds.SkillAccent.Lesen else com.example.ui.ds.SkillAccent.Hoeren
    Text("Teil ${task.teil} · ${ExamTaskScoring.formatLabelDe(task.format)}", style = DaylightLabel, color = ac.glow)
    Spacer(Modifier.height(8.dp))
    Text(task.titleDe, style = daylightSerif(28.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = PaletteB.TextPrimary, modifier = Modifier.testTag("exam_task_title"))
    Spacer(Modifier.height(10.dp))
    com.example.ui.ds.ExamInfoRow("Aufgabe", listOf(task.instructionDe), "exam_instruction_info", initiallyOpen = true)
    Spacer(Modifier.height(10.dp))
    Text("${answers.size} von ${task.questions.size} beantwortet", style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.testTag("exam_progress_label"))
    Spacer(Modifier.height(6.dp))
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(PaletteB.ElevatedSurface)) {
        Box(Modifier.fillMaxWidth(answers.size.toFloat() / task.questions.size.coerceAtLeast(1)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(ac.deep, ac.bright))))
    }
    Spacer(Modifier.height(20.dp))

    task.passageDe?.let {
        var passageOpen by remember(task.id) { mutableStateOf(true) }
        // The text folds away once you start answering, so the answer tiles come first.
        LaunchedEffect(answers.isNotEmpty()) { if (answers.isNotEmpty()) passageOpen = false }
        if (passageOpen) {
            com.example.ui.ds.ExamPassagePanel(it, ac)
        } else {
            DsButton("Text anzeigen", { passageOpen = true }, tone = DsButtonTone.Secondary, tag = "exam_passage_show")
        }
        Spacer(Modifier.height(24.dp))
    }
    task.transcriptDe?.let { script ->
        if (onSpeak != null && maxPlays != null) {
            DsButton(
                if (plays >= maxPlays) "Gehört" else "Anhören ($plays von $maxPlays)",
                { if (plays < maxPlays) { plays++; onSpeak(script, task.id) } },
                tone = DsButtonTone.Secondary, tag = "exam_play"
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Prüfungsmodus: Du hörst den Text ${if (maxPlays == 1) "einmal" else "zweimal"}.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = PaletteB.TextSecondary.copy(alpha = 0.6f),
                modifier = Modifier.testTag("exam_play_rule")
            )
        } else if (onSpeak != null) {
            DsButton("Anhören oder pausieren", { onSpeak(script, task.id) }, tone = DsButtonTone.Secondary, tag = "exam_play")
            Spacer(Modifier.height(6.dp))
            Text("KI-Stimme, braucht Internet. Du kannst den Text beliebig oft anhören.", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = PaletteB.TextSecondary.copy(alpha = 0.6f))
        } else if (!checked) {
            Text("Die Sprachausgabe ist gerade nicht verfügbar. Den Text siehst du nach dem Prüfen.", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp), color = PaletteB.TextSecondary.copy(alpha = 0.7f), modifier = Modifier.testTag("exam_no_tts"))
        }
        Spacer(Modifier.height(18.dp))
    }

    task.questions.forEachIndexed { qi, q ->
        val outcome = result?.outcomes?.getOrNull(qi)
        Text("${qi + 1}. ${q.stemDe}", style = daylightSerif(22.sp), color = PaletteB.TextPrimary)
        Spacer(Modifier.height(14.dp))
        q.options.forEachIndexed { oi, text ->
            val chosen = answers[q.id] == oi
            val isRight = checked && oi == q.correctIndex
            val isWrongPick = checked && chosen && oi != q.correctIndex
            val st = when {
                isRight -> com.example.ui.ds.ExamTileState.Right
                isWrongPick -> com.example.ui.ds.ExamTileState.Wrong
                checked -> com.example.ui.ds.ExamTileState.Dim
                chosen -> com.example.ui.ds.ExamTileState.Selected
                else -> com.example.ui.ds.ExamTileState.Idle
            }
            com.example.ui.ds.ExamOptionTile(('A' + oi).toString(), text, st, { if (!checked) answers[q.id] = oi }, "exam_q${qi}_o$oi", accent = ac)
            Spacer(Modifier.height(10.dp))
        }
        if (outcome != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                (if (outcome.correct) "Richtig. " else if (outcome.chosenIndex == null) "Nicht beantwortet. " else "Nicht ganz. ") + q.explanationDe,
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 20.sp),
                color = PaletteB.TextSecondary.copy(alpha = 0.9f), modifier = Modifier.testTag("exam_expl_$qi")
            )
        }
        Spacer(Modifier.height(18.dp))
    }

    if (result == null) {
        com.example.ui.ds.AccentButton("Prüfen", ac, { checked = true }, "exam_check")
        if (answers.size < task.questions.size) {
            Text("Noch ${task.questions.size - answers.size} offen. Unbeantwortete zählen als falsch.", style = DaylightLabel.copy(letterSpacing = 0.sp), color = PaletteB.TextSecondary.copy(alpha = 0.6f), modifier = Modifier.padding(top = 8.dp))
        }
    } else {
        // Flat result band: accent wash, big score, no nested card.
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(ac.bright.copy(alpha = 0.55f), ac.deep.copy(alpha = 0.25f))))
                .padding(horizontal = 20.dp, vertical = 22.dp).testTag("exam_result")
        ) {
            Text("${result.correctCount} von ${result.total} richtig", style = daylightSerif(32.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.testTag("exam_score"))
            Spacer(Modifier.height(6.dp))
            Text(
                if (result.allCorrect) "Alles richtig. Weiter so." else "Lies die Erklärungen und probier die Aufgabe noch einmal.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 17.sp, lineHeight = 24.sp), color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f)
            )
        }
        task.transcriptDe?.let {
            Spacer(Modifier.height(14.dp))
            Text("Text zum Nachlesen", style = DaylightLabel, color = PaletteB.AccentVioletLight)
            Spacer(Modifier.height(6.dp))
            Text(it, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp), color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(com.example.ui.ds.Immersive.Glass).padding(16.dp).testTag("exam_transcript"))
        }
        Spacer(Modifier.height(16.dp))
        if (allowRetry) {
            DsButton("Nochmal versuchen", { answers.clear(); checked = false; plays = 0 }, tone = DsButtonTone.Secondary, tag = "exam_retry")
            Spacer(Modifier.height(8.dp))
        }
        DsButton(closeLabel, onClose, tone = DsButtonTone.Text, tag = "exam_close")
    }
    task.attributionDe?.let {
        Spacer(Modifier.height(12.dp))
        Text("Quelle: $it", style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 16.sp), color = PaletteB.TextSecondary.copy(alpha = 0.55f), modifier = Modifier.testTag("exam_attribution"))
    }
    if (result == null) {
        Spacer(Modifier.height(8.dp))
        DsButton(closeLabel, onClose, tone = DsButtonTone.Text, tag = "exam_close")
    }
}
