package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Render tests for `CollocationPartnerChoice` (29 Nov 2026, innovation
 * run). Pattern follows `GrammarDiagramsTest` / `VisualSessionBeatTest`:
 * Robolectric, `createAndroidComposeRule`, content inside `GermanC1Theme`.
 *
 * The tasks are built literally from verbatim bank values (see
 * `CollocationPartnerTaskTest` for the builder-certified versions) so
 * this file tests the component, not the builder: the wrong-tap task is
 * col_bild_002 ("Kritik üben", trap warning present), the correct-tap
 * task is col_bild_001 ("eine Untersuchung durchführen", no trap).
 *
 * NOT run here: no JDK/SDK in this workspace. CI is the arbiter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1080dp-h2400dp")
class CollocationPartnerChoiceTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // Infinite ambient animations (aurora wash, shimmer, hero drift) never
        // idle under an auto-advancing clock: waitForIdle spun ~5.9M attempts
        // until Espresso's 60s master idling policy threw AppNotIdleException
        // (2 Dec 2026 CI run). Freeze the clock like the other UI suites.
        compose.mainClock.autoAdvance = false
    }

    private val wrongTapTask = CollocationPartnerTask(
        cardId = "col_bild_002",
        frameBefore = "Kritik",
        frameAfter = "",
        correctPartner = "üben",
        options = listOf("üben", "bringen", "stellen", "leisten"),
        exampleDe = "Die Opposition übte scharfe Kritik an der Bildungsreform.",
        meaningEn = "to voice criticism",
        register = "Goethe C1 / Bildung & Wissenschaft",
        trapWarning = "Nicht ‚Kritik machen‘ – immer üben.",
        sourceLabel = "Kollokationsbank: col_bild_002"
    )

    private val correctTapTask = CollocationPartnerTask(
        cardId = "col_bild_001",
        frameBefore = "eine Untersuchung",
        frameAfter = "",
        correctPartner = "durchführen",
        options = listOf("durchführen", "treffen", "stellen", "leisten"),
        exampleDe = "Das Institut führte eine Untersuchung zur Lesekompetenz durch.",
        meaningEn = "to conduct an investigation/study",
        register = "Goethe C1 / Bildung & Wissenschaft",
        trapWarning = null,
        sourceLabel = "Kollokationsbank: col_bild_001"
    )

    @Test
    fun wrongFirstTap_locksAndRevealsTrapWarning() {
        compose.setContent {
            GermanC1Theme {
                CollocationPartnerChoice(
                    task = wrongTapTask,
                    audioController = null,
                    isDue = true,
                    retrievabilityPercent = 62
                )
            }
        }
        compose.onNodeWithTag("collocation_partner_choice").assertIsDisplayed()
        compose.onNodeWithText("Fällig · Abruf 62%").assertIsDisplayed()
        compose.onNodeWithTag("collocation_partner_trap").assertDoesNotExist()
        compose.onNodeWithTag("collocation_partner_option_bringen").performClick()
        // Frozen clock: the click's state change only recomposes on a frame.
        compose.mainClock.advanceTimeBy(200)
        compose.waitForIdle()
        // Wrong pick: trap warning + evidence appear, chosen chip is
        // marked "Nicht ganz", the correct partner is highlighted.
        compose.onNodeWithTag("collocation_partner_trap").assertIsDisplayed()
        compose.onNodeWithText("Nicht ‚Kritik machen‘ – immer üben.").assertIsDisplayed()
        compose.onNodeWithTag("collocation_partner_evidence").assertIsDisplayed()
        compose.onNodeWithText("Nicht ganz").assertIsDisplayed()
        compose.onNodeWithText("Richtig").assertIsDisplayed()
        // The lock: tapping the correct option afterwards changes
        // nothing — the trap is still shown, the wrong pick still marked.
        compose.onNodeWithTag("collocation_partner_option_üben").performClick()
        compose.mainClock.advanceTimeBy(200)
        compose.waitForIdle()
        compose.onNodeWithTag("collocation_partner_trap").assertIsDisplayed()
        compose.onNodeWithText("Nicht ganz").assertIsDisplayed()
    }

    @Test
    fun correctTap_revealsExampleAndNoListenButtonWithoutController() {
        compose.setContent {
            GermanC1Theme {
                CollocationPartnerChoice(
                    task = correctTapTask,
                    audioController = null,
                    isDue = false,
                    retrievabilityPercent = 90
                )
            }
        }
        compose.onNodeWithTag("collocation_partner_choice").assertIsDisplayed()
        compose.onNodeWithTag("collocation_partner_evidence").assertDoesNotExist()
        compose.onNodeWithTag("collocation_partner_option_durchführen").performClick()
        compose.mainClock.advanceTimeBy(200)
        compose.waitForIdle()
        // Correct pick: the attested example is revealed, no trap, the
        // chip is marked "Richtig".
        compose.onNodeWithTag("collocation_partner_evidence").assertIsDisplayed()
        compose.onNodeWithText(
            "„Das Institut führte eine Untersuchung zur Lesekompetenz durch.“"
        ).assertIsDisplayed()
        compose.onNodeWithText("Richtig").assertIsDisplayed()
        compose.onNodeWithTag("collocation_partner_trap").assertDoesNotExist()
        // No controller was passed, so there is no "Anhören" button at
        // all — never a fake audio state.
        compose.onNodeWithTag("collocation_partner_listen").assertDoesNotExist()
    }
}
