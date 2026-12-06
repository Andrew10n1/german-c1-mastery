package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ExamSimulationEngine
import com.example.domain.engine.PillarReadiness
import com.example.domain.engine.WritingFeedbackEngine
import com.example.ui.ds.ConfettiLayer
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassState
import com.example.ui.ds.GlassTile
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.SceneKind
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SkillScene
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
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
 * Exam simulation, rebuilt on the Immersive system (4 Dec 2026, Instinct, redesign worker 1;
 * UNCOMPILED until CI): one full timed Goethe-C1 mock (Lesen / Hören / Schreiben / Sprechen) on the
 * Pruefung stage — signature scene is the target, sections are glass rows, the clock is a quiet
 * serif value, answers are glass tiles and inputs are glass fields. The old gold readiness cues and
 * ghost/outline actions are gone (Andrew: no gold/amber/ember/orange, no outline ghost buttons).
 * All engine glue, savers, clocks, test tags and texts are unchanged.
 */
@Composable
fun ExamSimulationScreen(
    assemblyInput: ExamSimulationEngine.AssemblyInput,
    pillarReadiness: List<PillarReadiness>,
    onRequestWritingFeedback: ((promptId: String, text: String, onFeedback: (WritingFeedbackEngine.WritingFeedback) -> Unit) -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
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

    // 5 Dec 2026 audit: the exam input is keyed on the personalisation profile, which
    // starts as the default and hydrates a moment later (and again after process death).
    // The paper could then be re-assembled in another order while the saved section index,
    // clock and answers were kept, so answers landed on the wrong tasks. When the paper
    // differs from the one the saved run was built on, start over from the intro.
    val paperSignature = remember(paper) { ExamSimulationEngine.paperSignature(paper) }
    var runSignature by rememberSaveable { mutableStateOf(paperSignature) }
    LaunchedEffect(paperSignature) {
        if (runSignature != paperSignature) {
            runSignature = paperSignature
            phase = "intro"
            sectionIndex = 0
            secondsLeft = paper.totalBudgetMinutes * 60
            showReport = false
            readingChoices = emptyMap()
            gapAnswers = emptyMap()
            essayDrafts = emptyMap()
            writingFeedback = emptyMap()
            spokenTranscripts = emptyMap()
        }
    }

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

    Box(modifier.fillMaxSize().testTag("exam_simulation")) {
        ImmersiveBackdrop(SkillAccent.Pruefung, decor = HeroDecor.Pages) {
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
    }
}

private val SimBody = androidx.compose.ui.text.TextStyle(
    fontFamily = com.example.ui.ds.InterDaylightFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp
)

/** Glass field on the dark stage; the white cursor matches the accent glow. */
@Composable
private fun SimInput(value: String, placeholder: String, tag: String, minHeight: Int, accent: SkillAccent, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = SimBody.copy(color = Color.White),
        cursorBrush = SolidColor(accent.glow),
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2).padding(16.dp).testTag(tag),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, style = SimBody, color = Color.White.copy(alpha = 0.65f))
                inner()
            }
        }
    )
}

/** Lightweight UI wrapper so the screen does not import the AI layer directly. */
@Composable
internal fun ExamIntro(
    paper: ExamSimulationEngine.ExamPaper,
    onStart: () -> Unit,
    onBack: () -> Unit
) {
    val ac = SkillAccent.Pruefung
    // Hub layout: the content scrolls, "Prüfung starten" is pinned in a bottom bar and never leaves the screen.
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp)) {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
        ImmersiveButton("Zurück", onBack, "exam_intro_back", primary = false, accent = ac)
        Spacer(Modifier.height(16.dp))
        Text("SONARE · PRÜFUNG", style = DaylightLabel, color = ac.glow)
        Spacer(Modifier.height(14.dp))
        SkillScene(SceneKind.Pruefung, ac, Modifier.fillMaxWidth().height(110.dp))
        Spacer(Modifier.height(10.dp))
        Text("Prüfung", style = daylightSerif(34.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 38.sp), color = Color.White)
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            paper.sections.forEachIndexed { index, section ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Glass).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("0" + (index + 1), style = DaylightLabel, color = ac.glow, modifier = Modifier.width(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(section.kind.labelDe, style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                        Text(
                            if (section.taskCount == 1) "1 Aufgabe" else "${section.taskCount} Aufgaben",
                            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    Text("${section.kind.budgetMinutes} MIN", style = DaylightLabel, color = Color.White.copy(alpha = 0.75f))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("GESAMTDAUER", modifier = Modifier.weight(1f), style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
            Text("${paper.totalBudgetMinutes} MINUTEN", style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Lernorientierung, kein offizielles Zertifikat.",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
            color = Color.White.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(16.dp))
        // 5 Dec 2026 audit: with no task pool the start button opened an empty report.
        if (paper.sections.isEmpty()) {
            Text(
                "Noch keine Prüfungsaufgaben verfügbar.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp),
                color = Color.White,
                modifier = Modifier.testTag("exam_empty")
            )
        }
    }
    if (paper.sections.isNotEmpty()) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 12.dp)) {
            ImmersiveButton("Prüfung starten", onStart, "exam_start", Modifier.fillMaxWidth(), accent = ac)
        }
    }
    }
}

@Composable
internal fun ExamSectionRunner(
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
    val ac = SkillAccent.Pruefung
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

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp)) {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "TEIL ${sectionIndex + 1}/${paper.sections.size} · ${section.kind.labelDe.uppercase()}",
                style = DaylightLabel,
                color = ac.glow,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatClock(secondsLeftInExam),
                style = daylightSerif(22.sp).copy(fontWeight = FontWeight.Bold),
                color = if (secondsLeftInExam < 300) Immersive.Bad else Color.White,
                modifier = Modifier.testTag("exam_clock")
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (i in 0 until 4) {
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.14f))) {
                    if (i <= sectionIndex) Box(Modifier.fillMaxWidth().fillMaxHeight().background(ac.glow))
                }
            }
        }
        Spacer(Modifier.height(20.dp))

        if (task == null) {
            // S-05 empty state: no tasks in this section.
            Text(
                text = "Für diesen Abschnitt liegen keine Aufgaben vor.",
                style = SimBody,
                color = Color.White.copy(alpha = 0.8f)
            )
        } else {
            when (task) {
            is ExamSimulationEngine.ExamTask.ReadingProbes -> ReadingProbesTask(
                task = task,
                choices = readingChoices,
                onChoice = onReadingChoice,
                ac = ac
            )

            is ExamSimulationEngine.ExamTask.ListeningGaps -> ListeningGapsTask(
                task = task,
                gapAnswers = gapAnswers,
                onGapAnswer = onGapAnswer,
                ac = ac
            )

            is ExamSimulationEngine.ExamTask.ListeningProbes -> ReadingProbesTask(
                task = ExamSimulationEngine.ExamTask.ReadingProbes(
                    id = task.id,
                    passageTitleDe = task.sourceTitleDe,
                    passageTextDe = null,
                    items = task.items.map { ExamSimulationEngine.ExamReadingItem.from(it) }
                ),
                choices = readingChoices,
                onChoice = onReadingChoice,
                ac = ac
            )

            is ExamSimulationEngine.ExamTask.ListeningNotes -> ListeningNotesTask(
                task = task,
                gapAnswers = gapAnswers,
                onGapAnswer = onGapAnswer,
                ac = ac
            )

            is ExamSimulationEngine.ExamTask.ListeningMc -> ListeningMcTask(
                task = task,
                choices = readingChoices,
                onChoice = onReadingChoice,
                ac = ac
            )

            is ExamSimulationEngine.ExamTask.WritingTask -> WritingExamTask(
                task = task,
                draft = essayDrafts[task.id].orEmpty(),
                onDraftChange = { onEssayChange(task.id, it) },
                feedback = writingFeedback[task.id],
                onRequestFeedback = onRequestWritingFeedback,
                onFeedback = { onFeedbackReceived(task.id, it) },
                ac = ac
            )

            is ExamSimulationEngine.ExamTask.SpeakingTask -> SpeakingExamTask(
                task = task,
                transcript = spokenTranscripts[task.id].orEmpty(),
                onTranscript = { onSpokenTranscript(task.id, it) },
                ac = ac
            )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (taskIndex > 0) {
                ImmersiveButton("Zurück", { taskIndex -= 1 }, "exam_prev", Modifier.weight(1f), primary = false, accent = ac)
            }
            ImmersiveButton(
                text = if (taskIndex < section.tasks.size - 1) "Weiter" else nextSectionLabel(paper, sectionIndex),
                onClick = { if (taskIndex < section.tasks.size - 1) taskIndex += 1 else onNextSection() },
                tag = "exam_next",
                modifier = Modifier.weight(1.4f),
                accent = ac
            )
        }
        // On the last task of the last section "exam_next" already reads "Prüfung abgeben": one button, not two.
        val onLastStep = taskIndex >= section.tasks.size - 1 && sectionIndex >= paper.sections.size - 1
        if (!onLastStep) {
            Spacer(Modifier.height(10.dp))
            ImmersiveButton("Prüfung abgeben", onHandInEarly, "exam_hand_in", primary = false, accent = ac)
        }
    }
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
    onChoice: (String, Int) -> Unit,
    ac: SkillAccent
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (task.passageTextDe != null) {
            com.example.ui.ds.ExamPassagePanel(task.passageTextDe.orEmpty(), ac, title = task.passageTitleDe)
        } else {
            Text(task.passageTitleDe, style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
        }

        task.items.forEachIndexed { itemIndex, item ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Aufgabe ${itemIndex + 1}", style = DaylightLabel, color = ac.glow)
                Text(item.promptDe, style = daylightReading(17.sp, 1.5f), color = Color.White)
                item.options.forEachIndexed { optionIndex, option ->
                    val selected = choices[item.id] == optionIndex
                    GlassTile(
                        "${'A' + optionIndex}", option,
                        if (selected) GlassState.Selected else GlassState.Idle,
                        ac, { onChoice(item.id, optionIndex) }, "exam_sim_opt_${item.id}_$optionIndex"
                    )
                }
            }
        }
    }
}

@Composable
private fun ListeningGapsTask(
    task: ExamSimulationEngine.ExamTask.ListeningGaps,
    gapAnswers: Map<String, String>,
    onGapAnswer: (String, String) -> Unit,
    ac: SkillAccent
) {
    val audio = com.example.audio.rememberHybridC1AudioController()
    val transcript = task.transcriptNoteDe.trim()
    var showTranscript by remember(task.id) { mutableStateOf(false) }

    // Hörbeispiel stoppen, sobald die Aufgabe verlassen wird.
    DisposableEffect(task.id) {
        onDispose { audio.stop() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(20.dp)) {
            Text(task.sourceTitleDe, style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Hören Sie den Beitrag an (KI-generiertes Hörbeispiel) und setzen Sie die Lücken ein. Falls keine Stimme verfügbar ist, lesen Sie den Beitrag einmal laut mit und schreiben Sie dann die fehlenden Wörter aus dem Gedächtnis.",
                style = daylightReading(17.sp, 1.5f),
                color = Color.White.copy(alpha = 0.85f)
            )
            if (transcript.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ImmersiveButton(
                        text = when {
                            audio.isLoading -> "Beitrag wird vorbereitet …"
                            audio.isPlaying -> "Stopp"
                            else -> "Beitrag abspielen"
                        },
                        onClick = { audio.speakMissionTranscript(transcript, task.id) },
                        tag = "exam_gap_play",
                        modifier = Modifier.weight(1f),
                        primary = false,
                        accent = ac,
                        enabled = !audio.isLoading || audio.isPlaying
                    )
                    ImmersiveButton(
                        text = if (showTranscript) "Schriftbild ausblenden" else "Schriftbild zeigen",
                        onClick = { showTranscript = !showTranscript },
                        tag = "exam_gap_transcript_toggle",
                        modifier = Modifier.weight(1f),
                        primary = false,
                        accent = ac
                    )
                }
                audio.errorMessage?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    Text(msg, style = SimBody, color = Immersive.Bad)
                }
                if (showTranscript) {
                    Spacer(Modifier.height(10.dp))
                    Text(transcript, style = daylightReading(17.sp, 1.5f), color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
        task.gaps.forEach { gap ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(20.dp)) {
                Text("Lücke ${gap.turnIndex + 1}", style = DaylightLabel, color = ac.glow)
                Spacer(Modifier.height(6.dp))
                Text(gap.maskedLine, style = daylightReading(17.sp, 1.5f), color = Color.White)
                Spacer(Modifier.height(10.dp))
                SimInput(
                    value = gapAnswers[ExamSimulationEngine.gapKey(task.id, gap.turnIndex)].orEmpty(),
                    placeholder = "Fehlende Wörter",
                    tag = "exam_gap_${gap.turnIndex}",
                    minHeight = 52,
                    accent = ac
                ) { onGapAnswer(ExamSimulationEngine.gapKey(task.id, gap.turnIndex), it) }
            }
        }
    }
}

/** One bundled recording with a play button; stops when the task is left. */
@Composable
private fun ExamHoerenPlayer(passage: ExamSimulationEngine.ExamHoerenPassage, tag: String, ac: SkillAccent) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember(passage.id) { arrayOfNulls<android.media.MediaPlayer>(1) }
    DisposableEffect(passage.id) { onDispose { player[0]?.release(); player[0] = null } }
    // Exam rule: the recording plays once. After the first start the button stays off.
    var played by rememberSaveable(passage.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Glass).padding(20.dp)) {
        Text(passage.titleDe, style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(
            "Sie hören die Aufnahme nur einmal. Starten Sie sie erst, wenn Sie bereit sind.",
            style = SimBody, color = Color.White.copy(alpha = 0.78f)
        )
        Spacer(Modifier.height(12.dp))
        ImmersiveButton(
            text = if (played) "Aufnahme gespielt" else "Aufnahme anhören (${"%.1f".format(passage.durationSec / 60)} Min.)",
            onClick = {
                if (!played) {
                    player[0]?.release()
                    val p = playAssetAudio(context, "hoeren_passages/${passage.audioFile}")
                    player[0] = p
                    if (p != null) {
                        played = true
                    }
                }
            },
            tag = tag,
            primary = false,
            accent = ac,
            enabled = !played
        )
        Spacer(Modifier.height(10.dp))
        val labelSmall = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 12.sp)
        Text(passage.attributionDe, style = labelSmall, color = Color.White.copy(alpha = 0.6f))
        if (passage.audioCheckDe.isNotBlank()) {
            Text(passage.audioCheckDe, style = labelSmall, color = Color.White.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun ListeningNotesTask(
    task: ExamSimulationEngine.ExamTask.ListeningNotes,
    gapAnswers: Map<String, String>,
    onGapAnswer: (String, String) -> Unit,
    ac: SkillAccent
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(task.instructionDe, style = daylightReading(17.sp, 1.5f), color = Color.White.copy(alpha = 0.85f))
        ExamHoerenPlayer(task.passage, "exam_hoeren_notes_play", ac)
        task.items.forEach { item ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(20.dp)) {
                Text("${item.n}. ${item.promptDe}", style = daylightReading(17.sp, 1.5f), color = Color.White)
                Spacer(Modifier.height(10.dp))
                val key = ExamSimulationEngine.gapKey(task.id, item.n)
                SimInput(
                    value = gapAnswers[key].orEmpty(),
                    placeholder = "Stichwort oder Zahl",
                    tag = "exam_hoeren_note_${item.n}",
                    minHeight = 52,
                    accent = ac
                ) { onGapAnswer(key, it) }
            }
        }
        Text(task.authorshipDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 12.sp), color = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
private fun ListeningMcTask(
    task: ExamSimulationEngine.ExamTask.ListeningMc,
    choices: Map<String, Int>,
    onChoice: (String, Int) -> Unit,
    ac: SkillAccent
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(task.instructionDe, style = daylightReading(17.sp, 1.5f), color = Color.White.copy(alpha = 0.85f))
        task.passages.forEachIndexed { pi, passage ->
            ExamHoerenPlayer(passage, "exam_hoeren_mc_play_$pi", ac)
            task.items.filter { it.passageId == passage.id }.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(item.questionDe, style = daylightReading(17.sp, 1.5f), color = Color.White)
                    item.options.forEachIndexed { optionIndex, option ->
                        GlassTile(
                            "${'A' + optionIndex}", option,
                            if (choices[item.id] == optionIndex) GlassState.Selected else GlassState.Idle,
                            ac, { onChoice(item.id, optionIndex) }, "exam_sim_opt_${item.id}_$optionIndex"
                        )
                    }
                }
            }
        }
        Text(task.authorshipDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 12.sp), color = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
private fun WritingExamTask(
    task: ExamSimulationEngine.ExamTask.WritingTask,
    draft: String,
    onDraftChange: (String) -> Unit,
    feedback: WritingFeedbackEngine.WritingFeedback?,
    onRequestFeedback: ((String, String, (WritingFeedbackEngine.WritingFeedback) -> Unit) -> Unit)?,
    onFeedback: (WritingFeedbackEngine.WritingFeedback) -> Unit,
    ac: SkillAccent
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(20.dp)) {
            Text("Schreiben · ${task.prompt.goethePart}", style = DaylightLabel, color = ac.glow)
            Spacer(Modifier.height(6.dp))
            Text(task.prompt.topic, style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(task.prompt.promptDe, style = daylightReading(17.sp, 1.5f), color = Color.White.copy(alpha = 0.85f))
        }
        val words = draft.split(Regex("\\s+")).count { it.isNotBlank() }
        SimInput(
            value = draft,
            placeholder = "Ihr Text (mindestens 220 Wörter empfohlen)",
            tag = "exam_essay",
            minHeight = 220,
            accent = ac,
            onChange = onDraftChange
        )
        Text("$words Wörter", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f))
        if (onRequestFeedback != null) {
            ImmersiveButton(
                text = if (feedback == null) "Bewerten lassen" else "Neu bewerten",
                onClick = { onRequestFeedback(task.prompt.id, draft) { fb -> onFeedback(fb) } },
                tag = "exam_writing_evaluate",
                accent = ac,
                enabled = words >= 40
            )
        }
        feedback?.let { fb ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(20.dp)) {
                // §3.5 (29 Nov 2026, W6a, P6): the % is no longer the headline.
                // The rubric dimensions below ARE the split the data supports;
                // the total is a quiet orientation line, not a grade.
                Text("Bewertung nach Rubrik", style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Gesamt: ${fb.overallPercent} % — Orientierung, keine Note",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(10.dp))
                fb.dimensions.forEach { dim ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(dim.dimension, style = SimBody, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                        Text("${dim.score}", style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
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
    onTranscript: (String) -> Unit,
    ac: SkillAccent
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(20.dp)) {
            Text("Sprechen · ${task.scenario.format}", style = DaylightLabel, color = ac.glow)
            Spacer(Modifier.height(6.dp))
            Text(task.scenario.topic, style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(task.scenario.promptDe, style = daylightReading(17.sp, 1.5f), color = Color.White.copy(alpha = 0.85f))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(20.dp)) {
            Text("Ihr Beitrag (Transkript)", style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(
                "Sprechen Sie laut, notieren Sie dann Ihre Kernaussagen. Bewertet werden Wortabdeckung und Wendungen.",
                style = daylightReading(17.sp, 1.5f),
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(10.dp))
            SimInput(
                value = transcript,
                placeholder = "Was Sie gesagt haben",
                tag = "exam_speaking_transcript",
                minHeight = 140,
                accent = ac,
                onChange = onTranscript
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
    val ac = SkillAccent.Pruefung
    val report = remember(paper, answers) {
        ExamSimulationEngine.buildReport(paper, answers, pillarReadiness)
    }

    if (report.totalScorePercent >= 80) ConfettiLayer(ac)

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text("PRÜFUNGSBERICHT", style = DaylightLabel, color = ac.glow)
        Spacer(Modifier.height(14.dp))
        SkillScene(SceneKind.Pruefung, ac, Modifier.fillMaxWidth().height(120.dp))
        Spacer(Modifier.height(14.dp))
        // §3.5 (29 Nov 2026, W6a, P6): the report leads with the BAND (the formal verdict, in
        // words); the total % stays a quiet orientation line. The per-concept split is NOT
        // available outside Schreiben and none is invented (open).
        Text("Band ${report.band}", style = daylightSerif(34.sp, italic = true), color = Color.White)
        Spacer(Modifier.height(6.dp))
        Text(report.bandDescriptor, style = daylightSerif(22.sp, italic = true), color = Color.White.copy(alpha = 0.85f))
        Spacer(Modifier.height(10.dp))
        Text(
            "Gesamt: ${report.totalScorePercent} % · Orientierung, keine Note",
            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.testTag("exam_total_score")
        )
        Spacer(Modifier.height(10.dp))
        Text(report.disclaimerDe, style = SimBody, color = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.height(22.dp))

        Text("TEILBEWERTUNGEN", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            report.sectionResults.forEach { result ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(result.kind.labelDe, style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White, modifier = Modifier.weight(1f))
                        Text(
                            text = if (result.evaluated) "${result.scorePercent} %" else "—",
                            style = daylightSerif(22.sp).copy(fontWeight = FontWeight.Bold),
                            color = if (result.evaluated) Immersive.Good else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.testTag("exam_score_${result.kind.name.lowercase()}")
                        )
                    }
                    if (result.weakestDimension != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("Schwachdimension: ${result.weakestDimension}", style = SimBody, color = Immersive.Bad)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(result.detailDe, style = daylightReading(17.sp, 1.5f), color = Color.White.copy(alpha = 0.85f))
                }
            }
        }

        if (answers.writingFeedback.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Text("SCHREIBEN NACH RUBRIK", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                answers.writingFeedback.forEach { (_, fb) ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(18.dp)) {
                        Text("Rubrikdimensionen", style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Gesamt: ${fb.overallPercent} % — Orientierung, keine Note",
                            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(Modifier.height(10.dp))
                        fb.dimensions.forEach { dim ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(dim.dimension, style = SimBody, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                                Text("${dim.score}", style = SimBody.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (report.recommendationsDe.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Text("NÄCHSTE SCHRITTE", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(18.dp)) {
                report.recommendationsDe.forEach { rec ->
                    Text("· $rec", style = daylightReading(17.sp, 1.5f), color = Color.White)
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        ImmersiveButton("Zurück zum Coach", onBack, "exam_report_back", accent = ac)
        Spacer(Modifier.height(28.dp))
    }
}
