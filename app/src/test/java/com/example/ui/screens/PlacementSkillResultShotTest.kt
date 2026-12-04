package com.example.ui.screens

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.onNodeWithTag
import com.example.domain.engine.CanDoRating
import com.example.domain.engine.ObjectiveAnswer
import com.example.domain.engine.PlacementSkill
import com.example.domain.engine.PlacementSkillProfile
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for the five-row placement result (4 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class PlacementSkillResultShotTest : BeatShotTestBase() {
    @Test
    fun fiveRowsRender() {
        val profile = PlacementSkillProfile.build(
            objective = List(3) { ObjectiveAnswer(PlacementSkill.HOEREN, 3, it != 2) } +
                List(4) { ObjectiveAnswer(PlacementSkill.LESEN, 4, true) },
            canDo = listOf(
                CanDoRating(PlacementSkill.SPRECHEN, 3, 2), CanDoRating(PlacementSkill.SPRECHEN, 4, 1),
                CanDoRating(PlacementSkill.SCHREIBEN, 3, 1), CanDoRating(PlacementSkill.SCHREIBEN, 4, 0)
            ),
            grammarMastery = 58f,
            speakingRecordingScore = 52f
        )
        compose.setContent { GermanC1Theme { PlacementSkillResultScreen(profile, onContinue = {}) } }
        settle()
        compose.onNodeWithTag("placement_skill_row_HOEREN").assertExists()
        compose.onNodeWithTag("placement_skill_row_GRAMMATIK").assertExists()
        compose.onNodeWithTag("placement_skill_extra_SPRECHEN").assertExists()
        shot("placement_skill_result")
    }

    @Test
    fun emptyProfileRendersOpenRows() {
        val profile = PlacementSkillProfile.build(emptyList(), emptyList(), null)
        compose.setContent { GermanC1Theme { PlacementSkillResultScreen(profile, onContinue = {}) } }
        settle()
        compose.onNodeWithTag("placement_skill_summary").assertExists()
        shot("placement_skill_result_empty")
    }
}
