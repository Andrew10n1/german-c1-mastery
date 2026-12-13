package com.example.domain.errorjournal

import java.text.Normalizer

/**
 * Fehler-Drill (12 Dec 2026, owner wave 3: "writing corrections feeding drills"). Turns the learner's own corrected slips
 * into typed production practice. Each journal record with a [MistakeCorrection] is practised in up to three kinds of
 * context, in this order, one context per record per round:
 *
 *  1. [FehlerDrillKind.OWN_SENTENCE]: retype his own sentence correctly.
 *  2. [FehlerDrillKind.REAL_SENTENCE]: fill the correct form into a real sentence (bundled banks, live texts) that uses it.
 *  3. [FehlerDrillKind.NEW_SENTENCE]: write a new sentence of his own that uses the correct form.
 *
 * Every distinct context answered correctly counts once ([ErrorJournalEngine.markProduced]); the record is mastered after
 * [MASTERY_CONTEXTS]. Contexts are spread over days ([intervalDaysAfter]) so they are independent uses, not one sitting.
 * Pure and deterministic; no model, no invented German: prompts are his own sentence or real sentences.
 */
enum class FehlerDrillKind { OWN_SENTENCE, REAL_SENTENCE, NEW_SENTENCE }

/** A real sentence the drill may use, with where it comes from. */
data class DrillSourceSentence(val sentence: String, val sourceLabel: String)

data class FehlerDrillItem(
    val record: MistakeRecord,
    val kind: FehlerDrillKind,
    /** Stable id of the practice context; the same id never counts twice toward mastery. */
    val contextId: String,
    /** What the learner sees: his sentence (OWN), the real sentence with a gap (REAL), or empty (NEW). */
    val promptDe: String,
    /** The expected answer for OWN (corrected sentence) and REAL (correct form); empty for NEW. */
    val expected: String,
    /** OWN: the natural version, also accepted. REAL: the wrong counterpart of the gap, judged as the same slip. */
    val alsoAccepted: String = "",
    /** The full real sentence (REAL), shown after the answer. */
    val solutionDe: String = "",
    val sourceLabel: String = "",
)

enum class FehlerDrillVerdict {
    CORRECT,
    /** The slip is back: the wrong form was used again. */
    SAME_MISTAKE,
    /** Neither form, or the sentence does not match: try again, it does not count either way. */
    NOT_YET,
}

object FehlerDrill {
    const val ROUND_SIZE = 6
    const val GAP = "_____"
    const val MIN_NEW_SENTENCE_WORDS = 5
    private const val DAY_SEC = 86_400L
    private const val MIN_REAL_LEN = 25
    private const val MAX_REAL_LEN = 180

    /** Days to wait after the n-th mastered context before the next one: same day for the first fix, then 1 and 3 days. */
    fun intervalDaysAfter(contextsDone: Int): Int = when (contextsDone) {
        0 -> 0
        1 -> 1
        else -> 3
    }

    /** Own-production records that are open and due now, most recent slip first. */
    fun due(records: List<MistakeRecord>, nowEpochSec: Long): List<MistakeRecord> =
        records.filter { it.requiresProduction && !it.mastered }
            .filter { r ->
                val wait = intervalDaysAfter(r.masteryContexts.size) * DAY_SEC
                r.lastPracticedEpochSec == 0L || r.masteryContexts.isEmpty() || nowEpochSec - r.lastPracticedEpochSec >= wait
            }
            .sortedWith(compareByDescending<MistakeRecord> { it.occurrences }.thenByDescending { it.lastSeenEpochSec }.thenBy { it.key })

    /** One round: the next unused context for each due record, at most [limit] items. */
    fun round(
        records: List<MistakeRecord>,
        sources: List<DrillSourceSentence>,
        nowEpochSec: Long,
        limit: Int = ROUND_SIZE,
    ): List<FehlerDrillItem> = due(records, nowEpochSec).mapNotNull { next(it, sources) }.take(limit)

    /** The next context for [record], or null when it has no correction. */
    fun next(record: MistakeRecord, sources: List<DrillSourceSentence>): FehlerDrillItem? {
        val c = record.correction ?: return null
        val done = record.masteryContexts.toSet()
        val ownId = "own:" + stableHash(fold(c.sentence))
        if (ownId !in done && c.sentence.isNotBlank() && c.correctSentence.isNotBlank()) {
            return FehlerDrillItem(record, FehlerDrillKind.OWN_SENTENCE, ownId, c.sentence, c.correctSentence, c.naturalSentence)
        }
        realSentence(record, sources, done)?.let { return it }
        val newId = "new:" + (record.masteryContexts.count { it.startsWith("new:") } + 1)
        return FehlerDrillItem(record, FehlerDrillKind.NEW_SENTENCE, newId, "", "")
    }

    /**
     * What a real sentence must contain, most specific first: the whole correct form, the changed words only
     * ("wegen dem Regen" -> "des Regens"), then the longest changed word of 4+ letters ("geblieben").
     */
    fun realTargets(record: MistakeRecord): List<Pair<String, String>> {
        val right = record.correctForm.trim()
        val wrong = record.wrongForm.trim()
        if (right.isEmpty()) return emptyList()
        val out = ArrayList<Pair<String, String>>()
        out += right to wrong
        val r = right.split(Regex("\\s+"))
        val w = wrong.split(Regex("\\s+"))
        var pre = 0
        while (pre < r.size && pre < w.size && fold(r[pre]) == fold(w[pre])) pre++
        var suf = 0
        while (suf < r.size - pre && suf < w.size - pre && fold(r[r.size - 1 - suf]) == fold(w[w.size - 1 - suf])) suf++
        val core = r.subList(pre, r.size - suf).joinToString(" ")
        val wrongCore = w.subList(pre.coerceAtMost(w.size), (w.size - suf).coerceAtLeast(pre.coerceAtMost(w.size))).joinToString(" ")
        if (core.isNotBlank() && fold(core) != fold(right)) out += core to wrongCore
        val wrongWords = w.map { fold(it) }.toSet()
        r.filter { fold(it) !in wrongWords && it.count { ch -> ch.isLetter() } >= 4 }
            .maxByOrNull { it.length }
            ?.let { word -> word.trim(',', '.', ';', ':', '!', '?') }
            ?.takeIf { word -> out.none { fold(it.first) == fold(word) } }
            ?.let { out += it to "" }
        return out
    }

    private fun realSentence(record: MistakeRecord, sources: List<DrillSourceSentence>, done: Set<String>): FehlerDrillItem? {
        val own = fold(record.correction?.sentence.orEmpty())
        val usable = sources.filter { it.sentence.length in MIN_REAL_LEN..MAX_REAL_LEN && fold(it.sentence) != own }
        for ((form, wrongPart) in realTargets(record)) {
            val pick = usable.asSequence()
                .mapNotNull { s -> findWhole(s.sentence, form)?.let { at -> s to at } }
                .map { (s, at) -> Triple(s, at, "real:" + stableHash(fold(s.sentence))) }
                .filter { it.third !in done }
                .sortedWith(compareBy({ it.first.sentence.length }, { it.third }))
                .firstOrNull() ?: continue
            val (s, at, id) = pick
            val answer = s.sentence.substring(at, at + form.length)
            val gapped = s.sentence.substring(0, at) + GAP + s.sentence.substring(at + form.length)
            return FehlerDrillItem(
                record, FehlerDrillKind.REAL_SENTENCE, id, gapped, answer,
                alsoAccepted = wrongPart, solutionDe = s.sentence, sourceLabel = s.sourceLabel,
            )
        }
        return null
    }

    /** Judges a typed answer. NEW needs the correct form, not the wrong one, and [MIN_NEW_SENTENCE_WORDS] words. */
    fun check(item: FehlerDrillItem, answer: String): FehlerDrillVerdict {
        val a = fold(answer)
        if (a.isEmpty()) return FehlerDrillVerdict.NOT_YET
        val wrong = item.record.wrongForm
        val right = item.record.correctForm
        // A capitalisation slip ("das auto" -> "das Auto") is judged with case; everything else ignores case.
        val cs = caseOnly(wrong, right)
        return when (item.kind) {
            FehlerDrillKind.OWN_SENTENCE -> {
                val ok = sameSentence(answer, item.expected) || (item.alsoAccepted.isNotBlank() && sameSentence(answer, item.alsoAccepted))
                when {
                    ok -> FehlerDrillVerdict.CORRECT
                    containsWrongNotRight(answer, wrong, right, cs) -> FehlerDrillVerdict.SAME_MISTAKE
                    else -> FehlerDrillVerdict.NOT_YET
                }
            }
            FehlerDrillKind.REAL_SENTENCE -> when {
                (if (cs) answer.trim() == item.expected.trim() else a == fold(item.expected)) -> FehlerDrillVerdict.CORRECT
                (if (cs) answer.trim() == wrong.trim() else a == fold(wrong) || (item.alsoAccepted.isNotBlank() && a == fold(item.alsoAccepted))) ->
                    FehlerDrillVerdict.SAME_MISTAKE
                else -> FehlerDrillVerdict.NOT_YET
            }
            FehlerDrillKind.NEW_SENTENCE -> {
                val words = Regex("[\\p{L}\\p{N}]+").findAll(answer).count()
                val own = item.record.correction
                val copied = own != null && (loose(answer) == loose(own.correctSentence) || loose(answer) == loose(own.sentence) ||
                    (own.naturalSentence.isNotBlank() && loose(answer) == loose(own.naturalSentence)))
                when {
                    containsWrongNotRight(answer, wrong, right, cs) -> FehlerDrillVerdict.SAME_MISTAKE
                    copied || words < MIN_NEW_SENTENCE_WORDS -> FehlerDrillVerdict.NOT_YET
                    findWhole(answer, right, ignoreCase = !cs) != null -> FehlerDrillVerdict.CORRECT
                    else -> FehlerDrillVerdict.NOT_YET
                }
            }
        }
    }

    /** The context id a NEW answer is stored under: the sentence itself, so the same sentence never counts twice. */
    fun contextIdFor(item: FehlerDrillItem, answer: String): String =
        if (item.kind == FehlerDrillKind.NEW_SENTENCE) "new:" + stableHash(loose(answer)) else item.contextId

    /**
     * The wrong form is back. When the right form contains the wrong one ("gegangen" in "bin gegangen"), the wrong form
     * only counts where the right one is absent.
     */
    private fun containsWrongNotRight(text: String, wrong: String, right: String, caseSensitive: Boolean): Boolean {
        if (wrong.isBlank() || findWhole(text, wrong, ignoreCase = !caseSensitive) == null) return false
        val rightInside = if (caseSensitive) right.contains(wrong) else fold(right).contains(fold(wrong))
        return !rightInside || findWhole(text, right, ignoreCase = !caseSensitive) == null
    }

    private fun caseOnly(wrong: String, right: String): Boolean = wrong.trim() != right.trim() && fold(wrong) == fold(right)

    /** Same words in the same order, punctuation ignored; case counts except for the first letter of the sentence. */
    private fun sameSentence(a: String, b: String): Boolean {
        val x = looseCase(a)
        val y = looseCase(b)
        if (x.isEmpty() || y.isEmpty() || x.length != y.length) return false
        return x.first().equals(y.first(), ignoreCase = true) && x.substring(1) == y.substring(1)
    }

    /** Index of [needle] in [hay] as whole words (case-insensitive unless told otherwise); null when absent. */
    fun findWhole(hay: String, needle: String, ignoreCase: Boolean = true): Int? {
        val n = needle.trim()
        if (n.isEmpty()) return null
        val opts = if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
        val re = Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(n) + "(?![\\p{L}\\p{N}])", opts)
        return re.find(hay)?.range?.first
    }

    internal fun fold(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC)
        .replace(Regex("[\\u201C\\u201D\\u201E\\u00AB\\u00BB\"]"), "")
        .replace(Regex("[\\u2018\\u2019\\u201A]"), "'")
        .replace(Regex("\\s+"), " ")
        .trim()
        .lowercase()

    private fun looseCase(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC)
        .replace(Regex("[^\\p{L}\\p{N}' ]+"), " ").replace(Regex("\\s+"), " ").trim()

    /** Folded, without punctuation: a retyped sentence is judged on its words, not on a missing full stop. */
    internal fun loose(s: String): String = fold(s).replace(Regex("[^\\p{L}\\p{N}' ]+"), " ").replace(Regex("\\s+"), " ").trim()

    private fun stableHash(s: String): String {
        var h = 1125899906842597L
        for (ch in s) h = 31 * h + ch.code
        return java.lang.Long.toHexString(h)
    }
}
