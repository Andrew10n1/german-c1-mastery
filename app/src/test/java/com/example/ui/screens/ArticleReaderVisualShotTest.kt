package com.example.ui.screens

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.domain.model.C1SkillDomain
import com.example.ui.ArticleReaderUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.example.ui.components.WordLookupUiState

/**
 * Rendered evidence for the editorial reader at a realistic phone width.
 * Inherits the BEAT_SCREENSHOTS gate and decor-view capture from
 * [BeatShotTestBase]; skipped in ordinary test runs.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ArticleReaderVisualShotTest : BeatShotTestBase() {
    private val resource = GermanLearningResource(
        id = "reader-shot-resource",
        title = "Stadtgrün hilft gegen Hitze",
        sourceName = "Deutschlandfunk",
        url = "https://example.de/original-shot",
        format = GermanResourceFormat.ARTICLE,
        summaryDe = "Zusammenfassung der Quelle",
        publishedAt = "12.03.2026",
        relatedSkills = emptySet<C1SkillDomain>(),
        accessNoteDe = "Öffentlich verfügbar",
        heroDomain = "ENVIRONMENT_URBAN",
        // Render fixture (3 Dec 2026 Berlin, Instinct): a topic-matching bank photo (green forest) standing in for the publisher's og:image.
        imageUrl = "android.resource://${androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().packageName}/${com.example.R.drawable.photo_disc_blackforest}",
        imageCreditDe = "Foto: Smilla Heckel · CC BY-SA 4.0"
    )

    private fun render(state: ArticleReaderUiState) {
        compose.setContent {
            GermanC1Theme {
                ArticleReaderOverlay(
                    state = state,
                    wordLookupState = WordLookupUiState.Idle,
                    onWordTapped = { _, _, _, _ -> },
                    onSaveTappedWord = {},
                    onDismissWordSheet = {},
                    onClose = {},
                    onOpenOriginal = {}
                )
            }
        }
        settle()
    }

    @Test
    fun readyArticleEditorialSurface() {
        render(
            ArticleReaderUiState.Ready(
                article = NativeArticle(
                    title = "Stadtgrün hilft gegen Hitze",
                    text = "Stadtgrün kann Städte an heißen Tagen spürbar abkühlen.\n\n" +
                        "Parks und begrünte Straßen schaffen Schatten und halten Feuchtigkeit im Quartier.",
                    sourceUrl = resource.url
                ),
                resource = resource
            )
        )
        compose.onNodeWithTag("article_masthead").assertExists()
        // 3 Dec 2026 Berlin (Instinct): credit and notices moved behind the info disc (Quelle & Bild sheet).
        compose.onNodeWithText("Foto: Smilla Heckel", substring = true).assertDoesNotExist()
        // Coil loads on a background dispatcher: give it real time before drawing.
        repeat(15) { Thread.sleep(150); compose.mainClock.advanceTimeBy(100); compose.waitForIdle() }
        shot("article_reader_editorial_390")
        compose.onNodeWithTag("article_source_info").performClick()
        settle()
        compose.onNodeWithText("Foto: Smilla Heckel", substring = true).assertExists()
        shot("article_reader_source_sheet_390")
    }

    @Test
    fun failedArticleHonestState() {
        render(ArticleReaderUiState.Failed("Diese Quelle liefert keinen Volltext.", resource))
        compose.onNodeWithTag("article_failed_state").assertExists()
        shot("article_reader_failed_390")
    }
}

