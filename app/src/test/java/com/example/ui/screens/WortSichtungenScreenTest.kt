package com.example.ui.screens

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.domain.wordsightings.WordSighting
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class WortSichtungenScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun emptyStateIsHonest() {
        compose.setContent {
            GermanC1Theme {
                WortSichtungenScreen(sightings = emptyList(), onBack = {})
            }
        }
        compose.onNodeWithText("Deine Wörter in der Presse.").assertExists()
        compose.onNodeWithText("Noch keine Sichtungen.").assertExists()
    }

    @Test
    fun sightingsRenderLemmaSentenceAndSource() {
        val sightings = listOf(
            WordSighting(
                lemma = "Reform",
                matchedForm = "Reform",
                sentence = "Die Reform kommt erst nächstes Jahr.",
                source = "ZEIT",
                title = "Politik heute",
                feedItemId = "a1",
                publishedEpochSec = 1_764_000_000L,
            ),
        )
        compose.setContent {
            GermanC1Theme {
                WortSichtungenScreen(sightings = sightings, onBack = {})
            }
        }
        compose.onNodeWithTag("sighting_row_0").performScrollTo().performClick()
        compose.onNodeWithText("Reform").assertExists()
        compose.onNodeWithText("Die Reform kommt erst nächstes Jahr.").assertExists()
        compose.onNodeWithText("ZEIT · Politik heute", substring = true).assertExists()
    }

    @Test
    fun unparseableDateShowsNoDateInsteadOf1970() {
        val sightings = listOf(
            WordSighting(
                lemma = "Reform",
                matchedForm = "Reform",
                sentence = "Die Reform kommt.",
                source = "ZEIT",
                title = "Politik heute",
                feedItemId = "a1",
                publishedEpochSec = 0L,
            ),
        )
        compose.setContent {
            GermanC1Theme {
                WortSichtungenScreen(sightings = sightings, onBack = {})
            }
        }
        compose.onNodeWithText("ZEIT · Politik heute").assertExists()
        compose.onNodeWithText("1. Jan", substring = true).assertDoesNotExist()
    }

    @Test
    fun sightingWithUrlRendersSourceLink() {
        val sightings = listOf(
            WordSighting(
                lemma = "Reform",
                matchedForm = "Reform",
                sentence = "Die Reform kommt.",
                source = "ZEIT",
                title = "Politik heute",
                feedItemId = "a1",
                publishedEpochSec = 1_764_000_000L,
                sourceUrl = "https://example.com/a1",
            ),
        )
        compose.setContent {
            GermanC1Theme {
                WortSichtungenScreen(sightings = sightings, onBack = {})
            }
        }
        compose.onNodeWithTag("sighting_row_0").performScrollTo().performClick()
        compose.onNodeWithText("Quelle öffnen", substring = true).assertExists()
    }
}
