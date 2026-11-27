package com.example.domain.engine

import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.MediaImmersionMission
import java.util.Locale

/**
 * Source-linkage helpers for the connected daily session (Task 2).
 *
 * A session has a thematic anchor (topic) and MAY have genuinely source-linked
 * activities. These helpers decide whether an activity actually derives from a
 * given anchor so the UI can display truthful provenance. They never fabricate
 * a source relationship from a shared topic alone.
 */
object SourceLinkage {

    /** Source identifier carried by a beat, or null when it is not source-derived. */
    fun sourceIdOf(beat: DailySessionBeat): String? =
        beat.readingPassage?.id
            ?: beat.authenticListeningMission?.id
            ?: beat.mediaMission?.id
            ?: beat.repoUnit?.unit?.id
            ?: if (beat.adaptiveProductionPrompts.isNotEmpty()) {
                beat.adaptiveProductionPrompts.first().sourceResourceId
            } else null

    /** Source title carried by a beat, or null when it is not source-derived. */
    fun sourceTitleOf(beat: DailySessionBeat): String? =
        beat.readingPassage?.title
            ?: beat.authenticListeningMission?.title
            ?: beat.mediaMission?.title
            ?: beat.repoUnit?.unit?.title
            ?: beat.adaptiveProductionPrompts.firstOrNull()?.sourceResourceTitle

    /** True when this beat genuinely derives from the given anchor source. */
    fun isLinkedTo(beat: DailySessionBeat, anchorId: String): Boolean =
        anchorId.isNotBlank() && sourceIdOf(beat) == anchorId

    /**
     * Select a source with declared interests influencing the eligible set, while
     * preserving stint-based variety. Interests narrow candidates to a bounded
     * top-3; rotation then happens within that set. Used by BOTH beat creation
     * and anchor selection so the delivered activity and the displayed anchor
     * agree (Task 2 truthfulness).
     */
    fun <T> interestAwarePick(
        list: List<T>,
        offset: Int,
        declaredTopics: Set<String>,
        title: (T) -> String,
        source: (T) -> String
    ): T? {
        if (list.isEmpty()) return null
        if (declaredTopics.isEmpty()) return list[Math.floorMod(offset, list.size)]
        val ranked = list.sortedByDescending { interestScore(title(it), source(it), declaredTopics) }
        val eligible = ranked.take(3)
        return eligible[Math.floorMod(offset, eligible.size)]
    }

    /**
     * Bounded interest score for an anchor candidate. Returns a count of matching
     * content words between the declared topics and the candidate's title/source.
     * Purely lexical and content-only — it does NOT look at proficiency, weakness
     * or mastery, so interests can never bypass measured learning needs.
     */
    fun interestScore(title: String, sourceName: String, declaredTopics: Set<String>): Int {
        if (declaredTopics.isEmpty()) return 0
        val content = tokens("$title $sourceName")
        return declaredTopics.sumOf { topic ->
            val topicTokens = tokens(topic)
            if (topicTokens.isEmpty()) 0
            else topicTokens.count { t -> content.any { it == t || it.startsWith(t) || t.startsWith(it) } }
        }
    }

    private fun tokens(text: String): Set<String> = text
        .lowercase(Locale.GERMANY)
        .split(Regex("[^\\p{L}\\p{M}]+"))
        .filter { it.length >= 4 && it !in STOP_WORDS }
        .toSet()

    private val STOP_WORDS = setOf(
        "aber", "auch", "dass", "eine", "einer", "einem", "einen", "eines", "für",
        "ihre", "ihren", "kann", "nicht", "oder", "sich", "sind", "über", "unter",
        "wird", "wurde", "nach", "beim", "durch", "damit", "dieser", "dieses",
        "diese", "neuen", "einmal", "aktuelle", "folge"
    )
}
