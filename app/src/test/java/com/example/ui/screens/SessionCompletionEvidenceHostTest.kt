package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.SonareRobolectricTestRunner
import com.example.ui.ds.SonareColor
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w320dp-h640dp-xxhdpi")
class SessionCompletionEvidenceHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun skippedOnlyDoesNotClaimPracticeOrAskLearnerToWaitForAnEvaluation() {
        val completed = mutableStateOf(0)
        val actions = arrayListOf<String>()
        compose.runOnIdle { org.robolectric.RuntimeEnvironment.setFontScale(2f) }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    Column(Modifier.fillMaxSize().background(SonareColor.Canvas).verticalScroll(rememberScrollState())) {
                        StintCompletedCard(completedCount = completed.value, totalSectorsCount = 2,
                            overallIndexPercent = 83, adaptationSummary = null,
                            completedPillars = if (completed.value > 0) listOf("Wissenschaftliche Rhetorik") else emptyList(),
                            onBackToHome = { actions.add("home") }, onNextStint = { actions.add("next") },
                            onOpenEngine = { actions.add("settings") })
                    }
                }
            }
        }
        val recap = compose.onNodeWithTag("session_no_completed_tasks").assertIsDisplayed()
        compose.onNodeWithText("Sitzung beendet").assertIsDisplayed()
        compose.onNodeWithText("Sitzung geschafft").assertDoesNotExist()
        compose.onNodeWithTag("post_session_learned_card").assertDoesNotExist()
        compose.onNodeWithTag("post_session_diagnostic_card").assertDoesNotExist()
        compose.onNodeWithTag("open_coach_debrief_btn").assertDoesNotExist()
        compose.onNodeWithText("83%", substring = true).assertDoesNotExist()
        snap("01-skipped-only")
        compose.onNodeWithTag("finish_session_to_home_btn").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithTag("start_next_stint_btn").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Sitzungslänge und Planung anpassen").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(listOf("home", "next", "settings"), actions); completed.value = 1 }
        recap.assertDoesNotExist()
        compose.onNodeWithText("Sitzung beendet").assertExists()
        compose.onNodeWithText("Sitzung geschafft").assertDoesNotExist()
        compose.onNodeWithText("Wissenschaftliche Rhetorik").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ausdrücke begegnet", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Wichtigste Korrektur", substring = true).assertDoesNotExist()
        snap("02-completed-area-only")
        compose.runOnIdle { completed.value = 2 }
        compose.onNodeWithText("Sitzung geschafft").assertExists()
    }

    private fun snap(name: String) {
        val output = System.getProperty("sonare.host.completionEvidenceFrames")?.let(::File) ?: return
        check(output.isDirectory || output.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            File(output, "$name.png").outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            bitmap.recycle()
        }
    }
}
