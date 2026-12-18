package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionActionDensityTest {
    @Test fun roomForTheFullSkipConfirmationAtLargeText() {
        assertTrue(SessionActionDensity.stackOptionalAction(284f, 2f))
        assertTrue(SessionActionDensity.stackOptionalAction(380f, 2f))
    }

    @Test fun preservesRoomyDefaultControlPositions() {
        assertTrue(SessionActionDensity.stackOptionalAction(284f, 1f))
        assertTrue(SessionActionDensity.stackOptionalAction(356f, 1f))
        assertFalse(SessionActionDensity.stackOptionalAction(460f, 1f))
    }
}
