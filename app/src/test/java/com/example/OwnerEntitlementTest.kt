package com.example

import com.example.billing.OwnerEntitlement
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Owner/unlocked mode (3 Dec 2026, Instinct). */
class OwnerEntitlementTest {
    @Test
    fun ownerFlagUnlocksWithoutAPurchase() {
        assertTrue(OwnerEntitlement.effectivePremium(billingUnlocked = false, ownerUnlocked = true))
    }

    @Test
    fun publicBuildStaysLockedWithoutAPurchase() {
        assertFalse(OwnerEntitlement.effectivePremium(billingUnlocked = false, ownerUnlocked = false))
    }

    @Test
    fun purchaseStillUnlocksPublicBuild() {
        assertTrue(OwnerEntitlement.effectivePremium(billingUnlocked = true, ownerUnlocked = false))
    }

    @Test
    fun debugVariantCarriesTheOwnerFlag() {
        // Unit tests run against the debug variant, which is an owner build.
        assertTrue(BuildConfig.OWNER_UNLOCKED)
    }
}
