package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.DomainHeroBand
import com.example.ui.components.DOMAIN_HEROES
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the domain-hero bands (27 Nov 2026 visual pass): the
 * full-bleed topic photography with headline + badge + credit, as used on
 * Entdecken cards, the Heute cover and the featured story. Run with
 * BEAT_SCREENSHOTS=1; PNGs land in app/build/screenshots/.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DomainHeroShotTest : BeatShotTestBase() {

    @Composable
    private fun content() = GermanC1Theme {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.padding(16.dp)) {
                DOMAIN_HEROES["CULTURE_ARTS"]?.let {
                    DomainHeroBand(
                        hero = it,
                        title = "Dokumentationen zu Kultur, Gesellschaft und Kunst",
                        height = 170.dp,
                        badge = "45 Min · 6 Schritte"
                    )
                }
            }
        }
    }

    @Test
    fun heroBandRendersWithHeadlineAndBadge() {
        compose.setContent { content() }
        shot("domain_hero_band_phone")
    }
}
