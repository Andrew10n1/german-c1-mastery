package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.PlacementSkillBankLoader
import com.example.data.curriculum.PlacementSkillFlowPlan
import com.example.domain.engine.PlacementSkill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlacementSkillFlowPlanTest {
    private val bank get() = PlacementSkillBankLoader.load(ApplicationProvider.getApplicationContext())

    @Test
    fun shippedBank_loadsAndPlansFourPerSkill() {
        assertEquals(16, bank.items.size)
        val plan = PlacementSkillFlowPlan.build(bank, 1L, audioPlayable = { true })
        assertEquals(4, plan.questions.count { it.item.skill == PlacementSkill.LESEN })
        assertEquals(4, plan.questions.count { it.item.skill == PlacementSkill.HOEREN })
        assertEquals(4, plan.canDo.count { it.skill == PlacementSkill.SPRECHEN })
        assertEquals(4, plan.canDo.count { it.skill == PlacementSkill.SCHREIBEN })
    }

    @Test
    fun shuffledOptions_keepTheCorrectAnswerAndAreStablePerSeed() {
        val a = PlacementSkillFlowPlan.build(bank, 7L, { true })
        val b = PlacementSkillFlowPlan.build(bank, 7L, { true })
        assertEquals(a.questions.map { it.shuffledOptions }, b.questions.map { it.shuffledOptions })
        a.questions.forEach { q ->
            assertEquals(q.item.options[q.item.correctIndex], q.shuffledOptions[q.correctShuffledIndex])
            assertEquals(q.item.options.toSet(), q.shuffledOptions.toSet())
        }
    }

    @Test
    fun onlyPlayableAudioUnitsAreKept() {
        val plan = PlacementSkillFlowPlan.build(bank, 1L, audioPlayable = { it == "s0-diagnose" || it == "s1-explain" })
        val ids = plan.questions.filter { it.item.skill == PlacementSkill.HOEREN }.map { it.item.audioUnitId }
        assertTrue(ids.isNotEmpty() && ids.all { it == "s0-diagnose" || it == "s1-explain" })
    }

    @Test
    fun withoutAudio_noListeningQuestionsAreAsked() {
        val plan = PlacementSkillFlowPlan.build(bank, 1L, audioPlayable = { false })
        assertTrue(plan.questions.none { it.item.skill == PlacementSkill.HOEREN })
    }
}
