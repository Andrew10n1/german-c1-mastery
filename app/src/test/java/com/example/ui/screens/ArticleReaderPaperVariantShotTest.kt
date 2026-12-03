package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.paperVibePalette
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.example.ui.components.WordLookupUiState

/**
 * Render-only comparison for the owner (3 Dec 2026, Instinct): paper reader in cool white
 * (current #F2F3FF) versus cream (#EEE9DF). Nothing is changed in the app. Gated like the other
 * beat shots.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ArticleReaderPaperVariantShotTest : BeatShotTestBase() {
    private val resource = GermanLearningResource(
        id = "reader-paper-resource",
        title = "Stadtgrün hilft gegen Hitze",
        sourceName = "Deutschlandfunk",
        url = "https://example.de/original-paper",
        format = GermanResourceFormat.ARTICLE,
        summaryDe = "Zusammenfassung der Quelle",
        publishedAt = "12.03.2026",
        relatedSkills = emptySet<C1SkillDomain>(),
        accessNoteDe = "Öffentlich verfügbar",
        heroDomain = "ENVIRONMENT_URBAN"
    )

    private fun renderPaper(palette: com.example.ui.theme.VibePalette) {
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
                    paperPaletteOverride = palette
                )
            }
        }
        settle()
    }

    @Test
    fun paperCoolWhite() {
        renderPaper(paperVibePalette())
        shot("paper_variant_cool_white_390")
    }

    @Test
    fun paperCream() {
        val cream = Color(0xFFEEE9DF)
        renderPaper(paperVibePalette().copy(canvasBg = cream, cardSurface = cream))
        shot("paper_variant_cream_390")
    }
}
