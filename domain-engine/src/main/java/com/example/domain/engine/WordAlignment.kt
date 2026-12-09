package com.example.domain.engine

/**
 * Word-level feedback for Nachsprechen and Nacherzählen (8 Dec 2026). Pure, deterministic, no network, no model.
 *
 * [alignOrdered] diffs a target sentence against the recognised words in order (longest common subsequence, so
 * insertions and restarts are tolerated); [coverUnordered] checks a list of key words against everything the learner said
 * (a retelling has no fixed order). Matching is stem-aware like [RetellCoverage.sameStem]: an exact word is a [Status.HIT];
 * a word that only shares the stem ("Entscheidung" / "Entscheidungen") is [Status.FORM_DIFFERS]; no match is [Status.MISSED].
 * [Status.UNCLEAR] is only ever produced from evidence the caller supplies (recogniser word confidence below
 * [LOW_CONFIDENCE], or an acoustic estimate); the Android recogniser used here reports no word confidences, so the app
 * passes the model-estimated acoustic words there and says so.
 */
object WordAlignment {
    /** Below this recogniser confidence (0..1) a heard word counts as unclear. */
    const val LOW_CONFIDENCE = 0.5f
    private val WORD = Regex("[\\p{L}\\p{N}ÄÖÜäöüß]+")

    enum class Status { HIT, FORM_DIFFERS, UNCLEAR, MISSED }

    /** One target word: how it fared, and the recognised word it was matched with (null when missed). */
    data class Entry(val target: String, val status: Status, val heard: String?)

    data class Report(val entries: List<Entry>, val extraWords: List<String>) {
        val hit: List<String> get() = entries.filter { it.status == Status.HIT }.map { it.target }
        val formDiffers: List<Entry> get() = entries.filter { it.status == Status.FORM_DIFFERS }
        val unclear: List<String> get() = entries.filter { it.status == Status.UNCLEAR }.map { it.target }
        val missed: List<String> get() = entries.filter { it.status == Status.MISSED }.map { it.target }
        val percentHeard: Int get() = if (entries.isEmpty()) 0 else (entries.size - missed.size) * 100 / entries.size
    }

    /** Lower-cased words (letters and digits) of [text]; punctuation drops out. */
    fun words(text: String): List<String> = WORD.findAll(text).map { it.value.lowercase() }.toList()

    /** The same words with their original capitalisation (what the learner sees and what the journal stores). */
    fun displayWords(text: String): List<String> = WORD.findAll(text).map { it.value }.toList()

    private fun stemmed(a: String, b: String) = a != b && RetellCoverage.sameStem(a, b)

    private fun gain(a: String, b: String): Int = when {
        a == b -> 2
        stemmed(a, b) -> 1
        else -> 0
    }

    /**
     * [spokenConfidence] is parallel to the words of [spoken] (null entries = unknown); an empty list means the recogniser
     * gave none. [unclearTargets] are lower-case target words an acoustic estimate flagged; they only soften an exact HIT,
     * never a MISSED or FORM_DIFFERS.
     */
    fun alignOrdered(
        target: String,
        spoken: String,
        spokenConfidence: List<Float?> = emptyList(),
        unclearTargets: Set<String> = emptySet()
    ): Report {
        val shown = displayWords(target)
        val t = shown.map { it.lowercase() }
        val s = words(spoken)
        // Best score: exact = 2, stem-only = 1; ties resolve the same way every run.
        val dp = Array(t.size + 1) { IntArray(s.size + 1) }
        for (i in t.indices.reversed()) for (j in s.indices.reversed()) {
            val g = gain(t[i], s[j])
            dp[i][j] = maxOf(dp[i + 1][j], dp[i][j + 1], if (g > 0) dp[i + 1][j + 1] + g else 0)
        }
        val matchOf = arrayOfNulls<Int>(t.size)
        var i = 0
        var j = 0
        while (i < t.size && j < s.size) {
            val g = gain(t[i], s[j])
            when {
                g > 0 && dp[i][j] == dp[i + 1][j + 1] + g -> { matchOf[i] = j; i++; j++ }
                dp[i][j] == dp[i + 1][j] -> i++
                else -> j++
            }
        }
        val used = matchOf.filterNotNull().toSet()
        val entries = t.indices.map { k ->
            val m = matchOf[k]
            if (m == null) Entry(shown[k], Status.MISSED, null)
            else {
                val exactHit = t[k] == s[m]
                val lowConf = spokenConfidence.getOrNull(m)?.let { it < LOW_CONFIDENCE } == true
                val status = when {
                    !exactHit -> Status.FORM_DIFFERS
                    lowConf || t[k] in unclearTargets -> Status.UNCLEAR
                    else -> Status.HIT
                }
                Entry(shown[k], status, s[m])
            }
        }
        return Report(entries, s.indices.filter { it !in used }.map { s[it] })
    }

    /** Each key word against all [spoken] words, any order. Same statuses as [alignOrdered]. */
    fun coverUnordered(keys: List<String>, spoken: String, spokenConfidence: List<Float?> = emptyList()): Report {
        val s = words(spoken)
        val entries = keys.map { raw ->
            val k = raw.lowercase()
            val ex = s.indices.firstOrNull { s[it] == k }
            val idx = ex ?: s.indices.firstOrNull { stemmed(k, s[it]) }
            if (idx == null) Entry(raw, Status.MISSED, null)
            else {
                val low = spokenConfidence.getOrNull(idx)?.let { it < LOW_CONFIDENCE } == true
                Entry(raw, if (ex != null) (if (low) Status.UNCLEAR else Status.HIT) else Status.FORM_DIFFERS, s[idx])
            }
        }
        return Report(entries, emptyList())
    }

    private fun quoted(xs: List<String>) = xs.take(3).joinToString(", ") { "„$it“" }

    /**
     * ONE concrete next step in German for a shadowing attempt. Priority: nothing recognised, missed words, wrong
     * endings, unclear words, then (all fine) a stretch goal.
     */
    fun nextStepShadowing(r: Report): String = when {
        r.entries.isEmpty() -> "Wähle einen Satz und sprich ihn nach."
        r.missed.size == r.entries.size ->
            "Es wurde nichts erkannt: Sprich näher am Mikrofon und etwas langsamer, oder stell die Vorbild-Geschwindigkeit herunter."
        r.missed.isNotEmpty() ->
            "Hör den Satz noch einmal langsam und sprich zuerst nur ${quoted(r.missed)} dreimal einzeln, dann den ganzen Satz."
        r.formDiffers.isNotEmpty() -> {
            val e = r.formDiffers.first()
            "Achte auf die Endung: Erkannt wurde „${e.heard}“, im Satz steht „${e.target}“. Sprich das Wort dreimal mit der Endung nach."
        }
        r.unclear.isNotEmpty() -> "Sprich ${quoted(r.unclear)} noch einmal deutlicher und im gleichen Rhythmus wie die Vorbild-Stimme."
        else -> "Alles erkannt: Wiederhole den Satz in der nächsthöheren Vorbild-Geschwindigkeit."
    }

    /** ONE concrete next step in German for a retelling, from key-word coverage and the delivery length check. */
    fun nextStepRetell(r: Report, length: RetellDelivery.LengthCheck = RetellDelivery.LengthCheck.UNKNOWN): String = when {
        r.entries.isEmpty() -> "Hör den Ausschnitt noch einmal und erzähl vier bis sechs Sätze nach."
        r.missed.size == r.entries.size ->
            "Keines der Schlüsselwörter kam vor: Hör den Ausschnitt noch einmal und nenn danach zuerst ${quoted(r.missed)} in einem eigenen Satz."
        r.missed.isNotEmpty() -> "Erzähl den Ausschnitt noch einmal und bau ${quoted(r.missed)} in je einen Satz ein."
        r.formDiffers.isNotEmpty() -> {
            val e = r.formDiffers.first()
            "Erkannt wurde „${e.heard}“; im Original steht „${e.target}“. Bilde einen Satz mit genau dieser Form."
        }
        length == RetellDelivery.LengthCheck.BELOW -> "Alle Schlüsselwörter kamen vor: Erzähl noch einmal und verbinde sie zu vier bis sechs Sätzen."
        length == RetellDelivery.LengthCheck.ABOVE -> "Alle Schlüsselwörter kamen vor: Erzähl noch einmal und fass dich auf höchstens sechs Sätze."
        else -> "Alle Schlüsselwörter kamen vor: Erzähl noch einmal, ohne den Text zu lesen, und achte auf ein gleichmäßiges Tempo."
    }
}
