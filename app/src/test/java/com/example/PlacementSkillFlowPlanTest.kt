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
        val plan = PlacementSkillFlowPlan.build(bank, 1L, audioPlayable = { false }, ttsAvailable = true)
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
    fun transcriptItemsNeedTts_andAudioUnitFallbackNeedsPlayableId() {
        val noTts = PlacementSkillFlowPlan.build(bank, 1L, audioPlayable = { true }, ttsAvailable = false)
        // shipped v3 items have transcripts only (no audioUnitId), so without TTS nothing is asked
        assertTrue(noTts.questions.none { it.item.skill == PlacementSkill.HOEREN })
        val fallbackBank = PlacementSkillBankLoader.Bank(
            listOf(PlacementSkillBankLoader.SkillItem("h", PlacementSkill.HOEREN, 1, null, "s0-diagnose", null, "p", listOf("a", "b", "c", "d"), 0, "e")),
            bank.canDo
        )
        assertEquals(1, PlacementSkillFlowPlan.build(fallbackBank, 1L, audioPlayable = { it == "s0-diagnose" }).questions.size)
        assertEquals(0, PlacementSkillFlowPlan.build(fallbackBank, 1L, audioPlayable = { false }).questions.size)
    }

    @Test
    fun withoutAudio_noListeningQuestionsAreAsked() {
        val plan = PlacementSkillFlowPlan.build(bank, 1L, audioPlayable = { false })
        assertTrue(plan.questions.none { it.item.skill == PlacementSkill.HOEREN })
    }
}
