package com.example.ui.screens

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import com.example.GermanC1AppRoot
import com.example.data.local.AppDatabase
import com.example.ui.MainViewModel
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Everyday-CI smoke proof: a fresh install reaches Heute without a wizard barrier. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class FirstInstallHomeSmokeTest {
    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test
    fun freshInstallShowsHeuteStartActionWithoutOnboardingGate() {
        val context = compose.activity.applicationContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        var viewModel: MainViewModel? = null
        try {
            val vm = MainViewModel(context as android.app.Application, db)
            viewModel = vm
            compose.setContent {
                GermanC1Theme() {
                    GermanC1AppRoot(viewModel = vm)
                }
            }
            // 2 Dec 2026 (redesign): a fresh install opens on the skippable
            // SonareWelcomeScreen; click through it to reach Heute, exactly
            // like HomeToSessionNavigationTest does.
            compose.waitUntil(timeoutMillis = 60_000) {
                compose.onAllNodesWithTag("sonare_welcome_start").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("sonare_welcome_start").performClick()
            // 3 Dec 2026 (Instinct, lane I): Dein Deutsch follows the welcome on new installs; "Später" skips.
            compose.waitUntil(timeoutMillis = 60_000) {
                compose.onAllNodesWithTag("flow_skip").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("flow_skip").performClick()
            compose.waitUntil(timeoutMillis = 60_000) {
                compose.onAllNodesWithTag("start_session_btn").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("start_session_btn").assertExists()
        } finally {
            // 2 Dec 2026 (Instinct, lane G): stop ViewModel work before closing
            // the database so its crash cannot leak into the next TestScope test.
            viewModel?.let { com.example.ui.shutdownMainViewModelForTest(it) }
            db.close()
        }
    }
}
