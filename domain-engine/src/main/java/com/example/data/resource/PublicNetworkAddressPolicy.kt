package com.example.data.resource

import java.net.InetAddress

/**
 * Shared address classification for outbound public-source clients.
 *
 * Every address returned by DNS must pass this predicate. Keep podcast-feed
 * and learning-resource fetches on the same fail-closed policy.
 */
object PublicNetworkAddressPolicy {
    fun isPublicAddress(address: InetAddress): Boolean =
        !address.isAnyLocalAddress && !address.isLoopbackAddress &&
            !address.isLinkLocalAddress && !address.isSiteLocalAddress &&
            !address.isMulticastAddress &&
            !(address.address.size == 16 && (address.address[0].toInt() and 0xfe) == 0xfc)
}
