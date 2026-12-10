package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.domain.engine.TextLevelEstimator
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Entdecken card level line (8 Dec 2026): only for cached article text, always labelled "Schätzung". */
class ExploreLevelEstimatesPureTest {
    private val ranks = listOf("ich", "gehe", "heute", "nach", "haus", "er", "hat", "ein", "kind", "und", "die", "frau", "ist", "gut")
        .mapIndexed { i, w -> w to i + 1 }.toMap()
    private val long = (1..12).joinToString(" ") { "Ich gehe heute nach Haus. Er hat ein Kind und die Frau ist gut." }

    @Test fun onlyBodiesLongEnoughGetABand() {
        val out = ExploreLevelEstimates.compute(mapOf("a" to long, "b" to "Viel zu kurz."), ranks)
        assertEquals(setOf("a"), out.keys)
        assertEquals(TextLevelEstimator.Band.B2, out["a"])
    }

    @Test fun noRanksMeansNoGuess() {
        assertTrue(ExploreLevelEstimates.compute(mapOf("a" to long), emptyMap()).isEmpty())
    }

    @Test fun noCachedTextMeansNoEntries() {
        assertTrue(ExploreLevelEstimates.compute(emptyMap(), ranks).isEmpty())
    }

    @Test fun labelAlwaysSaysSchaetzung() {
        TextLevelEstimator.Band.entries.forEach {
            val label = ExploreLevelEstimates.labelDe(it)
            assertTrue(label, label.startsWith("Niveau (Schätzung): "))
            assertTrue(label, label.endsWith(it.labelDe))
        }
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ExploreLevelCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val resource = GermanLearningResource(
        id = "lvl1", title = "Offener Artikel", sourceName = "DW", url = "https://example.org/lvl1",
        format = GermanResourceFormat.ARTICLE, summaryDe = "Kurz.", publishedAt = null,
        relatedSkills = emptySet(), accessNoteDe = ""
    )

    private fun show(levels: Map<String, TextLevelEstimator.Band>) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                CompositionLocalProvider(LocalExploreLevels provides levels) {
                    ExploreFeedCard(resource = resource, hero = null, saved = false, onOpen = {}, onToggleSave = {})
                }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
    }

    @Test fun cachedTextShowsTheLabelledEstimate() {
        show(mapOf(resource.url to TextLevelEstimator.Band.C1_1))
        compose.onNodeWithTag("explore_card_level_lvl1", useUnmergedTree = true)
            .assertTextContains("Niveau (Schätzung): C1.1")
    }

    @Test fun noCachedTextShowsNoLevelLine() {
        show(emptyMap())
        compose.onAllNodesWithTag("explore_card_level_lvl1", useUnmergedTree = true).assertCountEquals(0)
    }
}
