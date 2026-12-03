package com.example.ui.screens

import androidx.compose.ui.test.onNodeWithTag
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.domain.model.C1SkillDomain
import com.example.ui.ArticleReaderUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.paperVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.example.ui.components.WordLookupUiState

/**
 * Render-only concept for the owner (3 Dec 2026, Instinct): the reader's upper
 * deck as one calm editorial bar (back chevron, centred reading count, Kontext /
 * Original / more as icons, no glass card, no text buttons). Nothing in the app
 * changes; the deck only renders here. Dark night chrome and paper mode side by
 * side, same bar. Gated like the other beat shots.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ArticleReaderDeckShotTest : BeatShotTestBase() {
    private val resource = GermanLearningResource(
        id = "reader-deck-resource",
        title = "Stadtgrün hilft gegen Hitze",
        sourceName = "Deutschlandfunk",
        url = "https://example.de/original-deck",
        format = GermanResourceFormat.ARTICLE,
        summaryDe = "Zusammenfassung der Quelle",
        publishedAt = "12.03.2026",
        relatedSkills = emptySet<C1SkillDomain>(),
        accessNoteDe = "Öffentlich verfügbar",
        heroDomain = "ENVIRONMENT_URBAN"
    )

    private fun renderDeck(paper: Boolean) {
        compose.setContent {
            GermanC1Theme {
                ArticleReaderOverlay(
                    state = ArticleReaderUiState.Ready(
                        article = NativeArticle(
                            title = "Stadtgrün hilft gegen Hitze",
                            text = "Stadtgrün kann Städte an heißen Tagen spürbar abkühlen.\n\n" +
                                "Parks und begrünte Straßen schaffen Schatten und halten Feuchtigkeit im Quartier.\n\n" +
                                "Besonders in dicht bebauten Vierteln sinkt die Temperatur an Hitzetagen um mehrere Grad.",
                            sourceUrl = resource.url
                        ),
                        resource = resource
                    ),
                    wordLookupState = WordLookupUiState.Idle,
                    onWordTapped = { _, _, _, _ -> },
                    onSaveTappedWord = {},
                    onDismissWordSheet = {},
                    onClose = {},
                    onOpenOriginal = {},
                    paperPaletteOverride = if (paper) paperVibePalette() else null,
                    deckConcept = true
                )
            }
        }
        settle()
        compose.onNodeWithTag("article_deck_bar").assertExists()
    }

    @Test
    fun deckDark() {
        renderDeck(paper = false)
        shot("deck_concept_dark_390")
    }

    @Test
    fun deckPaper() {
        renderDeck(paper = true)
        shot("deck_concept_paper_390")
    }
}
