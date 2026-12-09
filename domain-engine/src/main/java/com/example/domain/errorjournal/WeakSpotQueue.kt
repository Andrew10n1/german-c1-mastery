package com.example.domain.errorjournal

import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.SessionExercisePicker

/**
 * Schwachstellen-Wiederholung (8 Dec 2026): ranks the learner's own repeated, recent, un-mastered journal mistakes, boosted by
 * what the FSRS review data says about the matching vocabulary card. Pure and deterministic; no model, no invented German.
 */

/** One FSRS card the learner has scheduled, reduced to what the queue needs. [term] is the card's German word or lemma. */
data class FsrsDueItem(
    val term: String,
    /** FSRS lapse count of the card (times it was forgotten). */
    val lapses: Int,
    /** True when the card is due now or overdue. */
    val due: Boolean,
)

data class WeakSpot(
    val record: MistakeRecord,
    val score: Double,
    /** Plain German reason, e.g. "3× in 10 Tagen: Kasus". */
    val reasonDe: String,
    /** Sum of FSRS lapses of matching cards (0 when none match). */
    val fsrsLapses: Int,
)

data class WeakSpotGroup(
    val category: MistakeCategory,
    val labelDe: String,
    val spots: List<WeakSpot>,
) {
    val topScore: Double get() = spots.firstOrNull()?.score ?: 0.0
}

object WeakSpotQueue {
    /** Only mistakes seen again within this window count as "recent". */
    const val RECENT_DAYS = 30
    const val MIN_REPEATS = 2
    private const val HALF_LIFE_DAYS = 7.0
    private const val DAY_SEC = 86_400L
    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+")

    fun categoryLabelDe(category: MistakeCategory): String = when (category) {
        MistakeCategory.GRAMMAR -> "Grammatik"
        MistakeCategory.GENDER_ARTICLE -> "Genus"
        MistakeCategory.CASE_ENDING -> "Kasus"
        MistakeCategory.WORD_ORDER -> "Wortstellung"
        MistakeCategory.WORD_CHOICE -> "Wortwahl"
        MistakeCategory.SPELLING -> "Rechtschreibung"
        MistakeCategory.REGISTER -> "Register"
        MistakeCategory.PRONUNCIATION -> "Aussprache"
    }

    private fun words(s: String): List<String> = WORD.findAll(s.lowercase()).map { it.value }.toList()

    /** FSRS cards that belong to this mistake: the card's term is one of the mistake's forms (or a word inside them). */
    private fun matching(record: MistakeRecord, fsrs: List<FsrsDueItem>): List<FsrsDueItem> {
        val forms = (words(record.wrongForm) + words(record.correctForm) +
            listOf(record.wrongForm.trim().lowercase(), record.correctForm.trim().lowercase())).toSet()
        return fsrs.filter { it.term.isNotBlank() && it.term.trim().lowercase() in forms }
    }

    fun reasonDe(record: MistakeRecord, fsrsLapses: Int): String {
        val days = maxOf(1L, (record.lastSeenEpochSec - record.firstSeenEpochSec + DAY_SEC - 1) / DAY_SEC).toInt()
        val span = if (days == 1) "1 Tag" else "$days Tagen"
        val base = "${record.occurrences}× in $span: ${categoryLabelDe(record.category)}"
        return if (fsrsLapses > 0) "$base · Karte ${fsrsLapses}× vergessen" else base
    }

    /**
     * score = occurrences x recency (halves every 7 days since last seen) x FSRS factor
     * (1 + 0.25 per card lapse, capped at +1.0, + 0.25 when a matching card is due).
     * Only active (not mastered) records with at least [MIN_REPEATS] sightings, last seen within [RECENT_DAYS], qualify.
     * Spots are grouped by category; spots inside a group and the groups themselves are ordered by score (ties: key / name).
     */
    fun build(records: List<MistakeRecord>, fsrsDue: List<FsrsDueItem>, now: Long): List<WeakSpotGroup> {
        val spots = records
            .filter { !it.mastered && it.occurrences >= MIN_REPEATS }
            .filter { (now - it.lastSeenEpochSec) <= RECENT_DAYS * DAY_SEC }
            .map { r ->
                val cards = matching(r, fsrsDue)
                val lapses = cards.sumOf { it.lapses.coerceAtLeast(0) }
                val fsrsFactor = 1.0 + minOf(1.0, 0.25 * lapses) + if (cards.any { it.due }) 0.25 else 0.0
                val ageDays = (now - r.lastSeenEpochSec).coerceAtLeast(0L) / DAY_SEC.toDouble()
                val recency = Math.pow(0.5, ageDays / HALF_LIFE_DAYS)
                WeakSpot(r, r.occurrences * recency * fsrsFactor, reasonDe(r, lapses), lapses)
            }
        return spots.groupBy { it.record.category }
            .map { (cat, list) ->
                WeakSpotGroup(
                    cat, categoryLabelDe(cat),
                    list.sortedWith(compareByDescending<WeakSpot> { it.score }.thenBy { it.record.key })
                )
            }
            .sortedWith(compareByDescending<WeakSpotGroup> { it.topScore }.thenBy { it.category.name })
    }

    /** The overall top [limit] spots across groups, best first. */
    fun top(groups: List<WeakSpotGroup>, limit: Int): List<WeakSpot> =
        groups.flatMap { it.spots }
            .sortedWith(compareByDescending<WeakSpot> { it.score }.thenBy { it.record.key })
            .take(limit)
}

/** One step of a Schwachstellen round: the learner's own pair, plus a rule-made gap exercise from a real text when one fits. */
data class WeakSpotRoundItem(
    val spot: WeakSpot,
    val exercise: ArticleExercise?,
)

object WeakSpotRound {
    private fun containsWord(sentence: String, form: String): Boolean {
        val f = form.trim()
        if (f.isEmpty()) return false
        return Regex("(?<![\\p{L}])" + Regex.escape(f) + "(?![\\p{L}])", RegexOption.IGNORE_CASE).containsMatchIn(sentence)
    }

    /**
     * For each spot (in order), the first picker exercise whose real sentence contains the spot's correct or wrong form;
     * otherwise null, which the UI renders as a plain repeat of the journal pair. Exercises are not reused across spots.
     */
    fun build(spots: List<WeakSpot>, texts: List<String>, picker: SessionExercisePicker?, perText: Int = 12): List<WeakSpotRoundItem> {
        val pool: List<ArticleExercise> = if (picker == null) emptyList()
        else texts.flatMap { runCatching { picker.pick(it, perText) }.getOrDefault(emptyList()) }.distinctBy { it.id }
        val used = mutableSetOf<String>()
        return spots.map { spot ->
            val hit = pool.firstOrNull { ex ->
                ex.id !in used &&
                    (containsWord(ex.sentence, spot.record.correctForm) || containsWord(ex.sentence, spot.record.wrongForm))
            }
            if (hit != null) used += hit.id
            WeakSpotRoundItem(spot, hit)
        }
    }
}
