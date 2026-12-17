package com.example.domain.model

/** Icon family a pillar presents in the UI; the UI layer maps it to an AppIcon. */
enum class PillarIcon { GRAMMAR, VOCABULARY, CONVERSATION, WRITE }

/**
 * The eight C1 pillars (D7, 29 Nov 2026, owner decision: ADJEKTIV_NOMEN +
 * VERB_ADVERB added — the collocation bank already carried the three labels,
 * 376 / 218 / 156 of 750, and the test suite referenced the missing entries).
 * `examWeight` is the pillar's share of the exam model; the six weights summed
 * to exactly 1.00. The collocation area keeps its 0.18 share, split across its
 * three attested patterns by bank count: NOMEN_VERB 0.09, ADJEKTIV_NOMEN 0.05,
 * VERB_ADVERB 0.04 — the total stays 1.00. The diagnostic normalises by the
 * observed weight sum, so the weights are relative; the 1.00 total is a
 * convention, not a mathematical requirement.
 */
enum class C1Pillar(
    val id: String,
    val shortLabel: String,
    val titleDe: String,
    val subtitleEn: String,
    val examWeight: Float,
    val icon: PillarIcon
) {
    NOMINALISIERUNG(
        id = "nominalisierung",
        shortLabel = "Nominalstil",
        titleDe = "Nominalisierung & Genitiv",
        subtitleEn = "Transform clauses into dense academic noun phrases",
        examWeight = 0.20f,
        icon = PillarIcon.GRAMMAR
    ),
    KONJUNKTIV(
        id = "konjunktiv",
        shortLabel = "Konjunktiv",
        titleDe = "Konjunktiv I & II",
        subtitleEn = "Reported speech, hedging & counterfactual precision",
        examWeight = 0.16f,
        icon = PillarIcon.GRAMMAR
    ),
    SATZGEFUEGE(
        id = "satzgefuege",
        shortLabel = "Satzgefüge",
        titleDe = "Satzklammer & Partizipien",
        subtitleEn = "Extended left-branching attributes & complex syntax",
        examWeight = 0.18f,
        icon = PillarIcon.GRAMMAR
    ),
    NOMEN_VERB(
        id = "nomen_verb",
        shortLabel = "Funktionsverb",
        titleDe = "Nomen-Verb-Verbindungen",
        subtitleEn = "C1 academic & institutional collocations",
        examWeight = 0.09f,
        icon = PillarIcon.VOCABULARY
    ),
    ADJEKTIV_NOMEN(
        id = "adjektiv_nomen",
        shortLabel = "Adjektiv+Nomen",
        titleDe = "Adjektiv-Nomen-Verbindungen",
        subtitleEn = "Adjective–noun collocations",
        examWeight = 0.05f,
        icon = PillarIcon.VOCABULARY
    ),
    VERB_ADVERB(
        id = "verb_adverb",
        shortLabel = "Verb+Adverb",
        titleDe = "Verb-Adverb-Verbindungen",
        subtitleEn = "Verb–adverb collocations",
        examWeight = 0.04f,
        icon = PillarIcon.VOCABULARY
    ),
    MODALPARTIKELN(
        id = "modalpartikeln",
        shortLabel = "Partikeln",
        titleDe = "Modalpartikeln & Nuancen",
        subtitleEn = "Pragmatic attitude, softening & rhetorical emphasis",
        examWeight = 0.12f,
        icon = PillarIcon.CONVERSATION
    ),
    RHETORIK(
        id = "rhetorik",
        shortLabel = "Rhetorik",
        titleDe = "Wissenschaftliche Rhetorik",
        subtitleEn = "Goethe & TestDaF argumentation, concession & synthesis",
        examWeight = 0.16f,
        icon = PillarIcon.WRITE
    )
}

enum class C1SkillDomain(val id: String, val labelDe: String) {
    LISTENING("LISTENING", "Hörverstehen"),
    READING("READING", "Leseverstehen"),
    SPEAKING("SPEAKING", "Sprechen"),
    WRITING("WRITING", "Schreiben"),
    GRAMMAR("GRAMMAR", "Grammatik"),
    VOCABULARY("VOCABULARY", "Wortschatz"),
    PRAGMATICS("PRAGMATICS", "Pragmatik"),
    TRANSFER("TRANSFER", "Transfer"),
    COLLOCATIONS("COLLOCATIONS", "Kollokationen"),
    RETENTION("RETENTION", "Verzögerter Abruf");

    companion object {
        fun fromId(raw: String?): C1SkillDomain? =
            entries.find { it.id.equals(raw, ignoreCase = true) }
    }
}

enum class CognitiveLoadLevel {
    UNKNOWN,
    FATIGUED,
    ELEVATED,
    FRESH,
    OPTIMAL;

    val label: String
        get() = when (this) {
            UNKNOWN -> "Unbekannt"
            FATIGUED -> "Ermüdet"
            ELEVATED -> "Erhöht"
            FRESH -> "Frisch"
            OPTIMAL -> "Optimal"
        }
}

enum class ControllerStrategyMode(val id: String, val title: String, val remediationWeight: Float, val targetDifficultyBias: Float) {
    PARETO_80_20("PARETO_80_20", "Pareto 80/20", 1.00f, 0f),
    INTENSIVE_REPAIR("INTENSIVE_REPAIR", "Fehlerreparatur", 1.35f, -0.10f),
    EXAM_SPRINT("EXAM_SPRINT", "Prüfungssprint", 1.10f, 0.15f),
    BALANCED_GROWTH("BALANCED_GROWTH", "Ausgewogen", 1.00f, 0.05f);

    companion object {
        fun fromId(raw: String?): ControllerStrategyMode =
            entries.find { it.id.equals(raw, ignoreCase = true) } ?: PARETO_80_20
    }
}

enum class ErrorArchetype(val id: String, val labelDe: String) {
    CASE_GOVERNMENT("CASE_GOVERNMENT", "Kasus & Rektion"),
    WORD_ORDER_KLAMMER("WORD_ORDER_KLAMMER", "Wortstellung & Satzklammer"),
    REGISTER_COLLOCATION("REGISTER_COLLOCATION", "Register & Kollokation"),
    MOOD_MODALITY("MOOD_MODALITY", "Modus & Modalität"),
    PARTICIPLE_AGREEMENT("PARTICIPLE_AGREEMENT", "Partizip & Kongruenz")
    ;

    val shortCode: String
        get() = id
}

enum class VisualDiagramType {
    NOMINAL_TRANSFORM_FLOW,
    KONJUNKTIV_SPECTRUM,
    PARTICIPLE_UNPACK_TREE,
    SENTENCE_BRACKET_ARCH,
    COLLOCATION_NETWORK,
    MODAL_PARTICLE_MATRIX,
    ARGUMENT_PYRAMID,
    TEKAMOLO_PIPELINE,
    CONCESSION_CONTRAST
}

enum class AdaptiveInterventionType(val labelDe: String) {
    VISUAL_EXPLANATION("Visuelle Erklärung"),
    CONTRASTIVE_REPAIR("Kontrastives Reparieren"),
    SCAFFOLDED_RETRIEVAL("Gestützter Abruf"),
    AUTHENTIC_CONTEXT("Authentischer Kontext"),
    SPONTANEOUS_PRODUCTION("Spontane Produktion"),
    DELAYED_TRANSFER("Verzögerter Transfer");

    fun next(): AdaptiveInterventionType = when (this) {
        VISUAL_EXPLANATION -> CONTRASTIVE_REPAIR
        CONTRASTIVE_REPAIR -> SCAFFOLDED_RETRIEVAL
        SCAFFOLDED_RETRIEVAL -> AUTHENTIC_CONTEXT
        AUTHENTIC_CONTEXT -> SPONTANEOUS_PRODUCTION
        SPONTANEOUS_PRODUCTION -> DELAYED_TRANSFER
        DELAYED_TRANSFER -> CONTRASTIVE_REPAIR
    }
}

enum class RemediationStepType {
    DIAGNOSTIC_PROBE,
    CORE_THEORY,
    VISUAL_APPLICATION,
    SPEAKING_TRANSFER,
    DELAYED_PROBE
}

enum class WritingFeedbackCategory {
    ERROR,
    IMPROVEMENT,
    STRENGTH
}

enum class WritingOriginalValidity {
    VALID,
    INCORRECT,
    UNCERTAIN
}

enum class ContentDomain(val id: String, val labelDe: String, val labelEn: String) {
    POLITICS("POLITICS", "Politik", "Politics"),
    CULTURE("CULTURE", "Kultur", "Culture"),
    ENVIRONMENT("ENVIRONMENT", "Umwelt", "Environment"),
    SCIENCE("SCIENCE", "Wissenschaft", "Science"),
    ECONOMY("ECONOMY", "Wirtschaft", "Economy"),
    LAW("LAW", "Recht", "Law"),
    HEALTH("HEALTH", "Gesundheit", "Health"),
    EDUCATION("EDUCATION", "Bildung", "Education")
}

/** Explicit approval of this exact keyed operation. Never inferred from source or generation metadata. */
data class RepairProbeReview(val revision: String, val operation: RepairProbeOperation)

enum class RepairProbeOperation(val titleDe: String, val skill: C1SkillDomain) {
    MEETING_REGISTER("Register im Gespräch", C1SkillDomain.PRAGMATICS),
    GRAMMAR_FORM("Grammatische Form wählen", C1SkillDomain.GRAMMAR)
}

data class C1QuizItem(
    val id: String,
    val pillar: C1Pillar,
    val difficulty: Int,
    val archetype: ErrorArchetype,
    val promptDe: String,
    val contextSnippet: String,
    val options: List<String>,
    val correctIndex: Int,
    val visualDiagram: VisualDiagramType,
    val explanationDe: String,
    val explanationEn: String,
    val trapNote: String,
    val isAiGenerated: Boolean = false,
    val remediationTaskId: String? = null,
    val remediationStage: String? = null,
    val remediationCycle: Int? = null,
    val assessedSkillId: String? = null,
    val sourceResourceTitle: String? = null,
    val sourceResourceUrl: String? = null,
    val sourceResourceAccessNote: String? = null,
    val generatedContentKey: String? = null,
    val qualityGateChecksJson: String? = null,
    val qualityGateEvaluatorVersion: String? = null,
    /**
     * Authored spoken text for Hörverstehen diagnostic items (bundle
     * `spokenAudioText`, 29 Nov 2026 lane 3a). The listening layout plays
     * it with the device's own TTS; it is the audio of the exercise, not
     * context. Null for every other item.
     */
    val spokenAudioText: String? = null,
    /** Grammar pattern this item trains (GrammarPatternCatalog id), for real cloze probes; null otherwise (12 Dec 2026). */
    val grammarPatternId: String? = null,
    /** Hand-set tier when [difficulty] was replaced by a measured one (12 Dec 2026, ItemDifficultyCalibrator); null otherwise. */
    val handDifficulty: Int? = null,
    val repairReview: RepairProbeReview? = null,
    /** The key is the source's wording, not proof that the other choices are grammatically wrong. */
    val originalWordingOnly: Boolean = false
)

data class C1VocabCard(
    val id: String,
    val pillar: C1Pillar,
    val expression: String,
    val grammarTag: String,
    val register: String,
    val meaningEn: String,
    val exampleDe: String,
    val trapWarning: String,
    val visualHint: String,
    val diagramType: VisualDiagramType,
    val isAiGenerated: Boolean = false,
    /** Origin retained when this card comes from learner-saved vocabulary. */
    val sourceTitle: String? = null,
    val sourceUrl: String? = null,
    /** Attribution for the human example sentence (4 Dec 2026, owner directive): Tatoeba or Wiktionary. */
    val exampleSource: String? = null,
    val exampleUrl: String? = null,
    val exampleAuthor: String? = null,
    val exampleLicence: String? = null,
    /** How the sentence was chosen, e.g. "auto-selected from Tatoeba, not reviewed". */
    val exampleSelection: String? = null
)

data class WritingTransformation(
    val originalPhrase: String,
    val upgradedPhrase: String,
    val ruleTag: String,
    val explanation: String,
    val originalValidity: WritingOriginalValidity,
    val category: WritingFeedbackCategory
)

data class WritingDiagnosticResult(
    val estimatedLevel: String,
    val c1Score: Int,
    val upgradedText: String,
    val diagnosticFeedback: String,
    val detectedArchetypes: List<ErrorArchetype>,
    val transformations: List<WritingTransformation>,
    val dimensionScores: Map<String, Int>,
    val confidence: Float,
    val rubricVersion: String = "c1-assessment-rubric-v2"
)

data class SlideCheckpoint(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val feedback: String,
    val assessedSkill: C1SkillDomain = C1SkillDomain.GRAMMAR
)

data class VisualSlide(
    val id: String,
    val pillar: C1Pillar,
    val slideIndex: Int,
    val totalSlides: Int,
    val headline: String,
    val subheadline: String,
    val diagramType: VisualDiagramType,
    val formulaBefore: String,
    val formulaAfter: String,
    val highlightRule: String,
    val keyInsight: String,
    val microExampleDe: String,
    val microExampleGloss: String,
    val commonTrap: String,
    val checkpoint: SlideCheckpoint? = null,
    val isAiSynthesized: Boolean = false
)

data class VisualLessonModule(
    val id: String,
    val pillar: C1Pillar,
    val title: String,
    val germanSubtitle: String,
    val estimatedMinutes: Int,
    val keyVisualDiagram: VisualDiagramType,
    val slides: List<VisualSlide>
)

data class AdaptiveProductionPrompt(
    val promptId: String,
    val promptIndex: Int,
    val skill: C1SkillDomain,
    val titleDe: String,
    val contextDe: String,
    val instructionDe: String,
    val targetObjectiveDe: String,
    val sourceResourceTitle: String? = null,
    val sourceResourceUrl: String? = null,
    val sourceResourceAccessNote: String? = null,
    /** Resource-config id when the prompt is anchored on a catalog source (e.g. an authentic article). */
    val sourceResourceId: String? = null
)

data class AdaptiveProductionAssessment(
    val scorePercent: Int,
    val dimensionScores: Map<String, Int>,
    val feedbackDe: String,
    val nextStepDe: String,
    val confidence: Float,
    val evaluatorVersion: String
)

data class SkillEvidenceSnapshot(
    val skill: C1SkillDomain,
    val assessmentCount: Int,
    val averageScorePercent: Int?,
    val latestScorePercent: Int?,
    val recentChangePoints: Int?,
    val meanConfidence: Float?,
    val lastObservedAt: Long?,
    val primaryPillar: C1Pillar?,
    val weakestDimension: String?,
    val weakestDimensionScorePercent: Int?
)

data class RemediationStep(
    val stepNumber: Int,
    val stepType: RemediationStepType,
    val titleDe: String,
    val descriptionDe: String,
    val estimatedMinutes: Int,
    val interventionType: AdaptiveInterventionType,
    val scaffoldLevel: Int,
    val successCriteriaDe: String,
    val visualDiagramHint: String
)

data class AdaptiveRemediationPlan(
    val planId: String,
    val skill: C1SkillDomain,
    val targetPillar: C1Pillar,
    val evidenceCount: Int,
    val evidenceSummaryDe: String,
    val objectiveDe: String,
    val scaffoldingLevel: Int,
    val taskConstraintDe: String,
    val successCriteriaDe: String,
    val minimumScorePercent: Int,
    val maxAttempts: Int,
    val retryRuleDe: String,
    val delayedTransferTaskDe: String,
    val transferDelayHours: Int,
    val interventionType: AdaptiveInterventionType,
    val remediationSteps: List<RemediationStep>
)

data class PillarDifficultyAdjustment(
    val pillar: C1Pillar,
    val newDifficultyTier: Int,
    val roiReason: String
)

data class AiOrchestrationPlan(
    val executiveSummary: String,
    val paretoInsight: String,
    val recommendedStrategy: ControllerStrategyMode,
    val nextFocusPillar: C1Pillar,
    val difficultyAdjustments: List<PillarDifficultyAdjustment>,
    val pruneCandidateIds: List<String>,
    val newVisualSlide: VisualSlide,
    val newVocabCard: C1VocabCard,
    val newRemediationProbes: List<C1QuizItem>
)

data class AiMutationReport(
    val executiveSummary: String,
    val paretoInsight: String,
    val nextFocusPillar: C1Pillar,
    val adjustedPillarsCount: Int,
    val addedSlideHeadline: String,
    val addedVocabExpression: String,
    val addedProbesCount: Int,
    val prunedItemsCount: Int
)

data class DomainSpecificContent(
    val domain: ContentDomain,
    val pillar: C1Pillar,
    val visualSlide: VisualSlide,
    val vocabCard: C1VocabCard,
    val quizProbes: List<C1QuizItem>,
    val contextTrack: String,
    val difficultyTier: Int,
    val generatedAt: Long,
    val qualityScore: Float
)
