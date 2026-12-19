package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import com.example.domain.model.ContextTrack
import com.example.ai.GeminiApiKeyStore
import com.example.ui.theme.GermanC1Theme
import com.example.ui.ds.LocalSonareReveal
import java.io.File
import org.junit.Rule
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class ProfileEphemeralCredentialHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private val nonSecretFixture = "x".repeat(24)
    @Before fun useIsolatedEmptyKeyStore() { GeminiApiKeyStore.initialize(compose.activity.applicationContext) }
    private fun settle() {
        compose.waitForIdle()
        repeat(3) { compose.mainClock.advanceTimeBy(480); compose.waitForIdle() }
    }
    private fun toggle() { node("archive_settings_toggle").performScrollTo().performClick(); settle() }
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.profileFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }

    @Composable private fun Subject() {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalSonareReveal provides false) {
            GermanC1Theme {
                ProfileScreen(dailyGoalMinutes = 20, selectedTrack = ContextTrack.GENERAL, isAutoRotateTrack = true,
                    selectedInterests = emptySet(), learnerProfile = "", learnerDataDeletionError = null,
                    pendingOfflineAssessmentCount = 0, offlineAssessmentQueueError = null,
                    onSelectGoal = {}, onSelectTrack = {}, onToggleInterest = {}, onSaveLearnerProfile = {},
                    onRetryOfflineAssessments = {}, onDeleteAllLearnerData = {})
            }
        }
    }

    @Test fun restoredSettingsRetainOrdinaryDraftButNotTheUnsubmittedCredential() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Subject() }
        settle()
        toggle()
        node("settings_learner_context").performScrollTo().performTextInput("Mein Übungskontext")
        node("settings_gemini_key_field").performScrollTo().performTextInput(nonSecretFixture)
        settle()
        node("settings_gemini_key_field").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        node("settings_save_gemini_key").assertIsEnabled()
        restoration.emulateSavedInstanceStateRestore()
        settle()
        node("settings_save_gemini_key").assertIsNotEnabled()
        node("settings_learner_context").assertTextContains("Mein Übungskontext")
        node("settings_save_gemini_key").performScrollTo().performTouchInput { swipeUp() }
        settle()
        snap("01-profile-key-restored-empty-200")
    }

    @Test fun collapsingSettingsDiscardsOnlyTheUnsubmittedCredential() {
        compose.setContent { Subject() }
        settle()
        toggle()
        node("settings_learner_context").performScrollTo().performTextInput("Ein gewöhnlicher Entwurf")
        node("settings_gemini_key_field").performScrollTo().performTextInput(nonSecretFixture)
        settle()
        node("settings_save_gemini_key").assertIsEnabled()
        toggle()
        node("settings_gemini_key_field").assertDoesNotExist()
        toggle()
        node("settings_save_gemini_key").assertIsNotEnabled()
        node("settings_learner_context").assertTextContains("Ein gewöhnlicher Entwurf")
    }
}
