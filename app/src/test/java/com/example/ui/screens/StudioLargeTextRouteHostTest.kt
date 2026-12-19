package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.SonareRobolectricTestRunner
import com.example.ui.ds.LocalSonareReveal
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
@Config(sdk = [35], application = Application::class, qualifiers = "w320dp-h690dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioLargeTextRouteHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun visibleText(text: String) {
        val entry = compose.onNodeWithText(text, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        entry.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        // Android's text layout rounds the allocated width to a pixel. Check
        // painted line edges with a one-pixel tolerance, not its raw float flag.
        assertTrue("$text layouts=${layouts.map { it.size to it.lineCount }}", layouts.isNotEmpty())
        for (layout in layouts) {
            assertTrue("$text height", !layout.didOverflowHeight && layout.lineCount > 0)
            assertTrue("$text ends before its last character", layout.getLineEnd(layout.lineCount - 1, visibleEnd = true) == text.length)
            for (line in 0 until layout.lineCount) {
                assertTrue("$text line $line outside its width", !layout.isLineEllipsized(line) &&
                    layout.getLineLeft(line) >= -1f && layout.getLineRight(line) <= layout.size.width + 1f)
            }
        }
    }
    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.studioFrames")?.let(::File) ?: return
        check(out.isDirectory || out.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }

    @Test fun fullPracticeLabelsAndDueCountsFitAndReachTheirExactActions() {
        val actions = arrayListOf<String>()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalSonareReveal provides false) {
                GermanC1Theme {
                    StudioScreen(
                        dueReviews = 218, savedWords = 1234,
                        readingPassageTitle = null, readingPassageWordCount = null,
                        onStartSpeaking = { actions += "speaking" }, onStartListening = { actions += "listening" },
                        onStartReading = { actions += "reading-practice" }, onStartWriting = { actions += "writing" },
                        onReviewDue = { actions += "due-review" }, onOpenExam = { actions += "exam" },
                        onOpenCurriculum = { actions += "curriculum" }, onOpenRetell = { actions += "retell" },
                        onOpenFortschritt = { actions += "progress" }, onOpenProfile = { actions += "profile" },
                        onOpenCoach = { actions += "coach" }
                    )
                }
            }
        }
        visibleText("Was willst du heute üben?")
        visibleText("Vokabelkarten")
        visibleText("218 Karten fällig · 1234 gesammelt")
        visibleText("99+ fällig")
        snap("01-studio-reviews-200")
        node("studio_tool_review").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        node("studio_tool_fortschritt").performScrollTo().performClick()
        visibleText("Hörverstehen trainieren")
        node("studio_start_listening").performScrollTo().assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        snap("02-studio-skill-room-200")
        node("studio_start_listening").performClick()
        visibleText("Hörstelle und eigene Aufnahmen")
        node("studio_tool_retell").performScrollTo().performClick()
        visibleText("Leseverstehen trainieren")
        node("studio_start_reading").performScrollTo().performClick()
        assertEquals(listOf("due-review", "progress", "listening", "retell", "reading-practice"), actions)
    }
}
