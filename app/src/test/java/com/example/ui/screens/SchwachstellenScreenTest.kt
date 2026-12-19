package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.settings.ErrorJournalStore
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.domain.errorjournal.WeakSpotQueue
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SchwachstellenScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val now = 1_000_000L

    private fun groups(): List<com.example.domain.errorjournal.WeakSpotGroup> {
        var records = emptyList<com.example.domain.errorjournal.MistakeRecord>()
        repeat(3) { i ->
            records = ErrorJournalEngine.record(
                records,
                MistakeObservation(MistakeCategory.CASE_ENDING, MistakeSkill.WRITING, "mit dem Freundin", "mit der Freundin", "", now - 100L + i),
            )
        }
        return WeakSpotQueue.build(records, emptyList(), now)
    }

    @Test
    fun emptyStateIsHonest() {
        compose.setContent { GermanC1Theme { SchwachstellenScreen(groups = emptyList(), onBack = {}) } }
        compose.onNodeWithTag("weakspot_empty").assertExists()
        compose.onNodeWithText("Keine offenen Schwachstellen").assertExists()
    }

    @Test
    fun listShowsReasonAndRoundMarksPair() {
        val corrects = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme { SchwachstellenScreen(groups = groups(), onBack = {}, persist = { r, change ->
                assertEquals(ErrorJournalStore.WeakSpotChange.CorrectPair, change)
                corrects += r.correctForm
                ErrorJournalStore.WeakSpotWrite.Saved(r.copy(consecutiveCorrect = 1))
            }) }
        }
        compose.onNodeWithTag("weakspot_reason_0", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("weakspot_start").performClick()
        compose.waitUntil(8_000) { compose.onAllNodesWithTag("weakspot_step").fetchSemanticsNodes().isNotEmpty() }
        // The correct option is whichever of the two buttons carries the right text; click both until answered.
        compose.onNodeWithText("mit der Freundin").performClick()
        compose.runOnIdle { assertEquals(listOf("mit der Freundin"), corrects) }
        compose.onNodeWithTag("weakspot_next").assertIsDisplayed().performClick()
        compose.onNodeWithTag("weakspot_done").assertExists()
    }

    @Test
    fun masteredHidesSpotAndCallsJournalApi() {
        val mastered = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme { SchwachstellenScreen(groups = groups(), onBack = {}, persist = { r, change ->
                assertEquals(ErrorJournalStore.WeakSpotChange.MarkMastered, change)
                mastered += r.key
                ErrorJournalStore.WeakSpotWrite.Saved(r.copy(mastered = true))
            }) }
        }
        compose.onNodeWithTag("weakspot_mastered_0").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(0, mastered.size) }
        compose.onNodeWithTag("weakspot_confirm_mastered_0").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, mastered.size) }
        compose.onNodeWithTag("weakspot_empty").assertExists()
    }
}
