package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.domain.model.C1SkillDomain
import com.example.ui.ds.DsSpace
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Rendered evidence for the Entdecken tab row and the featured cover, composed directly rather than
 * through the whole Entdecken screen (which is what makes ExploreTabsShotTest too heavy for CI).
 * Inherits the BEAT_SCREENSHOTS gate and capture from [BeatShotTestBase].
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ExploreTabRowShotTest : BeatShotTestBase() {
    @Test
    fun tabRowAndFeaturedCover() {
        val featured = GermanLearningResource(
            id = "featured-shot",
            title = "Die deutsche Debatte über die Zukunft der Arbeit",
            sourceName = "Deutschlandfunk",
            url = "https://example.de/featured-shot",
            format = GermanResourceFormat.ARTICLE,
            summaryDe = "Wie Technologie, Gesellschaft und neue Arbeitsmodelle Deutschland verändern.",
            publishedAt = "12.03.2026",
            relatedSkills = emptySet<C1SkillDomain>(),
            accessNoteDe = "Öffentlich verfügbar",
            heroDomain = "ENVIRONMENT_URBAN"
        )
        compose.setContent {
            GermanC1Theme {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.screenX)) {
                    ExploreTabRow(selected = ExploreTab.ARTIKEL, onSelect = {})
                    Spacer(Modifier.height(DsSpace.lg))
                    ExploreFeedCard(
                        resource = featured,
                        hero = null,
                        saved = false,
                        onOpen = {},
                        onToggleSave = {},
                        height = 288.dp,
                        titleSize = 32.sp,
                        summaryLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        settle()
        compose.onNodeWithTag("explore_section_index").assertExists()
        shot("explore_tab_row_featured_390")
    }
}
