package com.example.data.resource

import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseExtractor
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.StudyMediaKind
import com.example.domain.engine.ExerciseFeedbackStore
import com.example.domain.engine.LearnerTextSignals
import com.example.domain.engine.LevelCalibration
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.ResourceRoiRanker
import com.example.domain.engine.ResourceVetter
import com.example.domain.engine.SessionExercisePicker
import com.example.domain.engine.TextLevelEstimator

/**
 * In-memory pool of real texts for the daily "Text des Tages" card (8 Dec 2026): cached Entdecken articles and Originaltexte
 * paragraphs. Same shape as [LiveVideoPool]: filled by a startup warm-up from LOCAL data only, read (never awaited) by the
 * Tagesplan. Empty (nothing cached yet, no ranks, any failure) means [attachmentFor] is null and the session is unchanged.
 */
object LiveTextPool {
    /** Shorter texts yield too few sentences for exercises. */
    const val MIN_CHARS = 400
    /** The day's text is chosen among this many best-fitting texts, so the card still changes day by day. */
    const val TOP_FIT = 5
    /** Extra exercises requested so that flagged ones can be dropped without coming up short. */
    private const val FLAG_HEADROOM = 10

    /**
     * With learner signals the day's text is the single best-ranked one (owner rule 12 Dec 2026: always the most useful).
     * Variety comes from new material every day and from [com.example.domain.engine.StudyHistory] blocking practised texts.
     */
    const val ROI_TOP = 1
    const val MAX_MEDIA_TEXTS = 24

    @Volatile
    private var items: List<RealTextAttachment> = emptyList()

    @Volatile
    private var rankedByRoi: Boolean = false

    /** Transcripts of videos and podcasts fetched this run (12 Dec 2026); the warm-up adds them to the candidates. */
    @Volatile
    private var mediaTexts: List<RealTextAttachment> = emptyList()

    /** Adds or replaces (by id) transcript texts; keeps at most [MAX_MEDIA_TEXTS], newest last. */
    fun addMediaTexts(texts: List<RealTextAttachment>) {
        if (texts.isEmpty()) return
        val ids = texts.map { it.id }.toSet()
        mediaTexts = (mediaTexts.filter { it.id !in ids } + texts).takeLast(MAX_MEDIA_TEXTS)
    }

    fun mediaSnapshot(): List<RealTextAttachment> = mediaTexts.toList()

    /**
     * Continuous practice (12 Dec 2026): the text after [currentId] in the pool's order (ROI order when ranked), wrapping
     * around, skipping [seenIds]. Null when the pool has nothing else. Lets the learner keep going with the next-best text.
     */
    fun next(currentId: String, seenIds: Set<String> = emptySet()): RealTextAttachment? {
        val pool = items
        if (pool.size < 2) return null
        val start = pool.indexOfFirst { it.id == currentId }
        for (k in 1 until pool.size) {
            val c = pool[Math.floorMod(start + k, pool.size)]
            if (c.id != currentId && c.id !in seenIds) return c
        }
        return null
    }

    /** Last vetting outcome per candidate id (accepted or the German reason), for diagnostics and tests. */
    @Volatile
    var lastVerdicts: Map<String, ResourceVetter.Verdict> = emptyMap()
        private set

    /**
     * Keeps usable texts only and orders them by closeness to the learner's [comfort] band (unchanged order when null, i.e.
     * not calibrated: any text). An update with no usable text leaves the previous pool untouched.
     */
    fun update(candidates: List<RealTextAttachment>, comfort: TextLevelEstimator.Band? = null) {
        val usable = candidates.filter {
            it.id.isNotBlank() && it.title.isNotBlank() && it.sourceName.isNotBlank() && it.text.trim().length >= MIN_CHARS
        }.distinctBy { it.id }
        if (usable.isEmpty()) return
        items = LevelCalibration.orderByFit(usable, comfort) { it.band }
        rankedByRoi = false
    }

    /**
     * Resource pipeline (12 Dec 2026): vet every candidate ([ResourceVetter]: German, enough usable sentences, not boilerplate,
     * no duplicate), then order by expected learning value per minute for this learner ([ResourceRoiRanker]) and attach the
     * real-count "why" line. Needs the frequency [ranks]; without them, or when nothing passes vetting, falls back to [update]
     * so the card never disappears because of the gate. Pure apart from replacing the pool.
     */
    fun updateRanked(candidates: List<RealTextAttachment>, ranks: Map<String, Int>, signals: LearnerTextSignals) {
        if (ranks.isEmpty()) return update(candidates, signals.comfort)
        val basic = candidates.filter {
            it.id.isNotBlank() && it.title.isNotBlank() && it.sourceName.isNotBlank() && it.text.trim().length >= MIN_CHARS
        }.distinctBy { it.id }
        val accepted = mutableSetOf<String>()
        val verdicts = LinkedHashMap<String, ResourceVetter.Verdict>()
        // Cross-day memory: texts practised within the block window are not offered again. If that would leave nothing,
        // the gate is ignored for this update so the card still appears (older material beats an empty session).
        val fresh = basic.filter { ResourceVetter.fingerprint(it.text) !in signals.blockedFingerprints }
        val source = fresh.ifEmpty { basic }
        val vetted = source.filter { c ->
            val v = ResourceVetter.vet(c.text, accepted)
            verdicts[c.id] = v
            if (v.accepted) accepted += v.fingerprint
            v.accepted
        }
        lastVerdicts = verdicts
        if (vetted.isEmpty()) return update(candidates, signals.comfort)
        val ranked = ResourceRoiRanker.rank(vetted, ranks, signals).filter { it.focusKind != null }
        if (ranked.isEmpty()) return update(candidates, signals.comfort)
        items = ranked.map { r -> r.text.copy(whyDe = r.whyDe.ifBlank { null }) }
        rankedByRoi = true
    }

    fun snapshot(): List<RealTextAttachment> = items.toList()

    /** Test hook and offline reset. */
    fun clear() {
        items = emptyList()
        rankedByRoi = false
        lastVerdicts = emptyMap()
        mediaTexts = emptyList()
    }

    /** The day's text, or null. Deterministic for a given [epochDay] and pool, so rebuilding the plan keeps the same card. */
    fun attachmentFor(epochDay: Long, interests: Set<String> = emptySet()): RealTextAttachment? {
        val pool = items
        if (pool.isEmpty()) return null
        if (rankedByRoi) {
            // Interests already chose the topic among near-equal fits in the ranking; take the best.
            val n = minOf(ROI_TOP, pool.size)
            return pool[Math.floorMod(epochDay, n.toLong()).toInt()]
        }
        val n = minOf(TOP_FIT, pool.size)
        val baseline = pool[Math.floorMod(epochDay, n.toLong()).toInt()]
        if (interests.isEmpty()) return baseline
        // The level-only fallback has no extractor/rank evidence. Prefer matching equivalent texts only;
        // retaining the same text body also keeps the generated exercise types and workload fixed.
        val compatible = listOf(baseline) + pool.take(TOP_FIT * 3).filter {
            it !== baseline && it.band == baseline.band && it.media == baseline.media &&
                it.register == baseline.register && it.text == baseline.text
        }
        return InterestTopics.preferMatching(compatible, interests, epochDay.toInt()) {
            InterestTopics.topicsOfText(it.title, it.sourceName, it.text)
        }.first()
    }

    /** At most one unscored reconstruction from an existing written source, before regular text exercises. */
    fun dailyExercisesFor(
        text: RealTextAttachment,
        picker: SessionExercisePicker,
        max: Int,
        includeWordOrder: Boolean = false
    ): List<ArticleExercise> {
        if (max <= 0) return emptyList()
        val regular = exercisesFor(text.text, picker, max)
        if (!includeWordOrder || text.media != StudyMediaKind.ARTICLE ||
            text.sourceName.isBlank() || !text.sourceUrl.startsWith("https://", ignoreCase = true)) return regular
        val puzzle = exercisesFor(text.text, SessionExercisePicker { body, count ->
            ArticleExerciseExtractor.extract(body, emptyMap(), setOf(ArticleExerciseKind.WORD_ORDER), count, body.hashCode().toLong())
        }, 1).firstOrNull() ?: return regular
        // Keep the source original and don't make the learner work the same line twice.
        return (listOf(puzzle) + regular.filterNot { it.sentence == puzzle.sentence || it.kind == ArticleExerciseKind.WORD_ORDER }).take(max)
    }

    /** Exercises of [text] through the [picker] seam, without items the learner flagged "Unklar", at most [max]. */
    fun exercisesFor(text: String, picker: SessionExercisePicker, max: Int): List<ArticleExercise> {
        if (max <= 0) return emptyList()
        val headroom = minOf(ExerciseFeedbackStore.flaggedCount(), FLAG_HEADROOM)
        return picker.pick(text, max + headroom).filterNot { ExerciseFeedbackStore.isFlagged(it.id) }.take(max)
    }
}
