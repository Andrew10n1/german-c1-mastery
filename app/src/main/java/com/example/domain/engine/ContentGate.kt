package com.example.domain.engine

import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.curriculum.C1VocabAndQuizData
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

/**
 * Content Quality Gate — enforces all 12 validation steps from §6.4 of the product vision.
 *
 * 1. Structural validation        → candidate has all required fields, correct types
 * 2. Schema validation            → JSON schema conformance (handled by parsing)
 * 3. Grammatical validation       → German is grammatically correct
 * 4. Semantic validation          → meaning is coherent, unambiguous
 * 5. Contextual validation        → fits C1 level, register, topic
 * 6. Answer validity              → exactly one defensible answer
 * 7. Distractor quality           → plausible but clearly wrong
 * 8. Difficulty suitability       → matches declared difficulty tier (1-4)
 * 9. C1 relevance                 → uses advanced structures, Bildungssprache
 * 10. Duplicate detection         → not a copy of existing curriculum/AI content
 * 11. Naturalness                 → idiomatic, native-sounding German
 * 12. Educational value           → teaches a specific C1 pattern, not filler
 */

// ──────────────────────────────────────────────────────────────────
// Data structures
// ────────────────────────────────────────────────────────────────

data class ContentGateCandidate(
    val id: String,
    val promptDe: String,
    val contextSnippet: String,
    val options: List<String>,
    val correctIndex: Int,
    val difficulty: Int, // 1 = B2+, 2 = C1.1, 3 = C1.2, 4 = C1+
    val explanationDe: String,
    val explanationEn: String,
    val trapNote: String,
    val archetype: ErrorArchetype? = null,
    val pillar: C1Pillar? = null,
    val visualDiagram: VisualDiagramType? = null,
    val assessedSkillId: String? = null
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
    val warnings: List<String>,
    val evaluatorVersion: String?
)

sealed interface ContentGateDecision {
    val report: ContentGateReport

    data class Pass(override val report: ContentGateReport) : ContentGateDecision
    data class Fail(override val report: ContentGateReport) : ContentGateDecision
    data class NeedsReview(override val report: ContentGateReport) : ContentGateDecision
}

// ──────────────────────────────────────────────────────────────────
// Duplicate detection cache
// ────────────────────────────────────────────────────────────────

private object DuplicateDetector {
    private val _quizSignatures = AtomicReference<Set<String>>(emptySet())
    private val _vocabSignatures = AtomicReference<Set<String>>(emptySet())
    private var _initialized = false

    fun initialize(repo: C1CurriculumRepository) {
        if (_initialized) return
        val quizSigs = mutableSetOf<String>()
        val vocabSigs = mutableSetOf<String>()

        // Static curriculum
        repo.getAllQuizItems().forEach { quizSigs.add(signatureOfQuiz(it)) }
        repo.getAllVocabCards().forEach { vocabSigs.add(signatureOfVocab(it)) }
        C1VocabAndQuizData.quizItems.forEach { quizSigs.add(signatureOfQuiz(it)) }
        C1VocabAndQuizData.vocabCards.forEach { vocabSigs.add(signatureOfVocab(it)) }

        _quizSignatures.set(quizSigs)
        _vocabSignatures.set(vocabSigs)
        _initialized = true
    }

    fun registerQuiz(item: C1QuizItem) {
        _quizSignatures.updateAndGet { it + signatureOfQuiz(item) }
    }

    fun registerVocab(card: C1VocabCard) {
        _vocabSignatures.updateAndGet { it + signatureOfVocab(card) }
    }

    fun isDuplicateQuiz(item: ContentGateCandidate): Boolean {
        val sig = signatureOfQuizCandidate(item)
        return sig in _quizSignatures.get()
    }

    fun isDuplicateVocab(expression: String, pillar: C1Pillar?): Boolean {
        val sig = signatureOfVocabCandidate(expression, pillar)
        return sig in _vocabSignatures.get()
    }

    private fun signatureOfQuiz(q: C1QuizItem): String {
        return normalizeForComparison("${q.promptDe}|${q.contextSnippet}|${q.options.joinToString("|")}")
    }

    private fun signatureOfQuizCandidate(c: ContentGateCandidate): String {
        return normalizeForComparison("${c.promptDe}|${c.contextSnippet}|${c.options.joinToString("|")}")
    }

    private fun signatureOfVocab(v: C1VocabCard): String {
        return normalizeForComparison("${v.expression}|${v.pillar.id}")
    }

    private fun signatureOfVocabCandidate(expression: String, pillar: C1Pillar?): String {
        return normalizeForComparison("${expression}|${pillar?.id ?: "unknown"}")
    }

    private fun normalizeForComparison(s: String): String {
        return Normalizer.normalize(s, Normalizer.Form.NFKC)
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[^\\p{L}\\p{N}\\|]"), "")
    }
}

// ──────────────────────────────────────────────────────────────────
// C1 Pattern Lexicon for Educational Value & C1 Relevance
// ────────────────────────────────────────────────────────────────

private object C1PatternLexicon {
    // High-value C1 grammatical patterns that should appear in quality content
    private val NOMINALISIERUNG_PATTERNS = setOf(
        "Nominalisierung", "Genitivattribut", "Präpositionalobjekt", "Funktionsverbgefüge",
        "Partizipialkonstruktion", "Infinitivkonstruktion", "Nomen-Verb-Verbindung",
        "Attribute", "Relativsatz", "Nebensatz", "Hauptsatz"
    )

    private val KONJUNKTIV_PATTERNS = setOf(
        "Konjunktiv I", "Konjunktiv II", "indirekte Rede", "Distanzierung",
        "Irrealität", "Höflichkeit", "würde-Form", "sein-Form", "hätte-Form"
    )

    private val SATZGEFUEGE_PATTERNS = setOf(
        "Satzklammer", "TeKaMoLo", "Mittelfeld", "Vorfeld", "Nachfeld",
        "Partizip I", "Partizip II", "erweiterter Attributsatz", "Endstellung",
        "Verbzweitstellung", "Verbendstellung"
    )

    private val NOMEN_VERB_PATTERNS = setOf(
        "Nomen-Verb-Verbindung", "Funktionsverb", "Kollokation", "Bildungssprache",
        "Inanspruchnahme", "Unterstellung", "Berücksichtigung", "Durchführung",
        "Geltendmachung", "Inkrafttreten"
    )

    private val MODALPARTIKELN_PATTERNS = setOf(
        "Modalpartikel", "Abtönung", "wohl", "doch", "mal", "ja", "halt",
        "eben", "schon", "nur", "vielleicht", "sicherlich", "allerdings"
    )

    private val RHETORIK_PATTERNS = setOf(
        "Argumentation", "Konzession", "Synthese", "These", "Antithese",
        "Begründung", "Folgerung", "einerseits", "andererseits", "zwar",
        "jedoch", "dennoch", "deshalb", "folglich", "im Gegensatz dazu"
    )

    private val C1_VOCAB_MARKERS = setOf(
        "insofern", "insbesondere", "jedoch", "zwar", "dennoch", "gleichwohl",
        "ferner", "des Weiteren", "im Hinblick auf", "angesichts", "trotz",
        "aufgrund", "mittels", "ungeachtet", "hinsichtlich"
    )

    /**
     * Space-padded, German-lowercased text lets multi-word and hyphenated
     * patterns ("Konjunktiv I", "würde-Form", "im Gegensatz dazu") match as
     * phrases. The old token-split check compared a WHOLE TOKEN to a pattern
     * containing a space, so those patterns were mathematically unreachable.
     */
    private fun padded(text: String): String =
        " " + text.lowercase(Locale.GERMANY).replace(Regex("\\s+"), " ").trim() + " "

    private fun wordCount(text: String): Int =
        text.split(Regex("\\s+")).count { it.isNotBlank() }

    fun patternDensity(text: String, pillar: C1Pillar): Double {
        val normalized = padded(text)
        val count = wordCount(text)
        if (count == 0) return 0.0
        val patterns = when (pillar) {
            C1Pillar.NOMINALISIERUNG -> NOMINALISIERUNG_PATTERNS
            C1Pillar.KONJUNKTIV -> KONJUNKTIV_PATTERNS
            C1Pillar.SATZGEFUEGE -> SATZGEFUEGE_PATTERNS
            C1Pillar.NOMEN_VERB,
            // D7 (29 Nov 2026): the collocation patterns share the NOMEN_VERB
            // marker set — all three detect collocation density in text.
            C1Pillar.ADJEKTIV_NOMEN,
            C1Pillar.VERB_ADVERB -> NOMEN_VERB_PATTERNS
            C1Pillar.MODALPARTIKELN -> MODALPARTIKELN_PATTERNS
            C1Pillar.RHETORIK -> RHETORIK_PATTERNS
        }
        val matches = patterns.count { p -> normalized.contains(" ${p.lowercase(Locale.GERMANY)} ") }
        return matches.toDouble() / count
    }

    fun c1VocabDensity(text: String): Double {
        val normalized = padded(text)
        val count = wordCount(text)
        if (count == 0) return 0.0
        val matches = C1_VOCAB_MARKERS.count { marker ->
            normalized.contains(" ${marker.lowercase(Locale.GERMANY)} ")
        }
        return matches.toDouble() / count
    }

    fun hasC1Structure(text: String, pillar: C1Pillar): Boolean {
        return patternDensity(text, pillar) > 0.015 || c1VocabDensity(text) > 0.02
    }
}

// ──────────────────────────────────────────────────────────────────
// Difficulty Expectations per Tier
// ────────────────────────────────────────────────────────────────

private object DifficultyProfile {
    data class Profile(
        val minSentenceComplexity: Int, // clauses per sentence
        val maxCommonWordsRatio: Double, // B2-level words / total
        val minC1Patterns: Int, // minimum C1 pattern occurrences
        val expectedArchetypes: Set<ErrorArchetype>
    )

    private val profiles = mapOf(
        1 to Profile(1, 0.85, 1, setOf(ErrorArchetype.CASE_GOVERNMENT, ErrorArchetype.REGISTER_COLLOCATION)),
        2 to Profile(2, 0.70, 2, setOf(ErrorArchetype.WORD_ORDER_KLAMMER, ErrorArchetype.REGISTER_COLLOCATION, ErrorArchetype.MOOD_MODALITY)),
        3 to Profile(2, 0.55, 3, setOf(ErrorArchetype.PARTICIPLE_AGREEMENT, ErrorArchetype.WORD_ORDER_KLAMMER, ErrorArchetype.MOOD_MODALITY)),
        4 to Profile(3, 0.40, 4, setOf(ErrorArchetype.PARTICIPLE_AGREEMENT, ErrorArchetype.CASE_GOVERNMENT, ErrorArchetype.WORD_ORDER_KLAMMER, ErrorArchetype.MOOD_MODALITY))
    )

    fun get(difficulty: Int): Profile = profiles[difficulty.coerceIn(1, 4)] ?: profiles[2]!!
}

// ──────────────────────────────────────────────────────────────────
// Content Gate Implementation
// ────────────────────────────────────────────────────────────────

object ContentGate {

    private const val PROMPT_MAX_LENGTH = 1_000
    private const val CONTEXT_MAX_LENGTH = 6_000
    private const val OPTION_MAX_LENGTH = 300
    private const val EXPLANATION_MAX_LENGTH = 2_000
    private const val TRAP_MAX_LENGTH = 1_000

    // Educational value thresholds
    private const val MIN_PATTERN_DENSITY = 0.015
    private const val MIN_C1_VOCAB_DENSITY = 0.01
    private const val MIN_EXPLANATION_DEPTH = 50 // characters
    private const val MIN_TRAP_SPECIFICITY = 30 // characters

    fun evaluate(
        candidate: ContentGateCandidate,
        review: ContentGateModelReview?,
        curriculum: C1CurriculumRepository? = null
    ): ContentGateDecision {
        // Initialize duplicate detector if curriculum provided
        curriculum?.let { DuplicateDetector.initialize(it) }

        // ── 1. Structural validation ──
        val structuralChecks = linkedMapOf(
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
                    candidate.contextSnippet.length <= (if (candidate.assessedSkillId == "READING") 12_000 else CONTEXT_MAX_LENGTH) &&
                    candidate.options.all { it.length <= OPTION_MAX_LENGTH } &&
                    candidate.explanationDe.length <= EXPLANATION_MAX_LENGTH &&
                    candidate.explanationEn.length <= EXPLANATION_MAX_LENGTH &&
                    candidate.trapNote.length <= TRAP_MAX_LENGTH
            )
        )

        // ── 2. Schema validation ── (implicitly passed if we reach here via JSON parsing)

        // ── 3. Grammatical validation ── (delegated to AI review)
        // ── 4. Semantic validation ── (delegated to AI review)
        // ── 5. Contextual validation ── (delegated to AI review)
        // ── 6. Answer validity ── (delegated to AI review + deterministic check)
        // ── 7. Distractor quality ── (delegated to AI review)
        // ── 8. Difficulty suitability ── (deterministic heuristic)
        // ── 9. C1 relevance ── (deterministic heuristic + AI review)
        // ── 10. Duplicate detection ── (deterministic)
        // ── 11. Naturalness ── (delegated to AI review)
        // ── 12. Educational value ── (deterministic heuristic)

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

        val deterministicChecks = linkedMapOf<String, Boolean>().apply {
            // 8. Difficulty suitability
            put("difficulty_suitability", checkDifficultySuitability(candidate))
            // 9. C1 relevance (heuristic)
            put("c1_relevance_heuristic", checkC1RelevanceHeuristic(candidate))
            // 10. Duplicate detection
            put("duplicate_detection", !DuplicateDetector.isDuplicateQuiz(candidate))
            // 11. Naturalness is AI-reviewed, but we can check basic tokenization
            put("basic_naturalness", checkBasicNaturalness(candidate))
            // 12. Educational value
            put("educational_value", checkEducationalValue(candidate))
            // 6. Answer validity (deterministic: exactly one correct index)
            put("answer_validity_deterministic", checkAnswerValidityDeterministic(candidate))
        }

        val checks = linkedMapOf<String, Boolean>().apply {
            putAll(structuralChecks)
            putAll(deterministicChecks)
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
        val warnings = checks.entries
            .filter { it.key.endsWith("_heuristic") && !it.value }
            .map { "(heuristic) ${it.key} below threshold" }

        val report = ContentGateReport(
            checks = checks,
            failures = failures,
            warnings = warnings,
            evaluatorVersion = review?.evaluatorVersion?.takeIf(String::isNotBlank)
        )

        return when {
            failures.isNotEmpty() -> ContentGateDecision.Fail(report)
            review == null || missingReviewChecks.any { it !in checks } ||
                report.evaluatorVersion == null -> ContentGateDecision.NeedsReview(report)
            else -> ContentGateDecision.Pass(report)
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Individual validation methods
    // ──────────────────────────────────────────────────────────────

    private fun checkDifficultySuitability(candidate: ContentGateCandidate): Boolean {
        val profile = DifficultyProfile.get(candidate.difficulty)
        val allText = "${candidate.promptDe} ${candidate.contextSnippet} ${candidate.options.joinToString(" ")}"

        // Check sentence complexity (clauses per sentence)
        val sentences = allText.split(Regex("[.!?]+")).filter { it.trim().isNotBlank() }
        val avgClauses = if (sentences.isNotEmpty()) {
            sentences.map { it.split(Regex("[,;]")).size }.average()
        } else 1.0
        if (avgClauses < profile.minSentenceComplexity) return false

        // Check C1 pattern presence
        val pillar = candidate.pillar ?: C1Pillar.entries.first()
        val patternCount = C1PatternLexicon.patternDensity(allText, pillar) * allText.split(Regex("\\W+")).size
        if (patternCount < profile.minC1Patterns) return false

        // Check archetype alignment
        if (candidate.archetype != null && candidate.archetype !in profile.expectedArchetypes) {
            return false
        }

        return true
    }

    private fun checkC1RelevanceHeuristic(candidate: ContentGateCandidate): Boolean {
        val allText = "${candidate.promptDe} ${candidate.contextSnippet} ${candidate.options.joinToString(" ")}"
        val pillar = candidate.pillar ?: C1Pillar.entries.first()

        val patternDensity = C1PatternLexicon.patternDensity(allText, pillar)
        val vocabDensity = C1PatternLexicon.c1VocabDensity(allText)

        return patternDensity >= MIN_PATTERN_DENSITY || vocabDensity >= MIN_C1_VOCAB_DENSITY
    }

    private fun checkBasicNaturalness(candidate: ContentGateCandidate): Boolean {
        // Instructions and prose must be clean sentences. OPTIONS are allowed
        // to be short tokens or phrases ("angesichts", "die", "dessen"):
        // requiring capitalisation and sentence punctuation on every option
        // rejected valid cloze/collocation exercises.
        val proseOk = listOf(candidate.promptDe, candidate.contextSnippet, candidate.explanationDe, candidate.trapNote)
            .all { text ->
                !text.contains("  ") &&
                    text.firstOrNull()?.isUpperCase() == true &&
                    text.count { it in ".!?" } > 0
            }
        val optionsOk = candidate.options.all { option ->
            option.isNotBlank() && !option.contains("  ") && option == option.trim()
        }
        return proseOk && optionsOk
    }

    private fun checkEducationalValue(candidate: ContentGateCandidate): Boolean {
        // Explanation must be substantial
        if (candidate.explanationDe.length < MIN_EXPLANATION_DEPTH) return false
        if (candidate.explanationEn.length < MIN_EXPLANATION_DEPTH) return false

        // Trap note must be specific, not generic
        if (candidate.trapNote.length < MIN_TRAP_SPECIFICITY) return false
        val genericTraps = setOf("falsch", "richtig", "grammatik", "wortschatz", "aufpassen", "vorsicht")
        val trapLower = candidate.trapNote.lowercase(Locale.ROOT)
        if (genericTraps.any { trapLower.contains(it) } && candidate.trapNote.length < 80) return false

        // Options should demonstrate the pattern being tested
        val pillar = candidate.pillar ?: C1Pillar.entries.first()
        val correctOption = candidate.options.getOrElse(candidate.correctIndex) { "" }
        val hasTargetPattern = C1PatternLexicon.hasC1Structure(correctOption, pillar)
        val contextHasPattern = C1PatternLexicon.hasC1Structure(candidate.contextSnippet, pillar)

        return hasTargetPattern || contextHasPattern
    }

    private fun checkAnswerValidityDeterministic(candidate: ContentGateCandidate): Boolean {
        // The correct index must be valid and options must be distinct
        return candidate.correctIndex in candidate.options.indices &&
            candidate.options.map(::normalizeOption).distinct().size == 4
    }

    private fun normalizeOption(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")

    // ──────────────────────────────────────────────────────────────
    // Vocabulary card validation
    // ──────────────────────────────────────────────────────────────

    data class VocabCandidate(
        val id: String,
        val expression: String,
        val grammarTag: String,
        val register: String,
        val meaningEn: String,
        val exampleDe: String,
        val trapWarning: String,
        val visualHint: String,
        val pillar: C1Pillar
    )

    data class VocabGateReport(
        val checks: Map<String, Boolean>,
        val failures: List<String>,
        val warnings: List<String>
    )

    sealed interface VocabGateDecision {
        val report: VocabGateReport
        data class Pass(override val report: VocabGateReport) : VocabGateDecision
        data class Fail(override val report: VocabGateReport) : VocabGateDecision
        data class NeedsReview(override val report: VocabGateReport) : VocabGateDecision
    }

    fun evaluateVocab(
        candidate: VocabCandidate,
        curriculum: C1CurriculumRepository? = null
    ): VocabGateDecision {
        curriculum?.let { DuplicateDetector.initialize(it) }
        val c1Relevance = C1PatternLexicon.hasC1Structure(candidate.exampleDe, candidate.pillar) ||
            C1PatternLexicon.c1VocabDensity(candidate.exampleDe) >= 0.01
        val checks = linkedMapOf<String, Boolean>()
        checks["structure"] = candidate.id.isNotBlank()
        checks["expression_not_empty"] = candidate.expression.isNotBlank()
        checks["grammar_tag"] = candidate.grammarTag.isNotBlank()
        checks["register"] = candidate.register.isNotBlank()
        checks["meaning_en"] = candidate.meaningEn.isNotBlank()
        checks["example_de"] = candidate.exampleDe.isNotBlank()
        checks["trap_warning"] = candidate.trapWarning.length >= MIN_TRAP_SPECIFICITY
        checks["visual_hint"] = candidate.visualHint.isNotBlank()
        checks["c1_relevance"] = c1Relevance
        checks["duplicate_detection"] = !DuplicateDetector.isDuplicateVocab(candidate.expression, candidate.pillar)
        checks["educational_value"] =
            candidate.trapWarning.length >= MIN_TRAP_SPECIFICITY &&
                candidate.exampleDe.length >= 20 &&
                candidate.meaningEn.length >= 5

        val failures = checks.filterValues { !it }.keys.toList()
        val warnings = checks.entries
            .filter { it.key == "c1_relevance" && !it.value }
            .map { "Example sentence may not demonstrate C1-level usage" }

        val report = VocabGateReport(checks, failures, warnings)

        return when {
            failures.isNotEmpty() -> VocabGateDecision.Fail(report)
            else -> VocabGateDecision.Pass(report)
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Visual slide validation
    // ──────────────────────────────────────────────────────────────

    data class SlideCandidate(
        val headline: String,
        val subheadline: String,
        val formulaBefore: String,
        val formulaAfter: String,
        val highlightRule: String,
        val keyInsight: String,
        val microExampleDe: String,
        val microExampleGloss: String,
        val commonTrap: String,
        val pillar: C1Pillar
    )

    data class SlideGateReport(
        val checks: Map<String, Boolean>,
        val failures: List<String>,
        val warnings: List<String>
    )

    sealed interface SlideGateDecision {
        val report: SlideGateReport
        data class Pass(override val report: SlideGateReport) : SlideGateDecision
        data class Fail(override val report: SlideGateReport) : SlideGateDecision
        data class NeedsReview(override val report: SlideGateReport) : SlideGateDecision
    }

    fun evaluateSlide(candidate: SlideCandidate): SlideGateDecision {
        val checks = linkedMapOf<String, Boolean>()
        checks["headline"] = candidate.headline.isNotBlank()
        checks["subheadline"] = candidate.subheadline.isNotBlank()
        checks["formula_before"] = candidate.formulaBefore.isNotBlank()
        checks["formula_after"] = candidate.formulaAfter.isNotBlank()
        checks["highlight_rule"] = candidate.highlightRule.length >= 30
        checks["key_insight"] = candidate.keyInsight.length >= 40
        checks["micro_example_de"] = candidate.microExampleDe.isNotBlank()
        checks["micro_example_gloss"] = candidate.microExampleGloss.isNotBlank()
        checks["common_trap"] = candidate.commonTrap.length >= 30
        checks["before_after_different"] = candidate.formulaBefore.trim() != candidate.formulaAfter.trim()
        checks["educational_value"] =
            candidate.highlightRule.length >= 30 &&
                candidate.keyInsight.length >= 40 &&
                candidate.commonTrap.length >= 30
        checks["c1_relevance"] = C1PatternLexicon.hasC1Structure(
            "${candidate.formulaBefore} ${candidate.formulaAfter} ${candidate.microExampleDe}",
            candidate.pillar
        )

        val failures = checks.filterValues { !it }.keys.toList()
        val warnings = checks.entries
            .filter { it.key == "c1_relevance" && !it.value }
            .map { "Slide may not demonstrate C1-level grammatical transformation" }

        val report = SlideGateReport(checks, failures, warnings)

        return when {
            failures.isNotEmpty() -> SlideGateDecision.Fail(report)
            else -> SlideGateDecision.Pass(report)
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Registration helpers (call after content passes gate)
    // ──────────────────────────────────────────────────────────────

    fun registerApprovedQuiz(item: C1QuizItem) {
        DuplicateDetector.registerQuiz(item)
    }

    fun registerApprovedVocab(card: C1VocabCard) {
        DuplicateDetector.registerVocab(card)
    }

    // ──────────────────────────────────────────────────────────────
    // C1 reading difficulty gate (deterministic, no AI)
    // ──────────────────────────────────────────────────────────────

    /**
     * Scores a reading text 0..100 for C1-level suitability based on word
     * count, sentence complexity and C1 marker vocabulary. Below [MIN_C1_READING_SCORE]
     * the text is considered not to meet the C1 bar.
     */
    fun scoreC1Reading(text: String): Int {
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        if (words == 0) return 0
        val sentences = text.split(Regex("[.!?]+")).filter { it.trim().length > 5 }
        val avgWordsPerSentence = if (sentences.isEmpty()) 0.0 else words.toDouble() / sentences.size
        val markerCount = C1_VOCAB_MARKERS.count { marker ->
            padded(text).contains(" ${marker.lowercase(Locale.GERMANY)} ")
        }
        val markerDensity = markerCount.toDouble() / words

        var score = 0
        // Word count in C1 range (600-1000): up to 30 points
        score += when {
            words in 600..1000 -> 30
            words in 500..599 || words in 1001..1100 -> 20
            words in 400..499 || words in 1101..1200 -> 10
            else -> 0
        }
        // Sentence complexity (avg >= 15 words): up to 30 points
        score += when {
            avgWordsPerSentence >= 18 -> 30
            avgWordsPerSentence >= 15 -> 25
            avgWordsPerSentence >= 12 -> 15
            else -> 5
        }
        // C1 marker density: up to 40 points
        score += (markerDensity * 2000).toInt().coerceIn(0, 40)
        return score.coerceIn(0, 100)
    }

    fun passesC1ReadingGate(text: String, minScore: Int = MIN_C1_READING_SCORE): Boolean =
        scoreC1Reading(text) >= minScore

    private const val MIN_C1_READING_SCORE = 45

    private val C1_VOCAB_MARKERS = setOf(
        "insofern", "insbesondere", "jedoch", "zwar", "dennoch", "gleichwohl",
        "ferner", "des Weiteren", "im Hinblick auf", "angesichts", "trotz",
        "aufgrund", "mittels", "ungeachtet", "hinsichtlich"
    )

    private fun padded(text: String): String =
        " " + text.lowercase(Locale.GERMANY).replace(Regex("\\s+"), " ").trim() + " "
}