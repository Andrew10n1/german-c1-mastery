package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.domain.weeklyletter.WeeklyLetterComposer
import com.example.domain.weeklyletter.WeeklyLetterContext
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class WochenBriefScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val letter = WeeklyLetterComposer.compose(
        WeeklyLetterContext(
            learnerName = "Andrew",
            weekLabel = "KW 49",
            sessionsCompleted = 5,
            minutesLearned = 140,
            wordsSaved = 23,
            mistakesNew = 4,
            mistakesMastered = 2,
            topMistakeThemes = listOf("Genus"),
            nextWeekFocus = "Hörverstehen: Nachrichten",
        ),
    )

    @Test
    fun rendersSubjectAndBody() {
        compose.setContent {
            GermanC1Theme {
                WochenBriefScreen(letter = letter, onBack = {})
            }
        }
        compose.onNodeWithText("Dein Wochenbrief").assertExists()
        compose.onNodeWithText("KW 49 · Lokal erstellt, ohne KI.").assertExists()
        compose.onNodeWithText("Hallo Andrew,", substring = true).assertExists()
        compose.onNodeWithText("Hörverstehen: Nachrichten", substring = true).assertExists()
    }

    @Test
    fun aiLetterIsNotLabeledOffline() {
        compose.setContent {
            GermanC1Theme {
                WochenBriefScreen(letter = letter.copy(offlineFallback = false), onBack = {})
            }
        }
        compose.onNodeWithText("KW 49 · Von deinem KI-Coach geschrieben.").assertExists()
        compose.onNodeWithText("KW 49 · Lokal erstellt, ohne KI.").assertDoesNotExist()
    }
}
