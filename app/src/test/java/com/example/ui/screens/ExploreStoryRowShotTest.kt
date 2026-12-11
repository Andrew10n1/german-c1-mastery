package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.domain.model.C1SkillDomain
import com.example.ui.theme.GermanC1Theme
import com.example.ui.ds.DsSpace
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Rendered evidence for the Entdecken stream as editorial rows (11 Dec 2026). Narrow on purpose:
 * this is the list's own composable, not the whole Entdecken screen, so it stays fast in CI.
 * Inherits the BEAT_SCREENSHOTS gate and capture from [BeatShotTestBase].
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ExploreStoryRowShotTest : BeatShotTestBase() {
    private fun resource(id: String, title: String, format: GermanResourceFormat, source: String) = GermanLearningResource(
        id = id,
        title = title,
        sourceName = source,
        url = "https://example.de/$id",
        format = format,
        summaryDe = "Kurze Zusammenfassung der Quelle.",
        publishedAt = "12.03.2026",
        relatedSkills = emptySet<C1SkillDomain>(),
        accessNoteDe = "Öffentlich verfügbar",
        heroDomain = "ENVIRONMENT_URBAN"
    )

    @Test
    fun storyRowsEditorialStream() {
        val rows = listOf(
            resource("row-a", "Stadtgrün hilft gegen Hitze", GermanResourceFormat.ARTICLE, "Deutschlandfunk"),
            resource("row-b", "Die Kunst des Widerspruchs", GermanResourceFormat.PODCAST, "SWR Kultur"),
            resource("row-c", "Warum sich unsere Städte verändern, und was Bürgerinnen und Bürger dabei mitentscheiden können", GermanResourceFormat.VIDEO, "ZDF")
        )
        compose.setContent {
            GermanC1Theme {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.screenX)) {
                    rows.forEach { r ->
                        ExploreStoryRow(
                            resource = r,
                            saved = false,
                            onOpen = {},
                            onToggleSave = {}
                        )
                    }
                }
            }
        }
        settle()
        compose.onNodeWithTag("explore_card_row-a").assertExists()
        shot("explore_story_rows_390")
    }
}
