package com.example.domain.engine

import java.text.Normalizer
import java.util.Locale

data class ContentGateCandidate(
    val id: String,
    val promptDe: String,
    val contextSnippet: String,
    val options: List<String>,
    val correctIndex: Int,
    val difficulty: Int,
    val explanationDe: String,
    val explanationEn: String,
    val trapNote: String
)

data class ContentGateModelReview(
    val grammarCorrect: Boolean,
    val idiomaticGerman: Boolean,
    val naturalness: Boolean,
    val registerAppropriate: Boolean,
    val c1Relevant: Boolean,
    val plausibleDistractors: Boolean,
    val explanationQuality: Boolean,
    val bestAnswerIndex: Int,
    val evaluatorVersion: String
)

data class ContentGateReport(
    val checks: Map<String, Boolean>,
    val failures: List<String>,
    val evaluatorVersion: String?
)

sealed interface ContentGateDecision {
    val report: ContentGateReport

    data class Pass(override val report: ContentGateReport) : ContentGateDecision
    data class Fail(override val report: ContentGateReport) : ContentGateDecision
    data class NeedsReview(override val report: ContentGateReport) : ContentGateDecision
}

object ContentGate {
    private const val PROMPT_MAX_LENGTH = 1_000
    private const val CONTEXT_MAX_LENGTH = 6_000
    private const val OPTION_MAX_LENGTH = 300
    private const val EXPLANATION_MAX_LENGTH = 2_000
    private const val TRAP_MAX_LENGTH = 1_000

    fun evaluate(
        candidate: ContentGateCandidate,
        review: ContentGateModelReview?
    ): ContentGateDecision {
        val deterministic = linkedMapOf(
            "structure" to candidate.id.isNotBlank(),
            "required_fields" to (
                candidate.promptDe.isNotBlank() &&
                    candidate.contextSnippet.isNotBlank() &&
                    candidate.explanationDe.isNotBlank() &&
                    candidate.explanationEn.isNotBlank() &&
                    candidate.trapNote.isNotBlank()
                ),
            "exactly_four_options" to (candidate.options.size == 4),
            "non_empty_options" to candidate.options.all(String::isNotBlank),
            "distinct_options" to (candidate.options.map(::normalizeOption).distinct().size == 4),
            "correct_index_range" to (candidate.correctIndex in candidate.options.indices),
            "difficulty_range" to (candidate.difficulty in 1..4),
            "length_limits" to (
                candidate.promptDe.length <= PROMPT_MAX_LENGTH &&
                    candidate.contextSnippet.length <= CONTEXT_MAX_LENGTH &&
                    candidate.options.all { it.length <= OPTION_MAX_LENGTH } &&
                    candidate.explanationDe.length <= EXPLANATION_MAX_LENGTH &&
                    candidate.explanationEn.length <= EXPLANATION_MAX_LENGTH &&
                    candidate.trapNote.length <= TRAP_MAX_LENGTH
                )
        )
        val missingReviewChecks = listOf(
            "grammar_correct",
            "idiomatic_german",
            "naturalness",
            "register_appropriate",
            "c1_relevant",
            "plausible_distractors",
            "explanation_quality",
            "answer_index_consistency"
        )
        val checks = linkedMapOf<String, Boolean>().apply {
            putAll(deterministic)
            if (review != null) {
                put("grammar_correct", review.grammarCorrect)
                put("idiomatic_german", review.idiomaticGerman)
                put("naturalness", review.naturalness)
                put("register_appropriate", review.registerAppropriate)
                put("c1_relevant", review.c1Relevant)
                put("plausible_distractors", review.plausibleDistractors)
                put("explanation_quality", review.explanationQuality)
                put("answer_index_consistency", review.bestAnswerIndex == candidate.correctIndex)
            }
        }
        val failures = checks.filterValues { !it }.keys.toList()
        val report = ContentGateReport(
            checks = checks,
            failures = failures,
            evaluatorVersion = review?.evaluatorVersion?.takeIf(String::isNotBlank)
        )
        return when {
            failures.isNotEmpty() -> ContentGateDecision.Fail(report)
            review == null || missingReviewChecks.any { it !in checks } ||
                report.evaluatorVersion == null -> ContentGateDecision.NeedsReview(report)
            else -> ContentGateDecision.Pass(report)
        }
    }

    private fun normalizeOption(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
}
