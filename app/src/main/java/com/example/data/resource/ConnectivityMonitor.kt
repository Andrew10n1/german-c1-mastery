package com.example.data.resource

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** §37: global connectivity signal for a non-blocking offline banner. */
object ConnectivityMonitor {
    internal fun hasValidatedInternet(caps: NetworkCapabilities?): Boolean =
        caps != null &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

    // D27 (29 Nov 2026): a device without a ConnectivityManager used to be
    // reported online, so the app attempted fetches that were guaranteed to
    // fail. No manager means "unknown", and unknown is offline, not online.
    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        return hasValidatedInternet(cm.getNetworkCapabilities(network))
    }

    /**
     * Observe only Android's default network. Watching every network can report
     * the device online when a non-default VPN, Wi-Fi or cellular network appears,
     * even though the app's default route is still offline.
     */
    fun onlineFlow(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            // D27 (29 Nov 2026): no manager means "unknown", and unknown is
            // offline — the flow used to emit true here.
            trySend(false)
            awaitClose { }
            return@callbackFlow
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(hasValidatedInternet(cm.getNetworkCapabilities(network)))
            }

            override fun onLost(network: Network) {
                // A replacement default network may already be active.
                trySend(isOnline(context))
            }

            override fun onUnavailable() {
                trySend(false)
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(hasValidatedInternet(caps))
            }
        }
        trySend(isOnline(context))
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }
}
