package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.C1AssessmentRubric
import com.example.domain.engine.ExamSimulationEngine
import com.example.domain.engine.ListeningReconstructionEngine
import com.example.domain.engine.WritingFeedbackEngine
import com.example.domain.engine.PillarReadiness
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.accentFor
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsMonoValue
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON Saver for the exam writing-feedback map (bug scan S-04 remainder,
 * 29 Nov 2026). `WritingFeedback` is not Parcelable, so the map survives
 * process death as one JSON string instead: without it a kill-and-restore
 * dropped the AI feedback and the Schreiben section reported 0 ("Kein Text
 * bewertet.") even though the essay drafts survived. A corrupt restore
 * restores as an empty map — the feedback is re-requestable from the draft.
 */
private val writingFeedbackSaver: Saver<MutableState<Map<String, WritingFeedbackEngine.WritingFeedback>>, String> =
    Saver(
        save = { state ->
            JSONObject().apply {
                state.value.forEach { (id, fb) ->
                    put(id, JSONObject().apply {
                        put("overallPercent", fb.overallPercent)
                        put("improvedVersion", fb.improvedVersion)
                        put("source", fb.source)
                        put("errorLabels", JSONArray(fb.errorLabels))
                        put("dimensions", JSONArray().apply {
                            fb.dimensions.forEach { d ->
                                put(JSONObject().apply {
                                    put("dimension", d.dimension)
                                    put("score", d.score)
                                    put("commentDe", d.commentDe)
                                })
                            }
                        })
                    })
                }
            }.toString()
        },
        restore = { json ->
            mutableStateOf(
                runCatching {
                    val root = JSONObject(json)
                    val out = mutableMapOf<String, WritingFeedbackEngine.WritingFeedback>()
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val id = keys.next()
                        val o = root.getJSONObject(id)
                        val dims = o.getJSONArray("dimensions")
                        out[id] = WritingFeedbackEngine.WritingFeedback(
                            dimensions = (0 until dims.length()).map { i ->
                                val d = dims.getJSONObject(i)
                                WritingFeedbackEngine.DimensionScore(
                                    dimension = d.getString("dimension"),
                                    score = d.getInt("score"),
                                    commentDe = d.getString("commentDe")
                                )
                            },
                            overallPercent = o.getInt("overallPercent"),
                            errorLabels = (0 until o.getJSONArray("errorLabels").length()).map { i ->
                                o.getJSONArray("errorLabels").getString(i)
                            },
                            improvedVersion = o.getString("improvedVersion"),
                            source = o.getString("source")
                        )
                    }
                    out.toMap()
                }.getOrNull() ?: emptyMap()
            )
        }
    )

/**
 * Exam simulation mode: one full timed Goethe-C1 mock (Lesen / Hören /
 * Schreiben / Sprechen) in the Annotated Reader idiom — the paper itself is
 * the page, serif long-form type, gold readiness cues, quiet chrome.
 */
@Composable
fun ExamSimulationScreen(
    assemblyInput: ExamSimulationEngine.AssemblyInput,
    pillarReadiness: List<PillarReadiness>,
    onRequestWritingFeedback: ((promptId: String, text: String, onFeedback: (WritingFeedbackEngine.WritingFeedback) -> Unit) -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val paper = remember(assemblyInput) {
        ExamSimulationEngine.assemble(assemblyInput)
    }

    var phase by rememberSaveable { mutableStateOf("intro") } // intro | running | report
    var sectionIndex by rememberSaveable { mutableStateOf(0) }
    var secondsLeft by rememberSaveable { mutableStateOf(paper.totalBudgetMinutes * 60) }
    var showReport by rememberSaveable { mutableStateOf(false) }

    // (Bug scan S-04, 29 Nov 2026.) Phase, section and clock already survived
    // process death via rememberSaveable, but every answer map was plain
    // remember — a kill-and-restore dropped the learner back into the same
    // section with the clock running and all answers empty, so handing in
    // reported ~0. The primitive maps are rememberSaveable now.
    var readingChoices by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    var gapAnswers by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var essayDrafts by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    // WritingFeedback is not Parcelable, so it survives through the JSON
    // Saver above — without it a kill-and-restore dropped the feedback and
    // the Schreiben section reported 0 even with the essay drafts intact.
    var writingFeedback by rememberSaveable(saver = writingFeedbackSaver) { mutableStateOf(mapOf<String, WritingFeedbackEngine.WritingFeedback>()) }
    var spokenTranscripts by rememberSaveable { mutableStateOf(mapOf<String, String>()) }

    // Section clock: pauses automatically when the paper is handed in.
    LaunchedEffect(phase, sectionIndex) {
        while (phase == "running" && secondsLeft > 0) {
            delay(1_000)
            secondsLeft -= 1
        }
        // (Bug scan S-03, 29 Nov 2026.) Nothing used to observe secondsLeft
        // reaching 0 — the clock sat at 00:00:00 and the "timed" mock ran
        // forever. Time expiring hands the paper in, like the manual button.
        if (phase == "running") {
            phase = "report"
            showReport = true
        }
    }

    val funnelDir = androidx.compose.ui.platform.LocalContext.current.filesDir.let { java.io.File(it, "diagnostics") }
    LaunchedEffect(phase) {
        when (phase) {
            "running" -> com.example.diagnostics.FunnelLog.log(funnelDir, com.example.diagnostics.FunnelLog.Events.EXAM_STARTED)
            "report" -> com.example.diagnostics.FunnelLog.log(funnelDir, com.example.diagnostics.FunnelLog.Events.EXAM_COMPLETED)
        }
    }

    when {
        phase == "intro" -> ExamIntro(
            paper = paper,
            onStart = { phase = "running" },
            onBack = onBack
        )

        phase == "running" && sectionIndex < paper.sections.size -> {
            val section = paper.sections[sectionIndex]
            ExamSectionRunner(
                paper = paper,
                sectionIndex = sectionIndex,
                section = section,
                secondsLeftInExam = secondsLeft,
                readingChoices = readingChoices,
                onReadingChoice = { id, choice ->
                    readingChoices = readingChoices + (id to choice)
                },
                gapAnswers = gapAnswers,
                onGapAnswer = { id, text -> gapAnswers = gapAnswers + (id to text) },
                essayDrafts = essayDrafts,
                onEssayChange = { id, text -> essayDrafts = essayDrafts + (id to text) },
                writingFeedback = writingFeedback,
                onRequestWritingFeedback = onRequestWritingFeedback,
                onFeedbackReceived = { id, fb -> writingFeedback = writingFeedback + (id to fb) },
                spokenTranscripts = spokenTranscripts,
                onSpokenTranscript = { id, text -> spokenTranscripts = spokenTranscripts + (id to text) },
                onNextSection = {
                    sectionIndex += 1
                    if (sectionIndex >= paper.sections.size) {
                        phase = "report"
                        showReport = true
                    }
                },
                onHandInEarly = {
                    phase = "report"
                    showReport = true
                },
                onAbort = onBack
            )
        }

        else -> ExamReportScreen(
            paper = paper,
            answers = ExamSimulationEngine.ExamAnswers(
                readingChoices = readingChoices,
                gapAnswers = gapAnswers,
                essays = essayDrafts,
                writingFeedback = writingFeedback,
                spokenTranscripts = spokenTranscripts
            ),
            pillarReadiness = pillarReadiness,
            onBack = onBack
        )
    }
}

/** Lightweight UI wrapper so the screen does not import the AI layer directly. */
@Composable
private fun ExamIntro(
    paper: ExamSimulationEngine.ExamPaper,
    onStart: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalVibePalette.current
    DsScreen(modifier = Modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            Text("SONARE · PRÜFUNG", style = DsKickerStyle, color = palette.primaryAccent)
            Text(
                "Vier Teile.\nEin vollständiger Durchlauf.",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.textPrimary
            )
            Text(
                "Eine zeitlich geführte Goethe-C1-Modellprüfung. Du arbeitest dich durch alle vier Fertigkeiten und erhältst anschließend eine transparente Auswertung.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                paper.sections.forEachIndexed { index, section ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = DsSpace.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "0" + (index + 1),
                            style = DsKickerStyle,
                            color = palette.primaryAccent
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = DsSpace.md),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                section.kind.labelDe,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                "${section.taskCount} Aufgaben",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        DsMonoValue(
                            text = "${section.kind.budgetMinutes} MIN",
                            color = palette.textSecondary
                        )
                    }
                    if (index < paper.sections.lastIndex) {
                        HorizontalDivider(color = palette.borderStroke.copy(alpha = 0.75f))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "GESAMTDAUER",
                    modifier = Modifier.weight(1f),
                    style = DsKickerStyle,
                    color = palette.textSecondary
                )
                Text(
                    "${paper.totalBudgetMinutes} MINUTEN",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryAccent
                )
            }

            Text(
                "Die Auswertung ist eine Lernorientierung, kein offizielles Goethe-Zertifikat. Die Bewertung basiert auf den Aufgaben und Rubriken dieser App.",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = SpectralReadingFamily),
                color = palette.textSecondary
            )

            DsGlowButton(
                text = "Prüfung starten",
                onClick = onStart,
                mood = DsMood.PRIMARY,
                testTag = "exam_start"
            )
            DsGhostAction(text = "Zurück", onClick = onBack)
        }
    }
}

@Composable
private fun ExamSectionRunner(
    paper: ExamSimulationEngine.ExamPaper,
    sectionIndex: Int,
    section: ExamSimulationEngine.ExamSectionPlan,
    secondsLeftInExam: Int,
    // (Bug scan S-03, 29 Nov 2026.) sectionBudgetSeconds was computed and
    // passed but never read inside ExamSectionRunner — a dead parameter.
    // Deleted rather than enforced: the exam is timed by the total clock,
    // and a per-section limit was never shown or specified.
    readingChoices: Map<String, Int>,
    onReadingChoice: (String, Int) -> Unit,
    gapAnswers: Map<String, String>,
    onGapAnswer: (String, String) -> Unit,
    essayDrafts: Map<String, String>,
    onEssayChange: (String, String) -> Unit,
    writingFeedback: Map<String, WritingFeedbackEngine.WritingFeedback>,
    onRequestWritingFeedback: ((String, String, (WritingFeedbackEngine.WritingFeedback) -> Unit) -> Unit)?,
    onFeedbackReceived: (String, WritingFeedbackEngine.WritingFeedback) -> Unit,
    spokenTranscripts: Map<String, String>,
    onSpokenTranscript: (String, String) -> Unit,
    onNextSection: () -> Unit,
    onHandInEarly: () -> Unit,
    onAbort: () -> Unit
) {
    val palette = LocalVibePalette.current
    // N-A-13: the task cursor belongs to the SECTION, not to its kind. A paper
    // may hold two sections of the same kind (e.g. two writing blocks); keying
    // on kind.name carried the cursor from one into the other. The first task
    // id identifies the section and keeps restoring across process death.
    var taskIndex by rememberSaveable(section.tasks.firstOrNull()?.id ?: section.kind.name) {
        mutableStateOf(0)
    }
    // (Bug scan S-05, 29 Nov 2026.) The old fallback fell back to
    // section.tasks.first() on the same list — an empty task list crashed
    // composition with NoSuchElementException. A null task renders an empty
    // state; the nav row below still advances (taskIndex < size - 1 is false
    // for an empty list, so "Weiter" hands to the next section).
    val task = section.tasks.getOrNull(taskIndex) ?: section.tasks.firstOrNull()

    DsScreen(modifier = Modifier) {
        // Quiet exam chrome: section progress + honest exam clock.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TEIL ${sectionIndex + 1}/${paper.sections.size} · ${section.kind.labelDe.uppercase()}",
                style = DsKickerStyle,
                color = palette.accentFor(DsMood.PRIMARY),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            DsMonoValue(
                text = formatClock(secondsLeftInExam),
                color = if (secondsLeftInExam < 300) palette.accentFor(DsMood.DANGER) else palette.textSecondary,
                modifier = Modifier.testTag("exam_clock")
            )
        }

        if (task == null) {
            // S-05 empty state: no tasks in this section.
            Text(
                text = "Für diesen Abschnitt liegen keine Aufgaben vor.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        } else {
            when (task) {
            is ExamSimulationEngine.ExamTask.ReadingProbes -> ReadingProbesTask(
                task = task,
                choices = readingChoices,
                onChoice = onReadingChoice
            )

            is ExamSimulationEngine.ExamTask.ListeningGaps -> ListeningGapsTask(
                task = task,
                gapAnswers = gapAnswers,
                onGapAnswer = onGapAnswer
            )

            is ExamSimulationEngine.ExamTask.ListeningProbes -> ReadingProbesTask(
                task = ExamSimulationEngine.ExamTask.ReadingProbes(
                    id = task.id,
                    passageTitleDe = task.sourceTitleDe,
                    passageTextDe = null,
                    items = task.items
                ),
                choices = readingChoices,
                onChoice = onReadingChoice
            )

            is ExamSimulationEngine.ExamTask.WritingTask -> WritingExamTask(
                task = task,
                draft = essayDrafts[task.id].orEmpty(),
                onDraftChange = { onEssayChange(task.id, it) },
                feedback = writingFeedback[task.id],
                onRequestFeedback = onRequestWritingFeedback,
                onFeedback = { onFeedbackReceived(task.id, it) }
            )

            is ExamSimulationEngine.ExamTask.SpeakingTask -> SpeakingExamTask(
                task = task,
                transcript = spokenTranscripts[task.id].orEmpty(),
                onTranscript = { onSpokenTranscript(task.id, it) }
            )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (taskIndex > 0) {
                DsGhostAction(
                    text = "Zurück",
                    onClick = { taskIndex -= 1 },
                    modifier = Modifier.weight(1f)
                )
            }
            DsGlowButton(
                text = if (taskIndex < section.tasks.size - 1) "Weiter" else nextSectionLabel(paper, sectionIndex),
                onClick = {
                    if (taskIndex < section.tasks.size - 1) taskIndex += 1 else onNextSection()
                },
                mood = DsMood.GOLD,
                enabled = true,
                testTag = "exam_next",
                modifier = Modifier.weight(1.4f)
            )
        }
        DsGhostAction(text = "Prüfung abgeben", onClick = onHandInEarly)
    }
}

private fun nextSectionLabel(paper: ExamSimulationEngine.ExamPaper, sectionIndex: Int): String {
    val next = paper.sections.getOrNull(sectionIndex + 1)?.kind
    return if (next == null) "Prüfung abgeben" else "Weiter zu ${next.labelDe}"
}

private fun formatClock(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

@Composable
private fun ReadingProbesTask(
    task: ExamSimulationEngine.ExamTask.ReadingProbes,
    choices: Map<String, Int>,
    onChoice: (String, Int) -> Unit
) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
        if (task.passageTextDe != null) {
            DsCard {
                Text(
                    text = task.passageTitleDe,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                // The passage IS the page: serif long-form, generous leading.
                Text(
                    text = task.passageTextDe,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = SpectralReadingFamily,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.35f
                    ),
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("exam_passage")
                )
            }
        } else {
            Text(
                text = task.passageTitleDe,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
        }

        task.items.forEachIndexed { itemIndex, item ->
            DsCard {
                Text(
                    text = "Aufgabe ${itemIndex + 1}",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.PRIMARY)
                )
                Text(
                    text = item.promptDe,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = SpectralReadingFamily),
                    color = palette.textPrimary
                )
                item.options.forEachIndexed { optionIndex, option ->
                    val selected = choices[item.id] == optionIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                            .background(
                                if (selected) palette.accentFor(DsMood.PRIMARY).copy(alpha = 0.12f)
                                else palette.textPrimary.copy(alpha = 0.03f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) palette.accentFor(DsMood.PRIMARY).copy(alpha = 0.55f)
                                else palette.textSecondary.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp)
                            )
                            .clickable { onChoice(item.id, optionIndex) }
                            .padding(horizontal = 14.dp, vertical = DsSpace.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${'A' + optionIndex}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) palette.accentFor(DsMood.PRIMARY) else palette.textSecondary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListeningGapsTask(
    task: ExamSimulationEngine.ExamTask.ListeningGaps,
    gapAnswers: Map<String, String>,
    onGapAnswer: (String, String) -> Unit
) {
    val palette = LocalVibePalette.current
    val audio = com.example.audio.rememberHybridC1AudioController()
    val transcript = task.transcriptNoteDe.trim()
    var showTranscript by remember(task.id) { mutableStateOf(false) }

    // Hörbeispiel stoppen, sobald die Aufgabe verlassen wird.
    DisposableEffect(task.id) {
        onDispose { audio.stop() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
        DsCard {
            Text(
                text = task.sourceTitleDe,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = "Hören Sie den Beitrag (KI-generiertes Hörbeispiel) und setzen Sie die Lücken ein. Falls keine Stimme verfügbar ist, lesen Sie den Beitrag einmal laut mit — dann schreiben Sie die fehlenden Wörter aus dem Gedächtnis.",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = SpectralReadingFamily),
                color = palette.textSecondary
            )
            if (transcript.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    modifier = Modifier.padding(top = DsSpace.sm)
                ) {
                    DsGlowButton(
                        text = when {
                            audio.isLoading -> "Beitrag wird vorbereitet …"
                            audio.isPlaying -> "Stopp"
                            else -> "Beitrag abspielen"
                        },
                        onClick = { audio.speakMissionTranscript(transcript, task.id) },
                        enabled = !audio.isLoading || audio.isPlaying
                    )
                    DsGlowButton(
                        text = if (showTranscript) "Schriftbild ausblenden" else "Schriftbild zeigen",
                        onClick = { showTranscript = !showTranscript },
                        enabled = true
                    )
                }
                audio.errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accentFor(DsMood.DANGER)
                    )
                }
                if (showTranscript) {
                    Text(
                        text = transcript,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = SpectralReadingFamily),
                        color = palette.textSecondary,
                        modifier = Modifier.padding(top = DsSpace.sm)
                    )
                }
            }
        }
        task.gaps.forEach { gap ->
            DsCard {
                Text(
                    text = "Lücke ${gap.turnIndex + 1}",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.PRIMARY)
                )
                Text(
                    text = gap.maskedLine,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = SpectralReadingFamily),
                    color = palette.textPrimary
                )
                OutlinedTextField(
                    value = gapAnswers[ExamSimulationEngine.gapKey(task.id, gap.turnIndex)].orEmpty(),
                    onValueChange = { onGapAnswer(ExamSimulationEngine.gapKey(task.id, gap.turnIndex), it) },
                    label = { Text("Fehlende Wörter") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_gap_${gap.turnIndex}"),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
private fun WritingExamTask(
    task: ExamSimulationEngine.ExamTask.WritingTask,
    draft: String,
    onDraftChange: (String) -> Unit,
    feedback: WritingFeedbackEngine.WritingFeedback?,
    onRequestFeedback: ((String, String, (WritingFeedbackEngine.WritingFeedback) -> Unit) -> Unit)?,
    onFeedback: (WritingFeedbackEngine.WritingFeedback) -> Unit
) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
        DsCard {
            Text(
                text = "Schreiben · ${task.prompt.goethePart}",
                style = DsKickerStyle,
                color = palette.accentFor(DsMood.PRIMARY)
            )
            Text(
                text = task.prompt.topic,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = task.prompt.promptDe,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = SpectralReadingFamily),
                color = palette.textSecondary
            )
        }
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            label = { Text("Ihr Text (mindestens 220 Wörter empfohlen)") },
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .testTag("exam_essay"),
            supportingText = {
                val words = draft.split(Regex("\\s+")).count { it.isNotBlank() }
                Text("$words Wörter")
            }
        )
        if (onRequestFeedback != null) {
            DsGlowButton(
                text = if (feedback == null) "Bewerten lassen" else "Neu bewerten",
                onClick = {
                    onRequestFeedback(task.prompt.id, draft) { fb -> onFeedback(fb) }
                },
                mood = DsMood.SECONDARY,
                enabled = draft.split(Regex("\\s+")).count { it.isNotBlank() } >= 40,
                testTag = "exam_writing_evaluate"
            )
        }
        feedback?.let { fb ->
            DsCard {
                // §3.5 (29 Nov 2026, W6a, P6): the % is no longer the headline.
                // The rubric dimensions below ARE the split the data supports;
                // the total is a quiet orientation line, not a grade.
                Text(
                    text = "Bewertung nach Rubrik",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
                Text(
                    text = "Gesamt: ${fb.overallPercent} % — Orientierung, keine Note",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                fb.dimensions.forEach { dim ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = dim.dimension,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        DsMonoValue(text = "${dim.score}", color = palette.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeakingExamTask(
    task: ExamSimulationEngine.ExamTask.SpeakingTask,
    transcript: String,
    onTranscript: (String) -> Unit
) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.lg)) {
        DsCard {
            Text(
                text = "Sprechen · ${task.scenario.format}",
                style = DsKickerStyle,
                color = palette.accentFor(DsMood.PRIMARY)
            )
            Text(
                text = task.scenario.topic,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = task.scenario.promptDe,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = SpectralReadingFamily),
                color = palette.textSecondary
            )
        }
        DsCard {
            Text(
                text = "Ihr Beitrag (Transkript)",
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary
            )
            Text(
                text = "Sprechen Sie die Aufgabe laut durch und übertragen Sie anschließend Ihre Kernaussagen hier — die Bewertung misst Wortabdeckung und Wendungen, nicht die Klangfarbe.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            OutlinedTextField(
                value = transcript,
                onValueChange = onTranscript,
                label = { Text("Was Sie gesagt haben") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .testTag("exam_speaking_transcript")
            )
        }
    }
}

@Composable
private fun ExamReportScreen(
    paper: ExamSimulationEngine.ExamPaper,
    answers: ExamSimulationEngine.ExamAnswers,
    pillarReadiness: List<PillarReadiness>,
    onBack: () -> Unit
) {
    val palette = LocalVibePalette.current
    val report = remember(paper, answers) {
        ExamSimulationEngine.buildReport(paper, answers, pillarReadiness)
    }

    DsScreen(modifier = Modifier) {
        // §3.5 (29 Nov 2026, W6a, P6): the exam is a formal instrument, and
        // the report is one too. The total % is demoted from a displayMedium
        // headline on a gold-trimmed plate to a quiet line; the report leads
        // with the BAND (the formal verdict, in words) and splits by section
        // with the weakest dimension first — that is the concept-level
        // reading the data supports. The full four-concept split (§3.5
        // Sprechen) is NOT available here: ExamReport carries only
        // total/band/sections/recommendations, so Sprechen/Hören/Lesen have
        // no per-concept data and none is invented (open). The one place the
        // data DOES support a dimension split is Schreiben: the per-task
        // writing feedback in `answers` carries rubric dimensions, rendered
        // below under "Schreiben nach Rubrik".
        Text(
            text = "PRÜFUNGSBERICHT",
            style = DsKickerStyle,
            color = palette.textSecondary
        )
        Text(
            text = "Band ${report.band}",
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpectralReadingFamily),
            color = palette.textPrimary
        )
        Text(
            text = report.bandDescriptor,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpectralReadingFamily, fontStyle = FontStyle.Italic),
            color = palette.textSecondary
        )
        DsMonoValue(
            text = "Gesamt: ${report.totalScorePercent} % · Orientierung, keine Note",
            color = palette.textSecondary,
            modifier = Modifier.testTag("exam_total_score")
        )
        Text(
            text = report.disclaimerDe,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )

        DsSectionHeader(title = "Teilbewertungen")
        report.sectionResults.forEach { result ->
            DsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = result.kind.labelDe,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    DsMonoValue(
                        text = if (result.evaluated) "${result.scorePercent} %" else "—",
                        color = if (result.evaluated) palette.accentFor(DsMood.SUCCESS) else palette.textSecondary,
                        modifier = Modifier.testTag("exam_score_${result.kind.name.lowercase()}")
                    )
                }
                if (result.weakestDimension != null) {
                    Text(
                        text = "Schwachdimension: ${result.weakestDimension}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accentFor(DsMood.DANGER)
                    )
                }
                Text(
                    text = result.detailDe,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        if (answers.writingFeedback.isNotEmpty()) {
            DsSectionHeader(title = "Schreiben nach Rubrik")
            answers.writingFeedback.forEach { (_, fb) ->
                DsCard {
                    Text(
                        text = "Rubrikdimensionen",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Gesamt: ${fb.overallPercent} % — Orientierung, keine Note",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    fb.dimensions.forEach { dim ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = dim.dimension,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            DsMonoValue(text = "${dim.score}", color = palette.textPrimary)
                        }
                    }
                }
            }
        }

        if (report.recommendationsDe.isNotEmpty()) {
            DsSectionHeader(title = "Nächste Schritte")
            DsCard {
                report.recommendationsDe.forEach { rec ->
                    Text(
                        text = "· $rec",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = SpectralReadingFamily),
                        color = palette.textPrimary
                    )
                }
            }
        }

        DsGlowButton(text = "Zurück zum Coach", onClick = onBack, mood = DsMood.GOLD)
    }
}
