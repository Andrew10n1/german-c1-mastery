package com.example.ui.screens

import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat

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
            DailyBeatType.NATIVE_SPEED_ECHO -> "Echtes Tempo"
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

    /**
     * One cover line. The real topic title stays as it is when it fits; only a title that is too long for one cover
     * line is shortened (to its part before the colon, else the friendly step name). The full title remains in the
     * lesson and the plan.
     */
    fun cover(type: DailyBeatType, title: String): String {
        val t = title.trim()
        val prefix = t.substringBefore(':').trim().replace(Regex("\\s*\\(.*?\\)"), "")
        return when {
            t.isNotBlank() && t.length <= 40 -> t
            prefix.length in 5..38 -> prefix
            else -> friendly(type, "")
        }
    }

    /** A reading-labelled probe without a passage enters the bundled visual grammar deck. */
    fun usesGrammarDeckLabel(beat: DailySessionBeat): Boolean =
        beat.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST && beat.offersCurriculumModule &&
            beat.readingPassage == null && beat.repoUnit == null && beat.authenticLessonStageId == null &&
            beat.title.startsWith("Leseverstehen:")

    fun dailyCover(beat: DailySessionBeat): String =
        if (usesGrammarDeckLabel(beat)) "Grammatik: ${beat.targetPillar.shortLabel}"
        else cover(beat.beatType, beat.title)

    internal fun isUnavailableRepair(beat: DailySessionBeat): Boolean =
        isMeasuredRepair(beat) && reviewedRepairQuestions(beat).isEmpty()

    /** The cover must describe the same available content as the real player. */
    internal fun coverRail(beats: List<DailySessionBeat>): List<String> =
        friendlyAll(beats.map { it.beatType to it.title }).mapIndexed { index, title ->
            val beat = beats[index]
            when {
                isUnavailableRepair(beat) -> "Geprüfte Übung nicht verfügbar"
                usesGrammarDeckLabel(beat) -> dailyCover(beat)
                else -> title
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
