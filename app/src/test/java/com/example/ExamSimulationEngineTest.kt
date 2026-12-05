package com.example

import com.example.domain.engine.ExamSimulationEngine
import com.example.domain.engine.PillarReadiness
import com.example.domain.engine.WritingFeedbackEngine
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.GoetheSpeakingScenario
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.ScenarioFormat
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.WritingPromptSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamSimulationEngineTest {

    private fun readingItem(id: String, correct: Int = 1) = ExamSimulationEngine.ExamReadingItem(
        id = id,
        promptDe = "Frage $id",
        options = listOf("A", "B", "C"),
        correctIndex = correct,
        explanationDe = "Erklärung"
    )

    private fun quiz(id: String, correct: Int = 1) = C1QuizItem(
        id = id,
        pillar = C1Pillar.NOMINALISIERUNG,
        difficulty = 3,
        archetype = ErrorArchetype.CASE_GOVERNMENT,
        promptDe = "Frage $id",
        contextSnippet = "Kontext",
        options = listOf("A", "B", "C"),
        correctIndex = correct,
        visualDiagram = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
        trapNote = "",
        explanationDe = "Erklärung",
        explanationEn = ""
    )

    @Test
    fun `assembly never emits a section without tasks`() {
        val empty = ExamSimulationEngine.AssemblyInput.FromSessionState(
            readingPassages = emptyList(), quizProbes = emptyList(), listeningMissions = emptyList(),
            writingPrompts = emptyList(), speakingScenarios = emptyList()
        )
        assertTrue(ExamSimulationEngine.assemble(empty, nowMs = 1L).sections.isEmpty())
        val full = ExamSimulationEngine.assemble(fullInput(), nowMs = 1L)
        assertTrue(full.sections.all { it.taskCount > 0 })
    }

    @Test
    fun `assembly produces all four goethe sections with honest budgets`() {
        val paper = ExamSimulationEngine.assemble(fullInput(), nowMs = 1_000L)
        assertEquals(listOf("Lesen", "Hören", "Schreiben", "Sprechen"),
            paper.sections.map { it.kind.labelDe })
        // Official Goethe C1 module table (handbook 2024): 65 + 40 + 75 + 20 = 200.
        assertEquals(200, paper.totalBudgetMinutes)
        assertTrue(paper.section(ExamSimulationEngine.SectionKind.LESEN)!!.tasks.isNotEmpty())
    }

    @Test
    fun `reading scoring is per item and honest about totals`() {
        val items = listOf(readingItem("a"), readingItem("b", 0), readingItem("c", 2))
        val s = ExamSimulationEngine.scoreReading(items, mapOf("a" to 1, "b" to 0, "c" to 1))
        assertEquals(2, s.correct)
        assertEquals(3, s.total)
        assertEquals(66, s.percent)
    }

    @Test
    fun `unanswered items count as wrong, not as skipped-exempt`() {
        val items = listOf(readingItem("a"), readingItem("b", 0))
        val s = ExamSimulationEngine.scoreReading(items, mapOf("a" to 1))
        assertEquals(1, s.correct)
        assertEquals(2, s.total)
    }

    @Test
    fun `assembled lesen items carry no fabricated metadata`() {
        // Regression (5 Dec 2026, lane G audit): passage-derived items used to
        // be assembled as C1QuizItem with hardcoded pillar=NOMINALISIERUNG,
        // archetype=CASE_GOVERNMENT, difficulty=3 - a false-attribution trap.
        // They now carry only the fields the exam flow scores and shows.
        val paper = ExamSimulationEngine.assemble(fullInput(), nowMs = 5_500L)
        val lesen = paper.section(ExamSimulationEngine.SectionKind.LESEN)!!
        val items = lesen.tasks.flatMap { (it as? ExamSimulationEngine.ExamTask.ReadingProbes)?.items ?: emptyList() }
        assertTrue(items.isNotEmpty())
        assertTrue(items.all { it is ExamSimulationEngine.ExamReadingItem })
        assertEquals("lesen-p1-0", items.first().id)
        assertEquals(0, items.first().correctIndex)
    }

    @Test
    fun `report weights sections equally and bands the total`() {
        val paper = ExamSimulationEngine.assemble(fullInput(), nowMs = 2_000L)
        val report = ExamSimulationEngine.buildReport(
            paper = paper,
            answers = ExamSimulationEngine.ExamAnswers(
                readingChoices = mapOf(
                    "lesen-p1-0" to 0,
                    "hoeren-p0-0" to 0
                ),
                gapAnswers = mapOf(),
                writingFeedback = mapOf(
                    "schreiben-w1" to feedbackWith(80)
                ),
                spokenTranscripts = mapOf(
                    "sprechen-s1" to "Ich versuche CO2 einzusparen und Ressourcen zu schonen, indem ich Recycling konsequent Beachtung schenke."
                )
            )
        )
        assertEquals(4, report.sectionResults.size)
        assertTrue(report.sectionResults.all { it.evaluated })
        // Lesen 33 (1 of 3 items answered right; the key is the real generated
        // id "lesen-p1-0"), Hören 33, Schreiben 80, Sprechen 80 -> equal weights,
        // mean 56.5 -> 57.
        assertEquals(33, report.sectionResults.first { it.kind == ExamSimulationEngine.SectionKind.LESEN }.scorePercent)
        assertEquals(57, report.totalScorePercent)
        assertEquals("40-59", report.band)
        assertEquals(ExamSimulationEngine.SectionKind.LESEN, report.weakestSection)
        assertTrue(report.disclaimerDe.contains("kein offizielles"))
    }

    @Test
    fun `weak pillars surface as recommendations`() {
        val paper = ExamSimulationEngine.assemble(fullInput(), nowMs = 3_000L)
        val report = ExamSimulationEngine.buildReport(
            paper = paper,
            answers = ExamSimulationEngine.ExamAnswers(
                writingFeedback = mapOf("schreiben-w1" to feedbackWith(90)),
                spokenTranscripts = mapOf(
                    "sprechen-s1" to "Ich bin der Meinung, dass digitale Bildung wichtig ist."
                )
            ),
            pillarReadiness = listOf(
                PillarReadiness(C1Pillar.NOMINALISIERUNG, 20, 15, 4, true)
            )
        )
        assertTrue(report.recommendationsDe.any { it.contains("Nominalstil") })
    }

    @Test
    fun `transcript parser keeps speaker and line and skips noise`() {
        val turns = ExamSimulationEngine.parseTranscript("Moderator: Willkommen.\n\nGast: Danke.\nKein Doppelpunkt hier")
        assertEquals(2, turns.size)
        assertEquals("Moderator", turns[0].speaker)
        assertEquals("Willkommen.", turns[0].line)
    }

    @Test
    fun `band boundaries match the rubric table`() {
        assertEquals("0-39", ExamSimulationEngine.bandFor(39).first)
        assertEquals("40-59", ExamSimulationEngine.bandFor(59).first)
        assertEquals("60-79", ExamSimulationEngine.bandFor(79).first)
        assertEquals("80-100", ExamSimulationEngine.bandFor(80).first)
    }

    @Test
    fun `listening gap keys are stable per task and turn`() {
        assertEquals("t1-gap-3", ExamSimulationEngine.gapKey("t1", 3))
    }

    @Test
    fun `skipped sections score zero at their full weight`() {
        // Regression (5 Dec 2026, lane G audit): the total used to renormalize
        // over evaluated sections, so skipping Sprechen dropped its 25% weight
        // instead of scoring 0.
        val paper = ExamSimulationEngine.assemble(fullInput(), nowMs = 6_000L)
        val report = ExamSimulationEngine.buildReport(
            paper = paper,
            answers = ExamSimulationEngine.ExamAnswers(
                writingFeedback = mapOf("schreiben-w1" to feedbackWith(100))
            )
        )
        // Lesen 0, Hören 0, Schreiben 100, Sprechen skipped = 0 -> 100/4 = 25.
        assertEquals(25, report.totalScorePercent)
        assertEquals("0-39", report.band)
    }

    @Test
    fun `schreiben section assembles up to two official texts`() {
        // Regression (5 Dec 2026, lane G audit): the official Goethe C1 Schreiben
        // is two texts in 75 minutes; the simulation used to assemble one.
        val input = ExamSimulationEngine.AssemblyInput.FromSessionState(
            readingPassages = emptyList(), quizProbes = emptyList(), listeningMissions = emptyList(),
            writingPrompts = listOf(
                WritingPromptSpec(
                    id = "w1", goethePart = "Schreiben Teil 1", topic = "Digitale Bildung",
                    promptDe = "Erörtern Sie Vor- und Nachteile digitaler Bildung.",
                    requiredRegister = "formell", minWords = 220,
                    targetCollocations = listOf(), trapCollocations = listOf(),
                    modelResponse = "", rubricVersion = "test", contextTrack = ContextTrack.GENERAL,
                    difficulty = "C1"
                ),
                WritingPromptSpec(
                    id = "w2", goethePart = "Schreiben Teil 2", topic = "Beschwerdebrief",
                    promptDe = "Schreiben Sie einen Beschwerdebrief.",
                    requiredRegister = "formell", minWords = 150,
                    targetCollocations = listOf(), trapCollocations = listOf(),
                    modelResponse = "", rubricVersion = "test", contextTrack = ContextTrack.GENERAL,
                    difficulty = "C1"
                )
            ),
            speakingScenarios = emptyList()
        )
        val paper = ExamSimulationEngine.assemble(input, nowMs = 9_000L)
        val schreiben = paper.section(ExamSimulationEngine.SectionKind.SCHREIBEN)!!
        assertEquals(2, schreiben.taskCount)
        assertEquals(listOf("schreiben-w1", "schreiben-w2"), schreiben.tasks.map { it.id })
    }

    @Test
    fun `hoeren section is capped at the official two tasks`() {
        // Regression (5 Dec 2026, lane G audit): every listening mission in the
        // corpus used to land in the 40-minute Hören section, unbounded. The
        // official Goethe C1 Hören has two tasks.
        val input = ExamSimulationEngine.AssemblyInput.FromSessionState(
            readingPassages = emptyList(), quizProbes = emptyList(),
            listeningMissions = listOf(mission("m1"), mission("m2"), mission("m3")),
            writingPrompts = emptyList(), speakingScenarios = emptyList()
        )
        val paper = ExamSimulationEngine.assemble(input, nowMs = 8_000L)
        val hoeren = paper.section(ExamSimulationEngine.SectionKind.HOEREN)!!
        assertTrue("only the first two missions may contribute tasks",
            hoeren.tasks.all { it.id.contains("m1") || it.id.contains("m2") })
        assertEquals(4, hoeren.taskCount) // 2 missions x (gaps + probes)
    }

    @Test
    fun `collocation hits require whole words not substrings`() {
        // Regression (5 Dec 2026, lane G audit): the hit check used to be a
        // substring search, so "Rat" matched inside "Demokratie" and every
        // collocation containing it counted as hit.
        val scenario = speaking("s4",
            collocations = listOf("Rat geben"),
            model = "In der Demokratie geben Abgeordnete Interviews.")
        val (score, weakest) = ExamSimulationEngine.scoreSpeaking(
            scenario, "In der Demokratie geben Abgeordnete Interviews.")
        // Full coverage of the model response (100) but no real collocation hit:
        // 0.6 * 100 + 0.4 * 0 = 60.
        assertEquals(60, score)
        assertEquals("lexical_range", weakest)
    }

    @Test
    fun `practice-only listening missions without audio are not assembled into the exam`() {
        val base = fullInput()
        val practice = base.listeningMissions.first().copy(
            id = "podcast-live", audioUrl = "", goetheExamPartTag = "Freies C1-Hörtraining, keine Prüfungssimulation"
        )
        val paper = ExamSimulationEngine.assemble(base.copy(listeningMissions = listOf(practice)), nowMs = 6_000L)
        assertEquals(null, paper.section(ExamSimulationEngine.SectionKind.HOEREN))
        val report = ExamSimulationEngine.buildReport(paper, ExamSimulationEngine.ExamAnswers())
        assertTrue(report.sectionResults.none { it.kind == ExamSimulationEngine.SectionKind.HOEREN })
        assertTrue(report.recommendationsDe.any { it.contains("Hören wurde in dieser Simulation nicht geprüft") })
    }

    @Test
    fun `a mission with audio and exam tag still yields a Hoeren section`() {
        val paper = ExamSimulationEngine.assemble(fullInput(), nowMs = 6_100L)
        assertTrue(paper.section(ExamSimulationEngine.SectionKind.HOEREN) != null)
    }

    private fun hoerenPaper(): ExamSimulationEngine.ExamHoerenPaper {
        fun passage(id: String) = ExamSimulationEngine.ExamHoerenPassage(id, id, "pas/$id.mp3", 60.0, "Quelle", "Audio geprüft", "Text")
        return ExamSimulationEngine.ExamHoerenPaper(
            notesInstructionDe = "Notiere.", notesMinutes = 15, notesPassage = passage("n1"),
            notes = listOf(ExamSimulationEngine.ExamHoerenNote(1, "Jahr", "1871"), ExamSimulationEngine.ExamHoerenNote(2, "Ort", "Bridgeport")),
            mcInstructionDe = "Wähle.", mcMinutes = 25, mcPassages = listOf(passage("m1"), passage("m2")),
            mcItems = listOf(
                ExamSimulationEngine.ExamHoerenMcItem("hoeren-mc-11", "Frage 1", listOf("a", "b", "c"), 0, "m1"),
                ExamSimulationEngine.ExamHoerenMcItem("hoeren-mc-12", "Frage 2", listOf("a", "b", "c"), 2, "m2")
            ),
            authorshipDe = "von Instinct"
        )
    }

    @Test
    fun `official layout Hoeren paper becomes exactly two tasks and replaces mission tasks`() {
        val paper = ExamSimulationEngine.assemble(fullInput().copy(hoerenPaper = hoerenPaper()), nowMs = 7_000L)
        val hoeren = paper.section(ExamSimulationEngine.SectionKind.HOEREN)!!
        assertEquals(2, hoeren.taskCount)
        assertTrue(hoeren.tasks[0] is ExamSimulationEngine.ExamTask.ListeningNotes)
        assertTrue(hoeren.tasks[1] is ExamSimulationEngine.ExamTask.ListeningMc)
    }

    @Test
    fun `Hoeren notes and multiple choice are scored from the answers`() {
        val paper = ExamSimulationEngine.assemble(fullInput().copy(hoerenPaper = hoerenPaper()), nowMs = 7_100L)
        val notesId = paper.section(ExamSimulationEngine.SectionKind.HOEREN)!!.tasks[0].id
        val report = ExamSimulationEngine.buildReport(
            paper = paper,
            answers = ExamSimulationEngine.ExamAnswers(
                gapAnswers = mapOf(
                    ExamSimulationEngine.gapKey(notesId, 1) to " 1871 ",
                    ExamSimulationEngine.gapKey(notesId, 2) to "bridgeport"
                ),
                readingChoices = mapOf("hoeren-mc-11" to 0, "hoeren-mc-12" to 1)
            )
        )
        val h = report.sectionResults.first { it.kind == ExamSimulationEngine.SectionKind.HOEREN }
        // 1871 right (trimmed), "bridgeport" wrong (case counts), MC 1 right, MC 2 wrong -> 2 of 4.
        assertEquals(50, h.scorePercent)
        assertTrue(h.detailDe.startsWith("2 von 4"))
    }

    @Test
    fun `speaking weakest dimension comes from the lowest score not the alphabet`() {
        // Regression (5 Dec 2026, lane G audit): weakestDimension used to be the
        // alphabetically smallest dimension name ("coherence" < "lexical_range"),
        // not the dimension of the lowest-scoring task.
        val input = ExamSimulationEngine.AssemblyInput.FromSessionState(
            readingPassages = emptyList(), quizProbes = emptyList(), listeningMissions = emptyList(),
            writingPrompts = emptyList(),
            speakingScenarios = listOf(
                // Lower score (80): one of two collocations missed -> lexical_range.
                speaking("s1",
                    collocations = listOf("CO2 einsparen", "Ressourcen schonen"),
                    model = "Ich versuche CO2 einzusparen und Ressourcen zu schonen, indem ich Recycling konsequent Beachtung schenke."),
                // Higher score (100): full coverage, heavy insertions -> coherence.
                speaking("s3",
                    collocations = emptyList(),
                    model = "Ich übe täglich Deutsch.")
            )
        )
        val paper = ExamSimulationEngine.assemble(input, nowMs = 7_000L)
        val report = ExamSimulationEngine.buildReport(
            paper = paper,
            answers = ExamSimulationEngine.ExamAnswers(
                spokenTranscripts = mapOf(
                    "sprechen-s1" to "Ich versuche CO2 einzusparen und Ressourcen zu schonen, indem ich Recycling konsequent Beachtung schenke.",
                    "sprechen-s3" to "Ich übe täglich Deutsch und noch viele weitere Wörter dazu heute."
                )
            )
        )
        val sprechen = report.sectionResults.first { it.kind == ExamSimulationEngine.SectionKind.SPRECHEN }
        assertEquals("lexical_range", sprechen.weakestDimension)
    }

    // ---- fixtures -----------------------------------------------------

    internal fun feedbackWith(percent: Int): WritingFeedbackEngine.WritingFeedback =
        WritingFeedbackEngine.WritingFeedback(
            dimensions = listOf(
                WritingFeedbackEngine.DimensionScore(dimension = "task_achievement", score = percent, commentDe = "ok")
            ),
            overallPercent = percent,
            errorLabels = listOf(),
            improvedVersion = "",
            source = "test"
        )

    internal fun mission(id: String) =
        com.example.domain.model.AuthenticListeningMission(
            id = id, title = "Beitrag $id", sourceName = "DLF", sourceType = "radio",
            podcastFeedId = "feed", externalUrl = "https://example.org/$id", audioUrl = "https://example.org/$id.mp3",
            segmentStartSec = 0, segmentEndSec = 60, contextTrack = ContextTrack.GENERAL,
            mappedPillar = C1Pillar.NOMINALISIERUNG, difficulty = "C1", goetheExamPartTag = "Hoeren-1",
            listeningMissionDe = "Hören Sie zu.",
            keyCollocationsToCatch = listOf(),
            spokenFeaturesNoteDe = "Normales Tempo.",
            comprehensionProbes = listOf(quiz("$id-probe", 0)),
            speakingReactionPromptDe = "Reagieren Sie.",
            writingTransferPromptDe = "Fassen Sie zusammen.",
            transcriptDe = "Moderator: Willkommen zum Beitrag.\nGast: Danke, ich erkläre die Ergebnisse.",
            transcriptEn = "", transcriptOrigin = "PUBLISHER", publishedAt = 0L
        )

    internal fun speaking(id: String, collocations: List<String>, model: String) =
        GoetheSpeakingScenario(
            id = id, format = ScenarioFormat.GOETHE_SPEAKEN_T1, topic = "Thema $id",
            promptDe = "Sprechen Sie über das Thema.",
            expectedStructure = listOf("Einleitung", "Fazit"),
            keyCollocations = collocations,
            followUpQuestions = emptyList(),
            rubricWeights = mapOf("range" to 1f),
            modelResponse = model,
            contextTrack = ContextTrack.GENERAL, difficulty = "C1"
        )

    internal fun fullInput() = ExamSimulationEngine.AssemblyInput.FromSessionState(
        readingPassages = listOf(
            com.example.domain.model.C1ReadingPassage(
                id = "p1", domain = "wissenschaft", textType = "artikel", cefrLevel = "C1",
                wordCount = 300, source = "App-Korpus", title = "Studie",
                text = "Die Studie zeigt, dass das Lernen von Sprachen kognitive Vorteile hat.",
                comprehensionTasks = listOf(
                    ReadingComprehensionTask(
                        type = "MULTIPLE_CHOICE",
                        question = "Was zeigt die Studie?",
                        options = listOf("Kognitive Vorteile", "Nichts", "Gegenteil"),
                        correctIndex = 0,
                        explanation = "Steht im Satz."
                    )
                )
            )
        ),
        quizProbes = listOf(quiz("q1"), quiz("q2", 2)),
        listeningMissions = listOf(
            com.example.domain.model.AuthenticListeningMission(
                id = "m1", title = "Radio-Beitrag", sourceName = "DLF", sourceType = "radio",
                podcastFeedId = "feed", externalUrl = "https://example.org/a", audioUrl = "https://example.org/a.mp3",
                segmentStartSec = 0, segmentEndSec = 60, contextTrack = ContextTrack.GENERAL,
                mappedPillar = C1Pillar.NOMINALISIERUNG, difficulty = "C1", goetheExamPartTag = "Hoeren-1",
                listeningMissionDe = "Hören Sie zu.",
                keyCollocationsToCatch = listOf(),
                spokenFeaturesNoteDe = "Normales Tempo.",
                comprehensionProbes = listOf(quiz("hoeren-p0-0", 0)),
                speakingReactionPromptDe = "Reagieren Sie.",
                writingTransferPromptDe = "Fassen Sie zusammen.",
                transcriptDe = "Moderator: Herr Professor, danke für das Gespräch.\nGast: Sehr gerne, ich erkläre die Ergebnisse der Studie.",
                transcriptEn = "", transcriptOrigin = "PUBLISHER", publishedAt = 0L
            )
        ),
        writingPrompts = listOf(
            WritingPromptSpec(
                id = "w1", goethePart = "Schreiben Teil 1", topic = "Digitale Bildung",
                promptDe = "Erörtern Sie Vor- und Nachteile digitaler Bildung.",
                requiredRegister = "formell", minWords = 220,
                targetCollocations = listOf(), trapCollocations = listOf(),
                modelResponse = "", rubricVersion = "test", contextTrack = ContextTrack.GENERAL,
                difficulty = "C1"
            )
        ),
        speakingScenarios = listOf(
            GoetheSpeakingScenario(
                id = "s1", format = ScenarioFormat.GOETHE_SPEAKEN_T1, topic = "Nachhaltigkeit im Alltag",
                promptDe = "Sprechen Sie über Nachhaltigkeit in Ihrem Alltag.",
                expectedStructure = listOf("Einleitung", "Beispiele", "Fazit"),
                keyCollocations = listOf("CO2 einsparen", "Ressourcen schonen"),
                followUpQuestions = listOf("Und in Ihrem Betrieb?"),
                rubricWeights = mapOf("range" to 1f),
                modelResponse = "Ich versuche CO2 einzusparen und Ressourcen zu schonen, indem ich Recycling konsequent Beachtung schenke.",
                contextTrack = ContextTrack.GENERAL, difficulty = "C1"
            ),
            GoetheSpeakingScenario(
                id = "s2", format = ScenarioFormat.WORKPLACE_BRANCHING, topic = "x",
                promptDe = "x", expectedStructure = listOf(), keyCollocations = listOf(),
                followUpQuestions = listOf(), rubricWeights = mapOf(), modelResponse = "x",
                contextTrack = ContextTrack.GENERAL, difficulty = "C1"
            )
        )
    )

    @Test
    fun `assembly is deterministic apart from the paper id`() {
        val a = ExamSimulationEngine.assemble(fullInput(), nowMs = 1L)
        val b = ExamSimulationEngine.assemble(fullInput(), nowMs = 999_999L)
        assertEquals(ExamSimulationEngine.paperSignature(a), ExamSimulationEngine.paperSignature(b))
    }

    @Test
    fun `signature differs when the task pool differs`() {
        val input = fullInput()
        val withoutWriting = input.copy(writingPrompts = emptyList())
        assertTrue(
            ExamSimulationEngine.paperSignature(ExamSimulationEngine.assemble(input, 1L)) !=
                ExamSimulationEngine.paperSignature(ExamSimulationEngine.assemble(withoutWriting, 1L))
        )
    }
}
