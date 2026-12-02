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
        compose.waitUntil(timeoutMillis = 7_200) {
            compose.onAllNodesWithTag("sonare_welcome_start").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("sonare_welcome_start").performClick()
        // Wait for startup seeding + the control-state flow past its 120ms debounce.
        compose.waitUntil(timeoutMillis = 7_200) {
            compose.onAllNodesWithTag("start_session_btn").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("start_session_btn").assertExists()
        shot("nav_first_install_home")
        compose.onNodeWithTag("start_session_btn").performClick()
        // startSessionWithDuration -> prepareNewSession -> onReady -> navigate("session?startIndex=0")
        // 2 Dec 2026 (redesign): the session opens on a cover interstitial
        // (session_cover) whose Beginnen button starts the beat chrome.
        compose.waitUntil(timeoutMillis = 7_200) {
            compose.onAllNodesWithTag("session_cover_begin").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithTag("session_progress_bar").fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithTag("session_cover_begin").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("session_cover_begin").performClick()
        }
        val navigated = runCatching {
            compose.waitUntil(timeoutMillis = 7_200) {
                compose.onAllNodesWithTag("session_progress_bar").fetchSemanticsNodes().isNotEmpty()
            }
        }.isSuccess
        if (!navigated) {
            System.err.println("NAV DEBUG tree:\n" + compose.onRoot().printToString().take(4000))
        }
        // Destination proof: the stable session markers the worker keeps.
        compose.onNodeWithTag("session_progress_bar").assertExists()
        val headerFound = runCatching {
            compose.waitUntil(timeoutMillis = 2_400) {
                compose.onAllNodesWithText("TEIL 1 /", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        }.isSuccess
        if (!headerFound) {
            System.err.println("HEADER DEBUG tree:\n" + compose.onRoot().printToString().take(4000))
        }
        // First-step label on the real destination.
        compose.onNodeWithText("TEIL 1 /", substring = true).assertExists()
        shot("nav_session_after_first_install_start")
        db.close()
    }
}

