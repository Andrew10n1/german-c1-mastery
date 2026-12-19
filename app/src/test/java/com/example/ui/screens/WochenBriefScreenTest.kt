package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
        compose.onNodeWithText("Lokal erstellt, ohne KI.").assertExists()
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
        compose.onNodeWithText("Von deinem KI-Coach geschrieben.").assertExists()
        compose.onNodeWithText("Lokal erstellt, ohne KI.").assertDoesNotExist()
    }

    @Test
    fun recapShowsEarnedMilestonesAndHonestMark() {
        val day = 86_400_000L
        val now = 1_000L * day
        val weekStart = now - 6 * day
        val recap = com.example.domain.weeklyletter.WeeklyRecapComposer.compose(
            observations = listOf(
                com.example.domain.engine.SkillAbilityEstimator.Observation(
                    com.example.domain.model.C1SkillDomain.SPEAKING, 64, 1f, weekStart + day, "QUIZ", "rule-v1"
                )
            ),
            fastSpeech = (1..5).map { com.example.domain.weeklyletter.WeeklyRecapComposer.FastSpeechAttempt(weekStart + it * day, 1.0f, 5, 5) },
            phrases = listOf(com.example.domain.weeklyletter.WeeklyRecapComposer.PhraseUse(3, weekStart / day + 1)),
            mistakes = emptyList(),
            weekStartMs = weekStart,
            nowMs = now,
        )
        compose.setContent {
            GermanC1Theme {
                WochenBriefScreen(letter = letter, onBack = {}, recap = recap)
            }
        }
        compose.onNodeWithTag("weekly_tab_recap").performClick()
        compose.onNodeWithText("2 Ergebnisse belegt.").assertExists()
        compose.onNodeWithText("Schnelle Sprache: 5 Diktatversuche").assertExists()
        compose.onNodeWithText("Erste Wendung sitzt").assertExists()
        compose.onNodeWithText("Keine Prüfungsnote und kein C1-Nachweis.", substring = true).assertExists()
        compose.onNodeWithTag("weekly_tab_letter").performClick()
        compose.onNodeWithText("Hallo Andrew,", substring = true).assertExists()
    }

    @Test
    fun emptyRecapSaysNothingWasMeasured() {
        val recap = com.example.domain.weeklyletter.WeeklyRecapComposer.compose(emptyList(), emptyList(), emptyList(), emptyList(), 0L, 1L)
        compose.setContent {
            GermanC1Theme {
                WochenBriefScreen(letter = letter, onBack = {}, recap = recap)
            }
        }
        compose.onNodeWithTag("weekly_tab_recap").performClick()
        compose.onNodeWithText("Noch keine Messdaten für diese Woche.", substring = true).assertExists()
    }
}
