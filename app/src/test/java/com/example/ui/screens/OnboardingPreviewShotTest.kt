package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performSemanticsAction
import com.example.SonareRobolectricTestRunner
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.forceAnimationsUnderRobolectric
import org.junit.Assert.assertEquals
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

    @Test fun leadCameraStaysAliveWhileTheSkipControlHoldsItsPosition() = leadCameraProof(1f, "normal")

    @Test
    @Config(qualifiers = "w320dp-h780dp-xxhdpi")
    fun leadCameraKeepsTheSkipControlAtDoubleText() = leadCameraProof(2f, "200")

    private fun leadCameraProof(scale: Float, frameLabel: String) {
        fun shotName(stem: String) = "onboarding_root_camera_${frameLabel}_$stem"
        val section = mutableStateOf(0)
        val options = listOf(LensOption("technik", "Technik", "Werkzeuge und Ideen", LensPhotoPool[0]))
        val before = forceAnimationsUnderRobolectric
        forceAnimationsUnderRobolectric = true
        try {
            compose.setContent {
                GermanC1Theme {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalSonareReveal provides true,
                        LocalDensity provides Density(density.density, scale)) {
                        val room = when (section.value) {
                            0 -> EditorialCityRoom.FIRST_DOOR
                            1 -> EditorialCityRoom.FIRST_LENS
                            else -> EditorialCityRoom.TODAY
                        }
                        EditorialCityCameraHost(room) {
                            when (section.value) {
                                0 -> SonareWelcomeScreen(onStart = { section.value = 1 }, onGoalChosen = { error("No goal was chosen") })
                                1 -> PersonalisationFlow(options, emptySet(), emptyMap(), {}, { _, _ -> }, emptyList(),
                                    onFinish = { section.value = 2 }, onSkip = { section.value = 2 })
                                else -> Unit
                            }
                        }
                    }
                }
            }
            settle()
            stageFrame(shotName("welcome"))
            compose.onNodeWithTag("sonare_welcome_start").assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
            // Drain the click and the new scene's first layout before sampling the lens tween.
            repeat(5) {
                compose.mainClock.advanceTimeByFrame()
                compose.waitForIdle()
            }
            compose.onNodeWithTag("flow_opening").assertIsDisplayed()
            compose.mainClock.advanceTimeBy(135)
            compose.waitForIdle()
            stageFrame(shotName("entry_mid"))
            compose.mainClock.advanceTimeBy(600)
            compose.waitForIdle()
            val skip = compose.onNodeWithTag("flow_skip").assertIsDisplayed()
            val atRest = skip.fetchSemanticsNode().boundsInRoot
            stageFrame(shotName("entry_end"))
            compose.onNodeWithTag("flow_start").assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
            repeat(5) {
                compose.mainClock.advanceTimeByFrame()
                compose.waitForIdle()
            }
            compose.onNodeWithTag("objektiv_picker").assertIsDisplayed()
            compose.mainClock.advanceTimeBy(130)
            compose.waitForIdle()
            assertEquals(atRest, skip.fetchSemanticsNode().boundsInRoot)
            stageFrame(shotName("topics_mid"))
            settle()
            assertEquals(atRest, skip.fetchSemanticsNode().boundsInRoot)
            stageFrame(shotName("topics_end"))
            skip.performSemanticsAction(SemanticsActions.OnClick)
            settle()
            // This mounted fixture owns the callbacks, not the learner-state navigation or dock.
            compose.runOnIdle { assertEquals(2, section.value) }
        } finally { forceAnimationsUnderRobolectric = before }
    }

    private fun stageFrame(name: String) = compose.runOnIdle {
        val target = java.io.File("build/screenshots").apply { mkdirs() }.resolve("$name.png")
        val view = compose.activity.window.decorView
        val frame = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            view.draw(android.graphics.Canvas(frame))
            target.outputStream().use { check(frame.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
        } finally { frame.recycle() }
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
