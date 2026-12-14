package com.example

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.HiddenFeaturesGroup
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Feature switches (FeatureFlags.kt, 12 Dec 2026): defaults, storage, the ExamFeature alias and the hidden settings rows. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class FeatureFlagsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun clean() {
        context.getSharedPreferences(FeatureFlags.FILE, Context.MODE_PRIVATE).edit().clear().commit()
        FeatureFlags.resetOverrides()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences(FeatureFlags.FILE, Context.MODE_PRIVATE).edit().clear().commit()
        FeatureFlags.resetOverrides()
    }

    @Test
    fun everyFeatureStartsAtItsDefaultAndExamsShipOff() {
        Feature.entries.forEach { assertTrue(FeatureFlags.isEnabled(it) == it.defaultOn) }
        assertFalse(FeatureFlags.isEnabled(Feature.EXAMS))
        assertFalse(ExamFeature.enabled)
    }

    @Test
    fun keysAreUnique() {
        val keys = Feature.entries.map { it.key }
        assertTrue("duplicate feature key in $keys", keys.size == keys.toSet().size)
    }

    @Test
    fun storedSwitchSurvivesAReload() {
        FeatureFlags.set(context, Feature.EXAMS, true)
        FeatureFlags.resetOverrides()
        assertFalse(FeatureFlags.isEnabled(Feature.EXAMS))
        FeatureFlags.init(context)
        assertTrue(FeatureFlags.isEnabled(Feature.EXAMS))
        assertTrue(ExamFeature.enabled)
    }

    @Test
    fun examFeatureSetterIsMemoryOnly() {
        ExamFeature.enabled = true
        assertTrue(FeatureFlags.isEnabled(Feature.EXAMS))
        assertFalse(context.getSharedPreferences(FeatureFlags.FILE, Context.MODE_PRIVATE).contains(Feature.EXAMS.key))
        ExamFeature.enabled = false
        assertFalse(FeatureFlags.isEnabled(Feature.EXAMS))
    }

    @Test
    fun hiddenRowTurnsAFeatureOnAndStoresIt() {
        compose.setContent { GermanC1Theme { HiddenFeaturesGroup(palette = LocalVibePalette.current) } }
        compose.waitForIdle()
        compose.onNodeWithTag("settings_hidden_features").assertIsDisplayed()
        compose.onNodeWithText("Prüfungen").assertIsDisplayed()
        // Prüfungen is the first row; other flags also show "Aus".
        compose.onAllNodesWithText("Aus", useUnmergedTree = true)[0].performClick()
        compose.waitForIdle()
        assertTrue(FeatureFlags.isEnabled(Feature.EXAMS))
        assertTrue(context.getSharedPreferences(FeatureFlags.FILE, Context.MODE_PRIVATE).getBoolean(Feature.EXAMS.key, false))
        compose.onAllNodesWithText("An", useUnmergedTree = true)[0].assertIsDisplayed()
    }
}
