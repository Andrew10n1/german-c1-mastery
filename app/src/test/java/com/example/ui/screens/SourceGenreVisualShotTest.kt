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
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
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
}
