package com.example.ui.screens

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.room.Room
import com.example.GermanC1AppRoot
import com.example.data.local.AppDatabase
import com.example.ui.MainViewModel
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Everyday-CI smoke proof: a fresh install reaches Heute without a wizard barrier. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class FirstInstallHomeSmokeTest {
    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test
    fun freshInstallShowsHeuteStartActionWithoutOnboardingGate() {
        val context = compose.activity.applicationContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val viewModel = MainViewModel(context as android.app.Application, db)
            compose.setContent {
                GermanC1Theme(darkTheme = true) {
                    GermanC1AppRoot(viewModel = viewModel)
                }
            }
            compose.waitUntil(timeoutMillis = 15_000) {
                compose.onAllNodesWithTag("start_session_btn").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("start_session_btn").assertExists()
        } finally {
            db.close()
        }
    }
}
