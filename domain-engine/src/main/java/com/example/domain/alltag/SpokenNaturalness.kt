package com.example.domain.alltag

/**
 * Rule-based naturalness check for spoken everyday German (12 Dec 2026, "Sag's wie ein Muttersprachler").
 *
 * Andrés's own diagnosis: understandable German that sounds textbook-formal in everyday talk, built in the most basic
 * form. This check does not judge grammar (it cannot); it looks for the marks of natural speech that a learner can
 * see and train: a whole phrase from the packs, modal particles, spoken short forms, discourse markers, and the
 * written-register connectors that sound stiff when spoken. It is transparent and labelled as rule-based, never
 * presented as a native speaker's verdict.
 */
data class NaturalnessCheck(
    val score: Int,
    val usedExpressions: List<String>,
    val particles: List<String>,
    val shortForms: List<String>,
    val discourseMarkers: List<String>,
    val stiffForms: List<String>,
    val wordCount: Int,
    val usedTarget: Boolean?,
    /** Short German hints, most useful first. */
    val hints: List<String>
) {
    val verdictDe: String
        get() = when {
            score >= 75 -> "Klingt natürlich"
            score >= 50 -> "Schon lockerer"
            else -> "Klingt noch nach Lehrbuch"
        }
}

object SpokenNaturalness {
    val PARTICLES = listOf("halt", "eben", "doch", "mal", "ja", "schon", "eh", "wohl", "denn", "bloß", "ruhig", "echt", "gell", "gelle")
    private val SHORT_FORM = Regex(
        "(?<![a-zäöüß])(hab|hätt|würd|könnt|gibt's|geht's|ist's|war's|wie's|hat's|mach's|nen|nem|'n|'ne|nix|nich|" +
            "grad|drauf|drin|raus|rein|rüber|runter|rum|nee|nö|jo|jep|isch|net|gell|[a-zäöüß]+'s)(?![a-zäöüß])"
    )
    private val DISCOURSE = listOf(
        "also", "na ja", "naja", "weißt du", "weißte", "guck mal", "sag mal", "keine ahnung", "irgendwie", "quasi",
        "sozusagen", "ehrlich gesagt", "tja", "mensch", "krass", "ach so", "ach", "na", "okay", "genau", "oder?", "ne?",
        "gell?", "komm", "passt"
    )
    /** Written-register connectors and phrases that sound stiff in everyday talk. */
    private val STIFF = listOf(
        "jedoch", "dennoch", "zudem", "des weiteren", "darüber hinaus", "bezüglich", "hinsichtlich", "aufgrund",
        "somit", "folglich", "demnach", "ebenfalls", "meines erachtens", "ich bin der meinung", "in bezug auf",
        "infolgedessen", "zunächst einmal", "abschließend", "diesbezüglich", "sowie"
    )
    private val FULL_FORMS = listOf("ich habe", "habe ich", "es gibt", "ist es", "nicht wahr", "einen moment", "ein bisschen")

    fun check(sentence: String, packExpressions: List<AlltagExpression>, target: AlltagExpression? = null): NaturalnessCheck {
        val lower = " " + sentence.lowercase().replace('’', '\'').replace(Regex("\\s+"), " ").trim() + " "
        val tokens = AlltagMatcher.tokens(sentence)
        val words = tokens.size
        val used = AlltagMatcher.findIn(sentence, packExpressions).map { it.expression }.take(4)
        val usedTarget = target?.let { AlltagMatcher.occursIn(it.expression, AlltagMatcher.stems(sentence)) }
        // "ja"/"doch" at the very start answer a question; inside the sentence they are particles.
        val particles = PARTICLES.filter { p -> tokens.drop(1).contains(p) }
        val shortForms = SHORT_FORM.findAll(lower).map { it.value }.distinct().toList().take(4)
        val discourse = DISCOURSE.filter { d -> phrase(lower, d.trimEnd('?')) }.take(4)
        val stiff = STIFF.filter { phrase(lower, it) }
        val full = FULL_FORMS.filter { phrase(lower, it) }

        var score = 35
        if (used.isNotEmpty()) score += 25
        if (usedTarget == true) score += 10
        score += minOf(particles.size * 10, 20)
        score += minOf(shortForms.size * 5, 10)
        score += minOf(discourse.size * 5, 10)
        score -= stiff.size * 12
        if (words > 20) score -= 8
        if (words in 1..3 && used.isEmpty()) score -= 5
        score = score.coerceIn(0, 100)

        val hints = buildList {
            if (usedTarget == false && target != null) add("Bau „${target.expression}“ ein, als ganze Wendung.")
            if (stiff.isNotEmpty()) add("„${stiff.first()}“ klingt geschrieben. Im Gespräch reicht „aber“, „und“, „also“ oder ein neuer Satz.")
            if (particles.isEmpty()) add("Probier eine Abtönungspartikel: halt, eben, doch, mal, ja, schon.")
            if (full.isNotEmpty() && shortForms.isEmpty()) add("Gesprochen wird verkürzt: „hab“ statt „habe“, „gibt's“ statt „gibt es“.")
            if (words > 20) add("Kürzer ist natürlicher: zwei kurze Sätze statt einem langen.")
            if (used.isEmpty() && target == null) add("Nimm eine ganze Wendung aus den Paketen statt Wort für Wort.")
        }
        return NaturalnessCheck(score, used, particles, shortForms, discourse, stiff, words, usedTarget, hints.take(3))
    }

    private fun phrase(lower: String, p: String): Boolean =
        Regex("(?<![a-zäöüß'])" + Regex.escape(p) + "(?![a-zäöüß'])").containsMatchIn(lower)
}

/**
 * Which expression the drill offers next (12 Dec 2026). Spaced by use: an expression counts as mastered only after
 * the learner used it in a sentence of his own on three different days (his own rule: "mastered after correct use in
 * several independent contexts"). Unseen expressions of the chosen pack come first, then those due again.
 */
data class AlltagProgress(val seenDays: Int = 0, val usedDays: Int = 0, val lastDay: Long = -1, val lastUsedDay: Long = -1) {
    val mastered: Boolean get() = usedDays >= AlltagDrillPlanner.MASTERED_AFTER_DAYS

    fun encode(): String = "$seenDays,$usedDays,$lastDay,$lastUsedDay"

    companion object {
        fun decode(raw: String?): AlltagProgress {
            val p = raw?.split(',')?.mapNotNull { it.trim().toLongOrNull() } ?: return AlltagProgress()
            if (p.size < 4) return AlltagProgress()
            return AlltagProgress(p[0].toInt(), p[1].toInt(), p[2], p[3])
        }
    }
}

object AlltagDrillPlanner {
    const val MASTERED_AFTER_DAYS = 3
    private val INTERVALS = longArrayOf(0, 1, 3, 7, 21)

    /** Expressions the drill can use: one with a plain synonym or a short meaning to start from, and an example. */
    fun drillable(e: AlltagExpression): Boolean =
        e.kind != "partikel" && e.firstExample != null && (e.plainWords.isNotEmpty() || e.firstSense.meaning.length <= 120)

    fun isDue(p: AlltagProgress, today: Long): Boolean {
        if (p.lastDay < 0) return true
        if (p.mastered) return today - p.lastDay >= 30
        return today - p.lastDay >= INTERVALS[p.usedDays.coerceIn(0, INTERVALS.size - 1)]
    }

    /**
     * Next deck for a pack or situation: due, not mastered, unseen first; Swabian words only when the Stuttgart
     * situation is chosen or every 4th item, so the spoken core leads.
     */
    fun deck(
        candidates: List<AlltagExpression>,
        progress: (String) -> AlltagProgress,
        today: Long,
        size: Int = 8
    ): List<AlltagExpression> {
        val usable = candidates.filter(::drillable)
        val due = usable.filter { isDue(progress(it.id), today) }
        val seeded = due.sortedBy { (it.id + ":" + today).hashCode() }
        val ordered = seeded.sortedWith(
            compareBy<AlltagExpression> { progress(it.id).mastered }
                .thenBy { progress(it.id).lastDay >= 0 }
                .thenBy { if (it.kind == "redewendung" || it.kind == "wendung") 0 else 1 }
        )
        return ordered.take(size)
    }

    fun recordSeen(p: AlltagProgress, today: Long): AlltagProgress =
        if (p.lastDay == today) p else p.copy(seenDays = p.seenDays + 1, lastDay = today)

    fun recordUsed(p: AlltagProgress, today: Long): AlltagProgress =
        if (p.lastUsedDay == today) p.copy(lastDay = today)
        else p.copy(usedDays = p.usedDays + 1, lastUsedDay = today, lastDay = today)
}
