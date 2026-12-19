package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.example.SonareRobolectricTestRunner
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionPhase
import com.example.domain.model.C1Pillar
import com.example.ui.ds.SonareColor
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w320dp-h640dp-xxhdpi")
class SessionHeaderLargeTextHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun whyStaysScrollableAndTheDisclosedReasonMatchesTheBeatAtTwoHundredPercent() {
        compose.runOnIdle { org.robolectric.RuntimeEnvironment.setFontScale(2f) }
        val rationale = "In diesem Schritt hörst du zuerst die zusammenhängende Aussage. Achte dann darauf, welche Wörter beim Sprechen verbunden werden. " +
            "Du kannst die Zeile wiederholen und dich am Original orientieren. Eine Wiederholung zählt nicht als Bewertung deiner Aussprache."
        val first = DailySessionBeat("listen", 1, DailyBeatType.NATIVE_SPEED_ECHO, "Natürliches Tempo", rationale,
            10, C1Pillar.RHETORIK, sessionPhase = SessionPhase.INPUT,
            sessionObjectiveDe = "Eine längere Aussage ohne zusätzliche Hinweise verstehen und anschließend genau auf Verbindungen im Satz achten.")
        val next = first.copy(id = "next", sectorNumber = 2, controllerReason = "Eine andere Begründung.", sessionPhase = SessionPhase.RETAIN)
        val active = mutableStateOf(first)
        var exits = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    var rationaleOpen by remember(active.value.id) { mutableStateOf(false) }
                    Column(Modifier.fillMaxSize().background(SonareColor.Canvas)) {
                        SessionHeader(listOf(first, next), active.value, 18, onExit = { exits += 1 },
                            rationaleOpen = rationaleOpen, onToggleRationale = { rationaleOpen = !rationaleOpen })
                        Box(Modifier.fillMaxWidth().weight(1f).testTag("fixture_activity")) {
                            Text("Lernaufgabe", color = SonareColor.TextPrimary)
                        }
                    }
                }
            }
        }
        val why = compose.onNodeWithTag("session_why_step")
        val activityHost = compose.onNodeWithTag("fixture_activity")
        val closedHeight = activityHost.fetchSemanticsNode().boundsInRoot.height
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Lesen / Verstehen").assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(2f, layouts.single().layoutInput.density.fontScale, .01f)
        snap("01-compact-closed")
        val phase = layouts.single()
        assertTrue("phase must stay readable", phase.lineCount <= 2 && !phase.didOverflowHeight &&
            (0 until phase.lineCount).all { line -> phase.getLineRight(line) <= phase.size.width + 1f })
        compose.onNodeWithContentDescription("Ca. 18 Minuten verbleibend").assertIsDisplayed()
        compose.onNodeWithContentDescription("Sitzung verlassen").assertIsDisplayed()
        why.performClick()
        val panel = compose.onNodeWithTag("session_why_step_content").assertIsDisplayed()
        assertTrue("reason panel must leave the current activity usable", activityHost.fetchSemanticsNode().boundsInRoot.height > closedHeight * .64f)
        snap("02-why-top")
        val axis = panel.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue("the long rationale needs a scroll range", axis.maxValue() > 0f)
        panel.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, axis.maxValue() + 1f) }
        compose.waitUntil { axis.value() >= axis.maxValue() - 1f }
        compose.onNodeWithTag("session_why_step_reason").assertIsDisplayed()
        snap("03-why-end")

        why.performClick()
        panel.assertDoesNotExist()
        assertEquals(0, exits)
        why.performClick()
        compose.runOnIdle { active.value = next }
        panel.assertDoesNotExist()
        compose.onNodeWithText("Schritt 2 von 2").assertIsDisplayed()
        compose.onNodeWithText("Behalten").assertIsDisplayed()
        why.performClick()
        compose.onNodeWithText("Eine andere Begründung.").assertExists()
        why.performClick()
        compose.onNodeWithContentDescription("Sitzung verlassen").performClick()
        assertEquals(1, exits)
    }

    private fun snap(name: String) {
        val output = System.getProperty("sonare.host.sessionHeaderFrames")?.let(::File) ?: return
        check(output.isDirectory || output.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(output, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
}
