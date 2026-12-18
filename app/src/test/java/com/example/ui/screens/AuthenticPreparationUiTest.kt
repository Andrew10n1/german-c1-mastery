package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.SonareRobolectricTestRunner
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionPhase
import com.example.domain.model.C1Pillar
import com.example.ui.AuthenticAssessmentUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AuthenticPreparationUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun practiceOffersOneUnscoredActionAndWaitsForItsDurableAcknowledgment() {
        val stageId = "practice-stage"
        val beat = DailySessionBeat("prep", 2, DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
            "Das Hören vorbereiten", "Ohne Wertung", 1, C1Pillar.RHETORIK,
            authenticLessonId = "test-lesson", authenticLessonStageId = stageId,
            sessionPhase = SessionPhase.INPUT, authenticPracticeOnly = true)
        val state = mutableStateOf<AuthenticAssessmentUiState>(AuthenticAssessmentUiState.Idle)
        var unscoredRequests = 0
        var advances = 0
        compose.setContent {
            GermanC1Theme {
                AuthenticStageResponseCard(beat, state.value, Color.Magenta,
                    onSubmit = { _, _ -> error("No assessment may be submitted from preparation") },
                    onCompletePreparation = { unscoredRequests++ },
                    onAdvance = { advances++ })
            }
        }
        compose.onNodeWithText("Antwort bewerten").assertDoesNotExist()
        compose.onNodeWithTag("authentic_prepare_continue").performClick()
        compose.runOnIdle {
            assertEquals(1, unscoredRequests)
            assertEquals(0, advances)
            state.value = AuthenticAssessmentUiState.PreparationComplete("wrong-stage")
        }
        compose.runOnIdle {
            assertEquals(0, advances)
            state.value = AuthenticAssessmentUiState.PreparationComplete(stageId)
        }
        compose.runOnIdle { assertEquals(1, advances) }
    }
}
