package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.domain.model.ContextTrack
import com.example.domain.model.WritingPromptSpec
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real route and editor over one local synthetic prompt. No evaluation is submitted. */
@RunWith(AndroidJUnit4::class)
class EditorialWritingRoomDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun fixedBackThroughPromptDraftAndAssessmentFailure() {
        val restore = staticFramesRequestedByTestRunner
        staticFramesRequestedByTestRunner = false
        compose.mainClock.autoAdvance = false
        val prompt = WritingPromptSpec("qa-writing-room", "1", topic = "Synthetischer Schreibauftrag", promptDe = "Schreiben Sie einen kurzen Prüftext.",
            requiredRegister = "formell", minWords = 20, targetCollocations = emptyList(), trapCollocations = emptyList(), modelResponse = "",
            rubricVersion = "fixture", contextTrack = ContextTrack.GENERAL, difficulty = "Test")
        val assessment = mutableStateOf<WritingEvalUiState>(WritingEvalUiState.Idle)
        var routeExits = 0
        var requested = 0
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve("sonare-writing-room-witness")
        check(dir.isDirectory || dir.mkdirs())
        fun save(name: String) {
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            dir.resolve("$name.png").outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
        try {
            compose.setContent {
                GermanC1Theme {
                    WritingRouteScreen(AdaptiveProductionEvalUiState.Idle, assessment.value,
                        onEvaluate = { _,_,_ -> requested += 1 }, onReset = {},
                        onEvaluateWriting = { _,_,_,_ -> requested += 1 }, onRetryWriting = null,
                        onSaveWritingSubmission = { _,_,_,_,_ -> }, onResetWritingEval = {},
                        onBack = { routeExits += 1 }, suppliedPrompts = listOf(prompt))
                }
            }
            compose.mainClock.advanceTimeBy(500)
            val back = compose.onNodeWithTag("writing_back_btn").assertIsDisplayed()
            val stable = back.fetchSemanticsNode().boundsInRoot
            val item = compose.onNodeWithText(prompt.topic)
            item.performScrollTo().assertIsDisplayed()
            save("01-prompt-before")
            item.performClick()
            compose.mainClock.advanceTimeBy(114)
            assertEquals(stable, back.fetchSemanticsNode().boundsInRoot)
            save("02-draft-mid")
            compose.mainClock.advanceTimeBy(450)
            compose.onNodeWithTag("writing_word_meter").performScrollTo().assertIsDisplayed()
            save("03-draft")
            // A synthetic host state: no paid/remote assessment and no learner data.
            compose.runOnIdle { assessment.value = WritingEvalUiState.Error("Nur lokaler Testfehler") }
            compose.mainClock.advanceTimeBy(410)
            assertEquals(stable, back.fetchSemanticsNode().boundsInRoot)
            compose.onNodeWithText("Nur lokaler Testfehler").performScrollTo().assertIsDisplayed()
            save("04-error")
            back.performClick()
            compose.mainClock.advanceTimeBy(490)
            item.assertIsDisplayed()
            compose.runOnIdle { assertEquals(0, routeExits); assertEquals(0, requested) }
            println("SONARE_WRITING_ROOM_WITNESS=PASS back=fixed prompts=returned assessment=not_submitted")
        } finally {
            staticFramesRequestedByTestRunner = restore
            compose.mainClock.autoAdvance = true
        }
    }
}
