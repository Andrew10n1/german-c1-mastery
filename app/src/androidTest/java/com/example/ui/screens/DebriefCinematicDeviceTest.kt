package com.example.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachFeedback
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DebriefCinematicDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun theNextLessonReplacesStaleAdviceWithBackStillUsableAtDoubleTextSize() {
        val resolved = mutableStateOf<String?>(null)
        var changed = 0
        var closed = 0
        val correction = "Wenn du einen Grund nennst, kannst du das Verb im Nebensatz ans Ende setzen. Dann bleibt der Satz für die Hörerin klar und vollständig."
        val debrief = CoachDebrief("Lokale Probe", "debrief-focus-fixture", 12,
            CoachFeedback("Gute Gliederung.", null, "Der Satz war klar.", correction, null, "Weiter üben."),
            emptyList(), emptyList(), nextSessionSummaryDe = "Alter Vorschlag")
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                EditorialCityCameraHost(EditorialCityRoom.COACH_ROOM) {
                    CoachDebriefScreen(debrief, onAccept = { changed++ }, onAdjust = { changed++ },
                        onDisagree = { changed++ }, onClose = { closed++ }, resolvedNextLessonTitle = resolved.value,
                        currentNextLessonPending = resolved.value == null)
                }
            }
        }
        val back = compose.onNodeWithTag("debrief_back").assertIsDisplayed()
        val position = back.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText(correction).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("debrief_next_pending").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("debrief_next_advice").assertDoesNotExist()
        compose.runOnIdle { resolved.value = "Echtes Tempo" }
        compose.onNodeWithTag("debrief_next_current").assertTextContains("Als Nächstes: Echtes Tempo")
        compose.onNodeWithTag("debrief_adjust").performScrollTo().performClick()
        assertEquals(position, back.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("debrief_save_adjustments").assertExists()
        compose.onNodeWithTag("debrief_accept").assertDoesNotExist()
        back.performClick()
        compose.onNodeWithTag("debrief_save_adjustments").assertDoesNotExist()
        compose.onNodeWithTag("debrief_accept").assertExists()
        assertEquals(0, changed)
        assertEquals(0, closed)
        back.performClick()
        assertEquals(1, closed)
    }

    @Test fun unavailableHistoryShowsTheRetryStateWithoutPresentingStaleAdvice() {
        val evidence = CoachDebrief("Lokale Probe", "debrief-history-fixture", 12,
            CoachFeedback("Gute Gliederung.", null, "Der Satz war klar.", null, null, "Weiter üben."),
            emptyList(), emptyList(), nextSessionSummaryDe = "Alter Vorschlag")
        var retries = 0
        compose.setContent {
            EditorialCityCameraHost(EditorialCityRoom.COACH_ROOM) {
                CoachDebriefScreen(evidence, onAccept = {}, onAdjust = {}, onDisagree = {}, onClose = {},
                    currentNextLessonPending = true, replyHistoryFailed = true, onReloadResponses = { retries++ })
            }
        }
        compose.onNodeWithTag("debrief_next_unavailable").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("debrief_next_pending").assertDoesNotExist()
        compose.onNodeWithTag("debrief_next_advice").assertDoesNotExist()
        compose.onNodeWithTag("debrief_reload_responses").performScrollTo().performClick()
        assertEquals(1, retries)
    }

    @Test fun reportsTheScoreSourceAndDoesNotTurnMissingAssessmentIntoZero() {
        val count = mutableStateOf(2)
        val skill = C1SkillDomain.LISTENING
        val evidence = CoachDebrief("Lokale Probe", "debrief-score-fixture", 12,
            CoachFeedback("Gute Gliederung.", null, "Der Satz war klar.", null, null, "Weiter üben."),
            emptyList(), listOf(skill), skillScores = mapOf(skill to 84), nextSessionSummaryDe = "Weiter üben.", scoredTaskCount = 2)
        compose.setContent {
            EditorialCityCameraHost(EditorialCityRoom.COACH_ROOM) {
                CoachDebriefScreen(evidence.copy(scoredTaskCount = count.value), onAccept = {}, onAdjust = {},
                    onDisagree = {}, onClose = {})
            }
        }
        compose.onNodeWithTag("debrief_score_source").assertTextContains("${skill.labelDe} · bester Fertigkeitswert")
        compose.onNodeWithTag("debrief_score_value").assertTextContains("84 %")
        compose.onNodeWithText("2 bewertete Aufgaben").assertExists()
        compose.runOnIdle { count.value = 0 }
        compose.onNodeWithTag("debrief_score_value").assertDoesNotExist()
        compose.onNodeWithTag("debrief_no_scored_tasks").assertExists()
    }
}
