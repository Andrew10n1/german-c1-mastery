package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performSemanticsAction
import com.example.SonareRobolectricTestRunner
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Preview renders for the first-run surfaces (11 Dec 2026): welcome, personalisation flow, startup skeleton. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class OnboardingPreviewShotTest : BeatShotTestBase() {

    @Test fun welcome() {
        compose.setContent { GermanC1Theme { SonareWelcomeScreen(onStart = {}, onGoalChosen = {}) } }
        settle()
        shot("onboarding_welcome")
        compose.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
        settle()
        compose.onNodeWithTag("welcome_goal_20").assertIsDisplayed().performClick()
        settle()
        shot("onboarding_welcome_goal")
    }

    @Test fun skeleton() {
        compose.setContent { GermanC1Theme { AppStartupSkeleton() } }
        settle()
        shot("onboarding_skeleton")
    }

    @Test fun flow() {
        val options = listOf(
            LensOption("tech", "Technik und Ingenieurwesen", "Maschinen, Antriebe", LensPhotoPool[0]),
            LensOption("sport", "Fußball und Training", "Taktik, Trainer", LensPhotoPool[1]),
            LensOption("kultur", "Kultur und Medien", "Film, Museen", LensPhotoPool[2])
        )
        compose.setContent {
            GermanC1Theme {
                PersonalisationFlow(
                    options = options,
                    selected = setOf("tech", "sport"),
                    weights = mapOf("tech" to 85, "sport" to 25),
                    onToggle = {}, onWeight = { _, _ -> },
                    dayLines = listOf(
                        DayLine("08:10", "Lies: ein Text zu Technik", "Lesen"),
                        DayLine("12:30", "Hör: ein Gespräch zu Fußball", "Hören"),
                        DayLine("19:00", "Sprich: dein Alltag", "Sprechen")
                    ),
                    onFinish = {},
                    sentence = personalSentence(listOf("Technik", "Fußball"), emptyList(), null),
                    onSkip = {}
                )
            }
        }
        settle()
        shot("onboarding_flow_opening")
        compose.onNodeWithTag("flow_start").performClick(); settle(); settle()
        shot("onboarding_flow_dial")
        compose.onNodeWithText("Weiter").performClick(); settle(); settle()
        shot("onboarding_flow_mix")
        compose.onNodeWithTag("mix_next").performClick(); settle(); settle()
        compose.onNodeWithTag("flow_finish").assertIsDisplayed()
        shot("onboarding_flow_reveal")
    }
}
