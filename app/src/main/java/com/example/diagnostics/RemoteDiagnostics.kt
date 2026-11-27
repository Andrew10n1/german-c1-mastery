package com.example.diagnostics

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Optional remote upload for the local diagnostics files (funnel events and
 * crash reports). Consistent with the app's privacy stance:
 *
 * - Opt-in only: nothing leaves the device unless an endpoint is configured.
 *   The endpoint comes from [RemoteDiagnosticsConfig], which reads the
 *   `diagnostics.endpoint` build config field; without it, this object is
 *   inert and the local-only behaviour is unchanged.
 * - No third-party SDK, no persistent identifiers: uploads carry the event
 *   payload and the app version, nothing else.
 * - Sent-at-most-once: uploaded files are renamed to a `.sent` suffix and
 *   pruned, so a crash loop cannot produce unbounded retry traffic.
 */
object RemoteDiagnostics {

    /** Diagnostics must never be sent over cleartext HTTP or credential-bearing URLs. */
    internal fun isSecureEndpoint(endpoint: String): Boolean {
        val parsed = runCatching { URI(endpoint) }.getOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) &&
            parsed.host.isNotBlank() &&
            parsed.userInfo == null
    }

    /** Reads configuration; overridable for tests. */
    @Volatile
    var configProvider: (Context) -> Config = { RemoteDiagnosticsConfig.load(it) }

    data class Config(val endpoint: String?, val apiKey: String?)

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_UPLOAD_BYTES = 512 * 1024
    private const val MAX_CRASH_BODY_BYTES = 64 * 1024

    /** Returns true when anything was uploaded; for tests and diagnostics UI. */
    fun uploadPending(context: Context): Boolean {
        val config = runCatching { configProvider(context) }.getOrNull() ?: return false
        val endpoint = config.endpoint?.takeIf { it.isNotBlank() } ?: return false

        val payload = buildPayload(context) ?: return false
        val ok = post(endpoint, config.apiKey, payload)
        if (ok) markSent(context)
        return ok
    }

    internal fun buildPayload(context: Context): JSONObject? {
        val dir = context.filesDir
        val events = FunnelLog.read(dir)
        val crashes = CrashCapture.reports(context)
            .filter { !it.name.endsWith(".sent") }
            .take(5)
        if (events.isEmpty() && crashes.isEmpty()) return null

        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "unknown"

        val body = JSONObject().apply {
            put("version", version)
            put("events", JSONArray().apply { events.takeLast(500).forEach { put(it) } })
            put("crashes", JSONArray().apply {
                crashes.forEach { put(JSONObject().put("file", it.name).put("body", readBounded(it, MAX_CRASH_BODY_BYTES))) }
            })
        }
        return trimPayloadToLimit(body)
    }

    /** Read crash files without loading arbitrarily large local files into memory. */
    internal fun readBounded(file: File, maxBytes: Int): String {
        require(maxBytes >= 0)
        val output = java.io.ByteArrayOutputStream(maxBytes.coerceAtMost(8192))
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var remaining = maxBytes
            while (remaining > 0) {
                val count = input.read(buffer, 0, minOf(buffer.size, remaining))
                if (count < 0) break
                output.write(buffer, 0, count)
                remaining -= count
            }
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }

    /** Enforce the upload cap in UTF-8 bytes after JSON escaping, not character count. */
    internal fun trimPayloadToLimit(body: JSONObject): JSONObject? {
        fun byteSize() = body.toString().toByteArray(Charsets.UTF_8).size
        if (byteSize() > MAX_UPLOAD_BYTES) body.put("events", JSONArray())
        val crashes = body.optJSONArray("crashes")
        while (byteSize() > MAX_UPLOAD_BYTES && crashes != null && crashes.length() > 0) {
            crashes.remove(crashes.length() - 1)
        }
        if (byteSize() > MAX_UPLOAD_BYTES) return null
        if (body.optJSONArray("events")?.length() == 0 && crashes?.length() == 0) return null
        return body
    }

    private fun post(endpoint: String, apiKey: String?, body: JSONObject): Boolean = runCatching {
        check(isSecureEndpoint(endpoint)) { "Remote diagnostics endpoint must be a valid HTTPS URL without embedded credentials." }
        val conn = URL(endpoint).openConnection() as HttpURLConnection
        try {
            conn.instanceFollowRedirects = false
            conn.requestMethod = "POST"
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            if (!apiKey.isNullOrBlank()) conn.setRequestProperty("X-Diagnostics-Key", apiKey)
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun markSent(context: Context) {
        CrashCapture.reports(context)
            .filter { !it.name.endsWith(".sent") }
            .forEach { runCatching { it.renameTo(File(it.parentFile, it.name + ".sent")) } }
        // Funnel events stay in place (they are append-only and rotated by
        // FunnelLog.trim); uploads are idempotent summaries, not a ledger sync.
    }
}
