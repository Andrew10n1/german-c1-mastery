package com.example

import com.example.audio.PodcastRssClient
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Deterministic offline DNS for unit tests: fixture hosts under example.* resolve to a
 * public documentation-independent address, everything else fails closed like production.
 */
object TestDns {
    private val publicAddress = byteArrayOf(93.toByte(), 184.toByte(), 216.toByte(), 34.toByte())

    fun install() {
        PodcastRssClient.hostResolver = { host ->
            val h = host.lowercase()
            if (h.contains("example.")) arrayOf(InetAddress.getByAddress(host, publicAddress))
            else throw UnknownHostException(host)
        }
    }
}
