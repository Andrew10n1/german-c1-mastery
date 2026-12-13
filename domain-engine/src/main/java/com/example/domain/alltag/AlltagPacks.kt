package com.example.domain.alltag

import org.json.JSONArray
import org.json.JSONObject

/**
 * Alltagsdeutsch (12 Dec 2026, owner direction: everyday spoken German is the core of the app).
 *
 * Scenario packs for Andrés's real life: work (Mercedes plant and office talk), football coaching, daily life in
 * Stuttgart incl. Swabian. Every expression, meaning and example sentence is Wiktionary editors' text (CC BY-SA 4.0),
 * built by scripts/build_alltag_packs.py; the app writes no learner content. Pack, situation and function are the
 * script's keyword sorting.
 */
data class AlltagExample(val text: String, val quotedFrom: String? = null)

data class AlltagSense(
    /** Wiktionary meaning: the plain way to say it. */
    val meaning: String,
    /** Frequent standard words with the same meaning (Wiktionary synonyms): the "basic version". */
    val plain: List<String>,
    val examples: List<AlltagExample>
)

data class AlltagExpression(
    val id: String,
    val expression: String,
    /** wort | wendung | redewendung | partikel | schwaebisch | fussballwort */
    val kind: String,
    val partOfSpeech: String,
    val register: String,
    val packs: List<String>,
    val situations: List<String>,
    val functions: List<String>,
    val sourceUrl: String,
    val senses: List<AlltagSense>
) {
    val firstSense: AlltagSense get() = senses.first()
    val firstExample: AlltagExample? get() = senses.firstNotNullOfOrNull { it.examples.firstOrNull() }
    /** Every plain synonym over all senses. */
    val plainWords: List<String> get() = senses.flatMap { it.plain }.distinct()
    val isSwabian: Boolean get() = kind == "schwaebisch" || "alltag_stuttgart" in situations
}

data class AlltagSituation(val id: String, val titleDe: String)
data class AlltagPack(val id: String, val titleDe: String, val situations: List<AlltagSituation>)
data class AlltagFunction(val id: String, val titleDe: String)

data class AlltagLibrary(
    val packs: List<AlltagPack>,
    val functions: List<AlltagFunction>,
    val expressions: List<AlltagExpression>
) {
    private val byId = expressions.associateBy { it.id }
    fun byId(id: String): AlltagExpression? = byId[id]
    fun inPack(packId: String): List<AlltagExpression> = expressions.filter { packId in it.packs }
    fun inSituation(situationId: String): List<AlltagExpression> = expressions.filter { situationId in it.situations }
    fun withFunction(functionId: String): List<AlltagExpression> = expressions.filter { functionId in it.functions }
    fun situationTitle(id: String): String? = packs.flatMap { it.situations }.firstOrNull { it.id == id }?.titleDe

    companion object {
        val EMPTY = AlltagLibrary(emptyList(), emptyList(), emptyList())
    }
}

object AlltagPackParser {
    const val ASSET = "c1_alltag_packs.json"

    fun parse(raw: String): AlltagLibrary {
        val root = JSONObject(raw)
        val packs = root.optJSONArray("packs").objects().map { p ->
            AlltagPack(
                p.getString("id"), p.getString("titleDe"),
                p.optJSONArray("situations").objects().map { AlltagSituation(it.getString("id"), it.getString("titleDe")) }
            )
        }
        val functions = root.optJSONArray("functions").objects().map { AlltagFunction(it.getString("id"), it.getString("titleDe")) }
        val expressions = root.optJSONArray("expressions").objects().mapNotNull { e ->
            val senses = e.optJSONArray("senses").objects().map { s ->
                AlltagSense(
                    meaning = s.optString("meaning"),
                    plain = s.optJSONArray("plain").strings(),
                    examples = s.optJSONArray("examples").objects().map {
                        AlltagExample(it.getString("text"), it.optString("quotedFrom").ifBlank { null })
                    }
                )
            }.filter { it.examples.isNotEmpty() }
            if (senses.isEmpty()) return@mapNotNull null
            AlltagExpression(
                id = e.getString("id"),
                expression = e.getString("expression"),
                kind = e.optString("kind", "wort"),
                partOfSpeech = e.optString("partOfSpeech"),
                register = e.optString("register"),
                packs = e.optJSONArray("packs").strings(),
                situations = e.optJSONArray("situations").strings(),
                functions = e.optJSONArray("functions").strings(),
                sourceUrl = e.optString("sourceUrl"),
                senses = senses
            )
        }
        return AlltagLibrary(packs, functions, expressions)
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).ifBlank { null } }
}

/**
 * Finds pack expressions in free text (the learner's sentence, a podcast transcript line). Inflection-tolerant:
 * words are compared by a crude stem, multiword expressions need their nouns plus most other content words.
 */
object AlltagMatcher {
    private val SLOT_WORDS = setOf(
        "sich", "etwas", "etw", "jemandem", "jemanden", "jemand", "jemandes", "jmdm", "jmdn", "einen", "einem", "einer",
        "eine", "ein", "der", "die", "das", "den", "dem", "des", "zu", "und", "sein", "haben", "werden", "seinen",
        "seine", "seiner", "seinem", "ihr", "ihre", "mit", "von", "vom", "zum", "zur", "im", "in", "an", "am", "auf",
        "aus", "bei", "für", "über", "um", "es", "nicht", "kein", "keine", "keinen", "wie", "als", "so"
    )
    /** Plain synonyms too general to point at one native phrase ("sehr" would suggest every intensifier). */
    private val GENERIC_PLAIN = setOf(
        "sehr", "haben", "sein", "werden", "nicht", "machen", "tun", "gehen", "kommen", "ganz", "viel", "gut", "so",
        "auch", "noch", "schon", "nur", "mal", "jetzt", "hier", "da", "dann", "immer", "arbeiten", "sagen", "geben",
        "lassen", "stehen", "liegen", "sitzen", "nehmen", "bringen", "halten", "ja", "nein", "doch", "aber", "und",
        "nichts", "etwas", "jemand", "jemanden", "jemandem", "einen", "einem", "meinen", "seinen", "eigenen", "anderen", "bestimmten"
    )
    private val ENDINGS = listOf("ern", "eln", "end", "en", "er", "es", "em", "st", "te", "et", "e", "n", "s", "t")

    fun tokens(text: String): List<String> =
        text.lowercase().replace('’', '\'').split(Regex("[^a-zäöüß']+")).map { it.trim('\'') }.filter { it.isNotEmpty() }

    fun stem(word: String): String {
        val w = word.lowercase().replace('’', '\'')
        for (end in ENDINGS) {
            if (w.length - end.length >= 4 && w.endsWith(end)) return w.dropLast(end.length)
        }
        return w
    }

    private fun stemMatches(a: String, b: String): Boolean {
        if (a == b) return true
        val short = if (a.length <= b.length) a else b
        val long = if (a.length <= b.length) b else a
        return short.length >= 4 && long.startsWith(short)
    }

    /** True when [expression] occurs in the token stems of a text. */
    fun occursIn(expression: String, textStems: List<String>): Boolean {
        val raw = expression.replace('’', '\'').split(Regex("[^A-Za-zÄÖÜäöüß']+")).filter { it.isNotEmpty() }
        val content = raw.filter { it.lowercase() !in SLOT_WORDS }
        if (content.isEmpty()) {
            // Particles and function words: exact token only.
            val t = expression.lowercase()
            return textStems.any { it == t }
        }
        if (raw.size == 1) {
            val s = stem(content[0])
            return textStems.any { stemMatches(it, s) }
        }
        val nouns = content.filter { it.first().isUpperCase() }
        val others = content - nouns.toSet()
        fun present(w: String) = stem(w).let { s -> textStems.any { stemMatches(it, s) } }
        if (!nouns.all(::present)) return false
        val needOthers = if (nouns.isEmpty()) others.size else (others.size + 1) / 2
        return others.count(::present) >= needOthers
    }

    fun stems(text: String): List<String> = tokens(text).map(::stem)

    /** Pack expressions that occur in [text]; multiword idioms first, then longer words. */
    fun findIn(text: String, candidates: List<AlltagExpression>): List<AlltagExpression> {
        val st = stems(text)
        return candidates.filter { it.kind != "partikel" && occursIn(it.expression, st) }
            .sortedByDescending { it.expression.length }
    }

    /**
     * Native alternatives for a learner's basic sentence: expressions whose Wiktionary plain synonym appears in it.
     * "Ich bin total müde" finds the entries that list "müde" as their standard synonym.
     */
    fun alternativesFor(sentence: String, candidates: List<AlltagExpression>, max: Int = 4): List<Pair<String, AlltagExpression>> {
        val st = stems(sentence)
        // Directional: the learner's (inflected) word may be longer than the dictionary form, never the other way,
        // so "Arbeit" does not pull in every gloss with "Arbeitsplatz".
        fun hits(word: String) = word.lowercase() !in GENERIC_PLAIN && word.lowercase() !in SLOT_WORDS &&
            stem(word).let { s -> s.length >= 3 && st.any { it == s || (s.length >= 4 && it.startsWith(s) && it.length - s.length <= 3) } }
        val byPlain = mutableListOf<Pair<String, AlltagExpression>>()
        val byMeaning = mutableListOf<Pair<String, AlltagExpression>>()
        for (e in candidates) {
            if (e.kind == "partikel" || occursIn(e.expression, st)) continue
            val plainHit = e.plainWords.firstOrNull(::hits)
            if (plainHit != null) { byPlain += plainHit to e; continue }
            // Second choice: a content word of the core gloss (the meaning up to its first comma or semicolon).
            val gloss = e.firstSense.meaning.split(',', ';').first()
            val meaningHit = gloss.split(Regex("[^A-Za-zÄÖÜäöüß]+")).filter { it.length >= 5 }.firstOrNull(::hits)
            if (meaningHit != null) byMeaning += meaningHit to e
        }
        val order = compareBy<Pair<String, AlltagExpression>> { if (it.second.kind == "redewendung") 0 else 1 }
            .thenBy { it.second.expression.length }
        return (byPlain.sortedWith(order) + byMeaning.sortedWith(order)).take(max)
    }
}
