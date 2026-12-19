package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.domain.engine.HumanReviewQueue
import com.example.domain.engine.ReviewBank
import com.example.domain.engine.ReviewItem
import com.example.domain.engine.ReviewLine
import com.example.domain.engine.ReviewVerdict
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** 10 Dec 2026 (20/10 items 4 and 8): review swipe/buttons, leech remediation taps, retention presets. Fixtures are labelled test data. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class ReviewLeechRetentionUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val item = ReviewItem(
        "fixture_gr_1", ReviewBank.GRAMMAR, "Testthema",
        listOf(ReviewLine("Aufgabe", "Er wartet ___ eine Antwort."), ReviewLine("Richtig", "auf", emphasis = true))
    )
    private fun ui(today: List<ReviewItem>, done: Int = 0, last: String? = null) = HumanReviewUi(
        today, done, 5, HumanReviewQueue.Progress(623, 0, 0), HumanReviewQueue.Progress(162, 0, 0), last, 0
    )

    @Test fun reviewButtonsReportTheVerdict() {
        val got = mutableListOf<ReviewVerdict>()
        compose.setContent { GermanC1Theme { HumanReviewScreen(ui(listOf(item)), { _, v -> got += v }, {}, {}) } }
        compose.onNodeWithTag("review_approve").performScrollTo().performClick()
        compose.onNodeWithTag("review_flag").performScrollTo().performClick()
        assertEquals(listOf(ReviewVerdict.APPROVED, ReviewVerdict.NEEDS_FIX), got)
    }

    @Test fun swipingRightApprovesAndLeftFlags() {
        val got = mutableListOf<ReviewVerdict>()
        compose.setContent { GermanC1Theme { HumanReviewScreen(ui(listOf(item)), { _, v -> got += v }, {}, {}) } }
        compose.onNodeWithTag("review_card").performTouchInput { swipeRight() }
        compose.waitForIdle()
        assertEquals(listOf(ReviewVerdict.APPROVED), got)
    }

    @Test fun swipingLeftFlags() {
        val got = mutableListOf<ReviewVerdict>()
        compose.setContent { GermanC1Theme { HumanReviewScreen(ui(listOf(item)), { _, v -> got += v }, {}, {}) } }
        compose.onNodeWithTag("review_card").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(listOf(ReviewVerdict.NEEDS_FIX), got)
    }

    @Test fun emptyQueueShowsDoneAndUndoOnlyAfterADecision() {
        compose.setContent { GermanC1Theme { HumanReviewScreen(ui(emptyList(), done = 5, last = "x"), { _, _ -> }, {}, {}) } }
        compose.onNodeWithTag("review_done").assertExists()
        compose.onNodeWithTag("review_undo").performScrollTo().assertExists()
    }

    @Test fun leechCardRevealsThenReportsTheAnswer() {
        val answers = mutableListOf<Pair<String, Boolean>>()
        val card = LeechCardUi("fixture_c1", "Beispielwort", "example meaning", "Ein Beispielsatz.", "Nicht verwechseln.", 6, 1)
        compose.setContent { GermanC1Theme { LeechRemediationScreen(listOf(card), { id, ok -> answers += id to ok }, {}, {}) } }
        compose.onNodeWithTag("leech_streak_fixture_c1").assertExists()
        compose.onNodeWithTag("leech_reveal_fixture_c1").assertIsDisplayed().performClick()
        // 12 Dec 2026 (owner rule 1): the machine-written meaning carries its label.
        compose.onNodeWithTag("leech_meaning_provenance_fixture_c1").assertExists()
        compose.onNodeWithTag("leech_hit_fixture_c1").assertIsDisplayed().performClick()
        assertEquals(listOf("fixture_c1" to true), answers)
    }

    @Test fun retentionPresetReportsItsFraction() {
        var chosen = 0f
        compose.setContent { GermanC1Theme { RetentionSettingGroup(retention = 0.90f, onChange = { chosen = it }) } }
        compose.onNodeWithTag("retention_preset_95").assertIsDisplayed().performClick()
        assertEquals(0.95f, chosen, 1e-6f)
        compose.onNodeWithTag("retention_headline").assertExists()
    }

    @Test fun customRetentionKeepsItsValue() {
        compose.setContent { GermanC1Theme { RetentionSettingGroup(retention = 0.88f, onChange = {}) } }
        compose.onNodeWithTag("retention_note").assertTextContains("Eigener Wert: 88 %.", substring = true)
    }
}
