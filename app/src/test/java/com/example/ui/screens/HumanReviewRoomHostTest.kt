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
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import com.example.data.curriculum.GrammarBankLoader
import com.example.data.curriculum.HumanReviewSources
import com.example.domain.engine.HumanReviewQueue
import com.example.domain.engine.HumanReviewStore
import com.example.domain.engine.ReviewBank
import com.example.domain.engine.ReviewItem
import com.example.domain.engine.ReviewLine
import com.example.domain.engine.ReviewVerdict
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class HumanReviewRoomHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temp = TemporaryFolder()
    private val now = Instant.parse("2026-12-19T04:25:00Z").toEpochMilli()
    private val zone = ZoneId.of("Europe/Berlin")
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun withBundledSources(): List<ReviewItem> {
        val ctx = RuntimeEnvironment.getApplication()
        val metadata = requireNotNull(System.getProperty("sonare.host.reviewAssets"))
        val add = android.content.res.AssetManager::class.java.getDeclaredMethod("addAssetPath", String::class.java)
        check((add.invoke(ctx.assets, metadata) as Int) > 0)
        return HumanReviewSources.load(ctx)
    }
    private fun snap(name: String) {
        val output = System.getProperty("sonare.host.reviewFrames")?.let(::File) ?: return
        check(output.isDirectory || output.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(output, "$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            image.recycle()
        }
    }

    @Test fun actualBanksWaitForExactWriteThenUndoOnlyTheAcknowledgedItem() {
        val bank = withBundledSources()
        assertEquals(623, bank.count { it.bank == ReviewBank.GRAMMAR })
        assertEquals(162, bank.count { it.bank == ReviewBank.SPEAKING })
        val queue = HumanReviewQueue.today(bank, emptyMap(), HumanReviewQueue.dayStartMs(now, zone))
        val first = queue.first()
        val next = queue[1]
        assertEquals(ReviewBank.SPEAKING, next.bank)
        val store = HumanReviewStore(temp.newFolder())
        val commands = CopyOnWriteArrayList<ReviewCommand>()
        val started = CountDownLatch(1)
        val resume = CountDownLatch(1)
        var exits = 0
        compose.setContent {
            val scale = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(scale.density, 2f)) {
                GermanC1Theme {
                    HumanReviewRoute(onBack = { exits++ }, storeOverride = store, now = { now }, zone = zone, persist = { action ->
                        commands += action
                        if (commands.size == 1) {
                            started.countDown()
                            check(resume.await(15, TimeUnit.SECONDS))
                            action.apply(store)
                            error("Test: write completed but acknowledgement did not arrive")
                        }
                        action.apply(store)
                    })
                }
            }
        }
        waitFor("review_card_title")
        node("review_card_title").assertTextEquals(first.titleDe).assertIsDisplayed()
        val back = node("laneh-back").assertIsDisplayed()
        val backAnchor = back.fetchSemanticsNode().boundsInRoot
        snap("01-review-grammar-200")
        compose.onNodeWithText(first.lines.last().text).performScrollTo().assertIsDisplayed()
        node("review_approve").assertIsDisplayed()
        snap("05-review-full-card-details-200")
        node("review_approve").performClick()
        assertTrue(started.await(8, TimeUnit.SECONDS))
        try {
            node("review_approve").assertIsNotEnabled()
            node("review_flag").assertIsNotEnabled()
            node("review_undo").assertDoesNotExist()
            back.performClick()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            assertEquals(0, exits)
            assertTrue(store.decisions().isEmpty())
        } finally { resume.countDown() }
        waitFor("review_action_retry")
        node("review_today").assertTextEquals("HEUTE 0 VON 5")
        node("review_card_title").assertTextEquals(first.titleDe)
        node("review_action_message").assertTextEquals("Speichern nicht bestätigt.")
        assertEquals(setOf(first.id), store.approvedIds())
        snap("02-review-write-retry-200")
        node("review_action_retry").performClick()
        waitFor("review_undo")
        node("review_today").assertTextEquals("HEUTE 1 VON 5")
        node("review_card_title").assertTextEquals(next.titleDe)
        assertEquals(commands[0], commands[1])
        assertEquals(1, store.decisions().size)
        assertEquals(false, GrammarBankLoader.load(RuntimeEnvironment.getApplication(), store.approvedIds()).single { it.id == first.id }.isAiGenerated)
        assertEquals(backAnchor, back.fetchSemanticsNode().boundsInRoot)
        snap("03-review-speaking-ack-200")
        node("review_undo").performClick()
        compose.waitUntil(10_000) { store.decisions().isEmpty() }
        compose.waitForIdle()
        node("review_card_title").assertTextEquals(first.titleDe)
        node("review_today").assertTextEquals("HEUTE 0 VON 5")
        node("review_undo").assertDoesNotExist()
        assertEquals((commands[0] as ReviewCommand.Decide).decision, (commands[2] as ReviewCommand.Undo).decision)
        assertEquals(true, GrammarBankLoader.load(RuntimeEnvironment.getApplication(), store.approvedIds()).single { it.id == first.id }.isAiGenerated)
        snap("04-review-undo-200")
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun recreationRecoversReceiptWithoutWritingAgainAndKeepsUndo() {
        val item = ReviewItem("test", ReviewBank.GRAMMAR, "Prüfkarte", listOf(ReviewLine("Aufgabe", "Testsatz")))
        val store = HumanReviewStore(temp.newFolder())
        var writes = 0
        val restore = StateRestorationTester(compose)
        restore.setContent {
            GermanC1Theme {
                HumanReviewRoute(onBack = {}, storeOverride = store, readItems = { listOf(item) }, now = { now }, zone = zone,
                    persist = { action ->
                        val receipt = action.apply(store)
                        if (++writes == 1) error("No acknowledgement")
                        receipt
                    })
            }
        }
        waitFor("review_card_title")
        node("review_approve").performClick()
        waitFor("review_action_retry")
        restore.emulateSavedInstanceStateRestore()
        waitFor("review_undo")
        node("review_action_retry").assertDoesNotExist()
        node("review_done").assertExists()
        assertEquals(1, writes)
        node("review_undo").performClick()
        waitFor("review_card_title")
        assertTrue(store.decisions().isEmpty())
        assertEquals(2, writes)
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun recreationRetainsAnUnwrittenFlagWithItsExactIdentity() {
        val item = ReviewItem("test", ReviewBank.GRAMMAR, "Prüfkarte", listOf(ReviewLine("Aufgabe", "Testsatz")))
        val store = HumanReviewStore(temp.newFolder())
        val clock = AtomicLong(now)
        val attempts = CopyOnWriteArrayList<ReviewCommand>()
        val restore = StateRestorationTester(compose)
        restore.setContent {
            GermanC1Theme {
                HumanReviewRoute(onBack = {}, storeOverride = store, readItems = { listOf(item) }, now = clock::get, zone = zone,
                    persist = { action ->
                        attempts += action
                        if (attempts.size == 1) error("No write")
                        action.apply(store)
                    })
            }
        }
        waitFor("review_card_title")
        node("review_flag").performClick()
        waitFor("review_action_retry")
        assertTrue(store.decisions().isEmpty())
        clock.addAndGet(1_000)
        restore.emulateSavedInstanceStateRestore()
        waitFor("review_action_retry")
        assertEquals(1, attempts.size)
        node("review_action_retry").performClick()
        waitFor("review_undo")
        assertEquals(attempts[0], attempts[1])
        assertEquals(now, store.decisions().getValue(item.id).timeMs)
        assertEquals(setOf(item.id), store.needsFixIds())
    }

    @Test fun readFailureNeverShowsDoneAndCanBeRetried() {
        val storeDir = temp.newFolder()
        val corrupt = storeDir.resolve("human_review_decisions.tsv").apply { writeText("incomplete") }
        val item = ReviewItem("test", ReviewBank.GRAMMAR, "Prüfkarte", listOf(ReviewLine("Aufgabe", "Testsatz")))
        compose.setContent {
            GermanC1Theme { HumanReviewRoute(onBack = {}, storeOverride = HumanReviewStore(storeDir), readItems = { listOf(item) }) }
        }
        waitFor("review_load_error")
        node("review_done").assertDoesNotExist()
        node("review_approve").assertDoesNotExist()
        assertEquals("incomplete", corrupt.readText())
        assertTrue(corrupt.delete())
        node("review_load_error_retry").performScrollTo().performClick()
        waitFor("review_card_title")
        node("review_card_title").assertTextEquals(item.titleDe)
    }

    @Test fun shortSwipeKeepsTheCardAndBothDecisiveDirectionsStillWork() {
        val item = ReviewItem("test", ReviewBank.GRAMMAR, "Prüfkarte", listOf(ReviewLine("Aufgabe", "Testsatz")))
        val verdicts = mutableListOf<ReviewVerdict>()
        val empty = HumanReviewQueue.Progress(0, 0, 0)
        compose.setContent {
            GermanC1Theme {
                HumanReviewScreen(HumanReviewUi(listOf(item), 0, 5, empty, empty, null, 0),
                    { _, verdict -> verdicts += verdict }, {}, {})
            }
        }
        val card = node("review_card").assertIsDisplayed()
        card.performTouchInput { swipe(center, center.copy(x = center.x + 40f), 360) }
        compose.waitForIdle()
        assertEquals(emptyList<ReviewVerdict>(), verdicts)
        card.performTouchInput { swipeRight() }
        card.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(listOf(ReviewVerdict.APPROVED, ReviewVerdict.NEEDS_FIX), verdicts)
    }
}
