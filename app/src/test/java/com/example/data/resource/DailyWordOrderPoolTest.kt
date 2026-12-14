package com.example.data.resource

import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.ExerciseFeedbackStore
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.SessionExercisePicker
import com.example.domain.engine.StudyMediaKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DailyWordOrderPoolTest {
    // Synthetic test fixture, not learner material.
    private val sample = "Die kleine Gruppe wartet vor der Schule, weil der Bus noch nicht angekommen ist."
    private val source = RealTextAttachment("source", "Test article", "Test source", "https://example.org/article", sample)
    private val overlapping = ArticleExercise("overlap", "Die kleine _____ wartet", sample, listOf("Gruppe"), 0, "Gruppe")
    private val other = overlapping.copy(id = "other", sentence = "Ein zweiter Satz.")
    private val regular = SessionExercisePicker { _, max -> listOf(overlapping, other).take(max) }

    @Before fun reset() { ExerciseFeedbackStore.clear() }
    @After fun cleanup() { ExerciseFeedbackStore.clear() }

    @Test fun disabledLeavesTheExactUsualPickerOutput() {
        assertEquals(LiveTextPool.exercisesFor(sample, regular, 2), LiveTextPool.dailyExercisesFor(source, regular, 2))
    }

    @Test fun enabledAddsOneOriginalSentenceWithoutDuplication() {
        val choices = LiveTextPool.dailyExercisesFor(source, regular, 2, includeWordOrder = true)
        val chunks = choices.first()
        assertEquals(ArticleExerciseKind.WORD_ORDER, chunks.kind)
        assertEquals(sample, chunks.correctOrder.joinToString(" ") { chunks.options[it] })
        assertEquals(listOf(chunks, other), choices)
        assertEquals(listOf(chunks), LiveTextPool.dailyExercisesFor(source, regular, 1, includeWordOrder = true))
    }

    @Test fun noCandidateNoProvenanceOrAVideoNeverAddsAReconstruction() {
        listOf(source.copy(text = "Zu kurz."), source.copy(sourceUrl = ""), source.copy(sourceName = ""),
            source.copy(media = StudyMediaKind.VIDEO), source.copy(media = StudyMediaKind.PODCAST)).forEach {
            assertEquals(listOf(overlapping, other), LiveTextPool.dailyExercisesFor(it, regular, 3, includeWordOrder = true))
        }
        assertTrue(LiveTextPool.dailyExercisesFor(source, regular, 0, includeWordOrder = true).isEmpty())
    }

    @Test fun reconstructionFlaggedAsUnclearIsNotOfferedAgain() {
        val id = LiveTextPool.dailyExercisesFor(source, regular, 3, includeWordOrder = true).first().id
        ExerciseFeedbackStore.markFlagged(id)
        assertEquals(listOf(overlapping, other), LiveTextPool.dailyExercisesFor(source, regular, 3, includeWordOrder = true))
    }
}
