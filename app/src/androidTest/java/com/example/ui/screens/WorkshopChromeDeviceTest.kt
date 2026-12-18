package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WorkshopChromeDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun emptyPatternToolKeepsBackThroughTheActualGrammarLibrary() {
        var toGrammar = 0
        val library = androidx.compose.runtime.mutableStateOf(false)
        compose.setContent {
            EditorialCityCameraHost(if (library.value) EditorialCityRoom.PROGRESS_GRAMMAR else EditorialCityRoom.PROGRESS_WORKBENCH) {
                if (library.value) GrammatikBibliothekScreen(entries = emptyList(), onBack = { library.value = false })
                else FehlermusterScreen(rows = emptyList(), onBack = {}, onOpenLibrary = { toGrammar++; library.value = true })
            }
        }
        val back = compose.onNodeWithTag("laneh-back").assertIsDisplayed()
        val fixed = back.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("fehlermuster_library").performScrollTo().performClick()
        compose.onNodeWithTag("grammar_library_screen").assertIsDisplayed()
        assertEquals(fixed, back.fetchSemanticsNode().boundsInRoot)
        back.performClick()
        compose.onNodeWithTag("fehlermuster_empty").assertIsDisplayed()
        assertEquals(1, toGrammar)
    }
}
