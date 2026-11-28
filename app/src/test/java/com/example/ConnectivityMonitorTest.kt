package com.example

import android.net.NetworkCapabilities
import com.example.data.resource.ConnectivityMonitor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ConnectivityMonitorTest {
    @Test
    fun onlineRequiresBothInternetAndValidatedCapabilities() {
        val validatedInternet = NetworkCapabilities().apply {
            addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
        val unvalidatedInternet = NetworkCapabilities().apply {
            addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        val validatedWithoutInternet = NetworkCapabilities().apply {
            addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        assertTrue(ConnectivityMonitor.hasValidatedInternet(validatedInternet))
        assertFalse(ConnectivityMonitor.hasValidatedInternet(unvalidatedInternet))
        assertFalse(ConnectivityMonitor.hasValidatedInternet(validatedWithoutInternet))
        assertFalse(ConnectivityMonitor.hasValidatedInternet(null))
    }
}
