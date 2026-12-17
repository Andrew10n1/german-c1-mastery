package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.engine.CheckIn
import com.example.domain.engine.LevelHistoryStore
import com.example.domain.engine.ListeningTime
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.ProgressSeries
import com.example.domain.model.C1Pillar
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class CheckInCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val day = ProgressSeries.DAY_MS

    @Test fun cardHiddenWithoutBaseline() {
        compose.setContent { GermanC1Theme { CheckInCard(onStart = {}) } }
        compose.waitForIdle(); Thread.sleep(300); compose.waitForIdle()
        compose.onNodeWithTag("checkin_card").assertDoesNotExist()
    }

    @Test fun cardHiddenWhenLastMeasurementIsRecent() {
        val dir = ListeningTime.progressDir(compose.activity.filesDir)
        LevelHistoryStore(dir).append(System.currentTimeMillis() - 5 * day, 0.1, 0.3, "B2.2", true)
        compose.setContent { GermanC1Theme { CheckInCard(onStart = {}) } }
        compose.waitForIdle(); Thread.sleep(300); compose.waitForIdle()
        compose.onNodeWithTag("checkin_card").assertDoesNotExist()
    }

    @Test fun cardShownAfter28DaysAndStartsCheckIn() {
        val dir = ListeningTime.progressDir(compose.activity.filesDir)
        LevelHistoryStore(dir).append(System.currentTimeMillis() - 30 * day, 0.1, 0.3, "B2.2", true)
        var started = 0
        compose.setContent { GermanC1Theme { CheckInCard(onStart = { started++ }) } }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTagCount("checkin_card") > 0
        }
        compose.onNodeWithTag("checkin_card").assertIsDisplayed()
        compose.onNodeWithTag("checkin_start_btn", useUnmergedTree = true).performClick()
        assertEquals(1, started)
    }

    @Test fun cardBodyStatesTheAge() {
        assertTrue(checkInCardBody(CheckIn.Status.Due(33)).contains("33 Tage"))
    }

    @Test fun checkInResultShowsConfidenceRangeAndHonestNote() {
        val cat = PlacementCat.Summary(
            theta = 0.15f, standardError = 0.5f, band = PlacementCat.Band.B2_2, bandProbability = 0.5f,
            neighbourBand = PlacementCat.Band.C1_1, bandProbabilities = listOf(0f, 0.1f, 0.5f, 0.4f, 0f),
            answered = 14, realItems = 10, modelDraftedItems = 4, stopReason = PlacementCat.StopReason.BUDGET
        )
        val pillars = C1Pillar.entries.map {
            PlacementEngine.PlacedPillar(it, 50f, 10f, 2, 0.1f, 0.5f, PlacementCat.Band.B2_2, 2, 1, false)
        }
        val r = PlacementEngine.PlacementResult(pillars, 50f, true, cat)
        compose.setContent {
            GermanC1Theme { PlacementResultScreen(r = r, palette = LocalVibePalette.current, onFinished = {}, checkIn = true) }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("placement_confidence_range", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("checkin_result_note", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("placement_continue", useUnmergedTree = true).assertExists()
    }

    @Test fun verlaufLevelPanelShowsTheConfidenceRangeForKnownCoverage() {
        val day = ProgressSeries.DAY_MS
        val now = 20_795L * day + 12 * 3_600_000L
        val files = java.io.File.createTempFile("verl", "dir").let { it.delete(); it.mkdirs(); it }
        LevelHistoryStore(java.io.File(files, "progress")).apply {
            append(now - 14 * day, -0.2, 0.3, "B2.2", true, coverageKey = "controlled-tasks-v2:LESEN=5")
            append(now, 0.4, 0.5, "C1.1", true, coverageKey = "controlled-tasks-v2:LESEN=5")
        }
        val data = VerlaufData.load(files, now, java.util.TimeZone.getTimeZone("UTC"))
        compose.setContent { GermanC1Theme { VerlaufContent(data) } }
        compose.waitForIdle()
        compose.onNodeWithTag("verlauf_level_range", useUnmergedTree = true).assertExists()
    }

    @Test fun legacyLevelRowsStayOnDiskWithoutDisplayingAnUnscopedConfidenceRange() {
        val now = 20_795L * day + 12 * 3_600_000L
        val files = java.io.File.createTempFile("verl", "dir").let { it.delete(); it.mkdirs(); it }
        val store = LevelHistoryStore(java.io.File(files, "progress"))
        store.append(now - 14 * day, -0.2, 0.3, "B2.2", true)
        store.append(now, 0.4, 0.5, "C1.1", true)
        val data = VerlaufData.load(files, now, java.util.TimeZone.getTimeZone("UTC"))
        compose.setContent { GermanC1Theme { VerlaufContent(data) } }
        compose.waitForIdle()
        assertEquals(2, store.load().size)
        compose.onNodeWithTag("verlauf_level_range", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("verlauf_level_empty", useUnmergedTree = true).assertExists()
    }

    @Test fun zeroAnsweredCheckInOffersExitButNoBandOrConfidenceRange() {
        val result = PlacementCat.result(emptyList(), PlacementCat.State(seed = 90L))
        compose.setContent {
            GermanC1Theme { PlacementResultScreen(r = result, palette = LocalVibePalette.current, onFinished = {}, checkIn = true) }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("placement_no_evidence", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("placement_band", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("placement_confidence_range", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("placement_continue", useUnmergedTree = true).assertExists()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagCount(tag: String): Int =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
}
