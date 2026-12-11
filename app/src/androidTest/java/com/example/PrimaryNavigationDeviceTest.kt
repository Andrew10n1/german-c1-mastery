package com.example

import android.content.Intent
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real MainActivity shell with only synthetic text; no dependence on upstream feed success. */
@RunWith(AndroidJUnit4::class)
class PrimaryNavigationDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun await(tag: String) = compose.waitUntil(30_000) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    private fun back() = compose.activityRule.scenario.onActivity {
        it.onBackPressedDispatcher.onBackPressed()
    }

    @Test fun dockSwitchesAndKeepsExploreSelectionAndChannelBackStack() {
        await("nav_session")
        compose.onNodeWithTag("nav_session").assertIsSelected()
        compose.onNodeWithTag("nav_explore").performClick()
        compose.onNodeWithText("Videos", ignoreCase = true).performClick().assertIsSelected()
        compose.onNodeWithTag("nav_studio").performClick().assertIsSelected()
        compose.onNodeWithTag("studio_header").assertExists()
        compose.onNodeWithTag("nav_library").performClick().assertIsSelected()
        compose.onNodeWithTag("nav_explore").performClick().assertIsSelected()
        compose.onNodeWithText("Videos", ignoreCase = true).assertIsSelected()
        compose.onNodeWithTag("explore_feed").performScrollToIndex(1)
        compose.onNodeWithTag("explore_card_easy-german").performClick()
        await("podcasts")
        compose.onNodeWithTag("nav_explore").assertIsSelected()
        back()
        await("explore_feed")
        compose.onNodeWithTag("nav_session").performClick().assertIsSelected()
        compose.onNodeWithTag("heute_action_profil").assertExists()
    }

    @Test fun reminderAndShareOpenTheirDetailsAndBackReturnsToTheRightRoot() {
        await("nav_session")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fun launch(intent: Intent) = context.startActivity(intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        ))
        launch(Intent(context, MainActivity::class.java).apply {
            action = NavRoutes.ACTION_OPEN_REVIEWS
            putExtra(EXTRA_OPEN_DESTINATION, DEST_REVIEWS)
        })
        await("flashcards_overview")
        compose.onNodeWithTag("nav_session").assertDoesNotExist()
        back()
        await("nav_session")
        compose.onNodeWithTag("nav_session").assertIsSelected()

        launch(Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Ein Testsatz für die Navigation.")
        })
        await("meine_quellen_input")
        compose.onNodeWithTag("nav_explore").assertIsSelected()
        back()
        await("explore_feed")
    }
}
