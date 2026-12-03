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
        val items = listOf(quiz("a"), quiz("b", 0), quiz("c", 2))
        val s = ExamSimulationEngine.scoreReading(items, mapOf("a" to 1, "b" to 0, "c" to 1))
        assertEquals(2, s.correct)
        assertEquals(3, s.total)
        assertEquals(66, s.percent)
    }

    @Test
    fun `unanswered items count as wrong, not as skipped-exempt`() {
        val items = listOf(quiz("a"), quiz("b", 0))
        val s = ExamSimulationEngine.scoreReading(items, mapOf("a" to 1))
        assertEquals(1, s.correct)
        assertEquals(2, s.total)
    }

    @Test
    fun `report weights sections equally and bands the total`() {
        val paper = ExamSimulationEngine.assemble(fullInput(), nowMs = 2_000L)
        val report = ExamSimulationEngine.buildReport(
            paper = paper,
            answers = ExamSimulationEngine.ExamAnswers(
                readingChoices = mapOf(
                    "lesen-p1-t0" to 0,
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
        // Lesen 0, Hören 33, Schreiben 80, Sprechen 80 -> equal weights, mean 48.
        assertEquals(48, report.totalScorePercent)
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
}
