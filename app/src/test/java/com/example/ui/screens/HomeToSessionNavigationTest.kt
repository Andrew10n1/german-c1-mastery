package com.example.ui.screens

import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.room.Room
import com.example.GermanC1AppRoot
import com.example.data.local.AppDatabase
import com.example.ui.MainViewModel
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * True first-install navigation proof, 26 Nov 2026, Instinct (parent-owned follow-up).
 * Untouched empty database + production MainViewModel constructor
 * (initializeBackgroundTasks=true), so the real startup path runs:
 * ensureInitialized() seeds baseline pillars/config -> controlState emits ->
 * home renders -> start button -> real NavHost -> session screen.
 * Destination proof uses the session wrapper's stable markers
 * (session_progress_bar tag, "TEIL 1 / N" first-step label), not temporary
 * redesign chrome (part4 header was removed again in part6).
 *
 * This is deliberately NOT a seeded-calibrated render: it verifies that a
 * first-install user can leave the startup skeleton and reach a session
 * with no manual seeding in the test. Complements RealContentShotTest, which
 * renders home and SessionPlayerScreen separately without navigation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeToSessionNavigationTest : BeatShotTestBase() {

    /** Settles and polls [condition]; returns as soon as it holds instead of burning the remaining iterations. */
    private fun pollUntil(maxIterations: Int, sleepMs: Long = 120L, condition: () -> Boolean): Boolean {
        repeat(maxIterations) {
            settle()
            if (condition()) return true
            if (sleepMs > 0L) Thread.sleep(sleepMs)
        }
        return condition()
    }

    @Test
    fun firstInstallStartOpensSessionThroughNavHost() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        // Production constructor: launchStartupJobs() runs ensureInitialized()
        // on Dispatchers.IO, seeding pillars/config exactly like a real install.
        val viewModel = MainViewModel(
            context.applicationContext as android.app.Application,
            db
        )
        compose.setContent {
            GermanC1Theme() {
                GermanC1AppRoot(viewModel = viewModel)
            }
        }
        // 2 Dec 2026 (redesign merge): first install opens on the skippable
        // SonareWelcomeScreen — dismiss it to reach home.
        pollUntil(60) { compose.onAllNodesWithTag("sonare_welcome_start").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("sonare_welcome_start").performClick()
        // 3 Dec 2026 (Instinct, lane I): new installs now see Dein Deutsch after the welcome;
        // "Später" (flow_skip) leaves it and reaches home.
        pollUntil(40) { compose.onAllNodesWithTag("flow_skip").fetchSemanticsNodes().isNotEmpty() }
        if (compose.onAllNodesWithTag("flow_skip").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("flow_skip").performClick()
        }
        // Wait for startup seeding + the control-state flow past its 120ms debounce.
        pollUntil(60) { compose.onAllNodesWithTag("start_session_btn").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("start_session_btn").assertExists()
        shot("nav_first_install_home")
        compose.onNodeWithTag("start_session_btn").performClick()
        // startSessionWithDuration -> prepareNewSession -> onReady -> navigate("session?startIndex=0")
        // 2 Dec 2026 (redesign): the session opens on a cover interstitial
        // (session_cover) whose Beginnen button starts the beat chrome.
        pollUntil(60) {
            compose.onAllNodesWithTag("session_cover_begin").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithTag("session_progress_bar").fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithTag("session_cover_begin").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("session_cover_begin").performClick()
        }
        val navigated = pollUntil(60) { compose.onAllNodesWithTag("session_progress_bar").fetchSemanticsNodes().isNotEmpty() }
        if (!navigated) {
            System.err.println("NAV DEBUG tree:\n" + compose.onRoot().printToString().take(4000))
        }
        // Destination proof: the stable session markers the worker keeps.
        compose.onNodeWithTag("session_progress_bar").assertExists()
        val headerFound = pollUntil(20, sleepMs = 0L) {
            compose.onAllNodesWithText("TEIL 1 /", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        if (!headerFound) {
            System.err.println("HEADER DEBUG tree:\n" + compose.onRoot().printToString().take(4000))
        }
        // First-step label on the real destination.
        compose.onNodeWithText("TEIL 1 /", substring = true).assertExists()
        shot("nav_session_after_first_install_start")
        // 2 Dec 2026 (Instinct, lane G): stop ViewModel work before closing
        // the database so its crash cannot leak into the next TestScope test.
        com.example.ui.shutdownMainViewModelForTest(viewModel)
        db.close()
    }
}

