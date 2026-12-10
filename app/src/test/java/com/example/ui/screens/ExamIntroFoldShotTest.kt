package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.example.domain.engine.ExamSimulationEngine
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Exam hub on a 1080x2400 phone (360x800dp at xxhdpi): "Prüfung starten" is pinned and visible without scrolling. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class ExamIntroFoldShotTest : ScreenCoverageBase() {
    @Test fun startButtonVisibleWithoutScrolling() = runTestBlock {
        val paper = ExamSimulationEngine.assemble(com.example.ExamSimulationEngineTest().fullInput(), nowMs = 0L)
        compose.setContent { GermanC1Theme { ExamIntro(paper = paper, onStart = {}, onBack = {}) } }
        settle()
        compose.onNodeWithTag("exam_start").assertIsDisplayed()
        val start = compose.onNodeWithTag("exam_start").fetchSemanticsNode().boundsInRoot
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("start bottom ${start.bottom} must sit inside root ${root.bottom}", start.bottom <= root.bottom)
        assertTrue("start top ${start.top} must not be above the root top ${root.top}", start.top >= root.top)
        shot("exam_intro_fold_360x800")
    }
}
