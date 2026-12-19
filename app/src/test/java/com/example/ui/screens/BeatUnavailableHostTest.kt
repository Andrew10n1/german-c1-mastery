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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.SonareRobolectricTestRunner
import com.example.audio.NativeSpeedClips
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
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
class BeatUnavailableHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun missingLocalTaskAndMissingOriginalDiscloseDifferentLimitsAndOnlyOfferAnUnscoredAction() {
        val missingTask = DailySessionBeat("missing-task", 1, DailyBeatType.SRS_VOCAB_BURST,
            "Wörter festigen", "", 2, C1Pillar.RHETORIK)
        val tempo = missingTask.copy(id = "missing-clip", beatType = DailyBeatType.NATIVE_SPEED_ECHO,
            title = "Echtes Tempo", nativeSpeedClipId = "fixture-not-in-catalogue")
        val view = mutableStateOf(0)
        val actions = arrayListOf<String>()
        compose.runOnIdle { org.robolectric.RuntimeEnvironment.setFontScale(2f) }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    Column(Modifier.fillMaxSize().background(SonareColor.Canvas).verticalScroll(rememberScrollState())) {
                        if (view.value == 0) VisualBeatEmptyCard(missingTask, Color.Transparent) { actions.add("skip-task") }
                        else renderVisualTempoBeat(tempo, Color.Transparent,
                            onSkipStep = if (view.value == 1) ({ actions.add("skip-clip") }) else null,
                            suppliedCatalogue = NativeSpeedClips.EMPTY,
                            onComplete = { actions.add("incorrect-score") })
                    }
                }
            }
        }
        val proceed = compose.onNodeWithTag("beat_empty_advance")
        compose.onNodeWithTag("beat_empty_title").assertTextContains("Aufgabe nicht verfügbar").assertIsDisplayed()
        proceed.performScrollTo().assertTextContains("Ohne Wertung weiter").assertIsDisplayed()
        snap("01-task-unavailable")
        proceed.performClick()
        compose.runOnIdle { view.value = 1 }
        compose.onNodeWithTag("tempo_step_loading").assertDoesNotExist()
        compose.onNodeWithTag("tempo_step").assertDoesNotExist()
        compose.onNodeWithTag("beat_missing_clip_title").assertTextContains("Originalausschnitt nicht verfügbar").assertIsDisplayed()
        proceed.performScrollTo().assertTextContains("Ohne Wertung weiter").assertIsDisplayed()
        snap("02-clip-unavailable")
        proceed.performClick()
        compose.runOnIdle { view.value = 2 }
        proceed.assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("skip-task", "skip-clip"), actions) }
    }

    private fun snap(name: String) {
        val output = System.getProperty("sonare.host.beatUnavailableFrames")?.let(::File) ?: return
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
