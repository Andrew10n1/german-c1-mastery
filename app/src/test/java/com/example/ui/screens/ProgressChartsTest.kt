package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.engine.FsrsPersonalizationStore
import com.example.domain.engine.LevelHistoryStore
import com.example.domain.engine.ListeningTimeStore
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.domain.engine.ProgressSeries
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class ProgressChartsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val utc = TimeZone.getTimeZone("UTC")
    private val day = ProgressSeries.DAY_MS
    private val now = 20_795L * day + 12 * 3_600_000L

    private fun tmpDir() = File.createTempFile("verlauf", "dir").let { it.delete(); it.mkdirs(); it }

    @Test fun emptyHistoryShowsHonestEmptyStatesAndNoCharts() {
        val data = VerlaufData.load(tmpDir(), now, utc)
        compose.setContent { GermanC1Theme { VerlaufContent(data) } }
        compose.waitForIdle()
        listOf("retention", "listening", "level").forEach { tag ->
            compose.onNodeWithTag("verlauf_${tag}_empty", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("verlauf_${tag}_note", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("verlauf_${tag}_label", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("verlauf_${tag}_chart", useUnmergedTree = true).assertDoesNotExist()
        }
    }

    @Test fun enoughComparableDataDrawsAllThreeCharts() {
        val files = tmpDir()
        val fsrs = FsrsPersonalizationStore(File(files, "fsrs"))
        for (c in 1..12) {
            fsrs.appendReview("c$c", now - 20 * day, 3)
            fsrs.appendReview("c$c", now - 9 * day, 3)
            fsrs.appendReview("c$c", now - 1 * day, if (c % 4 == 0) 1 else 3)
        }
        val prog = File(files, "progress")
        ListeningTimeStore(prog).apply { add(20_794, 1200); add(20_788, 900) }
        LevelHistoryStore(prog).apply {
            append(now - 14 * day, -0.2, 0.3, "B2.2", true, coverageKey = "controlled-tasks-v2:HOEREN=4")
            append(now, 0.4, 0.3, "C1.1", true, coverageKey = "controlled-tasks-v2:HOEREN=4")
        }
        val data = VerlaufData.load(files, now, utc)
        compose.setContent { GermanC1Theme { VerlaufContent(data) } }
        compose.waitForIdle()
        listOf("retention", "listening", "level").forEach { tag ->
            compose.onNodeWithTag("verlauf_${tag}_chart", useUnmergedTree = true).assertExists()
            compose.onNodeWithTag("verlauf_${tag}_empty", useUnmergedTree = true).assertDoesNotExist()
        }
        compose.onNodeWithText("Letzte Einstufung: C1.1 (Schätzung)", useUnmergedTree = true).assertExists()
    }

    @Test fun legacyAndDisjointTasksDoNotDrawAConnectedLevelChart() {
        val files = tmpDir()
        val store = LevelHistoryStore(File(files, "progress"))
        store.append(now - 21 * day, -1.4, 0.1, "B1", true)
        store.append(now - 14 * day, -0.2, 0.15, "B2.2", true, coverageKey = "controlled-tasks-v2:HOEREN=4")
        store.append(now, 0.4, 0.2, "C1.1", true, coverageKey = "controlled-tasks-v2:SCHREIBEN=4")
        val data = VerlaufData.load(files, now, utc)
        compose.setContent { GermanC1Theme { VerlaufContent(data) } }
        compose.waitForIdle()
        assertEquals(3, store.load().size)
        assertEquals(ProgressSeries.State.NOT_ENOUGH, data.level.state)
        assertEquals(1, data.level.points.count { it.value != null })
        compose.onNodeWithTag("verlauf_level_chart", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun fortschrittEntryRevealsVerlauf() {
        compose.setContent {
            GermanC1Theme {
                FortschrittScreen(proficiencyProfile = ProficiencyProfileSnapshot(emptyList(), emptyList(), emptyList(), 0, 0L))
            }
        }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        compose.onNodeWithTag("verlauf_section", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("fortschritt_verlauf_entry").performScrollTo().performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("verlauf_section", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("verlauf_retention_panel", useUnmergedTree = true).assertExists()
    }

    @Test fun weekLabelAndNiceMax() {
        assertEquals("7.12.", weekLabel(20_794))
        assertEquals(10.0, niceMax(0.0), 0.0)
        assertEquals(60.0, niceMax(41.0), 0.0)
        assertTrue(niceMax(5000.0) >= 5000.0)
    }
}
