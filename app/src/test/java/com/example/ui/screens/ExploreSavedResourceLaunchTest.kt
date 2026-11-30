package com.example.ui.screens

import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExploreSavedResourceLaunchTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun savedPodcastOpensItsAudioSurfaceInsteadOfOnlyOpeningExplore() {
        val resource = GermanLearningResource(
            id = "saved-podcast",
            title = "Stadt im Wandel",
            sourceName = "Deutschlandfunk",
            url = "https://example.org/stadt-im-wandel",
            format = GermanResourceFormat.PODCAST,
            summaryDe = "Eine Reportage über die Stadt.",
            publishedAt = null,
            relatedSkills = emptySet(),
            accessNoteDe = ""
        )
        val consumed = AtomicInteger(0)
        val overlayOpen = AtomicBoolean(false)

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
                    onResourceOpenConsumed = { consumed.incrementAndGet() },
                    onOverlayOpenChange = { overlayOpen.set(it) }
                )
            }
        }

        compose.waitUntil(5_000) {
            consumed.get() == 1 && overlayOpen.get()
        }
        assertEquals(1, consumed.get())
        assertTrue("The saved podcast did not open an in-app overlay", overlayOpen.get())
    }
}
