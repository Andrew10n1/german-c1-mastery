package com.example.ui.screens

import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for the Heute cover: LESEN label vs. the dotted sun arc, and the top of the hero photo (4 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class HeuteArcBandShotTest : BeatShotTestBase() {
    @Test
    fun heuteCoverRenders() {
        compose.setContent {
            GermanC1Theme {
                HeuteCover(
                    dateline = "Freitag, 4. Dezember",
                    headline = "Heute",
                    standfirst = "Vier Lichter, ein Tag.",
                    actionLabel = "Weiter",
                    onAction = {},
                    onOpenProfile = {},
                    onOpenCoach = {}
                )
            }
        }
        shot("heute_cover_arc_band")
    }
}
