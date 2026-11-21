package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

data class PatternObservation(
    val observationId: String,
    val scorePercent: Int?,
    val rawEvidenceJson: String,
    val isValid: Boolean
)

data class PatternMistake(
    val sourceItemId: String,
    val archetypeId: String,
    val occurrences: Int,
    val isResolved: Boolean
)

data class ErrorPatternDiagnosis(
    val archetypeId: String,
    val observationCount: Int,
    val ledgerOccurrenceCount: Int,
    val evidenceObservationIds: List<String>,
    val statement: String
)

data class SkillHypothesisEdge(
    val fromSkillId: String,
    val toSkillId: String,
    val label: String
)

object ErrorPatternEngine {
    val skillHypotheses = listOf(
        SkillHypothesisEdge(C1SkillDomain.GRAMMAR.id, C1SkillDomain.WRITING.id, "Hypothesis: grammar practice may support writing accuracy."),
        SkillHypothesisEdge(C1SkillDomain.VOCABULARY.id, C1SkillDomain.SPEAKING.id, "Hypothesis: retrieval may support spoken lexical access."),
        SkillHypothesisEdge(C1SkillDomain.READING.id, C1SkillDomain.WRITING.id, "Hypothesis: argument analysis may support written coherence."),
        SkillHypothesisEdge(C1SkillDomain.LISTENING.id, C1SkillDomain.PRAGMATICS.id, "Hypothesis: listening practice may support interaction.")
    )

    fun diagnose(
        observations: List<PatternObservation>,
        mistakes: List<PatternMistake>
    ): List<ErrorPatternDiagnosis> {
        return mistakes.asSequence()
            .filter { !it.isResolved && it.occurrences > 0 && it.archetypeId.isNotBlank() }
            .groupBy { it.archetypeId }
            .mapNotNull { (archetypeId, relatedMistakes) ->
                val relatedObservations = observations.filter { observation ->
                    observation.isValid &&
                        observation.scorePercent != null &&
                        observation.scorePercent < 70 &&
                        relatedMistakes.any { mistake ->
                            observation.rawEvidenceJson.contains(mistake.sourceItemId)
                        }
                }.distinctBy { it.observationId }
                val evidenceIds = relatedObservations.map { it.observationId }.sorted()
                val occurrenceCount = relatedMistakes.sumOf { it.occurrences }
                if (evidenceIds.isEmpty() || (evidenceIds.size < 2 && occurrenceCount < 2)) {
                    null
                } else {
                    ErrorPatternDiagnosis(
                        archetypeId = archetypeId,
                        observationCount = evidenceIds.size,
                        ledgerOccurrenceCount = occurrenceCount,
                        evidenceObservationIds = evidenceIds,
                        statement = "${evidenceIds.size} valid scored observations below 70% are linked to " +
                            "$occurrenceCount unresolved ledger occurrence(s)."
                    )
                }
            }
            .sortedWith(
                compareByDescending<ErrorPatternDiagnosis> { it.observationCount }
                    .thenByDescending { it.ledgerOccurrenceCount }
                    .thenBy { it.archetypeId }
            )
    }
}
