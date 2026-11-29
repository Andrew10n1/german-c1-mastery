package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.example.diagnostics.FunnelLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Play Billing for the premium unlock. Product ids:
 *  - c1_mastery_premium  (inapp, one-time full unlock)
 *  - c1_mastery_premium_monthly / _yearly (subs)
 * The unlock is a local entitlement derived from Play ownership; nothing is stored
 * on a server, so a restored install re-queries purchases instead of a backend.
 */
class PremiumBillingManager(
    context: Context,
    private val scope: CoroutineScope,
    private val onEntitlementChanged: (Boolean) -> Unit
) : PurchasesUpdatedListener {

    data class Offer(
        val productId: String,
        val title: String,
        val price: String,
        val offerToken: String? = null,
        val isSubscription: Boolean
    )

    private val _premiumUnlocked = MutableStateFlow(false)
    val premiumUnlocked: StateFlow<Boolean> = _premiumUnlocked.asStateFlow()

    private val _offers = MutableStateFlow<List<Offer>>(emptyList())
    val offers: StateFlow<List<Offer>> = _offers.asStateFlow()

    private val _pending = MutableStateFlow(false)
    val pending: StateFlow<Boolean> = _pending.asStateFlow()

    val connectionError = MutableStateFlow<String?>(null)

    private val funnelDir: File = File(context.filesDir, "diagnostics")

    private fun logFunnel(event: String, props: Map<String, Any?> = emptyMap()) {
        FunnelLog.log(funnelDir, event, props)
    }

    fun logPaywallShown() = logFunnel(FunnelLog.Events.PAYWALL_SHOWN)

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        // Play Billing v8 (29 Nov 2026): the parameterless enablePendingPurchases()
        // was removed; one-time products must be enabled explicitly.
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private val detailsByProduct = mutableMapOf<String, ProductDetails>()

    fun connect() {
        if (client.isReady) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    connectionError.value = null
                    scope.launch {
                        loadOffers()
                        restorePurchases()
                    }
                } else {
                    connectionError.value = "Billing unavailable (${result.responseCode})"
                }
            }

            override fun onBillingServiceDisconnected() {
                // The next connect() attempt re-establishes the connection.
            }
        })
    }

    private suspend fun loadOffers() {
        val inappResult = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(INAPP_PRODUCT)
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build()
                    )
                ).build()
        )
        val subResult = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    SUB_PRODUCTS.map { id ->
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(id)
                            .setProductType(BillingClient.ProductType.SUBS)
                            .build()
                    }
                ).build()
        )
        val offers = mutableListOf<Offer>()
        (inappResult.productDetailsList ?: emptyList()).forEach { details ->
            detailsByProduct[details.productId] = details
            val price = details.oneTimePurchaseOfferDetails?.formattedPrice ?: return@forEach
            offers.add(Offer(details.productId, details.name, price, isSubscription = false))
        }
        (subResult.productDetailsList ?: emptyList()).forEach { details ->
            detailsByProduct[details.productId] = details
            val token = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            val price = details.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList
                ?.firstOrNull()?.formattedPrice ?: return@forEach
            offers.add(Offer(details.productId, details.name, price, token, isSubscription = true))
        }
        _offers.value = offers
    }

    suspend fun restorePurchases() {
        if (!client.isReady) return
        val inapp = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP).build()
        )
        val subs = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS).build()
        )
        setEntitlement(inapp.purchasesList, subs.purchasesList)
    }

    private fun setEntitlement(inappPurchases: List<Purchase>, subPurchases: List<Purchase>) {
        val owned = inappPurchases.any { p ->
            p.purchaseState == Purchase.PurchaseState.PURCHASED &&
                p.products.contains(INAPP_PRODUCT)
        } || subPurchases.any { p ->
            p.purchaseState == Purchase.PurchaseState.PURCHASED &&
                p.products.any { it in SUB_PRODUCTS }
        }
        val previous = _premiumUnlocked.value
        _premiumUnlocked.value = owned
        if (owned != previous) {
            logFunnel(FunnelLog.Events.PURCHASE_UNLOCKED)
            onEntitlementChanged(owned)
        }
    }

    fun launchPurchase(activity: Activity, offer: Offer) {
        val details = detailsByProduct[offer.productId] ?: return
        logFunnel(FunnelLog.Events.PAYWALL_CTA_TAPPED, mapOf("product" to offer.productId))
        val params = if (offer.isSubscription && offer.offerToken != null) {
            BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(
                    listOf(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                            .setProductDetails(details)
                            .setOfferToken(offer.offerToken)
                            .build()
                    )
                ).build()
        } else {
            BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(
                    listOf(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                            .setProductDetails(details)
                            .build()
                    )
                ).build()
        }
        _pending.value = true
        client.launchBillingFlow(activity, params)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        _pending.value = false
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val inapp = purchases.orEmpty().filter { it.products.contains(INAPP_PRODUCT) }
                val subs = purchases.orEmpty().filter { p -> p.products.any { it in SUB_PRODUCTS } }
                setEntitlement(inapp, subs)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> connectionError.value = "Purchase failed (${result.responseCode})"
        }
    }

    fun dispose() {
        client.endConnection()
    }

    companion object {
        const val INAPP_PRODUCT = "c1_mastery_premium"
        val SUB_PRODUCTS = listOf("c1_mastery_premium_monthly", "c1_mastery_premium_yearly")
    }
}
