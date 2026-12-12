package com.example.data.resource

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

/** Bounded public-source fetch, no cookies/credentials, no redirects to private network addresses. */
// Widened from internal to public during the :domain-engine split (1 Dec 2026):
// used from both :domain-engine and :app now.
object PublicLearningSourceFetch {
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
        fetch(url, maxBytes.toLong(), android.os.SystemClock.elapsedRealtime() + 30_000L) { _, body ->
            val out = java.io.ByteArrayOutputStream()
            body.byteStream().use { input -> copyBounded(input, out, maxBytes.toLong(), Long.MAX_VALUE) }
            out.toByteArray().toString(body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8)
        }
    }

    suspend fun download(url: String, file: File, maxBytes: Long, deadlineMs: Long) = withContext(Dispatchers.IO) {
        try {
            fetch(url, maxBytes, deadlineMs) { _, body ->
                file.outputStream().use { out ->
                    body.byteStream().use { copyBounded(it, out, maxBytes, deadlineMs) }
                }
            }
        } catch (cancelled: CancellationException) {
            file.delete()
            throw cancelled
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    /**
     * Resumable download for big files (the ~190 MB Whisper model, 8 Dec 2026). The partial [file] is
     * kept on failure and on cancellation, so a later call continues with `Range: bytes=<size>-`.
     * A 206 answer is appended; a 200 answer (server ignored the range) restarts the file from zero;
     * a 416 whose Content-Range total equals the partial's size means the file is already complete and is kept for verification; any other 416 means the partial is unusable, so it is deleted and the download starts clean. Transient
     * errors are retried up to [maxAttempts] times with a growing pause. The caller owns the file:
     * it must verify the finished file (checksum) and delete it when that fails.
     */
    suspend fun downloadResumable(
        url: String,
        file: File,
        maxBytes: Long,
        deadlineMs: Long,
        maxAttempts: Int = 4
    ) = withContext(Dispatchers.IO) {
        var attempt = 0
        while (true) {
            attempt++
            val have = if (file.isFile) file.length() else 0L
            if (have > maxBytes) file.delete()
            val start = if (file.isFile) file.length() else 0L
            try {
                fetch(url, maxBytes, deadlineMs, rangeStart = start) { code, body ->
                    val append = start > 0L && code == 206
                    FileOutputStream(file, append).use { out ->
                        body.byteStream().use {
                            copyBounded(it, out, maxBytes - (if (append) start else 0L), deadlineMs)
                        }
                    }
                }
                return@withContext
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (error is RangeNotSatisfiable && isAlreadyComplete(start, error.total)) return@withContext
                if (error.message?.contains("HTTP 416") == true) file.delete()
                if (attempt >= maxAttempts) throw error
                delay(1_000L * attempt)
            }
        }
    }

    /**
     * Enqueue rather than execute synchronously so cancellation can close the
     * active OkHttp call immediately, including while a response body is read.
     */
    suspend fun <T> executeCancellable(
        call: Call,
        consume: (okhttp3.ResponseBody) -> T
    ): T = executeCancellableCoded(call) { _, body -> consume(body) }

    /** Same as [executeCancellable], but [consume] also gets the HTTP status code (200 or 206). */
    private suspend fun <T> executeCancellableCoded(
        call: Call,
        consume: (Int, okhttp3.ResponseBody) -> T
    ): T = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { call.cancel() }
        try {
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, error: IOException) {
                    if (continuation.isActive) continuation.resumeWith(Result.failure(error))
                }

                override fun onResponse(call: Call, response: Response) {
                    if (!continuation.isActive) {
                        response.close()
                        return
                    }
                    val responseJob = CoroutineScope(continuation.context).launch(Dispatchers.IO) {
                        try {
                            val value = response.use {
                                if (it.code in 300..399) {
                                    throw RedirectResponse(it.code, it.header("Location"))
                                }
                                if (it.code == 416) throw RangeNotSatisfiable(contentRangeTotal(it.header("Content-Range")))
                                require(it.isSuccessful) { "Source unavailable (HTTP ${it.code})" }
                                val body = requireNotNull(it.body)
                                consume(it.code, body)
                            }
                            if (continuation.isActive) continuation.resumeWith(Result.success(value))
                        } catch (error: Throwable) {
                            if (continuation.isActive) continuation.resumeWith(Result.failure(error))
                        }
                    }
                    responseJob.invokeOnCompletion { response.close() }
                }
            })
        } catch (error: Throwable) {
            if (continuation.isActive) continuation.resumeWith(Result.failure(error))
        }
    }

    /** HTTP 416; [total] is the full size from the Content-Range header when the server sent it. */
    class RangeNotSatisfiable(val total: Long?) : IOException("Source unavailable (HTTP 416)")

    /** Total from a "bytes star-slash N" Content-Range value (e.g. N = 190000000); anything else gives null. */
    fun contentRangeTotal(header: String?): Long? =
        header?.trim()?.let { Regex("""^bytes\s+\*/(\d+)$""").find(it)?.groupValues?.get(1)?.toLongOrNull() }

    /** BA-06: a 416 for `Range: bytes=<size>-` where size equals the full length means the file is already complete. */
    fun isAlreadyComplete(fileLength: Long, total: Long?): Boolean = total != null && total > 0 && fileLength == total

    private class RedirectResponse(val statusCode: Int, val location: String?) :
        IOException("Redirect $statusCode")

    private suspend fun <T> fetch(
        url: String,
        maxBytes: Long,
        deadlineMs: Long = Long.MAX_VALUE,
        rangeStart: Long = 0L,
        consume: (Int, okhttp3.ResponseBody) -> T
    ): T {
        var next = url
        repeat(4) {
            val uri = URI(next)
            require(uri.scheme == "https" && uri.userInfo == null && uri.port in listOf(-1, 443)) {
                "Only public HTTPS sources are supported"
            }
            require(uri.host != null)
            val callTimeoutMs = if (deadlineMs == Long.MAX_VALUE) 0L else
                (deadlineMs - android.os.SystemClock.elapsedRealtime()).also {
                    require(it > 0) { "Source processing deadline exceeded" }
                }
            val request = Request.Builder()
                .url(next)
                // (Entdecken sources, 29 Nov 2026.) The app's own UA
                // ("GermanC1MasteryApp/2.0") is the most likely publisher-side
                // block for the in-app article reader and transcript fetch:
                // several of these pages sit behind bot protection that
                // rejects non-browser clients, so tapping a source loaded
                // nothing. Same stock Chrome-on-Android UA as the feed
                // fetcher (GermanLearningResourceDiscovery) and the ZDF
                // resolver.
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
                .apply { if (rangeStart > 0L) header("Range", "bytes=$rangeStart-") }
                .build()
            val call = client.newBuilder()
                .callTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
                .build()
                .newCall(request)
            try {
                return executeCancellableCoded(call) { code, body ->
                    require(body.contentLength() <= maxBytes) { "Source too large" }
                    consume(code, body)
                }
            } catch (redirect: RedirectResponse) {
                next = uri.resolve(redirect.location ?: throw java.io.IOException("Weiterleitung ohne Ziel")).toString()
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
