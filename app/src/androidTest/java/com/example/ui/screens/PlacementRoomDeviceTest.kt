package com.example.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlacementRoomDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun laterAndPreviousStayPinnedAsTheQuestionOpensItsRealFeedbackAtDoubleFontSize() {
        val chosen = mutableStateOf<Int?>(null)
        var previous = 0
        var exits = 0
        val item = PlacementEngine.PlacementItem("test-grammar", C1Pillar.NOMINALISIERUNG, 1,
            "Welche Form passt in diesen Satz?", listOf("die Einladung", "dem Einladung"), 0, "Hier steht der Nominativ.")
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                PlacementQuestionContent(item, 2, .30f, chosen.value, "Weiter", { previous++ }, { exits++ },
                    { chosen.value = it }, {})
            }
        }
        val later = compose.onNodeWithTag("placement_later").assertIsDisplayed()
        val prior = compose.onNodeWithTag("placement_previous").assertIsDisplayed()
        val anchors = listOf(later.fetchSemanticsNode().boundsInRoot, prior.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("placement_option_0").performScrollTo().performClick()
        assertEquals(anchors, listOf(later.fetchSemanticsNode().boundsInRoot, prior.fetchSemanticsNode().boundsInRoot))
        assertEquals(0, chosen.value)
        prior.performClick()
        later.performClick()
        assertEquals(1, previous)
        assertEquals(1, exits)
    }
}
