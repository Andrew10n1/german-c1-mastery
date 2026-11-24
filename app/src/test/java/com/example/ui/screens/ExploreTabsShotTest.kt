package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExploreTabsShotTest : BeatShotTestBase() {
    private fun res(id: String, title: String, format: GermanResourceFormat) = GermanLearningResource(
        id = id, title = title, sourceName = "Testquelle", url = "https://example.org/$id",
        format = format, summaryDe = "Kurzbeschreibung zum Inhalt.", publishedAt = null,
        relatedSkills = emptySet(), accessNoteDe = ""
    )

    @Test fun tabsAndCompletedTab() {
        val state = ExploreUiState(
            report = ResourceDiscoveryReport(
                resources = listOf(
                    res("a1", "Offener Artikel", GermanResourceFormat.ARTICLE),
                    res("a2", "Fertiger Artikel", GermanResourceFormat.ARTICLE),
                    res("v1", "Ein Video", GermanResourceFormat.VIDEO),
                    res("p1", "Ein Podcast", GermanResourceFormat.PODCAST)
                ),
                feedFailures = emptyList()
            ),
            completedUrls = setOf("https://example.org/a2")
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExploreScreen(
                        state = state, interestTopics = emptySet(), onRefresh = {}, onToggleSave = {},
                        isSaved = { false }, onGenerateExercise = {}
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Abgeschlossen").assertIsDisplayed()
        shot("explore_tabs_artikel")
        compose.onNodeWithText("Abgeschlossen").performClick()
        settle()
        compose.onNodeWithText("Fertiger Artikel", substring = true).assertIsDisplayed()
        shot("explore_tabs_abgeschlossen")
    }
}
