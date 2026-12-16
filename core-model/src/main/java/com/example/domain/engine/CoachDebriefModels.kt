package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

/** The six required feedback elements. */
data class CoachFeedback(
    val strength: String,
    val weakness: String?,
    val pattern: String,
    val correction: String?,
    val retention: String?,
    val action: String
)
/** One explicit plan item the coach will change next session. */
data class CoachPlanItem(
    val kind: CoachPlanKind,
    val headlineDe: String,
    val detailDe: String
)
enum class CoachPlanKind {
    MORE_SPONTANEITY, RETRAIN_EXPRESSIONS, DEEPEN_LISTENING, SKIP_MASTERED,
    MORE_WRITING, MORE_SPEAKING, EASIER_LISTENING, HARDER_CONTENT, TOPIC_CHANGE, SHORTER_SESSION, TARGETED_SKILL_PRACTICE
}
data class CoachDebrief(
    val sessionTitleDe: String,
    /** Stable identity of the completed session this debrief belongs to (e.g. "session-<startedAtMs>"). Used to attach learner answers to exactly one debrief; never the title, which repeats across sessions. Empty only for legacy records decoded from storage. */
    val sessionId: String = "",
    val durationMinutes: Int,
    val feedback: CoachFeedback,
    val plan: List<CoachPlanItem>,
    val assessedSkills: List<C1SkillDomain>,
    /** Real per-skill score from today's observations (best evidence per skill, percent). */
    val skillScores: Map<C1SkillDomain, Int> = emptyMap(),
    val nextSessionSummaryDe: String,
    /** Lane B (2 Dec 2026, Instinct): wall-clock minutes the session really took; null for older records. [durationMinutes] stays the planned length. */
    val elapsedDurationMinutes: Int? = null,
    /** Lane B (2 Dec 2026, Instinct): the planned length the session was started with; null for older records. */
    val plannedDurationMinutes: Int? = null,
    val scoredTaskCount: Int? = null
)
