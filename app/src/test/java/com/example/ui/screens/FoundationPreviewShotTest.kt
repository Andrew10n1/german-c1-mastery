package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.ds.EditorialHeaderAction
import com.example.ui.ds.EditorialHeroCover
import com.example.ui.ds.EditorialSectionHeader
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SkillDot
import com.example.ui.ds.SonareCard
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareDropCapText
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import com.example.ui.ds.StateBlock
import com.example.ui.ds.StateBlockVariant
import com.example.ui.ds.sonareReveal
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Preview renders of the Sonare foundation primitives (7 Dec 2026), for the visual-preview workflow. Not a
 * gate: it only writes PNGs (build/screenshots/foundation_*.png), gated behind BEAT_SCREENSHOTS like the
 * other shot tests.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class FoundationPreviewShotTest : BeatShotTestBase() {

    @Composable
    private fun Stage(content: @Composable () -> Unit) {
        GermanC1Theme {
            Box(Modifier.fillMaxSize().background(SonareColor.Canvas)) { content() }
        }
    }

    @Test
    fun tokensPalette() {
        compose.setContent {
            Stage {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(SonareSpace.screenMargin),
                    verticalArrangement = Arrangement.spacedBy(SonareSpace.md)
                ) {
                    EditorialSectionHeader("Sonare tokens v1", "Farben und Flächen")
                    val swatches = listOf(
                        "Canvas" to SonareColor.Canvas, "Surface 1" to SonareColor.Surface1,
                        "Surface 2" to SonareColor.Surface2, "Surface 3" to SonareColor.Surface3,
                        "Accent" to SonareColor.Accent, "Accent text" to SonareColor.AccentText,
                        "Gold (nur Highlight)" to SonareColor.Gold
                    )
                    for ((name, c) in swatches) {
                        Row(horizontalArrangement = Arrangement.spacedBy(SonareSpace.md)) {
                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(c))
                            Column {
                                Text(name, style = SonareType.uiLabel, color = SonareColor.TextPrimary)
                                Text("Sekundärtext", style = SonareType.caption, color = SonareColor.TextSecondary)
                                Text("Tertiärtext", style = SonareType.caption, color = SonareColor.TextTertiary)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(SonareSpace.lg)) {
                        listOf(SkillAccent.Hoeren, SkillAccent.Lesen, SkillAccent.Sprechen, SkillAccent.Schreiben)
                            .forEach { SkillDot(it, 12.dp) }
                    }
                }
            }
        }
        shot("foundation_tokens_palette")
    }

    @Test
    fun sectionHeadersAndCards() {
        compose.setContent {
            Stage {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(SonareSpace.screenMargin),
                    verticalArrangement = Arrangement.spacedBy(SonareSpace.sectionGap)
                ) {
                    EditorialSectionHeader(
                        kicker = "Heute", title = "Dein Weg", modifier = Modifier.sonareReveal(0),
                        action = { EditorialHeaderAction("Alle ansehen", {}) }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(SonareSpace.cardGap)) {
                        SonareCard(Modifier.fillMaxWidth().sonareReveal(1), onClick = {}) {
                            Text("Hörverstehen", style = SonareType.uiHeading, color = SonareColor.TextPrimary)
                            Text("12 Minuten · Alltag", style = SonareType.caption, color = SonareColor.TextTertiary)
                        }
                        SonareCard(Modifier.fillMaxWidth().sonareReveal(2), onClick = {}, isSelected = true) {
                            Text("Ausgewählt", style = SonareType.uiHeading, color = SonareColor.TextPrimary)
                        }
                        SonareCard(Modifier.fillMaxWidth().sonareReveal(3)) {
                            SonareDropCapText(
                                "Berlin wacht früh auf: Schon vor sechs Uhr rollen die ersten Bahnen durch die Stadt, " +
                                    "und in den Bäckereien brennt das Licht."
                            )
                        }
                    }
                }
            }
        }
        shot("foundation_headers_cards")
    }

    @Test
    fun heroCovers() {
        compose.setContent {
            Stage {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(SonareSpace.screenMargin),
                    verticalArrangement = Arrangement.spacedBy(SonareSpace.sectionGap)
                ) {
                    EditorialHeroCover(
                        title = "Hamburgs Speicherstadt im Morgenlicht",
                        kicker = "Hörbuch", meta = "8 Min · C1",
                        imageRes = com.example.R.drawable.photo_listen_speicherstadt
                    )
                    EditorialHeroCover(title = "Ohne Foto: violette Fläche", kicker = "Lesetext", meta = "Quelle: Beispiel")
                }
            }
        }
        shot("foundation_hero_covers")
    }

    @Test
    fun stateBlocks() {
        compose.setContent {
            Stage {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) { StateBlock(StateBlockVariant.Loading, skeleton = true, tag = "p_loading") }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        StateBlock(StateBlockVariant.Empty, body = "Sobald du etwas gespeichert hast, erscheint es hier.", tag = "p_empty")
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) { StateBlock(StateBlockVariant.Error, onRetry = {}, tag = "p_error") }
                }
            }
        }
        shot("foundation_state_blocks")
    }
}
