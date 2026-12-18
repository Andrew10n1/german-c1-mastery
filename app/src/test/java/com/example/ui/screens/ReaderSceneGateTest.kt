package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderSceneGateTest {
    @Test fun darkSceneWaitsForBothSavedPreferences() {
        assertFalse(ReaderSceneGate.allow(false, false, false, false))
        assertFalse(ReaderSceneGate.allow(true, false, false, false))
        assertFalse(ReaderSceneGate.allow(false, true, false, false))
        assertTrue(ReaderSceneGate.allow(true, true, false, false))
    }

    @Test fun paperOrImmersionNeverShowsTheDecorativeScene() {
        assertFalse(ReaderSceneGate.allow(true, true, true, false))
        assertFalse(ReaderSceneGate.allow(true, true, false, true))
        assertFalse(ReaderSceneGate.allow(true, true, true, true))
    }
}
