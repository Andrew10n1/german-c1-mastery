package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for the Heute empty-queue redesign (3 Dec 2026, owner
 * decision, relayed): variant A = hero + one CTA, variant B = hero +
 * three-step "So startest du" strip. Same city photo + sun arc as the
 * normal Heute cover, Palette B violet, no mascot, no amber. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class HeuteEmptyHeroShotTest : ScreenCoverageBase() {

    @Test fun variantAHeroAndOneCta() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    HeuteEmptyHero(headline = "", onExplore = {}, variant = HeuteEmptyVariant.A)
                }
            }
        }
        settle()
        shot("heute_empty_variant_a_390")
    }

    @Test fun variantBHeroAndSteps() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Column(
                    Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)
                        .verticalScroll(rememberScrollState())
                ) {
                    HeuteEmptyHero(headline = "", onExplore = {}, variant = HeuteEmptyVariant.B)
                }
            }
        }
        settle()
        shot("heute_empty_variant_b_390")
    }
}

/** Same proof at 320dp wide: the masthead scales, the CTA stays visible. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xxhdpi")
class HeuteEmptyHeroNarrowShotTest : ScreenCoverageBase() {

    @Test fun variantANarrow320() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    HeuteEmptyHero(headline = "", onExplore = {}, variant = HeuteEmptyVariant.A)
                }
            }
        }
        settle()
        shot("heute_empty_variant_a_320")
    }
}

/** Same proof with large text (fontScale 1.3): labels wrap, nothing clips. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi", fontScale = 1.3f)
class HeuteEmptyHeroLargeFontShotTest : ScreenCoverageBase() {

    @Test fun variantALargeFont() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    HeuteEmptyHero(headline = "", onExplore = {}, variant = HeuteEmptyVariant.A)
                }
            }
        }
        settle()
        shot("heute_empty_variant_a_largefont")
    }
}
