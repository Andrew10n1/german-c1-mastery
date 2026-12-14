package com.example.domain.engine

import com.example.data.resource.InterestTopics
import com.example.domain.errorjournal.MistakeCategory

/**
 * What the learner's own evidence says about which real text is worth today's minutes (12 Dec 2026, resource pipeline).
 * All fields are real learner data; empty means "no evidence" and the ranker then falls back to level fit and interests.
 */
data class LearnerTextSignals(
    /** Open (not mastered) Fehler-Journal occurrences by category, see [ExerciseTypeSelector.categoryCounts]. */
    val errorCategoryCounts: Map<MistakeCategory, Int> = emptyMap(),
    /** Recent accuracy per exercise kind (only kinds with enough attempts), see [ExerciseTypeSelector.accuracy]. */
    val kindAccuracy: Map<ArticleExerciseKind, Double> = emptyMap(),
    /** The learner's comfort band from [LevelCalibration]; null = not calibrated. */
    val comfort: TextLevelEstimator.Band? = null,
    val interests: Set<String> = emptySet(),
    /** True when today's plan trains listening (weekly focus or a listening weakness): transcripts of videos/podcasts gain. */
    val preferListening: Boolean = false,
    /** Content fingerprints practised recently ([StudyHistory.blocked]); never offered again within the block window. */
    val blockedFingerprints: Set<String> = emptySet(),
    /** Learner accuracy per source over enough answers ([StudyHistory.sourceAccuracy]); steers toward productive difficulty. */
    val sourceAccuracy: Map<String, Double> = emptyMap(),
    /**
     * True when the learner's weak spot is fast, informal everyday speech (Umgangssprache): spoken material in an informal
     * or mixed register gains [ResourceRoiRanker.REGISTER_BONUS_INFORMAL] / [ResourceRoiRanker.REGISTER_BONUS_MIXED].
     */
    val preferInformal: Boolean = false,
    /**
     * Grammar patterns that are due now ([GrammarDueQueue]) counted per exercise kind, see [ResourceRoiRanker.dueGrammarKinds].
     * Empty = no evidence (or the need-based content switch is off): the need then comes from the journal and accuracy only.
     */
    val dueGrammarKinds: Map<ArticleExerciseKind, Int> = emptyMap()
)

/** One ranked text with the evidence behind its place. [whyDe] contains only counts the ranker really used. */
data class RankedText(
    val text: RealTextAttachment,
    val score: Double,
    /** Valid exercises the text produces per kind (dry run of the extractor, capped at [ResourceRoiRanker.YIELD_CAP]). */
    val yields: Map<ArticleExerciseKind, Int>,
    /** The kind this text serves best for the learner (highest need × yield), or null when it yields nothing. */
    val focusKind: ArticleExerciseKind?,
    val minutes: Double,
    val whyDe: String,
    /** The text matches a declared interest topic; used only as a tie-breaker in [ResourceRoiRanker.rank]. */
    val interestHit: Boolean = false
)

/**
 * Ranks vetted real texts by expected learning value per minute for this learner. Pure and deterministic.
 *
 * need(kind): 1 base for GAP, plus the open journal occurrences of the categories [ExerciseTypeSelector.kindFor] maps to the
 *   kind; × [MASTERED_FACTOR] when recent accuracy > [ExerciseTypeSelector.MASTERED_ACCURACY], × [STRUGGLING_FACTOR] when < 0.6.
 * practice = Σ need·min(yield, cap)/cap ÷ Σ need, in 0..1: the share of the learner's need this text can actually serve.
 * fit: same band as comfort 1.0, one band harder 0.85 (stretch), one easier 0.5, further 0.15; text band unknown 0.3;
 *   learner uncalibrated 0.5 for every text.
 * value = 0.60·practice + 0.40·fit (+ [LISTENING_BONUS] for a video/podcast transcript when the learner's plan prefers
 *   listening, + [REGISTER_BONUS_INFORMAL]/[REGISTER_BONUS_MIXED] for informal spoken material when the learner's weak spot is
 *   informal speech, ± the per-source difficulty zone). Interests are not in the value: they only break near-ties, see [rank]; score = value ÷ (1 + max(0, minutes − 8) ÷ 8), minutes = words ÷ 150 + 0.75 per exercise offered
 *   (for media the transcript length stands in for the listening time).
 * Weights are priors (documented in docs/instinct/2026-12-12-resource-pipeline.md), not fitted to learner outcomes.
 * WORD_ORDER is not ranked: the daily card renders multiple-choice kinds only.
 */
object ResourceRoiRanker {
    const val YIELD_CAP = 5
    const val MASTERED_FACTOR = 0.2
    const val STRUGGLING_FACTOR = 1.5
    const val STRUGGLING_ACCURACY = 0.6
    const val TARGET_MINUTES = 8.0
    const val READING_WPM = 150.0
    const val MINUTES_PER_EXERCISE = 0.75
    const val EXERCISES_OFFERED = 3
    const val LISTENING_BONUS = 0.15
    /** Value added for spoken INFORMAL / MIXED material when [LearnerTextSignals.preferInformal]; smaller than a clear skill gap. */
    const val REGISTER_BONUS_INFORMAL = 0.10
    const val REGISTER_BONUS_MIXED = 0.05
    /** Score distance from the best text within which a declared interest may choose the topic. */
    const val INTEREST_BAND = 0.03
    /** Value change for a source whose learner accuracy is in the productive zone / outside it ([StudyHistory]). */
    const val SOURCE_ZONE_BONUS = 0.05
    const val SOURCE_ZONE_PENALTY = 0.10
    /** Need added to an exercise kind per due grammar pattern that this kind practises (a journal occurrence counts 1 as well). */
    const val DUE_GRAMMAR_WEIGHT = 1.0

    val RANKED_KINDS: List<ArticleExerciseKind> = listOf(
        ArticleExerciseKind.GAP, ArticleExerciseKind.CONNECTOR, ArticleExerciseKind.PREPOSITION
    )

    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+")

    fun kindLabelDe(kind: ArticleExerciseKind): String = when (kind) {
        ArticleExerciseKind.GAP -> "Wortwahl im Kontext"
        ArticleExerciseKind.CONNECTOR -> "Konnektoren"
        ArticleExerciseKind.PREPOSITION -> "Kasus nach Präposition"
        ArticleExerciseKind.WORD_ORDER -> "Satzstellung"
    }

    fun need(signals: LearnerTextSignals): Map<ArticleExerciseKind, Double> {
        val raw = RANKED_KINDS.associateWith { if (it == ArticleExerciseKind.GAP) 1.0 else 0.0 }.toMutableMap()
        for ((category, count) in signals.errorCategoryCounts) {
            if (count <= 0) continue
            val kind = ExerciseTypeSelector.kindFor(category)
            if (kind in raw) raw[kind] = raw.getValue(kind) + count
        }
        for ((kind, count) in signals.dueGrammarKinds) {
            if (count > 0 && kind in raw) raw[kind] = raw.getValue(kind) + count * DUE_GRAMMAR_WEIGHT
        }
        return raw.mapValues { (kind, w) ->
            val acc = signals.kindAccuracy[kind]
            when {
                acc == null -> w
                acc > ExerciseTypeSelector.MASTERED_ACCURACY -> w * MASTERED_FACTOR
                acc < STRUGGLING_ACCURACY -> w * STRUGGLING_FACTOR
                else -> w
            }
        }
    }

    /** The exercise kind that practises a grammar pattern: connector patterns -> CONNECTOR, Präposition patterns -> PREPOSITION, rest -> GAP. */
    fun kindForPattern(patternId: String): ArticleExerciseKind = when {
        patternId.startsWith("konnektor_") -> ArticleExerciseKind.CONNECTOR
        patternId.startsWith("praep_") -> ArticleExerciseKind.PREPOSITION
        else -> ArticleExerciseKind.GAP
    }

    /** Due grammar pattern ids (the "Grammatik fällig" queue) counted per exercise kind, for [LearnerTextSignals.dueGrammarKinds]. */
    fun dueGrammarKinds(dueGrammarPatternIds: Collection<String>): Map<ArticleExerciseKind, Int> =
        dueGrammarPatternIds.groupingBy { kindForPattern(it) }.eachCount()

    fun yields(text: String, ranks: Map<String, Int>): Map<ArticleExerciseKind, Int> =
        RANKED_KINDS.associateWith { kind ->
            ArticleExerciseExtractor.extract(text, ranks, setOf(kind), max = YIELD_CAP, seed = text.hashCode().toLong()).size
        }

    fun fit(band: TextLevelEstimator.Band?, comfort: TextLevelEstimator.Band?): Double {
        if (comfort == null) return 0.5
        if (band == null) return 0.3
        return when (band.ordinal - comfort.ordinal) {
            0 -> 1.0
            1 -> 0.85
            -1 -> 0.5
            else -> 0.15
        }
    }

    fun minutes(text: String): Double =
        WORD.findAll(text).count() / READING_WPM + EXERCISES_OFFERED * MINUTES_PER_EXERCISE

    fun rankOne(text: RealTextAttachment, ranks: Map<String, Int>, signals: LearnerTextSignals, need: Map<ArticleExerciseKind, Double> = need(signals)): RankedText {
        val y = yields(text.text, ranks)
        val needSum = need.values.sum().takeIf { it > 0.0 } ?: 1.0
        val practice = RANKED_KINDS.sumOf { k -> need.getValue(k) * minOf(y.getValue(k), YIELD_CAP) / YIELD_CAP.toDouble() } / needSum
        val f = fit(text.band, signals.comfort)
        val interestHit = signals.interests.isNotEmpty() &&
            InterestTopics.topicsOfText(text.title, text.sourceName, text.text).any { t -> signals.interests.any { it.equals(t, ignoreCase = true) } }
        val listeningHit = signals.preferListening && text.media != StudyMediaKind.ARTICLE
        val registerValue = registerBonus(text, signals)
        val zone = sourceZone(signals.sourceAccuracy[text.sourceName])
        val zoneValue = when (zone) { SourceZone.PRODUCTIVE -> SOURCE_ZONE_BONUS; SourceZone.TOO_EASY, SourceZone.TOO_HARD -> -SOURCE_ZONE_PENALTY; null -> 0.0 }
        // Interests are deliberately NOT part of the value (owner rule 12 Dec 2026): skills and mistakes decide the priority;
        // interests only pick the topic among texts that already fit equally well, see [rank].
        val value = 0.60 * practice + 0.40 * f + (if (listeningHit) LISTENING_BONUS else 0.0) + registerValue + zoneValue
        val m = minutes(text.text)
        val score = value / (1.0 + maxOf(0.0, m - TARGET_MINUTES) / TARGET_MINUTES)
        val focus = RANKED_KINDS.filter { y.getValue(it) > 0 }
            .maxWithOrNull(compareBy<ArticleExerciseKind> { need.getValue(it) * minOf(y.getValue(it), YIELD_CAP) }.thenByDescending { it.ordinal })
        return RankedText(text, score, y, focus, m, why(focus, y, need, text.band, signals.comfort, interestHit, listeningHit, zone, signals.sourceAccuracy[text.sourceName], text.register.takeIf { registerValue > 0.0 }), interestHit)
    }

    /**
     * Register bonus: only spoken material (video/podcast) counts, because the weak spot is understanding informal speech,
     * and only when the learner's signals say so. Articles never gain.
     */
    fun registerBonus(text: RealTextAttachment, signals: LearnerTextSignals): Double {
        if (!signals.preferInformal || text.media == StudyMediaKind.ARTICLE) return 0.0
        return when (text.register) {
            TextRegister.INFORMAL -> REGISTER_BONUS_INFORMAL
            TextRegister.MIXED -> REGISTER_BONUS_MIXED
            else -> 0.0
        }
    }

    /**
     * Whether informal spoken material should be favoured. The owner stated fast informal everyday speech as his weak spot
     * (12 Dec 2026), so the default is true; it turns off once every informal source he has enough answers on is in the
     * too-easy zone ([StudyHistory.TOO_EASY]), i.e. the evidence says the weakness is gone.
     */
    fun preferInformal(informalSources: Set<String>, sourceAccuracy: Map<String, Double>): Boolean {
        val measured = informalSources.mapNotNull { sourceAccuracy[it] }
        return measured.isEmpty() || measured.any { it <= StudyHistory.TOO_EASY }
    }

    enum class SourceZone { TOO_EASY, PRODUCTIVE, TOO_HARD }

    fun sourceZone(accuracy: Double?): SourceZone? = when {
        accuracy == null -> null
        accuracy > StudyHistory.TOO_EASY -> SourceZone.TOO_EASY
        accuracy < StudyHistory.TOO_HARD -> SourceZone.TOO_HARD
        else -> SourceZone.PRODUCTIVE
    }

    /**
     * Ranked best first. Priority comes from the learner's evidence only (score). Interests act as a topic tie-breaker:
     * a matching text may lead only inside [INTEREST_BAND] and with the same level, medium, register,
     * estimated length, exercise focus and available exercise counts. Other items keep the evidence ordering.
     * Ties keep the input order (stable sort).
     */
    fun rank(texts: List<RealTextAttachment>, ranks: Map<String, Int>, signals: LearnerTextSignals): List<RankedText> {
        val n = need(signals)
        val byScore = texts.map { rankOne(it, ranks, signals, n) }.sortedByDescending { it.score }
        val baseline = byScore.firstOrNull() ?: return emptyList()
        val preferred = byScore.firstOrNull {
            it.interestHit && it.score >= baseline.score - INTEREST_BAND &&
                it.text.band == baseline.text.band && it.text.media == baseline.text.media &&
                it.text.register == baseline.text.register &&
                it.focusKind == baseline.focusKind && it.yields == baseline.yields &&
                it.minutes == baseline.minutes
        } ?: return byScore
        return listOf(preferred) + byScore.filterNot { it === preferred }
    }

    private fun why(
        focus: ArticleExerciseKind?,
        y: Map<ArticleExerciseKind, Int>,
        need: Map<ArticleExerciseKind, Double>,
        band: TextLevelEstimator.Band?,
        comfort: TextLevelEstimator.Band?,
        interestHit: Boolean,
        listeningHit: Boolean = false,
        zone: SourceZone? = null,
        sourceAcc: Double? = null,
        register: TextRegister? = null
    ): String {
        val parts = mutableListOf<String>()
        if (focus != null) {
            val topNeed = need.maxByOrNull { it.value }?.key
            val count = y.getValue(focus)
            val stellen = if (count == 1) "1 passende Stelle" else "$count passende Stellen"
            parts += if (focus == topNeed && focus != ArticleExerciseKind.GAP) {
                "Gewählt für deine häufigste Fehlerart (${kindLabelDe(focus)}): $stellen im Text."
            } else {
                "${kindLabelDe(focus)}: $stellen im Text."
            }
        }
        if (band != null && comfort != null) {
            parts += when (band.ordinal - comfort.ordinal) {
                0 -> "Niveau (Schätzung) ${band.labelDe} = dein Komfortbereich."
                1 -> "Niveau (Schätzung) ${band.labelDe}: eine Stufe über deinem Komfortbereich."
                else -> "Niveau (Schätzung) ${band.labelDe}."
            }
        }
        if (interestHit) parts += "Thema aus deinen Interessen (bei gleich gutem Übungswert)."
        if (listeningHit) parts += "Heute zählt Hören: erst ansehen oder anhören, dann üben."
        if (register == TextRegister.INFORMAL) parts += "Echtes Alltagsdeutsch (umgangssprachlich, schnell): genau dein Schwachpunkt."
        else if (register == TextRegister.MIXED) parts += "Lockeres Gespräch statt Nachrichtendeutsch."
        if (zone == SourceZone.PRODUCTIVE && sourceAcc != null) {
            parts += "Bei dieser Quelle lagst du bisher bei ${(sourceAcc * 100).toInt()} % richtig: gute Herausforderung."
        }
        return parts.joinToString(" ")
    }
}
