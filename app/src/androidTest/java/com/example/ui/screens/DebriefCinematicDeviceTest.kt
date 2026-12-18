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
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DebriefCinematicDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun theNextLessonReplacesStaleAdviceWithBackStillUsableAtDoubleTextSize() {
        val resolved = mutableStateOf<String?>(null)
        var changed = 0
        val correction = "Wenn du einen Grund nennst, kannst du das Verb im Nebensatz ans Ende setzen. Dann bleibt der Satz für die Hörerin klar und vollständig."
        val debrief = CoachDebrief("Lokale Probe", "debrief-focus-fixture", 12,
            CoachFeedback("Gute Gliederung.", null, "Der Satz war klar.", correction, null, "Weiter üben."),
            emptyList(), emptyList(), nextSessionSummaryDe = "Alter Vorschlag")
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                EditorialCityCameraHost(EditorialCityRoom.COACH_ROOM) {
                    CoachDebriefScreen(debrief, onAccept = { changed++ }, onAdjust = { changed++ },
                        onDisagree = { changed++ }, onClose = {}, resolvedNextLessonTitle = resolved.value,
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
        assertEquals(0, changed)
    }
}
