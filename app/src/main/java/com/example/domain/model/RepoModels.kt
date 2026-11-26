package com.example.domain.model

import androidx.annotation.DrawableRes
import com.example.R

/**
 * The 4 authentic real-life C1 tracks from andrew10n/German-C1-APP,
 * paired with their original artwork in res/drawable.
 */
enum class ContextTrack(
    val id: String,
    val shortLabel: String,
    val titleDe: String,
    val subtitleDe: String,
    @DrawableRes val artworkRes: Int
) {
    GENERAL(
        id = "GENERAL",
        shortLabel = "Alltag & Diskurs",
        titleDe = "Souveräner Alltag & Gesellschaft",
        subtitleDe = "Supermarkt, Verträge, spontane Rückfragen & Debatten",
        artworkRes = R.drawable.img_visual_kasse_alltag
    ),
    SOCIAL(
        id = "SOCIAL",
        shortLabel = "Esslingen & Team",
        titleDe = "Kollegenrunde Esslingen & Schwäbisch",
        subtitleDe = "Kaffeeküche, Werksalltag, Zwischentöne & regionale Färbung",
        artworkRes = R.drawable.img_visual_swabia_roundtable
    ),
    ENGINEERING(
        id = "ENGINEERING",
        shortLabel = "AMG & 911 Prüfstand",
        titleDe = "Stuttgart Powertrain, AMG & 911 Dynamik",
        subtitleDe = "ECU/TCU-Applikation, Prüfstand, FMEA & System-Reviews",
        artworkRes = R.drawable.img_powertrain_cockpit
    ),
    COACHING(
        id = "COACHING",
        shortLabel = "BVB 09 & Trainer",
        titleDe = "Schwarzgelb Pressing & Jugend-Coaching",
        subtitleDe = "Gegenpressing im Halbraum, SV 1845 Training & Taktik",
        artworkRes = R.drawable.img_coaching_pitch
    ),
    UNIVERSITY(
        id = "UNIVERSITY",
        shortLabel = "Uni & Studium",
        titleDe = "Uni, Ämter & Studienalltag",
        subtitleDe = "Seminardiskussion, Prüfungsamt, WG & Konflikte",
        // Placeholder artwork until the screens lane ships a teaching visual.
        artworkRes = R.drawable.ctx_hero_studio
    ),
    WORKPLACE(
        id = "WORKPLACE",
        shortLabel = "Beruf & Projekte",
        titleDe = "Beruf, Meetings & Verhandlung",
        subtitleDe = "Präsentationen, Problemmeldungen, Deadlines & Feedback",
        // Placeholder artwork until the screens lane ships a teaching visual.
        artworkRes = R.drawable.ctx_hero_studio
    );

    companion object {
        fun fromId(id: String?): ContextTrack =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: GENERAL
    }
}

enum class MentalDiagramArchetype {
    SPECTRUM,
    BRACKET,
    MATRIX_2X2,
    PIPELINE,
    SCALE,
    BRIDGE,
    FUNNEL,
    LOOP;

    companion object {
        fun fromName(raw: String?): MentalDiagramArchetype =
            entries.find { it.name.equals(raw, ignoreCase = true) } ?: PIPELINE
    }
}

data class VisualStepCard(
    val tag: String,
    val title: String,
    val caption: String,
    val nodes: List<String>,
    val highlightIndex: Int
)

data class ContextTransformPair(
    val sceneLabel: String,
    val avoidLabel: String,
    val avoidPhrase: String,
    val c1Phrase: String,
    val grammarHint: String
)

data class EmbeddedMicroCheck(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class ClauseSnapPuzzle(
    val instruction: String,
    val tiles: List<String>,
    val targetOrder: List<String>,
    val syntaxRule: String
)

/** A contiguous sentence segment tagged with its grammatical role. */
data class SentenceRoleSpan(
    val text: String,
    val role: GrammarRole
)

enum class GrammarRole(val labelDe: String) {
    SUBJEKT("Subjekt"),
    PRAEDIKAT("Prädikat"),
    OBJEKT("Objekt"),
    ANGABE("Angabe"),
    KONNEKTOR("Konnektor"),
    NOMINALSTIL("Nominalstil")
}

/** Which spans of the before/after sentence one transformation step changes. */
data class SurgeryStepSpanLink(
    val before: List<String>,
    val after: List<String>
)

data class SentenceSurgeryItem(
    val label: String,
    val before: String,
    val diagnosis: String,
    val after: String,
    val steps: List<String>,
    val beforeSpans: List<SentenceRoleSpan> = emptyList(),
    val afterSpans: List<SentenceRoleSpan> = emptyList(),
    // Optional per-step manipulation data: which spans each step touches and why.
    val stepSpanLinks: List<SurgeryStepSpanLink> = emptyList(),
    val stepWhys: List<String> = emptyList()
)

enum class UnitVisualMotionStyle {
    FLOW,
    MATRIX,
    ORBIT,
    BALANCE,
    SPECTRUM,
    BRIDGE,
    FUNNEL,
    BRACKET
}

data class UnitVisualMotionSpec(
    val style: UnitVisualMotionStyle,
    val pulseDurationMs: Int,
    val flowDurationMs: Int,
    val revealDurationMs: Int,
    val staggerDelayMs: Int,
    val revealOrder: List<Int>,
    val highlightSequence: List<Int>
) {
    init {
        require(pulseDurationMs in 250..3_000)
        require(flowDurationMs in 500..8_000)
        require(revealDurationMs in 100..2_000)
        require(staggerDelayMs in 0..300)
        require(revealOrder.isNotEmpty() && revealOrder.distinct().size == revealOrder.size)
        require(highlightSequence.all { it in 0..2 })
    }
}

data class UnitVisualDeck(
    val unitId: String,
    val modelTitle: String,
    val diagramType: MentalDiagramArchetype,
    val visualHook: String,
    val steps: List<VisualStepCard>,
    val contextTransforms: Map<ContextTrack, ContextTransformPair>,
    val microCheck: EmbeddedMicroCheck,
    val clausePuzzle: ClauseSnapPuzzle,
    val surgery: SentenceSurgeryItem,
    val motionSpec: UnitVisualMotionSpec,
    // Explicit pillar lines for the unaided-recall summary; steps may group two
    // pillars into one visual beat, so recall must not derive from steps alone.
    val recallPoints: List<String> = emptyList(),
    // Nodes for the recall summary diagram: the deck-wide pillars the modelTitle
    // names, in their architectural relationship. Empty falls back to the final
    // teaching step's nodes, which fit decks whose last step IS the whole model.
    val summaryNodes: List<String> = emptyList()
)

data class BookBridgeInfo(
    val unitId: String,
    val bookReference: String,
    val audioFilenameHint: String,
    val originalPrompt: String
) {
    val shortBookBadge: String
        get() = when {
            bookReference.contains("Aspekte neu", ignoreCase = true) -> "Aspekte neu C1"
            bookReference.contains("Sicher!", ignoreCase = true) -> "Sicher! C1"
            bookReference.contains("Goethe", ignoreCase = true) -> "Goethe / Telc C1"
            else -> "Lehrwerk C1"
        }
}

/** One content-grounded check question for an external media step. */
data class MediaQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

fun MediaQuizQuestion.shuffledOptions(random: kotlin.random.Random = kotlin.random.Random.Default): MediaQuizQuestion {
    require(correctIndex in options.indices) { "Media quiz correctIndex out of range." }
    val order = options.indices.shuffled(random)
    return copy(
        options = order.map(options::get),
        correctIndex = order.indexOf(correctIndex)
    )
}

data class ListeningEpisodeInfo(
    val unitId: String,
    val title: String,
    val url: String,
    val task: String,
    val audioUrl: String? = null,
    val keyTerms: List<String> = emptyList(),
    // Source shown to the learner, e.g. "SWR2 Wissen (authentisch)".
    val sourceLabel: String? = null,
    // metadata_only: only title/page verified; reviewed_transcript: spoken content reviewed by us.
    val review: String = "metadata_only",
    // Difficulty as shown to the learner. "C1" for authentic sources; adapted DW
    // material is labelled with its real level and flagged optional (never counted
    // as C1 listening coverage without evidence).
    val difficulty: String = "C1",
    // "authentisch" (unscripted broadcast speech) vs "adaptiert" (learner-adapted DW).
    val speechType: String = "authentisch",
    // Optional warm-up episodes are outside the required C1 listening path.
    val optionalWarmup: Boolean = false,
    // Content-grounded questions, only authored from reviewed material.
    val quiz: List<MediaQuizQuestion> = emptyList()
)

data class UnitVideoInfo(
    val unitId: String,
    val title: String,
    val url: String,
    val task: String,
    val keyTerms: List<String> = emptyList(),
    val review: String = "metadata_only",
    val quiz: List<MediaQuizQuestion> = emptyList()
)

/** A coach explanation for one marked word inside a unit's reading passage. */
data class ReadingGloss(
    val word: String,
    val explanationDe: String
)

data class RepoUnitContent(
    val reading: String,
    val listening: String,
    val expressions: List<String>,
    val grammar: String,
    val question: String,
    val options: List<String>,
    val correctOption: Int,
    val explanation: String,
    val controlledPrompt: String,
    val controlledModel: String,
    val speaking: String,
    val interaction: String,
    val writing: String,
    val transfer: String,
    val feedback: String,
    val readingTitle: String = "",
    val readingProvenance: String = "KI-generiert",
    val readingQuestions: List<ReadingComprehensionTask> = emptyList(),
    val readingGlosses: List<ReadingGloss> = emptyList()
)

data class RepoCurriculumUnit(
    val id: String,
    val stage: Int,
    val stageTitle: String,
    val title: String,
    val objectives: List<String>,
    val contexts: Map<ContextTrack, String>,
    val prerequisites: List<String>,
    val mappedPillar: C1Pillar,
    val content: RepoUnitContent,
    val visualDeck: UnitVisualDeck?,
    val bookBridge: BookBridgeInfo?,
    val listeningEpisode: ListeningEpisodeInfo?,
    val video: UnitVideoInfo? = null,
    // Scene that matches the unit's own materials (reading/media); null = learner's track.
    val subjectTrack: ContextTrack? = null
)

data class ConversationTurnItem(
    val partnerSpeech: String,
    val expectedUserRolePrompt: String,
    val suggestedC1Connectors: List<String>,
    val targetRegister: String
)

data class UnexpectedInterruptionItem(
    val triggerAfterSecond: Int,
    val partnerInterruptSpeech: String,
    val reactionObjective: String
)

data class ConversationScenarioItem(
    val id: String,
    val title: String,
    val rolePartner: String,
    val environment: String,
    val openingStatement: String,
    val turns: List<ConversationTurnItem>,
    val unexpectedInterruption: UnexpectedInterruptionItem?,
    val evaluationFocus: String
)

data class MediationScenarioItem(
    val id: String,
    val title: String,
    val mediationType: String,
    val sourceMaterial: String,
    val recipientContext: String,
    val criticalPitfallsToAvoid: List<String>,
    val targetReformulationModel: String,
    // CEFR Companion Volume mediation descriptor this task trains (authored
    // mapping, not a certified alignment — see docs/qa/master-spec-traceability.md).
    val cefrDescriptor: String = "",
    // Register the recipient situation demands: "neutral", "informell",
    // "formell", "empathisch" or "fachlich-verständlich".
    val targetRegister: String = "neutral"
)

data class FootballTacticalScenario(
    val id: String,
    val title: String,
    val matchPhase: String,
    val situationDescription: String,
    val options: List<String>,
    val correctIndex: Int,
    val coachingExplanation: String,
    val keyCommandToShout: String
)

/** Quality tier of one branching answer in a coaching-track roleplay. */
enum class TrackBranchQuality {
    INFORMAL_WEAK,
    DEFENSIVE,
    EXECUTIVE_C1
}

data class TrackRoleplayOption(
    val id: String,
    val textDe: String,
    val quality: TrackBranchQuality,
    val counterpartReactionDe: String,
    val technicalRationaleDe: String
)

/** A word in a scene dialogue line the learner can tap for its meaning. */
data class TappableWord(
    val word: String,
    val meaningDe: String
)

/** One line of the scene dialogue, spoken by a named character. */
data class TrackDialogueLine(
    val speakerName: String,
    val textDe: String,
    val tappableWords: List<TappableWord> = emptyList(),
    /** Stable identity binding into TrackCharacter; empty for legacy lines. */
    val speakerCharacterId: String = ""
)

/**
 * Stable identity of a recurring (or single-scene) character in a coaching
 * track: one ID for art and voice consistency across scenes. The visual
 * description is machine-facing (consistent art generation); voiceKey is an
 * assignment slot the screens lane maps to an actual TTS voice.
 */
data class TrackCharacter(
    val characterId: String,
    /** Track id this character belongs to; "ALL" for the learner figure. */
    val contextTrack: String,
    val nameDe: String,
    val roleDe: String,
    val isRecurring: Boolean,
    /** Speaker labels allowed for this character in dialogue lines. */
    val displayNames: List<String>,
    val visualDescriptionEn: String,
    val voiceKey: String,
    val voiceToneNotesDe: String,
    val isAiGenerated: Boolean = true
)

/** The speaking step closing a scene: what to say, and the target sentence. */
data class TrackSpeakingStep(
    val instructionDe: String,
    val targetSentenceDe: String
)

/**
 * Coaching-track branching roleplay (doc 1 §9 P1). Authored content, marked
 * as such; in-scenario dialogue keeps its natural register while the
 * rationale copy addresses the learner as "du". Scene-player fields
 * (sceneTitleDe/sceneSettingDe/dialogueLines/speakingStep) carry the
 * Fluedy-style presentation: scene-by-scene, dialogue-driven, named
 * characters, per-scene speaking target.
 */
data class TrackRoleplayScenario(
    val id: String,
    val contextTrack: ContextTrack,
    val institutionBadge: String,
    val interlocutorName: String,
    val interlocutorRole: String,
    val initialPromptDe: String,
    val options: List<TrackRoleplayOption>,
    /** Position in the track's continuing story arc; 0 = standalone. */
    val arcBeat: Int = 0,
    val arcBeatTitleDe: String = "",
    val sceneTitleDe: String = "",
    val sceneSettingDe: String = "",
    val dialogueLines: List<TrackDialogueLine> = emptyList(),
    val speakingStep: TrackSpeakingStep? = null
)

/**
 * The continuing story of one coaching track: the learner keeps one role,
 * one recurring character returns, and scenarios form an ordered arc
 * (the owner's Fluedy-style story steal, applied to the coaching tracks).
 */
data class TrackStoryArc(
    val contextTrack: ContextTrack,
    val protagonistRoleDe: String,
    val recurringCharacterDe: String,
    val arcTitleDe: String,
    val arcSummaryDe: String,
    /** Scenario ids in arc order. */
    val beats: List<String>,
    val isAiGenerated: Boolean = true
)

data class SituationAiFeedback(
    val scorePercent: Int,
    val registerVerdict: String,
    val strengthsDe: String,
    val upgradedResponseDe: String,
    val keyTakeawayDe: String,
    val dimensionScores: Map<String, Int> = emptyMap(),
    val confidence: Float = 0f
)

data class PrioritizedRepoUnit(
    val unit: RepoCurriculumUnit,
    val masteryPercent: Int,
    val roiScore: Float,
    val isParetoVital20: Boolean,
    val targetDifficultyTier: Int,
    val visualDone: Boolean,
    val puzzleDone: Boolean,
    val bookDone: Boolean,
    val situationDone: Boolean,
    val completedStepsCount: Int,
    val statusBadge: String,
    val hasScoredEvidence: Boolean = false
)

data class RoadmapStageGroup(
    val stageIndex: Int,
    val stageTitle: String,
    val averageMasteryPercent: Int,
    val hasVital20Unit: Boolean,
    val units: List<PrioritizedRepoUnit>,
    val hasScoredEvidence: Boolean = false
)
