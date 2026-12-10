package com.example.ui.screens

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.domain.model.C1SkillDomain
import com.example.ui.ArticleReaderUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.example.ui.components.WordLookupUiState

/**
 * Rendered evidence for the editorial reader at a realistic phone width.
 * Inherits the BEAT_SCREENSHOTS gate and decor-view capture from
 * [BeatShotTestBase]; skipped in ordinary test runs.
 */
@RunWith(SonareRobolectricTestRunner::class)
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
        heroDomain = "ENVIRONMENT_URBAN"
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
        // 2 Dec 2026 (reader redesign): the credit renders as "· Foto: ...".
        compose.onNodeWithText("Foto: Dietmar Rabich · CC BY-SA 4.0", substring = true).assertExists()
        shot("article_reader_editorial_390")
    }

    @Test
    fun failedArticleHonestState() {
        render(ArticleReaderUiState.Failed("Diese Quelle liefert keinen Volltext.", resource))
        compose.onNodeWithTag("article_failed_state").assertExists()
        shot("article_reader_failed_390")
    }
}

