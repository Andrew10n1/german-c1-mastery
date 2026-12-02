package com.example.domain.engine

import java.net.URI

/**
 * Shared baseline for publisher and media HTTPS URLs.
 *
 * Host allowlists and path-specific policies stay with their callers. This
 * parser consistently rejects credentials, non-default ports, malformed
 * authorities, and URIs without a hostname before those policies inspect it.
 */
internal fun parseSecureHttpsUri(raw: String): URI? {
    val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
    if (!uri.isAbsolute || !uri.scheme.equals("https", ignoreCase = true)) return null
    if (uri.rawUserInfo != null || (uri.port != -1 && uri.port != 443)) return null
    return uri.takeIf { !it.host.isNullOrBlank() }
}
