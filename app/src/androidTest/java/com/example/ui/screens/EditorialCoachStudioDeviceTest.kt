package com.example.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ui.ArenaUiState
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EditorialCoachStudioDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun coachSectionsKeepBackFixedAndTheLocalTrainingDraftDoesNotSubmit() {
        var submits = 0
        compose.setContent {
            var trainingOpen by remember { mutableStateOf(false) }
            EditorialCityCameraHost(if (trainingOpen) EditorialCityRoom.COACH_WORKBENCH else EditorialCityRoom.COACH_ROOM) {
                if (trainingOpen) {
                    AiTrainingScreen(DrillGenUiState.Error("Offline-Test"), TutorStreamUiState.Idle,
                        ArenaUiState(), {}, { submits++ }, {}, {}, {}, { trainingOpen = false })
                } else {
                    CoachHubScreen(onOpenAiTraining = { trainingOpen = true })
                }
            }
        }
        val back = compose.onNodeWithTag("coach_back").assertIsDisplayed()
        val firstBounds = back.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("coach_section_1").performClick().assertIsSelected()
        assertEquals(firstBounds, back.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("coach_section_0").performClick().assertIsSelected()
        compose.onNodeWithTag("coach_ai_training_btn").performScrollTo().performClick()
        val trainingBack = compose.onNodeWithTag("ai_training_back").assertIsDisplayed()
        assertEquals(firstBounds, trainingBack.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("ai_training_question").performScrollTo().performTextInput("Ein lokaler Test.")
        assertEquals(firstBounds, trainingBack.fetchSemanticsNode().boundsInRoot)
        assertEquals(0, submits)
        trainingBack.performClick()
        back.assertIsDisplayed()
    }
}
