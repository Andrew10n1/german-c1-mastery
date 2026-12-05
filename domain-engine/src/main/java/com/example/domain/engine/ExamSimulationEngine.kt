package com.example.domain.engine

import com.example.domain.model.C1QuizItem
import com.example.domain.model.GoetheSpeakingScenario
import com.example.domain.model.TranscriptTurn
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.AuthenticListeningMission
import kotlin.math.roundToInt

/**
 * Exam simulation mode: one full timed Goethe-C1 mock (Lesen / Hören /
 * Schreiben / Sprechen) assembled from the content the curriculum engines
 * already produce, scored with [C1AssessmentRubric], ending in a
 * certificate-style readiness report.
 *
 * Honesty boundary: this is a simulation assembled from in-app exercise
 * generators, not an official Goethe paper. The report says so on its face.
 */
object ExamSimulationEngine {

    const val VERSION = "exam-simulation-v1"

    enum class SectionKind(val labelDe: String, val goethePart: String, val budgetMinutes: Int) {
        LESEN("Lesen", "Lesen", 65),
        HOEREN("Hören", "Hören", 40),
        // Official Goethe-Zertifikat C1 durations (Handbuch 2024, Modultable): Schreiben
        // 75 min (two texts, >=350 words total), Sprechen 20 min (pair exam). Lane K aligned
        // these from 80/24 on 3 Dec 2026 (Instinct); Lesen 65 and Hören 40 already matched.
        SCHREIBEN("Schreiben", "Schreiben", 75),
        SPRECHEN("Sprechen", "Sprechen", 20)
    }

    /** Weighting: every Goethe-C1 skill counts one quarter of the result. */
    val sectionWeights: Map<SectionKind, Float> = mapOf(
        SectionKind.LESEN to 0.25f,
        SectionKind.HOEREN to 0.25f,
        SectionKind.SCHREIBEN to 0.25f,
        SectionKind.SPRECHEN to 0.25f
    )

    // ------------------------------------------------------------------
    // Assembly
    // ------------------------------------------------------------------

    /**
     * One exam reading/listening probe. Unlike [C1QuizItem] this carries only
     * what the exam flow scores and shows: passage-derived tasks have no
     * measured pillar, archetype, difficulty tier or diagram, and assembling
     * them as C1QuizItem used to fabricate those fields (every item was tagged
     * NOMINALISIERUNG / CASE_GOVERNMENT / tier 3), a latent false-attribution
     * trap for any future analytics consumer (5 Dec 2026 audit).
     */
    data class ExamReadingItem(
        val id: String,
        val promptDe: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanationDe: String
    ) {
        companion object {
            /** Real banked probes keep their scored fields; the measured
             *  metadata stays on the [C1QuizItem] the exam never records against. */
            fun from(item: C1QuizItem): ExamReadingItem =
                ExamReadingItem(item.id, item.promptDe, item.options, item.correctIndex, item.explanationDe)
        }
    }

    /** One bundled Hören recording with its licence line (from a Goethe-structure Hören mock). */
    data class ExamHoerenPassage(
        val id: String,
        val titleDe: String,
        /** Path under assets/hoeren_passages/. */
        val audioFile: String,
        val durationSec: Double,
        val attributionDe: String,
        val audioCheckDe: String,
        val transcriptDe: String
    )

    data class ExamHoerenNote(val n: Int, val promptDe: String, val answer: String)

    data class ExamHoerenMcItem(
        val id: String,
        val questionDe: String,
        val options: List<String>,
        val correctIndex: Int,
        val passageId: String
    )

    /**
     * Hören in the official C1 layout: Aufgabe 1 notes (one recording, 10 items),
     * Aufgabe 2 multiple choice (several recordings, 15 items). Built by the data
     * layer from a Goethe Hören mock; the audio is bundled, so no network is needed.
     */
    data class ExamHoerenPaper(
        val notesInstructionDe: String,
        val notesMinutes: Int,
        val notesPassage: ExamHoerenPassage?,
        val notes: List<ExamHoerenNote>,
        val mcInstructionDe: String,
        val mcMinutes: Int,
        val mcPassages: List<ExamHoerenPassage>,
        val mcItems: List<ExamHoerenMcItem>,
        val authorshipDe: String
    )

    sealed interface ExamTask {
        val id: String
        val instructionDe: String

        data class ReadingProbes(
            override val id: String,
            val passageTitleDe: String,
            val passageTextDe: String?,
            val items: List<ExamReadingItem>
        ) : ExamTask {
            override val instructionDe: String = "Lesen Sie den Text und wählen Sie die richtige Antwort."
        }

        data class ListeningGaps(
            override val id: String,
            val sourceTitleDe: String,
            val transcriptNoteDe: String,
            val gaps: List<ReconstructionGap>
        ) : ExamTask {
            override val instructionDe: String =
                "Hören Sie den Beitrag und rekonstruieren Sie die markierten Lücken."
        }

        data class ListeningProbes(
            override val id: String,
            val sourceTitleDe: String,
            val items: List<C1QuizItem>
        ) : ExamTask {
            override val instructionDe: String =
                "Beantworten Sie die Verständnisfragen zum Gehörten."
        }

        data class ListeningNotes(
            override val id: String,
            val passage: ExamHoerenPassage,
            val items: List<ExamHoerenNote>,
            val instructionText: String,
            val authorshipDe: String
        ) : ExamTask {
            override val instructionDe: String get() = instructionText
        }

        data class ListeningMc(
            override val id: String,
            val passages: List<ExamHoerenPassage>,
            val items: List<ExamHoerenMcItem>,
            val instructionText: String,
            val authorshipDe: String
        ) : ExamTask {
            override val instructionDe: String get() = instructionText
        }

        data class WritingTask(
            override val id: String,
            val prompt: WritingPromptSpec
        ) : ExamTask {
            override val instructionDe: String = prompt.promptDe
        }

        data class SpeakingTask(
            override val id: String,
            val scenario: GoetheSpeakingScenario
        ) : ExamTask {
            override val instructionDe: String = scenario.promptDe
        }
    }

    data class ExamSectionPlan(
        val kind: SectionKind,
        val tasks: List<ExamTask>
    ) {
        val taskCount: Int get() = tasks.size
    }

    data class ExamPaper(
        val id: String,
        val sections: List<ExamSectionPlan>,
        val assembledAtMs: Long
    ) {
        val totalBudgetMinutes: Int = sections.sumOf { it.kind.budgetMinutes }
        fun section(kind: SectionKind): ExamSectionPlan? = sections.firstOrNull { it.kind == kind }
    }

    sealed interface AssemblyInput {
        val readingPassages: List<C1ReadingPassage>
        val quizProbes: List<C1QuizItem>
        val listeningMissions: List<AuthenticListeningMission>
        val writingPrompts: List<WritingPromptSpec>
        val speakingScenarios: List<GoetheSpeakingScenario>
        /** Official-layout Hören paper; null when no Hören mock is available. */
        val hoerenPaper: ExamHoerenPaper? get() = null

        data class FromSessionState(
            override val readingPassages: List<C1ReadingPassage>,
            override val quizProbes: List<C1QuizItem>,
            override val listeningMissions: List<AuthenticListeningMission>,
            override val writingPrompts: List<WritingPromptSpec>,
            override val speakingScenarios: List<GoetheSpeakingScenario>,
            override val hoerenPaper: ExamHoerenPaper? = null
        ) : AssemblyInput
    }

    /** Parse an authentic-mission transcript into dialogue turns ("Name: Satz"). */
    fun parseTranscript(transcriptDe: String): List<TranscriptTurn> =
        transcriptDe.lines()
            .mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@mapNotNull null
                val idx = trimmed.indexOf(": ")
                if (idx <= 0) return@mapNotNull null
                TranscriptTurn(
                    speaker = trimmed.substring(0, idx).trim(),
                    line = trimmed.substring(idx + 2).trim(),
                    cue = ""
                )
            }

    /**
     * Identity of a paper's content, independent of the assembly time. The screen keeps
     * this in saved state to notice that a restored run (after process death) was
     * assembled from different input, e.g. before the personalisation profile loaded
     * (5 Dec 2026 audit).
     */
    fun paperSignature(paper: ExamPaper): String =
        paper.sections.joinToString("/") { section ->
            section.kind.name + ":" + section.tasks.joinToString(",") { it.id }
        }

    /** True when [mission] can stand in a timed exam: it has audio and is not practice-only. */
    internal fun isExamListeningMission(mission: AuthenticListeningMission): Boolean =
        mission.audioUrl.isNotBlank() &&
            !mission.goetheExamPartTag.contains("keine Prüfungssimulation", ignoreCase = true)

    fun assemble(input: AssemblyInput, nowMs: Long = System.currentTimeMillis()): ExamPaper {
        val lesenTasks = buildList {
            input.readingPassages.take(2).forEach { passage ->
                if (passage.comprehensionTasks.isNotEmpty()) {
                    add(
                        ExamTask.ReadingProbes(
                            id = "lesen-passage-${passage.id}",
                            passageTitleDe = passage.title,
                            passageTextDe = passage.text,
                            items = passage.comprehensionTasks.mapIndexed { taskIndex, task ->
                                ExamReadingItem(
                                    id = "lesen-${passage.id}-$taskIndex",
                                    promptDe = task.question,
                                    options = task.options,
                                    correctIndex = task.correctIndex,
                                    explanationDe = task.explanation
                                )
                            }
                        )
                    )
                }
            }
            val probes = input.quizProbes.distinctBy { it.id }
            if (probes.isNotEmpty()) {
                add(
                    ExamTask.ReadingProbes(
                        id = "lesen-probes",
                        passageTitleDe = "Lesetexte aus Ihrem Trainingskorpus",
                        passageTextDe = null,
                        items = probes.map { ExamReadingItem.from(it) }
                    )
                )
            }
        }

        val hoerenTasks = buildList {
            input.hoerenPaper?.let { paper ->
                val notesPassage = paper.notesPassage
                if (notesPassage != null && paper.notes.isNotEmpty()) {
                    add(
                        ExamTask.ListeningNotes(
                            id = "hoeren-notes-${notesPassage.id}",
                            passage = notesPassage,
                            items = paper.notes,
                            instructionText = paper.notesInstructionDe,
                            authorshipDe = paper.authorshipDe
                        )
                    )
                }
                if (paper.mcPassages.isNotEmpty() && paper.mcItems.isNotEmpty()) {
                    add(
                        ExamTask.ListeningMc(
                            id = "hoeren-mc-${paper.mcPassages.first().id}",
                            passages = paper.mcPassages,
                            items = paper.mcItems,
                            instructionText = paper.mcInstructionDe,
                            authorshipDe = paper.authorshipDe
                        )
                    )
                }
            }
            // Mission fallback only when there is no official-layout paper.
            if (input.hoerenPaper != null) return@buildList
            // Official Goethe C1 Hören is two tasks in 40 minutes; assembling every
            // mission in the corpus produced an unbounded section (5 Dec 2026 audit).
            // Only missions that are real exam material count: bundled audio and
            // not tagged as free listening practice. The "aktuelle Folge" podcast
            // missions have no audio file and their probes are not tied to any
            // recording, so they would score nothing the learner heard. With no
            // eligible mission the paper has no Hören section and the report says
            // so (5 Dec 2026 audit, rc-smoke).
            input.listeningMissions.filter { isExamListeningMission(it) }.take(2).forEach { mission ->
                val turns = parseTranscript(mission.transcriptDe)
                val gaps = ListeningReconstructionEngine.buildGaps(turns, perTurn = 1)
                if (gaps.isNotEmpty()) {
                    add(
                        ExamTask.ListeningGaps(
                            id = "hoeren-gaps-${mission.id}",
                            sourceTitleDe = mission.title,
                            transcriptNoteDe = mission.transcriptDe,
                            gaps = gaps
                        )
                    )
                }
                if (mission.comprehensionProbes.isNotEmpty()) {
                    add(
                        ExamTask.ListeningProbes(
                            id = "hoeren-probes-${mission.id}",
                            sourceTitleDe = mission.title,
                            items = mission.comprehensionProbes
                        )
                    )
                }
            }
        }

        // Official Goethe C1 Schreiben is two texts in the 75-minute budget
        // (Teil 1 Stellungnahme + Teil 2); the simulation used to assemble one
        // (5 Dec 2026 audit).
        val schreibenTasks = input.writingPrompts.distinctBy { it.id }.take(2).map { prompt ->
            ExamTask.WritingTask(id = "schreiben-${prompt.id}", prompt = prompt)
        }

        val sprechenTasks = input.speakingScenarios
            .filter { it.format != com.example.domain.model.ScenarioFormat.WORKPLACE_BRANCHING }
            .distinctBy { it.id }
            .take(2)
            .map { scenario -> ExamTask.SpeakingTask(id = "sprechen-${scenario.id}", scenario = scenario) }

        val sections = buildList {
            if (lesenTasks.isNotEmpty()) add(ExamSectionPlan(SectionKind.LESEN, lesenTasks))
            if (hoerenTasks.isNotEmpty()) add(ExamSectionPlan(SectionKind.HOEREN, hoerenTasks))
            if (schreibenTasks.isNotEmpty()) add(ExamSectionPlan(SectionKind.SCHREIBEN, schreibenTasks))
            if (sprechenTasks.isNotEmpty()) add(ExamSectionPlan(SectionKind.SPRECHEN, sprechenTasks))
        }
        return ExamPaper(
            id = "exam-$nowMs",
            sections = sections,
            assembledAtMs = nowMs
        )
    }

    // ------------------------------------------------------------------
    // Scoring
    // ------------------------------------------------------------------

    data class SectionResult(
        val kind: SectionKind,
        val scorePercent: Int,
        val weight: Float,
        val detailDe: String,
        val weakestDimension: String?,
        val evaluated: Boolean
    )

    data class ExamReadinessReport(
        val paperId: String,
        val totalScorePercent: Int,
        val band: String,
        val bandDescriptor: String,
        val sectionResults: List<SectionResult>,
        val weakestSection: SectionKind?,
        val recommendationsDe: List<String>,
        val completedAtMs: Long,
        val reportVersion: String = VERSION,
        val rubricVersion: String = C1AssessmentRubric.VERSION,
        val disclaimerDe: String =
            "Simulierte Prüfung auf Basis der Trainingsinhalte dieser App - kein offizielles Goethe-Zertifikat."
    )

    fun bandFor(scorePercent: Int): Pair<String, String> = when {
        scorePercent < 40 -> "0-39"
        scorePercent < 60 -> "40-59"
        scorePercent < 80 -> "60-79"
        else -> "80-100"
    }.let { it to (C1AssessmentRubric.bandDescriptors[it] ?: "") }

    fun scoreReading(items: List<ExamReadingItem>, answers: Map<String, Int>): SectionScores {
        val answered = items.map { item -> answers[item.id] }
        val correct = items.zip(answered).count { (item, answer) -> answer == item.correctIndex }
        return SectionScores(correct = correct, total = items.size)
    }

    data class SectionScores(val correct: Int, val total: Int) {
        val percent: Int get() = if (total == 0) 0 else (correct * 100) / total
    }

    data class ExamAnswers(
        val readingChoices: Map<String, Int> = emptyMap(),
        val gapAnswers: Map<String, String> = emptyMap(),
        val essays: Map<String, String> = emptyMap(),
        val writingFeedback: Map<String, WritingFeedbackEngine.WritingFeedback> = emptyMap(),
        val spokenTranscripts: Map<String, String> = emptyMap()
    )

    fun buildReport(
        paper: ExamPaper,
        answers: ExamAnswers,
        pillarReadiness: List<PillarReadiness> = emptyList(),
        completedAtMs: Long = System.currentTimeMillis()
    ): ExamReadinessReport {
        val sectionResults = paper.sections.map { section ->
            when (section.kind) {
                SectionKind.LESEN -> {
                    val items = section.tasks.flatMap { (it as? ExamTask.ReadingProbes)?.items ?: emptyList() }
                    val s = scoreReading(items, answers.readingChoices)
                    SectionResult(
                        kind = section.kind,
                        scorePercent = s.percent,
                        weight = sectionWeights.getValue(section.kind),
                        detailDe = "${s.correct} von ${s.total} Aufgaben richtig.",
                        weakestDimension = "task_achievement".takeIf { s.percent < 80 },
                        evaluated = items.isNotEmpty()
                    )
                }

                SectionKind.HOEREN -> {
                    var correct = 0
                    var total = 0
                    section.tasks.forEach { task ->
                        when (task) {
                            is ExamTask.ListeningGaps -> task.gaps.forEach { gap ->
                                val result = ListeningReconstructionEngine.score(
                                    gap, answers.gapAnswers[gapKey(task.id, gap.turnIndex)] ?: ""
                                )
                                total++
                                if (result.correct) correct++
                            }

                            is ExamTask.ListeningProbes -> task.items.forEach { item ->
                                total++
                                if (answers.readingChoices[item.id] == item.correctIndex) correct++
                            }

                            is ExamTask.ListeningNotes -> task.items.forEach { note ->
                                total++
                                val given = normaliseAnswer(answers.gapAnswers[gapKey(task.id, note.n)].orEmpty())
                                if (given.isNotEmpty() && given == normaliseAnswer(note.answer)) correct++
                            }

                            is ExamTask.ListeningMc -> task.items.forEach { item ->
                                total++
                                if (answers.readingChoices[item.id] == item.correctIndex) correct++
                            }

                            else -> Unit
                        }
                    }
                    val s = SectionScores(correct, total)
                    SectionResult(
                        kind = section.kind,
                        scorePercent = s.percent,
                        weight = sectionWeights.getValue(section.kind),
                        detailDe = "${s.correct} von ${s.total} Hör-Aufgaben richtig.",
                        weakestDimension = "coherence".takeIf { s.percent < 80 },
                        evaluated = total > 0
                    )
                }

                SectionKind.SCHREIBEN -> {
                    val feedbacks = section.tasks.mapNotNull { answers.writingFeedback[it.id] }
                    val percent = feedbacks.map { it.overallPercent }.takeIf { it.isNotEmpty() }
                        ?.average()?.roundToInt() ?: 0
                    val weakest = feedbacks
                        .flatMap { it.dimensions }
                        .minByOrNull { it.score }?.dimension
                    SectionResult(
                        kind = section.kind,
                        scorePercent = percent,
                        weight = sectionWeights.getValue(section.kind),
                        detailDe = if (feedbacks.isEmpty()) {
                            "Kein Text bewertet."
                        } else {
                            "${feedbacks.size} Text(e) bewertet - Durchschnitt $percent %."
                        },
                        weakestDimension = weakest,
                        evaluated = feedbacks.isNotEmpty()
                    )
                }

                SectionKind.SPRECHEN -> {
                    val scored = section.tasks.mapNotNull { task ->
                        (task as? ExamTask.SpeakingTask)?.let {
                            answers.spokenTranscripts[task.id]?.takeIf { text -> text.isNotBlank() }
                                ?.let { text -> scoreSpeaking(it.scenario, text) }
                        }
                    }
                    val percent = scored.map { it.first }.takeIf { it.isNotEmpty() }
                        ?.average()?.roundToInt() ?: 0
                    // Weakest = the dimension of the lowest-scoring task, not the
                    // alphabetically first dimension name (minOrNull over the
                    // strings returned "coherence" whenever it was present).
                    val weakest = scored.minByOrNull { it.first }?.second
                    SectionResult(
                        kind = section.kind,
                        scorePercent = percent,
                        weight = sectionWeights.getValue(section.kind),
                        detailDe = if (scored.isEmpty()) {
                            "Keine Sprechleistung erfasst."
                        } else {
                            "${scored.size} Beitrag/Beiträge bewertet - Durchschnitt $percent %."
                        },
                        weakestDimension = weakest,
                        evaluated = scored.isNotEmpty()
                    )
                }
            }
        }

        // Honest totals (5 Dec 2026 audit): a section the learner skipped scores
        // 0 at its full weight, exactly like a missing module in the real exam.
        // Renormalizing over evaluated sections used to drop the skipped
        // section's weight, inflating the readiness total.
        val totalWeight = sectionResults.sumOf { it.weight.toDouble() }
        val total = if (totalWeight <= 0.0) {
            0
        } else {
            (sectionResults.sumOf { (it.scorePercent * it.weight).toDouble() } / totalWeight).roundToInt()
        }
        val (band, descriptor) = bandFor(total)

        // An unevaluated section is a 0, so it can surface as the weakest.
        val weakestSection = sectionResults
            .minByOrNull { it.scorePercent }?.kind

        val recommendations = buildList {
            if (paper.section(SectionKind.HOEREN) == null) {
                add("Hören wurde in dieser Simulation nicht geprüft (kein Prüfungsaudio vorhanden). Das Gesamtergebnis gilt ohne Hören.")
            }
            weakestSection?.let {
                add(when (it) {
                    SectionKind.LESEN -> "Lesen: arbeiten Sie an globaler Texterfassung - erst Frage, dann gezielt lesen."
                    SectionKind.HOEREN -> "Hören: üben Sie Dialekt- und Sprechtempo-Interferenz - Authentic-Hören-Missionen täglich."
                    SectionKind.SCHREIBEN -> "Schreiben: strukturierte Stellungnahme mit klarem Bogen und Registerkontrolle üben."
                    SectionKind.SPRECHEN -> "Sprechen: Monolog- und Verhandlungsteile unter Zeitdruck laut durchspielen."
                })
            }
            pillarReadiness.filter { it.isWeakPoint }.take(2).forEach { readiness ->
                add("Schwachstelle erkannt: ${readiness.pillar.shortLabel} - Bereitschaft ${readiness.readinessPercent} %. Vertiefung einplanen.")
            }
            if (band == "80-100") {
                add("Niveau stabil - halten Sie den Rhythmus mit einer Simulation pro Woche.")
            }
        }

        return ExamReadinessReport(
            paperId = paper.id,
            totalScorePercent = total,
            band = band,
            bandDescriptor = descriptor,
            sectionResults = sectionResults,
            weakestSection = weakestSection,
            recommendationsDe = recommendations,
            completedAtMs = completedAtMs
        )
    }

    /**
     * Speaking score: word-coverage of the model response (what the recognizer
     * actually heard) blended with the scenario's key-collocation hit rate.
     * Honest: coverage is not pronunciation quality - the report notes that.
     */
    fun scoreSpeaking(scenario: GoetheSpeakingScenario, spokenTranscript: String): Pair<Int, String?> {
        val coverage = ShadowingCoverageScorer.score(scenario.modelResponse, spokenTranscript)
        val collocations = scenario.keyCollocations
        // Whole-token membership, not substring containment: a collocation word
        // like "Rat" used to match inside "Demokratie", inflating the hit rate.
        // Reuse the coverage scorer's tokenizer so both signals see the same words.
        val tokens = ShadowingCoverageScorer.tokenize(spokenTranscript).toSet()
        val hits = collocations.count { key ->
            ShadowingCoverageScorer.tokenize(key).all { it in tokens }
        }
        val collocationPercent = if (collocations.isEmpty()) coverage.coveragePercent
        else (hits * 100) / collocations.size
        val blended = (coverage.coveragePercent * 0.6f + collocationPercent * 0.4f).roundToInt()
        val weakest = when {
            collocationPercent < coverage.coveragePercent -> "lexical_range"
            coverage.insertedCount > coverage.matchedTokenCount / 2 -> "coherence"
            else -> null
        }
        return blended to weakest
    }

    /** Same normal form as the Goethe mocks: trimmed, single spaces; spelling and case count. */
    internal fun normaliseAnswer(s: String): String = s.trim().replace(Regex("\\s+"), " ")

    fun gapKey(taskId: String, turnIndex: Int): String = "$taskId-gap-$turnIndex"
}
