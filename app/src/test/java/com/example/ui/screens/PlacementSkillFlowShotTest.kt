package com.example.ui.screens

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.curriculum.PlacementSkillBankLoader
import com.example.data.curriculum.PlacementSkillFlowPlan
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Flow proof: answer every question, rate every can-do, land on the five-row result (4 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class PlacementSkillFlowShotTest : BeatShotTestBase() {
    /** The tiles are taller now, so scroll to a node before tapping (clock must run for scrolling). */
    private fun tap(tag: String) {
        compose.mainClock.autoAdvance = true
        try { compose.onNodeWithTag(tag).performScrollTo(); compose.onNodeWithTag(tag).performClick() } finally { compose.mainClock.autoAdvance = false }
    }

    @Test
    fun flowRunsToResult() {
        val bank = PlacementSkillBankLoader.load(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        val plan = PlacementSkillFlowPlan.build(bank, 3L, audioPlayable = { true }, ttsAvailable = true)
        var finished = false
        compose.setContent { GermanC1Theme { PlacementSkillFlowScreen(grammarMastery = 55f, onFinished = { finished = true }, playAudio = {}, playableAudioIds = emptySet(), plan = plan) } }
        settle()
        shot("placement_flow_question")
        repeat(plan.questions.size) {
            tap("placement_skill_option_0"); settle()
            tap("placement_skill_next"); settle()
        }
        shot("placement_flow_cando")
        repeat(plan.canDo.size) { tap("placement_skill_rate_1"); settle() }
        compose.onNodeWithTag("placement_skill_result").assertExists()
        shot("placement_flow_result")
        tap("placement_skill_continue"); settle()
        assertTrue(finished)
    }
}
