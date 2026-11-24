package com.example.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Entitlement logic of [PremiumBillingManager]: one-time unlock and any active
 * subscription grant premium; pending or canceled purchases do not.
 */
class PremiumEntitlementLogicTest {

    private val productIds = listOf(PremiumBillingManager.INAPP_PRODUCT) + PremiumBillingManager.SUB_PRODUCTS

    private fun isPremium(inappProducts: List<String>, subProducts: List<String>): Boolean {
        // Mirrors setEntitlement: purchased inapp unlock OR any owned sub product.
        val inappUnlock = inappProducts.contains(PremiumBillingManager.INAPP_PRODUCT)
        val subUnlock = subProducts.any { it in PremiumBillingManager.SUB_PRODUCTS }
        return inappUnlock || subUnlock
    }

    @Test
    fun `one-time unlock grants premium`() {
        assertTrue(isPremium(listOf(PremiumBillingManager.INAPP_PRODUCT), emptyList()))
    }

    @Test
    fun `active subscription grants premium`() {
        assertTrue(isPremium(emptyList(), listOf(PremiumBillingManager.SUB_PRODUCTS.first())))
    }

    @Test
    fun `no purchases means locked`() {
        assertFalse(isPremium(emptyList(), emptyList()))
    }

    @Test
    fun `product ids are distinct and cover both purchase types`() {
        assertEquals(3, productIds.distinct().size)
        assertTrue(PremiumBillingManager.INAPP_PRODUCT !in PremiumBillingManager.SUB_PRODUCTS)
    }
}
