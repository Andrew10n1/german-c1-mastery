package com.example

import com.example.domain.engine.FinishDateEstimate
import com.example.domain.engine.FinishDateEstimator
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.RepoUnitContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2 Dec 2026, Instinct, lane G (scheduling).
 *
 * Pins `FinishDateEstimator`, the pace-based curriculum finish-date estimate.
 * The MASTER-SPEC honesty bar is the point of the class: it must report
 * InsufficientData rather than invent a date when the evidence is missing,
 * irregular or too slow to be meaningful, and its basis text must say the
 * estimate is a pace projection, never a proficiency claim. Invariants:
 *
 *  - no units, nothing left to do, fewer than two active days in the 28-day
 *    window, no in-window pace, or a horizon beyond a year all yield
 *    InsufficientData
 *  - a steady pace yields remaining / rate days with the target day and
 *    counts exposed
 *  - per-unit completed steps are clamped to the steps-per-unit budget
 *  - the German basis text disclaims any level or exam statement
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class FinishDateEstimatorTest {

    private val dayMs = 86_400_000L
    private val now = 1_800_000_000_000L
    private val todayEpochDay = now / dayMs

    private fun unit(id: String, completedSteps: Int) = PrioritizedRepoUnit(
        unit = RepoCurriculumUnit(
            id = id,
            stage = 1,
            stageTitle = "Stage",
            title = "Unit $id",
            objectives = emptyList(),
            contexts = emptyMap<ContextTrack, String>(),
            prerequisites = emptyList(),
            mappedPillar = C1Pillar.NOMINALISIERUNG,
            content = RepoUnitContent(
                reading = "", listening = "", expressions = emptyList(), grammar = "",
                question = "", options = emptyList(), correctOption = 0, explanation = "",
                controlledPrompt = "", controlledModel = "", speaking = "", interaction = "",
                writing = "", transfer = "", feedback = ""
            ),
            visualDeck = null,
            bookBridge = null,
            listeningEpisode = null
        ),
        masteryPercent = 0,
        roiScore = 0f,
        isParetoVital20 = false,
        targetDifficultyTier = 1,
        visualDone = false,
        puzzleDone = false,
        bookDone = false,
        situationDone = false,
        completedStepsCount = completedSteps,
        statusBadge = ""
    )

    @Test
    fun missingOrCompleteEvidenceYieldsInsufficientData() {
        assertEquals(FinishDateEstimate.InsufficientData,
            FinishDateEstimator.estimate(emptyList(), (0L..9).map { todayEpochDay - it }, now))
        assertEquals(FinishDateEstimate.InsufficientData,
            FinishDateEstimator.estimate(listOf(unit("a", 4)), (0L..9).map { todayEpochDay - it }, now))
        assertEquals(FinishDateEstimate.InsufficientData,
            FinishDateEstimator.estimate(listOf(unit("a", 2)), emptyList(), now))
        assertEquals(FinishDateEstimate.InsufficientData,
            FinishDateEstimator.estimate(listOf(unit("a", 2)), listOf(todayEpochDay), now))
    }

    @Test
    fun activityOutsideThe28DayWindowDoesNotCount() {
        val oldDays = (30L..40L).map { todayEpochDay - it }
        assertEquals(FinishDateEstimate.InsufficientData,
            FinishDateEstimator.estimate(listOf(unit("a", 2)), oldDays, now))
    }

    @Test
    fun steadyPaceProjectsRemainingStepsOverRate() {
        // 10 units x 4 steps = 40; 20 completed over 10 active days -> 2/day,
        // 20 remaining -> 10 days.
        val units = (1..5).map { unit("done$it", 4) } + (1..5).map { unit("open$it", 0) }
        val activeDays = (0L..9).map { todayEpochDay - it }
        val estimate = FinishDateEstimator.estimate(units, activeDays, now)
        assertTrue(estimate is FinishDateEstimate.Estimated)
        estimate as FinishDateEstimate.Estimated
        assertEquals(20, estimate.remainingSteps)
        assertEquals(20, estimate.completedSteps)
        assertEquals(2f, estimate.observedStepsPerActiveDay, 1e-6f)
        assertEquals(10, estimate.observedActiveDays)
        assertEquals(10, estimate.estimatedDaysRemaining)
        assertEquals(todayEpochDay + 10, estimate.targetEpochDay)
    }

    @Test
    fun perUnitCompletedStepsAreClampedToTheStepBudget() {
        // 99 stored steps on one unit clamp to the 4-step budget: nothing
        // remains, so the estimate is honest InsufficientData, not negative.
        val estimate = FinishDateEstimator.estimate(
            listOf(unit("a", 99)), (0L..4).map { todayEpochDay - it }, now
        )
        assertEquals(FinishDateEstimate.InsufficientData, estimate)
    }

    @Test
    fun horizonBeyondOneYearIsInsufficientData() {
        // 40 units (160 steps), 2 completed over 28 active days -> far beyond
        // the 365-day horizon.
        val units = listOf(unit("a", 2)) + (1..39).map { unit("u$it", 0) }
        val activeDays = (0L..27).map { todayEpochDay - it }
        assertEquals(FinishDateEstimate.InsufficientData,
            FinishDateEstimator.estimate(units, activeDays, now))
    }

    @Test
    fun basisTextDisclaimsAnyProficiencyClaim() {
        val units = (1..5).map { unit("done$it", 4) } + (1..5).map { unit("open$it", 0) }
        val activeDays = (0L..9).map { todayEpochDay - it }
        val estimate = FinishDateEstimator.estimate(units, activeDays, now) as FinishDateEstimate.Estimated
        assertTrue(estimate.basisDe.contains("keine Aussage"))
        assertTrue(estimate.basisDe.contains("Sprachniveau"))
    }
}
