package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.components.DsTopicInterestCard
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.appVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof: the Wirtschaft topic card with the Commons business photo and its credit (4 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class BusinessTopicCardShotTest : BeatShotTestBase() {
    @Test
    fun wirtschaftCardShowsCommonsCredit() {
        compose.setContent {
            GermanC1Theme {
                DsTopicInterestCard(topic = "Wirtschaft", selected = true, palette = appVibePalette(), onClick = {})
            }
        }
        settle()
        compose.onNodeWithText("Foto: Jorge Franganillo · CC BY 2.0").assertIsDisplayed()
        shot("business_topic_card")
    }
}
