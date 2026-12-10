package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.engine.LevelCalibration
import com.example.domain.engine.TextLevelEstimator
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** "Für dich" hint on the card line and the optional "Für mich passend" chip (8 Dec 2026). Written, not run. */
class ExploreLevelHintPureTest {
    @Test fun hintIsAppendedAndSchaetzungStays() {
        val label = ExploreLevelEstimates.labelDe(TextLevelEstimator.Band.C1_2, LevelCalibration.Hint.HARDER)
        assertEquals("Niveau (Schätzung): C1.2 · für dich: eher schwer", label)
    }

    @Test fun noHintKeepsTheOriginalLine() {
        assertEquals(
            ExploreLevelEstimates.labelDe(TextLevelEstimator.Band.B2),
            ExploreLevelEstimates.labelDe(TextLevelEstimator.Band.B2, null)
        )
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ExploreFitSortChipTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(onToggle: (() -> Unit)?, fit: Boolean = false) {
        compose.setContent {
            GermanC1Theme {
                ExploreFilterBar(
                    activeCount = 0, resultCount = 3, onOpenFilters = {}, activeChips = emptyList(),
                    onToggleFitSort = onToggle, fitSort = fit
                )
            }
        }
        compose.waitForIdle()
    }

    @Test fun chipHiddenWithoutCalibration() {
        show(null)
        compose.onAllNodesWithTag("explore_sort_fit", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun chipShownAndTogglesWhenCalibrated() {
        var toggles = 0
        show({ toggles++ })
        compose.onNodeWithTag("explore_sort_fit", useUnmergedTree = true).performClick()
        assertEquals(1, toggles)
    }
}
