package com.example

import android.content.Intent

/** Extra a forwarding component may set to hand shared text to MainActivity. */
const val EXTRA_SHARED_TEXT = "shared_text"

/**
 * Text or link shared from another app (browser, news app) into "Meine Quellen" (8 Dec 2026).
 * Pure parsing; the activity only stores the result and the screen pre-fills its input. Nothing is added without a tap.
 */
object ShareIntent {
    private const val MAX = 62_000
    private val urlRegex = Regex("https?://\\S+", RegexOption.IGNORE_CASE)

    /** The shared text to pre-fill, or null when [intent] is not a share of plain text. */
    fun sharedInput(intent: Intent?): String? {
        if (intent == null) return null
        val raw = when (intent.action) {
            Intent.ACTION_SEND -> if (intent.type?.startsWith("text/") == false) null else intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> intent.getStringExtra(EXTRA_SHARED_TEXT)
        } ?: return null
        return normalise(raw)
    }

    /**
     * Browsers share "Title\nhttps://link": when the text holds exactly one link and little else, the link alone is kept so the
     * add flow fetches the page. Longer text with a link inside stays as pasted text.
     */
    fun normalise(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        val links = urlRegex.findAll(t).toList()
        val result = if (links.size == 1 && t.length - links[0].value.length <= 200) links[0].value.trimEnd('.', ',', ')') else t
        return result.take(MAX)
    }
}
