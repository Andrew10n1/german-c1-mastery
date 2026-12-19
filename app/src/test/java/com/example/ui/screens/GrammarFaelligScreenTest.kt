package com.example.ui.screens

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.curriculum.GrammarRoundBuilder
import com.example.domain.engine.GrammarPatternCatalog
import com.example.ui.theme.GermanC1Theme
import kotlinx.coroutines.CompletableDeferred
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Grammatik fällig on the real bundled cloze batches: round building, the overview, and one finished round. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class GrammarFaelligScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val items by lazy { GrammarClozeLoader.load(context) }

    @Test fun everyCataloguedPatternHasRealSentencesInTheBundledBatches() {
        val available = GrammarRoundBuilder.availablePatterns(items, min = 4)
        assertEquals(GrammarPatternCatalog.all.map { it.id }.toSet(), available)
    }

    @Test fun roundIsDeterministicTaggedAndWellFormed() {
        val p = GrammarPatternCatalog.byId("konjunktiv2")!!
        val a = GrammarRoundBuilder.build(items, p, 4, seed = 7)
        val b = GrammarRoundBuilder.build(items, p, 4, seed = 7)
        assertEquals(a, b)
        assertEquals(4, a.size)
        a.forEach {
            assertEquals("konjunktiv2", it.patternId)
            assertTrue(it.gapSentence.contains("____"))
            assertEquals(it.answer, it.options[it.answerIndex])
            assertTrue(it.sourceUrl.startsWith("https://"))
            assertTrue(!it.solutionSentence.contains("____"))
        }
        assertEquals(0, GrammarRoundBuilder.build(items, p, 4, seed = 7, exclude = { true }).size)
    }

    @Test fun seededPatternIsDueAndARoundReportsPerPatternTally() {
        val data = GrammarFaelligData(items, emptyMap(), setOf("konjunktiv2"), 1_800_000_000_000L)
        assertEquals(listOf("konjunktiv2"), data.due.map { it.pattern.id })
        var tally: Map<String, Pair<Int, Int>>? = null
        compose.setContent {
            GermanC1Theme { GrammarFaelligScreen(data = data, onBack = {}, onRoundFinished = { tally = it }) }
        }
        compose.onNodeWithTag("grammar_faellig_count").assertExists()
        compose.onNodeWithTag("grammar_pattern_row_konjunktiv2").assertExists()
        compose.onNodeWithTag("grammar_round_start").performScrollTo().performClick()
        repeat(GRAMMAR_ROUND_PER_PATTERN) {
            compose.onNodeWithTag("grammar_round_sentence").assertExists()
            compose.onNodeWithTag("grammar_round_option_0").performScrollTo().performClick()
            compose.onNodeWithTag("grammar_round_solution").assertExists()
            compose.onNodeWithTag("grammar_round_next").assertIsDisplayed().performClick()
        }
        compose.onNodeWithTag("grammar_round_done").assertExists()
        compose.onNodeWithTag("grammar_round_finish").assertIsDisplayed().performClick()
        val t = tally
        assertNotNull(t)
        assertEquals(setOf("konjunktiv2"), t!!.keys)
        assertEquals(GRAMMAR_ROUND_PER_PATTERN, t["konjunktiv2"]!!.second)
        assertTrue(t["konjunktiv2"]!!.first in 0..GRAMMAR_ROUND_PER_PATTERN)
        compose.onNodeWithTag("grammar_round_saved").assertExists()
        compose.onNodeWithTag("grammar_round_overview").assertIsDisplayed().performClick()
        compose.onNodeWithTag("grammar_faellig_count").assertExists()
    }

    @Test fun nothingDueShowsHonestEmptyStateAndFreePractice() {
        val data = GrammarFaelligData(items, emptyMap(), emptySet(), 1_800_000_000_000L)
        compose.setContent { GermanC1Theme { GrammarFaelligScreen(data = data, onBack = {}, onRoundFinished = {}) } }
        compose.onNodeWithTag("grammar_faellig_count").assertExists()
        compose.onNodeWithTag("grammar_round_start").assertDoesNotExist()
        compose.onNodeWithTag("grammar_pattern_start_konjunktiv2").assertExists()
    }
    @Test fun at320DpAndDoubleTypePendingAndRetryDoNotAdvanceOrLoseTheSameTally() {
        val data = GrammarFaelligData(items, emptyMap(), setOf("konjunktiv2"), 1_800_000_000_000L)
        val release = CompletableDeferred<Unit>()
        val attempts = mutableListOf<Map<String, Pair<Int, Int>>>()
        var exits = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    Box(Modifier.width(320.dp)) {
                        GrammarFaelligScreen(data, { exits++ }, onRoundFinished = { error("Use confirmed writer") }, persist = { tally ->
                            attempts += tally
                            if (attempts.size == 1) {
                                release.await()
                                throw IOException("test: no acknowledgement")
                            }
                        })
                    }
                }
            }
        }
        compose.onNodeWithTag("grammar_round_start").performScrollTo().performClick()
        repeat(GRAMMAR_ROUND_PER_PATTERN) {
            compose.onNodeWithTag("grammar_round_option_0").performScrollTo().performClick()
            compose.onNodeWithTag("grammar_round_source").assertExists()
            compose.onNodeWithTag("grammar_round_next").assertIsDisplayed().performClick()
        }
        compose.onNodeWithTag("grammar_round_finish").assertIsDisplayed().performClick()
        compose.onNodeWithTag("grammar_round_saving").assertIsDisplayed()
        compose.onNodeWithTag("grammar_round_saved").assertDoesNotExist()
        compose.onNodeWithTag("grammar_round_overview").assertDoesNotExist()
        compose.runOnIdle {
            compose.activity.onBackPressedDispatcher.onBackPressed()
            assertEquals(0, exits)
            release.complete(Unit)
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("grammar_round_save_error").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("grammar_round_done").assertExists()
        compose.onNodeWithTag("grammar_round_saved").assertDoesNotExist()
        compose.onNodeWithTag("grammar_round_finish").assertIsDisplayed().performClick()
        compose.onNodeWithTag("grammar_round_saved").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2, attempts.size); assertEquals(attempts[0], attempts[1]) }
        compose.onNodeWithTag("grammar_round_overview").assertIsDisplayed().performClick()
        compose.onNodeWithTag("grammar_round_done").assertDoesNotExist()
    }

    @Test fun unavailableScheduleIsNotPresentedAsNothingDue() {
        val data = GrammarFaelligData(items, emptyMap(), setOf("konjunktiv2"), 1_800_000_000_000L, scheduleAvailable = false)
        var retries = 0
        compose.setContent { GermanC1Theme { GrammarFaelligScreen(data, {}, {}, onRetryLoad = { retries++ }) } }
        compose.onNodeWithTag("grammar_faellig_schedule_error").assertExists()
        compose.onNodeWithTag("grammar_faellig_count").assertDoesNotExist()
        compose.onNodeWithTag("grammar_round_start").assertDoesNotExist()
        compose.onNodeWithTag("grammar_faellig_retry").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, retries) }
    }

}
