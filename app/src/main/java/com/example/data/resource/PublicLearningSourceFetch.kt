package com.example.data.resource

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

/** Bounded public-source fetch, no cookies/credentials, no redirects to private network addresses. */
internal object PublicLearningSourceFetch {
    private fun isPublicAddress(a: InetAddress): Boolean = !a.isAnyLocalAddress && !a.isLoopbackAddress &&
        !a.isLinkLocalAddress && !a.isSiteLocalAddress && !a.isMulticastAddress &&
        !(a.address.size == 16 && (a.address[0].toInt() and 0xfe) == 0xfc)
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .dns(object : okhttp3.Dns {
            override fun lookup(hostname: String): List<InetAddress> = InetAddress.getAllByName(hostname).toList().also {
                require(it.isNotEmpty() && it.all(::isPublicAddress)) { "Private network sources are not supported" }
            }
        }).connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

    suspend fun text(url: String, maxBytes: Int = 1_500_000): String = withContext(Dispatchers.IO) {
        fetch(url, maxBytes.toLong(), android.os.SystemClock.elapsedRealtime() + 30_000L) { body ->
            val out = java.io.ByteArrayOutputStream()
            body.byteStream().use { input -> copyBounded(input, out, maxBytes.toLong(), Long.MAX_VALUE) }
            out.toByteArray().toString(body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8)
        }
    }
    suspend fun download(url: String, file: File, maxBytes: Long, deadlineMs: Long) = withContext(Dispatchers.IO) {
        try {
            fetch(url, maxBytes, deadlineMs) { body -> file.outputStream().use { out ->
                body.byteStream().use { copyBounded(it, out, maxBytes, deadlineMs) }
            } }
        } catch (error: Exception) { file.delete(); throw error }
    }
    private fun <T> fetch(url: String, maxBytes: Long, deadlineMs: Long = Long.MAX_VALUE, consume: (okhttp3.ResponseBody) -> T): T {
        var next = url
        repeat(4) {
            val uri = URI(next)
            require(uri.scheme == "https" && uri.userInfo == null && uri.port in listOf(-1, 443)) { "Only public HTTPS sources are supported" }
            require(uri.host != null)
            client.newBuilder().callTimeout(
                if (deadlineMs == Long.MAX_VALUE) 0L else (deadlineMs - android.os.SystemClock.elapsedRealtime()).also { require(it > 0) { "Source processing deadline exceeded" } },
                TimeUnit.MILLISECONDS
            ).build().newCall(Request.Builder().url(next).header("User-Agent", "GermanC1MasteryApp/2.0").build()).execute().use { response ->
                if (response.code in 300..399) next = uri.resolve(requireNotNull(response.header("Location"))).toString()
                else {
                    require(response.isSuccessful) { "Source unavailable (HTTP ${response.code})" }
                    val body = requireNotNull(response.body)
                    require(body.contentLength() <= maxBytes) { "Source too large" }
                    return consume(body)
                }
            }
        }
        error("Too many source redirects")
    }
    private fun copyBounded(input: java.io.InputStream, out: java.io.OutputStream, limit: Long, deadlineMs: Long) {
        var total = 0L
        val buffer = ByteArray(8192)
        while (true) {
            require(android.os.SystemClock.elapsedRealtime() < deadlineMs) { "Source processing deadline exceeded" }
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= limit) { "Source too large" }
            out.write(buffer, 0, count)
        }
    }
}
