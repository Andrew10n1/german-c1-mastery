package com.example.diagnostics

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local funnel analytics without a third-party SDK: the events the paywall and
 * onboarding funnels need are appended to a compact JSONL file in app storage.
 * No identifiers, no network egress — the file leaves the device only when the
 * user shares it (Profile › Diagnose › Export), same channel as crash reports.
 *
 * Funnel of record: paywall_shown → paywall_cta_tapped → trial_started →
 * purchase_unlocked, plus session_started with the pillar, so conversion can be
 * read against actual usage.
 */
object FunnelLog {

    private const val MAX_EVENTS = 5_000
    const val FILE_NAME = "funnel-events.jsonl"

    object Events {
        const val APP_OPEN = "app_open"
        const val SESSION_STARTED = "session_started"
        const val SESSION_SCREEN_SHOWN = "session_screen_shown"
        const val SESSION_COMPLETED = "session_completed"
        const val PAYWALL_SHOWN = "paywall_shown"
        const val PAYWALL_CTA_TAPPED = "paywall_cta_tapped"
        const val TRIAL_STARTED = "trial_started"
        const val PURCHASE_UNLOCKED = "purchase_unlocked"
        const val EXAM_STARTED = "exam_started"
        const val EXAM_COMPLETED = "exam_completed"
    }

    fun log(dir: File, event: String, props: Map<String, Any?> = emptyMap(), now: Long = System.currentTimeMillis()) {
        runCatching {
            dir.mkdirs()
            val line = JSONObject()
                .put("t", now)
                .put("e", event)
            for ((k, v) in props) if (v != null) line.put(k, v)
            File(dir, FILE_NAME).appendText(line.toString() + "\n")
        }
    }

    fun read(dir: File): List<JSONObject> = runCatching {
        val f = File(dir, FILE_NAME)
        if (!f.exists()) emptyList()
        else f.readLines().filter { it.isNotBlank() }.mapNotNull { runCatching { JSONObject(it) }.getOrNull() }
    }.getOrDefault(emptyList())

    /** Funnel summary: distinct-step counts for the paywall funnel, newest-first input. */
    fun paywallFunnel(dir: File): Map<String, Int> {
        val events = read(dir)
        val steps = listOf(Events.PAYWALL_SHOWN, Events.PAYWALL_CTA_TAPPED, Events.TRIAL_STARTED, Events.PURCHASE_UNLOCKED)
        return steps.associateWith { s -> events.count { it.optString("e") == s } }
    }

    /** Keeps the file bounded; called on app open. */
    fun trim(dir: File) {
        runCatching {
            val f = File(dir, FILE_NAME)
            if (!f.exists()) return
            val lines = f.readLines()
            if (lines.size > MAX_EVENTS) f.writeText(lines.takeLast(MAX_EVENTS).joinToString("\n") + "\n")
        }
    }

    fun export(dir: File, target: File): Result<File> = runCatching {
        val src = File(dir, FILE_NAME)
        if (!src.exists()) error("Keine Ereignisse aufgezeichnet")
        JSONArray().apply { read(dir).forEach { put(it) } }.toString(2).let { text ->
            val tmp = File(target.parentFile, target.name + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(target)) { tmp.delete(); error("Export fehlgeschlagen") }
        }
        target
    }
}
