package com.example.ui.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class FehlerJournalScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun emptyJournalShowsHonestEmptyState() {
        compose.setContent {
            GermanC1Theme {
                FehlerJournalScreen(
                    digest = ErrorJournalEngine.digest(emptyList(), 1_000L),
                    stats = ErrorJournalEngine.stats(emptyList()),
                    onBack = {},
                )
            }
        }
        compose.onNodeWithText("Deine wiederkehrenden Muster.").assertExists()
        compose.onNodeWithText("Noch keine Einträge.").assertExists()
        compose.onNodeWithText("0 aktiv").assertExists()
    }

    @Test
    fun digestEntriesRenderWithGermanLabels() {
        var records = ErrorJournalEngine.record(
            emptyList(),
            MistakeObservation(
                MistakeCategory.GENDER_ARTICLE, MistakeSkill.WRITING,
                "die Termin", "der Termin", "Kontext", 1_000L,
            ),
        )
        records = ErrorJournalEngine.record(
            records,
            MistakeObservation(
                MistakeCategory.GENDER_ARTICLE, MistakeSkill.SPEAKING,
                "die Termin", "der Termin", "", 2_000L,
            ),
        )
        compose.setContent {
            GermanC1Theme {
                FehlerJournalScreen(
                    digest = ErrorJournalEngine.digest(records, 2_000L),
                    stats = ErrorJournalEngine.stats(records),
                    onBack = {},
                )
            }
        }
        compose.onNodeWithText("„die Termin“ → „der Termin“").assertExists()
        compose.onNodeWithText("GENUS").assertExists()
        compose.onNodeWithText("2× gesehen · Sprechen, Schreiben").assertExists()
        compose.onNodeWithText("Kommt in mehreren Fertigkeiten vor").assertExists()
        compose.onNodeWithText("1 aktiv").assertExists()
    }

    @Test
    fun backActionFires() {
        var back = false
        compose.setContent {
            GermanC1Theme {
                FehlerJournalScreen(
                    digest = emptyList(),
                    stats = ErrorJournalEngine.stats(emptyList()),
                    onBack = { back = true },
                )
            }
        }
        compose.onNodeWithTag("laneh-back").performClick()
        assertTrue(back)
    }
}
