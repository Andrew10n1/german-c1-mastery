package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Audit G6 (2 Dec 2026, Instinct): percentage only above the evidence floor. */
class EvidenceFloorTest {
    @Test
    fun `few assessments or a single skill stay below the floor`() {
        assertFalse(hasEvidenceFloorForPercent(9, 3))
        assertFalse(hasEvidenceFloorForPercent(40, 1))
        assertFalse(hasEvidenceFloorForPercent(0, 0))
    }

    @Test
    fun `ten assessments across two skills reach the floor`() {
        assertTrue(hasEvidenceFloorForPercent(10, 2))
    }
}
