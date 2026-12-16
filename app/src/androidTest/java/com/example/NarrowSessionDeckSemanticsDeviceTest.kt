package com.example

import android.content.ContentValues
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.provider.MediaStore
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Narrow native app semantics witness. No scripted swipe/tap coordinates or publisher input. */
@RunWith(AndroidJUnit4::class)
class NarrowSessionDeckSemanticsDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private fun exists(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true)
        .fetchSemanticsNodes().isNotEmpty()

    private fun enterActualDailySession() {
        compose.waitUntil(45_000) {
            if (exists("start_session_btn")) return@waitUntil true
            for (label in listOf("Später", "Sonare öffnen", "Beginnen", "Überspringen", "Fertig")) {
                val node = compose.onAllNodes(hasText(label) and hasClickAction())
                if (node.fetchSemanticsNodes().size == 1) {
                    node[0].performClick()
                    break
                }
            }
            false
        }
        compose.onNodeWithTag("start_session_btn").performScrollTo().assertIsDisplayed().performClick()
        compose.waitUntil(20_000) { exists("session_cover_begin") }
        compose.onNodeWithTag("session_cover_begin").assertIsDisplayed().performClick()
        compose.waitUntil(25_000) { exists("visual_lesson_deck") && exists("session_skip") }
    }

    private fun deck() {
        val context = instrumentation.targetContext
        val module = C1CurriculumRepository.getInstance(context).getModulesForPillar(C1Pillar.RHETORIK)
            .single { it.id == "mod_rhetorik" }
        val checkpoint = requireNotNull(module.slides.first().checkpoint)
        var phases = 0
        while (!exists("visual_step_CHECK") && phases < 9) {
            val next = compose.onNodeWithTag("visual_deck_next", useUnmergedTree = true)
            next.performScrollTo().assertIsDisplayed().assert(hasClickAction())
            if (phases == 0) {
                val hasFocusAction = next.fetchSemanticsNode().config.getOrNull(SemanticsActions.RequestFocus) != null
                var focusRequested = false
                if (hasFocusAction) next.performSemanticsAction(SemanticsActions.RequestFocus) { focusRequested = it() }
                android.util.Log.i("DeckSemanticsProof", "first deck control displayed; focusAction=$hasFocusAction requested=$focusRequested")
                save("narrow-deck-next", requireNotNull(instrumentation.uiAutomation.takeScreenshot()))
            }
            next.performClick()
            compose.waitForIdle()
            phases++
        }
        assertTrue("current local deck reached its actual CHECK content in $phases phases", exists("visual_step_CHECK"))
        compose.onNodeWithText(checkpoint.prompt).performScrollTo().assertIsDisplayed()
        save("narrow-deck-check-prompt", requireNotNull(instrumentation.uiAutomation.takeScreenshot()))
        val expected = hasText(checkpoint.options[checkpoint.correctIndex])
        val choice = compose.onNode(hasClickAction() and (expected or hasAnyDescendant(expected)))
        choice.performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Richtig ·", substring = true).performScrollTo().assertIsDisplayed()
        save("narrow-deck-correct-feedback", requireNotNull(instrumentation.uiAutomation.takeScreenshot()))
        android.util.Log.i("DeckSemanticsProof", "PASS deck visible controls, authored checkpoint and feedback reached by semantics; phases=$phases")
    }

    private fun skip() {
        val initial = hasText("SCHRITT 1 VON 4", substring = true, ignoreCase = true)
        val nextStep = hasText("SCHRITT 2 VON 4", substring = true, ignoreCase = true)
        assertTrue("still at the original step before opening skip", compose.onAllNodes(initial).fetchSemanticsNodes().isNotEmpty())
        val skip = compose.onNodeWithTag("session_skip").assertIsDisplayed()
        skip.assert(hasText("Überspringen", ignoreCase = true)).performClick()
        // Do not wait for screenshots or recycle coordinates when the armed label reflows.
        val armed = compose.onNode(hasTestTag("session_skip") and hasText("Wirklich überspringen?"))
        armed.assertIsDisplayed().assert(hasClickAction())
        val armedPixels = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            armed.performClick()
            compose.waitUntil(15_000) { compose.onAllNodes(nextStep).fetchSemanticsNodes().isNotEmpty() }
            android.util.Log.i("DeckSemanticsProof", "PASS visible armed skip via semantics and next step observed")
        } finally {
            save("narrow-armed-skip", armedPixels)
        }
        save("narrow-after-skip", requireNotNull(instrumentation.uiAutomation.takeScreenshot()))
    }

    @Test fun realNarrowDeckAndArmedSkipAreReachableWithoutCoordinates() {
        val context = instrumentation.targetContext
        val c = context.resources.configuration
        val connectivity = checkNotNull(context.getSystemService(ConnectivityManager::class.java))
        assertNull("local semantics witness must not have device egress", connectivity.activeNetwork)
        assertTrue("expected about 320dp and 130% text, got ${c.screenWidthDp}dp/${c.fontScale}",
            c.screenWidthDp in 315..325 && c.fontScale in 1.29f..1.31f)
        enterActualDailySession()
        val deckResult = runCatching(::deck)
        if (deckResult.isFailure) {
            android.util.Log.w("DeckSemanticsProof", "BLOCKED deck: ${deckResult.exceptionOrNull()?.message}")
            runCatching { save("narrow-deck-blocked", requireNotNull(instrumentation.uiAutomation.takeScreenshot())) }
        }
        val skipResult = runCatching(::skip)
        if (skipResult.isFailure) {
            android.util.Log.w("DeckSemanticsProof", "BLOCKED skip: ${skipResult.exceptionOrNull()?.message}")
            runCatching { save("narrow-skip-blocked", requireNotNull(instrumentation.uiAutomation.takeScreenshot())) }
        }
        if (deckResult.isFailure || skipResult.isFailure) {
            throw AssertionError("deck=${deckResult.exceptionOrNull()} skip=${skipResult.exceptionOrNull()}",
                deckResult.exceptionOrNull() ?: skipResult.exceptionOrNull())
        }
    }

    private fun save(name: String, bitmap: Bitmap) {
        val resolver = instrumentation.targetContext.contentResolver
        try {
            val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sonare-narrow-semantics/")
            }))
            requireNotNull(resolver.openOutputStream(uri)).use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
}
