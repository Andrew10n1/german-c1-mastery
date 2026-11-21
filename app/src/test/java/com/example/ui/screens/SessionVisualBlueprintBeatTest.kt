package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.ContextTrack
import com.example.domain.model.PrioritizedRepoUnit
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SessionVisualBlueprintBeatTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun visualLessonThenRecallAndRealPuzzleRecordOnlyCompletedActivities() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val unit = C1CurriculumRepository(context).getRepoUnitById("s0-profile")!!
        val deck = unit.visualDeck!!
        val prioritized = PrioritizedRepoUnit(
            unit = unit, masteryPercent = 0, roiScore = 0f, isParetoVital20 = false,
            targetDifficultyTier = 1, visualDone = false, puzzleDone = false,
            bookDone = false, situationDone = false, completedStepsCount = 0, statusBadge = ""
        )
        val beat = DailySessionBeat(
            id = "visual-test", sectorNumber = 1, beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
            title = unit.title, controllerReason = "", estimatedMinutes = 5,
            targetPillar = unit.mappedPillar, repoUnit = prioritized
        )
        val recorded = mutableListOf<String>()
        val spoken = mutableListOf<String>()
        var completed = 0
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    SessionVisualBlueprintBeat(
                        beat = beat,
                        activeTrack = ContextTrack.GENERAL,
                        onSpeakPhrase = { spoken.add(it) },
                        onRecordStep = { id, step -> recorded.add("$id:$step") },
                        onSectorDone = { completed++ }
                    )
                }
            }
        }
        compose.onNodeWithText(deck.microCheck.prompt).assertDoesNotExist()
        compose.runOnIdle { assertTrue(recorded.isEmpty()) }

        repeat(deck.steps.size) {
            compose.onNodeWithTag("visual_next_idea").performScrollTo().performClick()
        }
        compose.runOnIdle { assertEquals(listOf("${unit.id}:VISUAL"), recorded) }
        compose.onNodeWithTag("visual_comparison_0").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(spoken.isNotEmpty()) }
        compose.onNodeWithTag("visual_to_recall").performScrollTo().performClick()
        // The concept and its example are no longer shown alongside the retrieval question.
        compose.onNodeWithText(deck.visualHook).assertDoesNotExist()
        val wrong = deck.microCheck.options.indices.first { it != deck.microCheck.correctIndex }
        compose.onNodeWithTag("visual_recall_$wrong").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("${unit.id}:VISUAL"), recorded) }
        compose.onNodeWithTag("visual_to_puzzle").performScrollTo().performClick()
        compose.onNodeWithTag("next_sector_btn").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("${unit.id}:VISUAL"), recorded) }

        deck.clausePuzzle.targetOrder.forEach { tile ->
            compose.onNodeWithText(tile).performScrollTo().performClick()
        }
        compose.onNodeWithText("Prüfen").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf("${unit.id}:VISUAL", "${unit.id}:PUZZLE"), recorded)
            assertTrue(spoken.contains(deck.clausePuzzle.targetOrder.joinToString(" ")))
            assertEquals(0, completed)
        }
        compose.onNodeWithTag("next_sector_btn").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, completed) }
    }
}
