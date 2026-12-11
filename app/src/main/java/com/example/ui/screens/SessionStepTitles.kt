package com.example.ui.screens

import com.example.domain.engine.DailyBeatType

/**
 * Friendly step titles for the session cover rail (Lane J, 2026-12-03 Berlin, Instinct).
 * The engine titles read like internals ("Lokaler SRS-Satzrahmen-Anker (3 Kollokationen)").
 * The cover shows a short German verb phrase plus, when there is one, the topic.
 */
object SessionStepTitles {
    private val engineWords = listOf("SRS", "Anker", "Kollokation", "Satzrahmen", "Burst", "Stint", "Lokaler")

    fun friendly(type: DailyBeatType, engineTitle: String): String {
        val label = when (type) {
            DailyBeatType.ADAPTIVE_PROBE_BURST -> "Kurz testen"
            DailyBeatType.ADAPTIVE_PRODUCTION -> "Selbst formulieren"
            DailyBeatType.BLIND_LISTENING_SCENE -> "Zuhören"
            DailyBeatType.SPONTANEOUS_SPEAKING -> "Frei sprechen"
            DailyBeatType.NATIVE_MEDIA_IMMERSION -> "Echtes Deutsch hören"
            DailyBeatType.SRS_VOCAB_BURST -> "Wörter festigen"
            DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> "Satzbau sehen"
            DailyBeatType.LIVE_TACTICAL_TRANSFER,
            DailyBeatType.DELAYED_TRANSFER -> "Anwenden"
        }
        val topic = topicOf(engineTitle)
        return if (topic == null) label else "$label: $topic"
    }

    /** Preserve authored titles; translate engine-only labels at the UI boundary. */
    fun display(type: DailyBeatType, title: String): String = when {
        type == DailyBeatType.SRS_VOCAB_BURST -> friendly(type, title)
        title.startsWith("Goethe & C1 Präzisions-Impuls:") -> friendly(type, title.substringBefore(" (L"))
        title.startsWith("Präzisions-Reparatur:") -> "Häufige Fehler üben"
        title.startsWith("Verzögerter Transfer ·") -> "Erneut anwenden"
        title.startsWith("Entdecken: SRS", ignoreCase = true) -> friendly(type, title)
        else -> title
    }

    /** One cover line; the full source title remains in the lesson or plan. */
    fun cover(type: DailyBeatType, title: String): String {
        val display = display(type, title).trim()
        val prefix = display.substringBefore(':').trim()
            .replace(Regex("\\s*\\(.*?\\)"), "")
        if (type == DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT &&
            display.equals("Leseverstehen: Authentischer Kontext", ignoreCase = true)) return "Satzbau im Kontext"
        return when {
            display.isNotBlank() && display.length <= 40 -> display
            prefix.length in 5..38 -> prefix
            else -> friendly(type, "")
        }
    }

    /** Friendly titles for a whole queue; a repeated title gets "Teil 2", "Teil 3" so no two rows read the same. */
    fun friendlyAll(items: List<Pair<DailyBeatType, String>>): List<String> {
        val base = items.map { friendly(it.first, it.second) }
        val total = base.groupingBy { it }.eachCount()
        val seen = HashMap<String, Int>()
        return base.map { t ->
            if ((total[t] ?: 0) < 2) t else {
                val n = (seen[t] ?: 0) + 1
                seen[t] = n
                "$t · Teil $n"
            }
        }
    }

    internal fun topicOf(engineTitle: String): String? {
        val idx = engineTitle.indexOf(':')
        if (idx < 0) return null
        val t = engineTitle.substring(idx + 1).trim()
        if (t.isEmpty() || t.length > 34) return null
        if (engineWords.any { t.contains(it, ignoreCase = true) }) return null
        return t
    }
}
