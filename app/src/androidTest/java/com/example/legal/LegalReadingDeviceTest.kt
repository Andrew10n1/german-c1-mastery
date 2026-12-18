package com.example.legal

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import com.example.ui.screens.EditorialCityCameraHost
import com.example.ui.screens.EditorialCityRoom
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LegalReadingDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun privacyKeepsBackReachableAfterScrollingAtDoubleFontSize() {
        var returned = 0
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                EditorialCityCameraHost(EditorialCityRoom.PROFILE) {
                    LegalDocumentScreen("privacy", onBack = { returned++ })
                }
            }
        }
        val back = compose.onNodeWithTag("legal_back").assertIsDisplayed()
        val fixed = back.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("legal_text_privacy").performTouchInput { swipeUp() }
        assertEquals(fixed, back.fetchSemanticsNode().boundsInRoot)
        back.performClick()
        assertEquals(1, returned)
    }
}
