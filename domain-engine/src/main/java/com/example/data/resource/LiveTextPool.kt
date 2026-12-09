package com.example.data.resource

import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ExerciseFeedbackStore
import com.example.domain.engine.LevelCalibration
import com.example.domain.engine.RealTextAttachment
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

    @Volatile
    private var items: List<RealTextAttachment> = emptyList()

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
    }

    fun snapshot(): List<RealTextAttachment> = items.toList()

    /** Test hook and offline reset. */
    fun clear() {
        items = emptyList()
    }

    /** The day's text, or null. Deterministic for a given [epochDay] and pool, so rebuilding the plan keeps the same card. */
    fun attachmentFor(epochDay: Long, interests: Set<String> = emptySet()): RealTextAttachment? {
        val pool = items
        if (pool.isEmpty()) return null
        // Without interests this is the old behaviour (the top-fit window). With interests the window is wider and
        // the learner's topics win, except on variety days; level fit still orders inside the preferred group.
        val window = if (interests.isEmpty()) pool else pool.take(TOP_FIT * 3)
        val preferred = InterestTopics.preferMatching(window, interests, epochDay.toInt()) { InterestTopics.topicsOfText(it.title, it.sourceName, it.text) }
        val n = minOf(TOP_FIT, preferred.size)
        return preferred[Math.floorMod(epochDay, n.toLong()).toInt()]
    }

    /** Exercises of [text] through the [picker] seam, without items the learner flagged "Unklar", at most [max]. */
    fun exercisesFor(text: String, picker: SessionExercisePicker, max: Int): List<ArticleExercise> {
        if (max <= 0) return emptyList()
        val headroom = minOf(ExerciseFeedbackStore.flaggedCount(), FLAG_HEADROOM)
        return picker.pick(text, max + headroom).filterNot { ExerciseFeedbackStore.isFlagged(it.id) }.take(max)
    }
}
