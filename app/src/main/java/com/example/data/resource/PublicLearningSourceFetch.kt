package com.example.data.resource

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

/** Bounded public-source fetch, no cookies/credentials, no redirects to local/private network addresses. */
internal object PublicLearningSourceFetch {
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .dns(object : okhttp3.Dns {
            override fun lookup(hostname: String): List<InetAddress> =
                InetAddress.getAllByName(hostname).toList().also { addresses ->
                    require(addresses.isNotEmpty() && addresses.all(::isPublicAddress)) { "Private network sources are not supported" }
                }
        })
        .connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    suspend fun text(url: String, maxBytes: Int = 1_500_000): String = withContext(Dispatchers.IO) {
        var next = url
        repeat(4) {
            val uri = URI(next)
            require(uri.scheme == "https" && uri.userInfo == null && uri.port in listOf(-1, 443)) { "Only public HTTPS source URLs are supported" }
            val host = requireNotNull(uri.host)
            require(InetAddress.getAllByName(host).all { address ->
                !address.isAnyLocalAddress && !address.isLoopbackAddress && !address.isLinkLocalAddress &&
                    !address.isSiteLocalAddress && !address.isMulticastAddress &&
                    !(address.address.size == 16 && (address.address[0].toInt() and 0xfe) == 0xfc)
            }) { "Private network sources are not supported" }
            client.newCall(Request.Builder().url(next).header("User-Agent", "GermanC1MasteryApp/2.0").build()).execute().use { response ->
                if (response.code in 300..399) {
                    next = uri.resolve(requireNotNull(response.header("Location"))).toString()
                } else {
                    require(response.isSuccessful) { "Source unavailable (HTTP ${response.code})" }
                    val body = requireNotNull(response.body)
                    require(body.contentLength() <= maxBytes) { "Source too large" }
                    val bytes = body.byteStream().use { it.readBytesBounded(maxBytes) }
                    val charset = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
                    return@withContext bytes.toString(charset)
                }
            }
        }
        error("Too many source redirects")
    }
    private fun isPublicAddress(address: InetAddress): Boolean =
        !address.isAnyLocalAddress && !address.isLoopbackAddress && !address.isLinkLocalAddress &&
            !address.isSiteLocalAddress && !address.isMulticastAddress &&
            !(address.address.size == 16 && (address.address[0].toInt() and 0xfe) == 0xfc)

    private fun java.io.InputStream.readBytesBounded(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            require(out.size() + count <= limit) { "Source too large" }
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }
}
