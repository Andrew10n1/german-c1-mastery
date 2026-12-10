package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.SourceGenre
import com.example.ui.components.SourceGenreVisualCard
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SourceGenreVisualShotTest : BeatShotTestBase() {
    private fun render(genre: SourceGenre) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        SourceGenreVisualCard(genre)
                    }
                }
            }
        }
        settle()
        compose.onNodeWithTag("source_genre_visual_${genre.name}").assertIsDisplayed()
        shot("source_visual_${genre.name.lowercase()}")
    }

    @Test fun argumentMap() = render(SourceGenre.ARGUMENT_MAP)
    @Test fun fiveWGrid() = render(SourceGenre.FIVE_W_GRID)
    @Test fun causeChain() = render(SourceGenre.CAUSE_CHAIN)
    @Test fun colloquialChunks() = render(SourceGenre.COLLOQUIAL_CHUNKS)

    @Test fun articlePracticeCardWithGenreAid() {
        val prompt = com.example.domain.model.AdaptiveProductionPrompt(
            promptId = "shot_prompt", promptIndex = 0,
            skill = com.example.domain.model.C1SkillDomain.entries.first(),
            titleDe = "Meinung begründen",
            // Blank context so SourceInsightExtractor returns null and the card
            // takes the genre-card fallback this test is meant to capture.
            contextDe = "",
            instructionDe = "Fasse die Position des Textes zusammen und nimm Stellung.",
            targetObjectiveDe = "These, Argument und Gegenargument benennen",
            sourceResourceTitle = "Deutschlandfunk Kommentar",
            sourceResourceUrl = "https://www.deutschlandfunk.de/kommentar",
            sourceResourceId = "dlf_kommentar"
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        AdaptiveProductionPracticeCard(
                            prompt = prompt, pillar = com.example.domain.model.C1Pillar.RHETORIK,
                            pillarColor = LocalVibePalette.current.primaryAccent, onOpenArticle = {}
                        )
                    }
                }
            }
        }
        settle()
        compose.onNodeWithTag("source_genre_visual_ARGUMENT_MAP").assertIsDisplayed()
        shot("source_visual_in_article_practice_card")
    }
}
