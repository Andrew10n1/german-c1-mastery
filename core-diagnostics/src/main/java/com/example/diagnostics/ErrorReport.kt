package com.example.diagnostics

/**
 * Builds the "Fehler melden" text report. Pure Kotlin so it can be unit-tested.
 *
 * ALLOWLIST (the only things that can appear in a report):
 *  1. app version, Android version, device model, database schema version
 *  2. crash reports, reduced to: header lines (time, thread, version), exception CLASS NAMES and
 *     stack frames. Exception messages are dropped (they may contain learner text).
 *  3. non-fatal error log lines from [ErrorLog] (tag, label, exception class, app frame)
 *  4. funnel event NAMES with timestamps (event properties are dropped)
 * Never included: Gemini key, learner answers/journal text, recordings, any other file.
 * As a second layer every line is scrubbed for key patterns and any caller-supplied secrets.
 */
object ErrorReport {
    const val MAX_CRASHES = 3
    private const val MAX_LINES_PER_CRASH = 80
    private const val MAX_LINE = 240
    private const val MAX_FUNNEL = 40

    data class Input(
        val appVersion: String,
        val androidVersion: String,
        val deviceModel: String,
        val schemaVersion: String,
        val crashReports: List<String>,
        val errorLines: List<String>,
        val funnel: List<Pair<Long, String>> = emptyList(),
        /** Secrets (e.g. the Gemini key) that must never appear, even if some line contains them. */
        val secrets: List<String> = emptyList(),
        val generatedAtMs: Long = System.currentTimeMillis()
    )

    private val keyPattern = Regex("AIza[0-9A-Za-z_\\-]{20,}")
    private val queryKeyPattern = Regex("(?i)([?&](?:key|api_key|apikey|token|access_token)=)[^&\\s]+")
    private val bearerPattern = Regex("(?i)(bearer\\s+)[A-Za-z0-9._\\-]{12,}")
    private val frameLine = Regex("^\\s*at\\s+[\\w.$<>/\\-]+\\([\\w.\\s:\\-]*\\)\\s*$")
    private val moreLine = Regex("^\\s*\\.\\.\\.\\s+\\d+\\s+more\\s*$")
    private val exceptionLine = Regex("^(Caused by:\\s+|Suppressed:\\s+)?([A-Za-z_][\\w$]*(?:\\.[A-Za-z_][\\w$]*)+)(?::.*)?$")
    private val headerLine = Regex("^(time|thread|version):\\s*[\\w .:\\-]{0,60}$")

    fun scrub(text: String, secrets: List<String>): String {
        var out = text
        for (s in secrets) if (s.length >= 6) out = out.replace(s, "[entfernt]")
        out = keyPattern.replace(out, "[entfernt]")
        out = queryKeyPattern.replace(out) { it.groupValues[1] + "[entfernt]" }
        out = bearerPattern.replace(out) { it.groupValues[1] + "[entfernt]" }
        return out
    }

    /** Keeps header, class names and frames of a stack trace; drops everything else. */
    fun sanitizeCrash(raw: String, secrets: List<String>): String {
        val kept = ArrayList<String>()
        for (line in raw.lineSequence()) {
            val t = line.trimEnd()
            if (t.isBlank()) continue
            val out: String = when {
                headerLine.matches(t) -> t
                t == "caused by:" -> t
                frameLine.matches(t) || moreLine.matches(t) -> t
                else -> exceptionLine.matchEntire(t)?.let { it.groupValues[1] + it.groupValues[2] }
            } ?: continue
            kept += scrub(out, secrets).take(MAX_LINE)
            if (kept.size >= MAX_LINES_PER_CRASH) { kept += "... (gekürzt)"; break }
        }
        return kept.joinToString("\n")
    }

    fun build(input: Input): String = buildString {
        appendLine("Sonare Fehlerbericht")
        appendLine("erstellt: ${input.generatedAtMs}")
        appendLine("App-Version: ${scrub(input.appVersion, input.secrets).take(40)}")
        appendLine("Android: ${scrub(input.androidVersion, input.secrets).take(40)}")
        appendLine("Gerät: ${scrub(input.deviceModel, input.secrets).take(60)}")
        appendLine("Datenbank-Schema: ${scrub(input.schemaVersion, input.secrets).take(20)}")
        appendLine()
        appendLine("== Absturzberichte (${minOf(input.crashReports.size, MAX_CRASHES)}) ==")
        if (input.crashReports.isEmpty()) appendLine("keine")
        input.crashReports.take(MAX_CRASHES).forEachIndexed { i, c ->
            appendLine("-- Bericht ${i + 1} --")
            appendLine(sanitizeCrash(c, input.secrets))
        }
        appendLine()
        appendLine("== Abgefangene Fehler (${input.errorLines.size}) ==")
        if (input.errorLines.isEmpty()) appendLine("keine")
        input.errorLines.takeLast(ErrorLog.MAX_ENTRIES).forEach {
            appendLine(scrub(it.replace('\n', ' '), input.secrets).take(MAX_LINE))
        }
        appendLine()
        appendLine("== Ereignisnamen (ohne Details) ==")
        if (input.funnel.isEmpty()) appendLine("keine")
        input.funnel.takeLast(MAX_FUNNEL).forEach { (t, e) ->
            appendLine("$t ${e.filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' }.take(40)}")
        }
        appendLine()
        appendLine("Nicht enthalten: API-Key, Antworten, Texte, Aufnahmen, persönliche Daten.")
    }
}
