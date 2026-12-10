package com.example.ui.screens

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ExploreSavedResourceLaunchTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun savedPodcastOpensItsAudioSurfaceInsteadOfOnlyOpeningExplore() {
        val resource = GermanLearningResource(
            id = "saved-podcast",
            title = "Stadt im Wandel",
            sourceName = "Deutschlandfunk",
            url = "https://example.org/stadt-im-wandel",
            format = GermanResourceFormat.PODCAST,
            podcastFeedId = "ldn",
            summaryDe = "Eine Reportage über die Stadt.",
            publishedAt = null,
            relatedSkills = emptySet(),
            accessNoteDe = ""
        )
        val consumed = AtomicInteger(0)

        compose.setContent {
            GermanC1Theme {
                ExploreScreen(
                    state = ExploreUiState(
                        report = ResourceDiscoveryReport(
                            resources = listOf(resource),
                            feedFailures = emptyList()
                        )
                    ),
                    interestTopics = emptySet(),
                    onRefresh = {},
                    onToggleSave = {},
                    isSaved = { false },
                    resourceToOpen = resource,
                    onResourceOpenConsumed = { consumed.incrementAndGet() }
                )
            }
        }

        compose.waitUntil(5_000) {
            consumed.get() == 1 &&
                compose.onAllNodesWithTag("podcast_hero").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, consumed.get())
        compose.onNodeWithTag("podcast_hero").assertExists()
    }
}
