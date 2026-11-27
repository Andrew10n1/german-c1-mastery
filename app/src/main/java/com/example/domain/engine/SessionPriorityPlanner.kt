package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SkillEvidenceSnapshot
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * MASTER-SPEC §47.7: the Lernplan shows "transparent adaptive priorities for the next 3
 * sessions — flexible priorities, not fixed appointments", and the coach's current priority
 * carries a "Warum das wichtig ist" explanation.
 *
 * Priorities come from real evidence only: what the last session queued, then the weakest
 * measured skills, then the coach's standing priority. When nothing is measured yet the plan
 * names the first skills to train and says plainly that no rating exists — it never invents
 * a score and never leaves the learner with an empty plan.
 */
object SessionPriorityPlanner {

    const val WINDOW = 3

    fun nextThree(
        evidence: List<SkillEvidenceSnapshot>,
        currentPriorityDe: String = "",
        upcomingTitles: List<String> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<SessionPriority> {
        val priorities = mutableListOf<SessionPriority>()
        val usedSkills = mutableSetOf<C1SkillDomain>()

        upcomingTitles
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(WINDOW)
            .forEach { title ->
                priorities += SessionPriority(
                    titleDe = title,
                    whyDe = "Steht seit deiner letzten Session als Nächstes an.",
                    fromPlan = true
                )
            }

        val measured = evidence
            .filter { it.assessmentCount > 0 && it.latestScorePercent != null }
            .sortedWith(compareBy({ it.latestScorePercent ?: 101 }, { -it.assessmentCount }))
        for (row in measured) {
            if (priorities.size >= WINDOW) break
            if (!usedSkills.add(row.skill)) continue
            priorities += SessionPriority(
                titleDe = "Fokus ${row.skill.labelDe}",
                whyDe = evidenceLineDe(row, nowMillis),
                skill = row.skill
            )
        }

        val standing = currentPriorityDe.trim()
        if (standing.isNotEmpty() &&
            priorities.size < WINDOW &&
            priorities.none { it.titleDe.equals(standing, ignoreCase = true) }
        ) {
            priorities += SessionPriority(
                titleDe = standing,
                whyDe = "Dein Coach hat das als aktuelle Priorität gesetzt."
            )
        }

        for (skill in FALLBACK_ORDER) {
            if (priorities.size >= WINDOW) break
            if (!usedSkills.add(skill)) continue
            priorities += SessionPriority(
                titleDe = "Fokus ${skill.labelDe}",
                whyDe = "Noch keine Bewertung – hier entsteht dein erstes Bild.",
                skill = skill
            )
        }
        return priorities.take(WINDOW)
    }

    /** The coach priority shown on the Gespräch card, with the reason behind it. */
    fun currentPriority(
        evidence: List<SkillEvidenceSnapshot>,
        currentPriorityDe: String = "",
        upcomingTitles: List<String> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): SessionPriority? {
        val standing = currentPriorityDe.trim()
        val planned = nextThree(evidence, standing, upcomingTitles, nowMillis)
        if (standing.isEmpty()) return planned.firstOrNull()
        return planned.firstOrNull { it.titleDe.equals(standing, ignoreCase = true) }
            ?: SessionPriority(
                titleDe = standing,
                whyDe = "Dein Coach hat das als aktuelle Priorität gesetzt."
            )
    }

    /**
     * "Evidence → confidence" for one dimension: how many rated answers, how sure the
     * estimate is, and how long ago it was last measured.
     */
    fun evidenceLineDe(row: SkillEvidenceSnapshot, nowMillis: Long = System.currentTimeMillis()): String {
        if (row.assessmentCount <= 0 || row.latestScorePercent == null) {
            return "Noch keine Bewertung – was hier zählt, entsteht aus deinen Antworten."
        }
        val parts = mutableListOf(
            if (row.assessmentCount == 1) "1 Bewertung" else "${row.assessmentCount} Bewertungen"
        )
        row.meanConfidence?.let { parts += "Konfidenz ${(it.coerceIn(0f, 1f) * 100).roundToInt()}%" }
        row.lastObservedAt?.let { parts += "zuletzt ${agoDe(it, nowMillis)}" }
        return parts.joinToString(" · ")
    }

    /** "What is being trained" for one dimension. */
    fun trainingLineDe(row: SkillEvidenceSnapshot): String {
        if (row.assessmentCount <= 0 || row.latestScorePercent == null) return ""
        val weakest = row.weakestDimension?.trim().orEmpty()
        if (weakest.isNotEmpty()) {
            val score = row.weakestDimensionScorePercent
            return if (score != null) "Wird trainiert: $weakest ($score%)" else "Wird trainiert: $weakest"
        }
        row.primaryPillar?.let { return "Wird trainiert: ${it.titleDe}" }
        return "Wird trainiert: Grundlagen, bis eine Lücke sichtbar wird"
    }

    private fun agoDe(thenMillis: Long, nowMillis: Long): String {
        val days = TimeUnit.MILLISECONDS.toDays((nowMillis - thenMillis).coerceAtLeast(0L))
        return when {
            days <= 0L -> "heute"
            days == 1L -> "vor 1 Tag"
            else -> "vor $days Tagen"
        }
    }

    private val FALLBACK_ORDER = listOf(
        C1SkillDomain.SPEAKING,
        C1SkillDomain.LISTENING,
        C1SkillDomain.WRITING,
        C1SkillDomain.GRAMMAR
    )
}

data class SessionPriority(
    val titleDe: String,
    val whyDe: String,
    val skill: C1SkillDomain? = null,
    val fromPlan: Boolean = false
)
