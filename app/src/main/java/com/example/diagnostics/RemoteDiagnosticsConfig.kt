package com.example.diagnostics

import android.content.Context
import android.content.pm.PackageManager

/**
 * Configuration for [RemoteDiagnostics]. Nothing is hardcoded: the endpoint
 * and sender key come from manifest meta-data, which ships empty and is filled
 * by CI from secrets at build time — never committed.
 *
 * The key is a sender token for the diagnostics endpoint only; it grants no
 * access to any other service and is not an AI provider key.
 */
object RemoteDiagnosticsConfig {

    private const val META_ENDPOINT = "com.example.DIAGNOSTICS_ENDPOINT"
    private const val META_API_KEY = "com.example.DIAGNOSTICS_KEY"

    fun load(context: Context): RemoteDiagnostics.Config {
        val meta = runCatching {
            context.packageManager
                .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
                .metaData
        }.getOrNull()
        val endpoint: String? = meta?.getString(META_ENDPOINT)?.takeIf { it.isNotBlank() }
        val key: String? = meta?.getString(META_API_KEY)?.takeIf { it.isNotBlank() }
        return RemoteDiagnostics.Config(endpoint, key)
    }
}
