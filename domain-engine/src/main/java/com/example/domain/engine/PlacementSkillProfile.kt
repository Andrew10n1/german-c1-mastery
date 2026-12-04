package com.example.domain.engine

/**
 * Five-skill placement profile (4 Dec 2026, Instinct). Pure and deterministic.
 *
 * Hören and Lesen are measured with objective items (same tier-band update as [PlacementEngine]).
 * Sprechen and Schreiben are a self-rated can-do baseline (lower confidence); Sprechen may carry an
 * optional, separately labelled extra estimate from a short recording (Whisper plus rules).
 * Grammatik comes from the existing [PlacementEngine] result.
 */
enum class PlacementSkill(val labelDe: String) {
    HOEREN("Hören"),
    SPRECHEN("Sprechen"),
    LESEN("Lesen"),
    SCHREIBEN("Schreiben"),
    GRAMMATIK("Grammatik")
}

enum class PlacementEvidence(val labelDe: String) {
    /** Objective items answered in the app. */
    GEMESSEN("gemessen"),
    /** Can-do statements the learner rated. */
    SELBST("selbst eingeschätzt"),
    /** Recording analysed by Whisper plus rules; lower confidence than items. */
    AUFNAHME("aus Aufnahme, grobe Schätzung"),
    /** No evidence yet. */
    OFFEN("noch offen")
}

data class ObjectiveAnswer(val skill: PlacementSkill, val difficultyTier: Int, val correct: Boolean)

/** One can-do statement the learner rated: 0 = noch nicht, 1 = teilweise, 2 = sicher. */
data class CanDoRating(val skill: PlacementSkill, val difficultyTier: Int, val rating: Int)

data class SkillRow(
    val skill: PlacementSkill,
    val score: Float,
    val levelLabel: String,
    val evidence: PlacementEvidence,
    val evidenceCount: Int,
    /** Present only for Sprechen when a recording estimate exists; shown as a labelled extra. */
    val extraRecordingScore: Float? = null,
    val extraRecordingLevel: String? = null
)

data class SkillProfile(val rows: List<SkillRow>) {
    /** Weakest measured or rated skill, or null when nothing has evidence. */
    val weakest: SkillRow?
        get() = rows.filter { it.evidence != PlacementEvidence.OFFEN }.minByOrNull { it.score }
}

object PlacementSkillProfile {
    private const val PRIOR = 50f
    private const val FLOOR = 25f
    private const val CEILING = 95f

    fun levelLabel(score: Float): String = when {
        score < 35f -> "B1"
        score < 50f -> "B2"
        score < 62f -> "B2+"
        score < 78f -> "C1"
        else -> "C1+"
    }

    /** Same tier-band update as PlacementEngine, applied per skill. */
    internal fun objectiveScore(answers: List<ObjectiveAnswer>): Float {
        var m = PRIOR
        for (a in answers) {
            val band = (a.difficultyTier * 20f).coerceIn(FLOOR, CEILING)
            if (a.correct) {
                m += (band - m).coerceAtLeast(0f) * 0.30f
            } else {
                val miss = (m - band).coerceAtLeast(0f)
                m -= miss * 0.35f + 4f * a.difficultyTier * 0.25f
            }
        }
        return m.coerceIn(FLOOR, CEILING)
    }

    /**
     * Can-do score: each tier contributes its band (tier * 20) weighted by the rating (0, 0.5, 1).
     * The result is the weighted mean of the bands the learner claims, pulled toward the prior
     * for statements rated "noch nicht" so a self-rating never reads as certainty.
     */
    internal fun canDoScore(ratings: List<CanDoRating>): Float {
        if (ratings.isEmpty()) return PRIOR
        var m = PRIOR
        for (r in ratings.sortedBy { it.difficultyTier }) {
            val band = (r.difficultyTier * 20f).coerceIn(FLOOR, CEILING)
            val weight = when (r.rating.coerceIn(0, 2)) { 2 -> 0.30f; 1 -> 0.12f; else -> 0f }
            if (r.rating >= 1) {
                m += (band - m).coerceAtLeast(0f) * weight
            } else {
                m -= (m - band).coerceAtLeast(0f) * 0.25f
            }
        }
        return m.coerceIn(FLOOR, CEILING)
    }

    fun build(
        objective: List<ObjectiveAnswer>,
        canDo: List<CanDoRating>,
        grammarMastery: Float?,
        speakingRecordingScore: Float? = null
    ): SkillProfile {
        val rows = PlacementSkill.entries.map { skill ->
            when (skill) {
                PlacementSkill.HOEREN, PlacementSkill.LESEN -> {
                    val a = objective.filter { it.skill == skill }
                    if (a.isEmpty()) open(skill) else {
                        val s = objectiveScore(a)
                        SkillRow(skill, s, levelLabel(s), PlacementEvidence.GEMESSEN, a.size)
                    }
                }
                PlacementSkill.SPRECHEN, PlacementSkill.SCHREIBEN -> {
                    val r = canDo.filter { it.skill == skill }
                    val extra = if (skill == PlacementSkill.SPRECHEN) speakingRecordingScore?.coerceIn(FLOOR, CEILING) else null
                    if (r.isEmpty() && extra == null) open(skill) else if (r.isEmpty()) {
                        SkillRow(skill, extra!!, levelLabel(extra), PlacementEvidence.AUFNAHME, 1)
                    } else {
                        val s = canDoScore(r)
                        SkillRow(skill, s, levelLabel(s), PlacementEvidence.SELBST, r.size, extra, extra?.let(::levelLabel))
                    }
                }
                PlacementSkill.GRAMMATIK -> {
                    if (grammarMastery == null) open(skill) else {
                        val s = grammarMastery.coerceIn(FLOOR, CEILING)
                        SkillRow(skill, s, levelLabel(s), PlacementEvidence.GEMESSEN, 1)
                    }
                }
            }
        }
        return SkillProfile(rows)
    }

    private fun open(skill: PlacementSkill) = SkillRow(skill, PRIOR, levelLabel(PRIOR), PlacementEvidence.OFFEN, 0)
}
