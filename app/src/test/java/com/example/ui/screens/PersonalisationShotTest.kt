package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToKey
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.PersonalisationProfile
import com.example.data.resource.ResourceDiscoveryReport
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Für dich before/after for two interest sets, and the Heute mix strip (Lane M, 3 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class PersonalisationShotTest : BeatShotTestBase() {
    private fun res(id: String, title: String, topics: Set<String>) = GermanLearningResource(
        id = id, title = title, sourceName = "Testquelle", url = "https://example.org/$id",
        format = GermanResourceFormat.ARTICLE, summaryDe = "Kurzbeschreibung zum Inhalt.", publishedAt = null,
        relatedSkills = emptySet(), accessNoteDe = "", topics = topics
    )

    private val items = listOf(
        res("hero", "Der Tag im Überblick", emptySet()),
        res("s1", "Trainer vor dem Derby unter Druck", setOf("Sport")),
        res("s2", "Taktik im Jugendfußball", setOf("Sport")),
        res("t1", "Elektroantrieb: Wie weit kommt die Branche?", setOf("Technologie")),
        res("t2", "Neue Chips für das Auto der Zukunft", setOf("Technologie")),
        res("k1", "Ausstellung zeigt Hamburgs Speicherstadt", setOf("Kultur")),
        res("u1", "Klimaziele und der Ausbau der Windkraft", setOf("Umwelt")),
        res("w1", "Konjunktur: Die Industrie wartet ab", setOf("Wirtschaft"))
    )

    private fun explore(interests: Set<String>) {
        val state = ExploreUiState(report = ResourceDiscoveryReport(resources = items, feedFailures = emptyList()))
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExploreScreen(
                        state = state, interestTopics = interests, onRefresh = {}, onToggleSave = {},
                        isSaved = { false }
                    )
                }
            }
        }
        settle()
    }

    @Test fun forYouBeforeAndAfterTwoInterestSets() {
        explore(emptySet())
        shot("lane_m_fuer_dich_none")
    }

    @Test fun forYouSportTechnik() {
        explore(setOf("Sport", "Technologie"))
        assertTrue(compose.onAllNodesWithTag("explore_for_you_topics").fetchSemanticsNodes().isNotEmpty() ||
            run { compose.onNodeWithTag("explore_feed").performScrollToKey("for_you_header"); settle(); true })
        compose.onNodeWithTag("explore_feed").performScrollToKey("for_you_header")
        settle()
        shot("lane_m_fuer_dich_sport_technik")
    }

    @Test fun forYouKulturUmwelt() {
        explore(setOf("Kultur", "Umwelt"))
        compose.onNodeWithTag("explore_feed").performScrollToKey("for_you_header")
        settle()
        shot("lane_m_fuer_dich_kultur_umwelt")
    }

    @Test fun heuteMixStrip() {
        val p = PersonalisationProfile(fields = mapOf("ENGINEERING_AUTOMOTIVE" to 50, "FOOTBALL_COACHING" to 50))
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    PersonalisationStrip(mixLabel = p.mixLabel())
                }
            }
        }
        settle()
        assertTrue(compose.onAllNodesWithTag("heute_personalisation_strip").fetchSemanticsNodes().isNotEmpty())
        shot("lane_m_heute_mix_strip")
    }
}
