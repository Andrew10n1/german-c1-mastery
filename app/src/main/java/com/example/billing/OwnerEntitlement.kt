package com.example.billing

/**
 * Owner/unlocked mode (3 Dec 2026, Instinct). Build types that set
 * BuildConfig.OWNER_UNLOCKED (debug and the owner's "personal" build) open every
 * premium surface. Release and benchmark builds set it to false, so the public
 * Play-Billing paywall logic is unchanged for other users.
 */
object OwnerEntitlement {
    /** Effective premium: a Play purchase OR the owner build flag. */
    fun effectivePremium(billingUnlocked: Boolean, ownerUnlocked: Boolean): Boolean =
        billingUnlocked || ownerUnlocked
}
