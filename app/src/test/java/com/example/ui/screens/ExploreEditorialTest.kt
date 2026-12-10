package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Pure helpers of the Entdecken editorial pass (7 Dec 2026). */
class ExploreEditorialModelTest {
    private fun res(format: GermanResourceFormat, source: String = "DW") = GermanLearningResource(
        id = "r", title = "Titel", sourceName = source, url = "https://example.org/r",
        format = format, summaryDe = "Zusammenfassung.", publishedAt = null,
        relatedSkills = emptySet(), accessNoteDe = ""
    )

    @Test fun activeFilterCountCountsEachGroupOnce() {
        assertEquals(0, exploreActiveFilterCount(null, null, null, null))
        assertEquals(2, exploreActiveFilterCount("NEWS", null, null, ExploreDuration.KURZ))
        assertEquals(4, exploreActiveFilterCount("NEWS", "DW", ExploreDifficulty.STANDARD, ExploreDuration.LANG))
    }

    @Test fun resultCountIsPluralCorrect() {
        assertEquals("1 Ressource", exploreResultCountLabel(1))
        assertEquals("0 Ressourcen", exploreResultCountLabel(0))
        assertEquals("12 Ressourcen", exploreResultCountLabel(12))
    }

    @Test fun cardKickerNamesPublisherFormatAndRealLengthOnly() {
        assertEquals("DW · ARTIKEL", feedCardKicker(res(GermanResourceFormat.ARTICLE)))
        assertEquals("DW · PODCAST · 28 MIN", feedCardKicker(res(GermanResourceFormat.PODCAST).copy(durationSeconds = 1680)))
        assertEquals("DW · VIDEO · 4:20", feedCardKicker(res(GermanResourceFormat.VIDEO).copy(durationSeconds = 260)))
        assertEquals("DW · ARTIKEL · 6 MIN LESEN", feedCardKicker(res(GermanResourceFormat.ARTICLE).copy(wordCount = 1100)))
    }

    @Test fun cardTrustLineLeadsWithTheResourceClass() {
        val line = feedCardTrust(res(GermanResourceFormat.ARTICLE))
        assertTrue(line, line.startsWith("IN DER APP") || line.startsWith("MIT LERNKARTE") || line.startsWith("NUR VORSCHAU"))
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ExploreEditorialTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun res(id: String, title: String, format: GermanResourceFormat) = GermanLearningResource(
        id = id, title = title, sourceName = "Süddeutsche Zeitung", url = "https://example.org/$id",
        format = format, summaryDe = "Hintergrund und Einordnung zum Thema des Tages.", publishedAt = null,
        relatedSkills = emptySet(), accessNoteDe = ""
    )

    @Test fun headerHasOneTabRowOneFilterButtonAndNoChipPile() {
        val state = ExploreUiState(
            report = ResourceDiscoveryReport(
                resources = listOf(
                    res("a1", "Offener Artikel", GermanResourceFormat.ARTICLE),
                    res("a2", "Zweiter Artikel", GermanResourceFormat.ARTICLE)
                ),
                feedFailures = emptyList()
            )
        )
        // AmbientVibeBackdrop pumps an infinite transition: hand-step the clock like StudioAndBibliothekTest.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                ExploreScreen(state = state, interestTopics = emptySet(), onRefresh = {}, onToggleSave = {}, isSaved = { false })
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        compose.onNodeWithTag("explore_section_index").assertExists()
        compose.onNodeWithTag("explore_filter_open").assertHasClickAction().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("explore_search_toggle").assertHasClickAction().assertHeightIsAtLeast(48.dp)
        // The secondary filters are behind the sheet: no Quelle / Niveau / Dauer chips in the feed header.
        compose.onAllNodesWithTag("explore_filter_duration_KURZ").assertCountEquals(0)
        compose.onAllNodesWithTag("explore_filter_source").assertCountEquals(0)
        compose.onNodeWithTag("explore_result_count").assertExists()
        // The selected tab reports selected (Role.Tab).
        compose.onNode(hasText("Artikel") and SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertExists()
    }

    @Test fun filterSheetBodyAppliesLiveAndOffersReset() {
        var topic by mutableStateOf<String?>(null)
        var duration by mutableStateOf<ExploreDuration?>(null)
        var done = 0
        compose.setContent {
            GermanC1Theme {
                ExploreFilterSheetBody(
                    topics = listOf("NEWS" to "Nachrichten", "ACADEMIC" to "Wissenschaft"),
                    selectedTopic = topic,
                    onPickTopic = { topic = it },
                    sources = listOf("DW", "ZDF"),
                    selectedSource = null,
                    onPickSource = {},
                    difficulty = null,
                    onPickDifficulty = {},
                    duration = duration,
                    onPickDuration = { duration = it },
                    onReset = { topic = null; duration = null },
                    onDone = { done++ }
                )
            }
        }
        compose.waitForIdle()
        compose.onAllNodesWithTag("explore_filter_reset").assertCountEquals(0)
        compose.onNodeWithTag("explore_topic_NEWS").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("explore_filter_duration_KURZ").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals("NEWS", topic)
        assertEquals(ExploreDuration.KURZ, duration)
        // Chips are real selectable controls.
        compose.onNode(
            androidx.compose.ui.test.hasTestTag("explore_topic_NEWS") and
                SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
        ).assertExists()
        compose.onNodeWithTag("explore_filter_reset").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(null, topic)
        assertEquals(null, duration)
        compose.onNodeWithTag("explore_filter_done").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, done)
    }

    @Test fun activeFiltersAreRemovableChipsAndCountOnTheButton() {
        var removed = 0
        compose.setContent {
            GermanC1Theme {
                ExploreFilterBar(
                    activeCount = 2,
                    resultCount = 7,
                    onOpenFilters = {},
                    activeChips = listOf("Nachrichten" to { removed++; Unit }, "≤ 10 Min" to { removed++; Unit })
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("7 Ressourcen").assertExists()
        compose.onAllNodesWithTag("explore_filter_active").assertCountEquals(2)
        compose.onAllNodesWithTag("explore_filter_active")[0].performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, removed)
    }
}
