package com.example

import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.FourThreeTwoSession
import com.example.domain.engine.PlannerInput
import com.example.domain.engine.ProductionAddOnType
import com.example.domain.engine.ProductionDosePolicy
import com.example.domain.engine.ProductionHistory
import com.example.domain.engine.SessionProfile
import com.example.domain.engine.ShortWriteSession
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4 Dec 2026, Instinct. Pins the production-dose policy and the two flow state machines. Pure JVM. */
class ProductionDoseTest {
    private val fresh = ProductionHistory()

    @Test fun shortSessionGetsNoAddOn() {
        assertNull(ProductionDosePolicy.recommend(SessionProfile.BALANCED, 10, emptyMap(), fresh))
    }

    @Test fun weakerSpeakingPicksFourThreeTwoWeakerWritingPicksShortWrite() {
        val spk = ProductionDosePolicy.recommend(SessionProfile.BALANCED, 30, mapOf(C1SkillDomain.SPEAKING to 0.7f, C1SkillDomain.WRITING to 0.4f), fresh)
        val wri = ProductionDosePolicy.recommend(SessionProfile.BALANCED, 30, mapOf(C1SkillDomain.SPEAKING to 0.3f, C1SkillDomain.WRITING to 0.6f), fresh)
        assertEquals(ProductionAddOnType.FOUR_THREE_TWO, spk?.type)
        assertEquals(ProductionAddOnType.SHORT_WRITE, wri?.type)
    }

    @Test fun profileDecidesWhenBothFit() {
        assertEquals(ProductionAddOnType.SHORT_WRITE, ProductionDosePolicy.recommend(SessionProfile.WRITING, 30, emptyMap(), fresh)?.type)
        assertEquals(ProductionAddOnType.FOUR_THREE_TWO, ProductionDosePolicy.recommend(SessionProfile.SPEAKING, 30, emptyMap(), fresh)?.type)
    }

    @Test fun weeklyDoseAndSpacingAreRespected() {
        val done = ProductionHistory(shortWritesThisWeek = 3, fourThreeTwoThisWeek = 1, daysSinceLastShortWrite = 1, daysSinceLastFourThreeTwo = 3)
        assertNull(ProductionDosePolicy.recommend(SessionProfile.BALANCED, 30, emptyMap(), done))
        val tooSoon = ProductionHistory(shortWritesThisWeek = 1, fourThreeTwoThisWeek = 0, daysSinceLastShortWrite = 0, daysSinceLastFourThreeTwo = 1)
        assertNull(ProductionDosePolicy.recommend(SessionProfile.BALANCED, 30, emptyMap(), tooSoon))
        val speakingWeek = ProductionHistory(fourThreeTwoThisWeek = 1, daysSinceLastFourThreeTwo = 2, shortWritesThisWeek = 3)
        assertEquals(ProductionAddOnType.FOUR_THREE_TWO, ProductionDosePolicy.recommend(SessionProfile.SPEAKING, 30, emptyMap(), speakingWeek)?.type)
    }

    @Test fun plannerLeavesLegacyBlueprintUntouchedWithoutHistory() {
        val legacy = DailySessionPlanner.build("Klima", "a1", "Article", PlannerInput())
        assertNull(legacy.productionAddOn)
        val withDose = DailySessionPlanner.build("Klima", "a1", "Article", PlannerInput(productionHistory = fresh))
        assertNotNull(withDose.productionAddOn)
        assertEquals(withDose.productionAddOn!!.reasonDe, withDose.phases.first { it.phase.id == "produce" }.objectiveDe)
        assertEquals(legacy.phases.map { it.minutes }, withDose.phases.map { it.minutes })
    }

    @Test fun shortWriteRequiresFeedbackThenRealRewrite() {
        val s = ShortWriteSession()
        assertFalse(s.submitDraft("  ", 60))
        assertTrue(s.submitDraft("Ich finde, dass die Stadt mehr Radwege braucht.", 240))
        assertFalse(s.submitRewrite("x"))              // feedback not shown yet
        assertTrue(s.feedbackShown())
        assertFalse(s.submitRewrite("Ich finde, dass die Stadt mehr Radwege braucht!")) // unchanged
        assertTrue(s.submitRewrite("Meiner Ansicht nach braucht die Stadt dringend mehr Radwege."))
        assertEquals(ShortWriteSession.Stage.DONE, s.stage)
        assertEquals(8 * 60f / 240, s.wordsPerMinute, 1e-3f)
        assertFalse(s.withinLength) // 8 words < 60
    }

    @Test fun shortWriteClampsElapsedToLimitAndDetectsTimeout() {
        val s = ShortWriteSession()
        assertFalse(s.timedOut(599)); assertTrue(s.timedOut(600))
        s.submitDraft("ein zwei drei", 9999)
        assertEquals(600, s.elapsedSeconds)
    }

    @Test fun fourThreeTwoRunsThreeRoundsAndReportsGain() {
        val s = FourThreeTwoSession("Homeoffice")
        assertEquals(240, s.currentLimitSeconds)
        assertNull(s.fluencyGain())
        assertTrue(s.completeRound(400, 240))   // 100 wpm
        assertTrue(s.completeRound(360, 180))   // 120 wpm
        assertEquals(1.2f, s.fluencyGain()!!, 1e-4f)
        assertFalse(s.isDone)
        assertTrue(s.completeRound(300, 120))   // 150 wpm
        assertTrue(s.isDone)
        assertEquals(1.5f, s.fluencyGain()!!, 1e-4f)
        assertFalse(s.completeRound(10, 10))    // no fourth round
    }

    @Test fun slowerLaterRoundShowsGainBelowOne() {
        val s = FourThreeTwoSession("Reisen")
        s.completeRound(400, 240); s.completeRound(200, 180)
        assertTrue(s.fluencyGain()!! < 1f)
        assertFalse(s.completeRound(-1, 10))
    }
}
