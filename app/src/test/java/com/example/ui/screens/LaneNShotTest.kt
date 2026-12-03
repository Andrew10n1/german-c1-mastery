package com.example.ui.screens

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for lane N, text diet (3 Dec 2026, Instinct): Fortschritt, Profil, Üben and Coach after copy cuts. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneNShotTest : ScreenCoverageBase() {
    @Test fun fortschritt() = checkFortschritt("lane_n_390")
    @Test fun profile() = checkProfile("lane_n_390")
    @Test fun ueben() = checkUeben("lane_n_390")
    @Test fun coach() = checkCoach("lane_n_390")
}
