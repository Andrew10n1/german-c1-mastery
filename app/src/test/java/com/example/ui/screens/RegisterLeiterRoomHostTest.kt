package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.domain.registerladder.RegisterLadder
import com.example.domain.registerladder.RegisterLevel
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class RegisterLeiterRoomHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private fun node(tag: String) = compose.onNodeWithTag(tag)

    private fun snap(name: String) {
        val output = System.getProperty("sonare.host.registerFrames")?.let(::File) ?: return
        check(output.isDirectory || output.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bmp))
            File(output, "$name.png").outputStream().use { check(bmp.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            bmp.recycle()
        }
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun realLaddersKeepShelfContextAndExactQuizAnswerAtDoubleType() {
        val entries = RegisterLadder.fullSpreadEntries()
        val first = entries.first()
        val firstQuestion = requireNotNull(RegisterLadder.quizItem(first.id, RegisterLevel.FORMAL))
        val wrong = firstQuestion.options.first { it != firstQuestion.correctOption }
        var exits = 0
        val restore = StateRestorationTester(compose)
        restore.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme { RegisterLeiterScreen(onBack = { exits++ }) }
            }
        }
        val back = node("laneh-back").assertIsDisplayed()
        val backAnchor = back.fetchSemanticsNode().boundsInRoot
        snap("01-register-shelf-200")
        node("register-phrase-${first.id}-FORMAL").performScrollTo().assertTextEquals(first.formal).assertIsDisplayed()
        node("register-details-${first.id}").performScrollTo().performClick()
        node("register-usage-${first.id}").performScrollTo().assertTextEquals(first.note).assertIsDisplayed()
        snap("02-register-usage-200")
        node("register-show-more").performScrollTo().performClick()
        val afterFirstPage = RegisterLadder.entries[REGISTER_PAGE_SIZE]
        node("register-entry-${afterFirstPage.id}").assertExists()
        node("register-start-quiz").performScrollTo()
        val shelfAnchor = node("register-start-quiz").fetchSemanticsNode().boundsInRoot
        node("register-start-quiz").performClick()
        node("register-question").assertIsDisplayed()
        node("register-option-$wrong").performScrollTo().performClick().assertIsNotEnabled()
        node("register-feedback").assertTextEquals("Passend wäre: ${firstQuestion.correctOption}").assertIsDisplayed()
        node("register-next").assertIsDisplayed()
        assertEquals(backAnchor, back.fetchSemanticsNode().boundsInRoot)
        snap("03-register-feedback-200")
        restore.emulateSavedInstanceStateRestore()
        node("register-feedback").assertTextEquals("Passend wäre: ${firstQuestion.correctOption}")
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(0, exits)
        assertEquals(shelfAnchor, node("register-start-quiz").assertTextEquals("Quiz fortsetzen").fetchSemanticsNode().boundsInRoot)
        node("register-usage-${first.id}").assertExists()
        node("register-entry-${afterFirstPage.id}").assertExists()
        node("register-start-quiz").performClick()
        node("register-feedback").assertTextEquals("Passend wäre: ${firstQuestion.correctOption}")
        node("register-next").performClick()
        entries.drop(1).forEachIndexed { offset, item ->
            val i = offset + 1
            val target = RegisterLevel.entries[i % RegisterLevel.entries.size]
            node("register-question").assertIsDisplayed()
            node("register-option-${item.expressionFor(target)}").performScrollTo().performClick()
            node("register-next").performClick()
        }
        node("register-quiz-total").assertTextEquals("${entries.size - 1} von ${entries.size} passend").assertIsDisplayed()
        snap("04-register-result-200")
        node("register-quiz-done").performClick()
        node("register-start-quiz").assertTextEquals("Quizergebnis ansehen").performClick()
        node("register-quiz-restart").performScrollTo().performClick()
        node("register-question").assertTextEquals("„${first.concept}“ · Formell?")
        node("register-feedback").assertDoesNotExist()
        back.performClick()
        back.performClick()
        assertEquals(1, exits)
    }
}
