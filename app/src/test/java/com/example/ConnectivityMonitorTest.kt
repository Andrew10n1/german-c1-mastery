package com.example

import android.net.NetworkCapabilities
import com.example.data.resource.ConnectivityMonitor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ConnectivityMonitorTest {
    private fun capsWith(vararg capabilities: Int): NetworkCapabilities {
        val caps = ShadowNetworkCapabilities.newInstance()
        val shadow: ShadowNetworkCapabilities = Shadows.shadowOf(caps)
        capabilities.forEach { shadow.addCapability(it) }
        return caps
    }

    @Test
    fun onlineRequiresBothInternetAndValidatedCapabilities() {
        val validatedInternet = capsWith(
            NetworkCapabilities.NET_CAPABILITY_INTERNET,
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
        val unvalidatedInternet = capsWith(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val validatedWithoutInternet = capsWith(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        assertTrue(ConnectivityMonitor.hasValidatedInternet(validatedInternet))
        assertFalse(ConnectivityMonitor.hasValidatedInternet(unvalidatedInternet))
        assertFalse(ConnectivityMonitor.hasValidatedInternet(validatedWithoutInternet))
        assertFalse(ConnectivityMonitor.hasValidatedInternet(null))
    }
}
