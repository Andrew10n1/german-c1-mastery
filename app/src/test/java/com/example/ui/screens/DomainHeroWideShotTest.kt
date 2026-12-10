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

/** Wide-size render proof of the hero band (tablet / landscape). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1280dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DomainHeroWideShotTest : BeatShotTestBase() {

    @Composable
    private fun content() = GermanC1Theme {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.padding(24.dp)) {
                DOMAIN_HEROES["POLITICS_SOCIETY"]?.let {
                    DomainHeroBand(
                        hero = it,
                        title = "Interviews, Hintergrund und differenzierte Debatten",
                        height = 210.dp,
                        badge = "45 Min · 6 Schritte"
                    )
                }
            }
        }
    }

    @Test
    fun heroBandRendersAtWideWidth() {
        compose.setContent { content() }
        shot("domain_hero_band_wide")
    }
}
