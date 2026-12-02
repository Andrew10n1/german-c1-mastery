package com.example.data.resource

import java.net.InetAddress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicNetworkAddressPolicyTest {
    @Test
    fun rejectsLocalPrivateLinkLocalAndMulticastAddresses() {
        val nonPublicHosts = listOf(
            "0.0.0.0",
            "127.0.0.1",
            "10.0.0.1",
            "172.16.0.1",
            "192.168.1.1",
            "169.254.1.1",
            "224.0.0.1",
            "::",
            "::1",
            "fe80::1",
            "fc00::1",
            "ff02::1"
        )

        nonPublicHosts.forEach { host ->
            assertFalse(
                "$host must not be accepted as a public source address",
                PublicNetworkAddressPolicy.isPublicAddress(InetAddress.getByName(host))
            )
        }
    }

    @Test
    fun acceptsPublicIpv4AndIpv6Addresses() {
        listOf("93.184.216.34", "2606:4700:4700::1111").forEach { host ->
            assertTrue(
                "$host should be accepted as a public source address",
                PublicNetworkAddressPolicy.isPublicAddress(InetAddress.getByName(host))
            )
        }
    }
}
