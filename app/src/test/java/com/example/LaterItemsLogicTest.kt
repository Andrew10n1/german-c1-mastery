package com.example

import com.example.data.local.SavedVocabularyDao
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.domain.engine.FinishDateEstimate
import com.example.domain.engine.FinishDateEstimator
import com.example.domain.engine.ModuleCheckEngine
import com.example.domain.engine.ThemedMiniPathCatalog
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.RepoUnitContent
import com.example.domain.model.SlideCheckpoint
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.vocabulary.SavedVocabularyCollections
import com.example.domain.vocabulary.SavedVocabularyGrouping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaterItemsLogicTest {

    private fun unit(id: String, steps: Int) = PrioritizedRepoUnit(
        unit = RepoCurriculumUnit(
            id = id, stage = 1, stageTitle = "S1", title = id, objectives = emptyList(),
            contexts = emptyMap(), prerequisites = emptyList(),
            mappedPillar = C1Pillar.NOMINALISIERUNG, subjectTrack = null,
            content = RepoUnitContent(
                reading = "", listening = "", expressions = emptyList(), grammar = "",
                question = "", options = emptyList(), correctOption = 0, explanation = "",
                controlledPrompt = "", controlledModel = "", speaking = "", interaction = "",
                writing = "", transfer = "", feedback = ""
            ),
            visualDeck = null, bookBridge = null, listeningEpisode = null, video = null
        ),
        masteryPercent = 0, roiScore = 0f, isParetoVital20 = false, targetDifficultyTier = 1,
        visualDone = steps >= 1, puzzleDone = steps >= 2, bookDone = steps >= 3, situationDone = steps >= 4,
        completedStepsCount = steps, statusBadge = "", hasScoredEvidence = false
    )

    @Test fun `finish estimate is honest with insufficient data`() {
        val now = 1_800_000_000_000L
        assertTrue(FinishDateEstimator.estimate(emptyList(), emptyList(), now) is FinishDateEstimate.InsufficientData)
        assertTrue(FinishDateEstimator.estimate(listOf(unit("u1", 0)), listOf(now / 86_400_000L), now) is FinishDateEstimate.InsufficientData)
        assertTrue(FinishDateEstimator.estimate(listOf(unit("u1", 4)), listOf(now / 86_400_000L, now / 86_400_000L - 1), now) is FinishDateEstimate.InsufficientData)
    }

    @Test fun `finish estimate predicts completion days without C1 promise`() {
        val now = 1_800_000_000_000L
        val day = now / 86_400_000L
        val estimate = FinishDateEstimator.estimate(
            listOf(unit("u1", 2), unit("u2", 1)), listOf(day, day - 1, day - 2), now
        )
        assertTrue(estimate is FinishDateEstimate.Estimated)
        val e = estimate as FinishDateEstimate.Estimated
        assertEquals(5, e.remainingSteps)
        assertTrue(e.estimatedDaysRemaining >= 1)
        assertTrue(e.basisDe.contains("keine Aussage über dein Sprachniveau"))
        assertFalse(e.basisDe.contains("C1"))
    }

    private fun word(id: String, source: String, register: String, due: Long?) = SavedWordReviewItem(
        word = SavedWordSenseEntity(
            id = id, senseKey = id, word = id, lemma = id, meaningDe = "bedeutung", translation = "translation",
            targetLanguage = "English", registerDe = register, exampleDe = "", contextSentence = "",
            sourceTitle = source, sourceUrl = null, provenance = "", createdAt = 1L
        ),
        nextReviewAt = due
    )

    @Test fun `collections group by real source and register, never mastery`() {
        val words = listOf(word("a", "Zeitung", "gehoben", null), word("b", "Zeitung", "gehoben", 5L), word("c", "Podcast", "Alltag", null))
        val bySource = SavedVocabularyCollections.group(words, SavedVocabularyGrouping.BY_SOURCE, now = 10L)
        assertEquals(2, bySource.size)
        assertEquals(2, bySource.first { it.key == "Zeitung" }.items.size)
        val byRegister = SavedVocabularyCollections.group(words, SavedVocabularyGrouping.BY_REGISTER, now = 10L)
        assertEquals(2, byRegister.size)
        val byStatus = SavedVocabularyCollections.group(words, SavedVocabularyGrouping.BY_STATUS, now = 10L)
        assertTrue(byStatus.any { it.key == "Neu · nicht geplant" })
        assertTrue(byStatus.any { it.key == "Fällig" })
    }

    private fun quiz(id: String, pillar: C1Pillar) = C1QuizItem(
        id = id, pillar = pillar, difficulty = 2, archetype = ErrorArchetype.CASE_GOVERNMENT,
        promptDe = "Frage $id", contextSnippet = "Kontext", options = listOf("a", "b", "c", "d"),
        correctIndex = 0, visualDiagram = VisualDiagramType.COLLOCATION_NETWORK,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle"
    )

    private fun module() = VisualLessonModule(
        id = "mod_test", pillar = C1Pillar.KONJUNKTIV, title = "Konjunktiv", germanSubtitle = "",
        estimatedMinutes = 5, keyVisualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM,
        slides = listOf(VisualSlide(
            id = "sl_1", pillar = C1Pillar.KONJUNKTIV, slideIndex = 1, totalSlides = 1,
            headline = "", subheadline = "", diagramType = VisualDiagramType.KONJUNKTIV_SPECTRUM,
            formulaBefore = "", formulaAfter = "", highlightRule = "", keyInsight = "",
            microExampleDe = "", microExampleGloss = "", commonTrap = "",
            checkpoint = SlideCheckpoint("Warum Konjunktiv?", listOf("Distanz", "Zeit", "Modus"), 0, "Weil Distanz.")
        ))
    )

    @Test fun `module check uses only existing content and stays exam-free`() {
        val check = ModuleCheckEngine.build(module(), listOf(quiz("q1", C1Pillar.KONJUNKTIV), quiz("q2", C1Pillar.NOMINALISIERUNG)))
        assertTrue(check.tasks.size in 1..3)
        val choices = check.tasks.map { it as ModuleCheckEngine.Task.Choice }
        assertTrue(choices.first().source == ModuleCheckEngine.Source.SLIDE_CHECKPOINT)
        assertTrue(choices.any { it.source == ModuleCheckEngine.Source.QUIZ_PROBE })
        assertTrue(ModuleCheckEngine.isExamFree(check.noteDe))
        assertTrue(ModuleCheckEngine.isExamFree(check.titleDe))
    }

    @Test fun `module check score is null until every task is answered`() {
        val check = ModuleCheckEngine.build(module(), listOf(quiz("q1", C1Pillar.KONJUNKTIV)))
        assertNull(ModuleCheckEngine.scorePercent(emptyMap(), check))
        val all = check.tasks.map { (it as ModuleCheckEngine.Task.Choice).id to true }.toMap()
        assertEquals(100, ModuleCheckEngine.scorePercent(all, check))
        assertNotNull(ThemedMiniPathCatalog.path("path_explain_fault"))
    }
}
