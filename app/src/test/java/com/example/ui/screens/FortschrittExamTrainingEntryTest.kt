package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ROUTE_EXAM_TRAINING
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** The Prüfungstraining row in Fortschritt > Werkzeuge opens the exam training route (4 Dec 2026, Instinct). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class FortschrittExamTrainingEntryTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun pruefungstrainingRowReportsTheExamTrainingRoute() {
        // Exams are hidden by default (7 Dec 2026, Instinct; ExamFeature.kt): this test
        // proves the entry still works when the flag is flipped back on.
        com.example.ExamFeature.enabled = true
        try {
            val opened = mutableListOf<String>()
            compose.setContent { GermanC1Theme { FortschrittWerkzeugeCard(onOpenTool = { opened += it }) } }
            compose.waitForIdle()
            compose.onNodeWithTag("fortschritt_tool_Prüfungstraining").assertIsDisplayed().performClick()
            assertEquals(listOf(ROUTE_EXAM_TRAINING), opened)
        } finally {
            com.example.ExamFeature.enabled = false
        }
    }

    @Test
    fun examsHiddenByDefaultLeavesNoPruefungstrainingRow() {
        compose.setContent { GermanC1Theme { FortschrittWerkzeugeCard(onOpenTool = {}) } }
        compose.waitForIdle()
        compose.onNodeWithTag("fortschritt_tool_Prüfungstraining").assertDoesNotExist()
    }
}
