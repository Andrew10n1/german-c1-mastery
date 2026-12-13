package com.example.domain.engine

/**
 * Two rule-based pronunciation aids for one German sentence (12 Dec 2026, speaking-feedback upgrade). Pure, no model call.
 *
 * [reductions]: where fast everyday speech reduces the written form (Verschleifungen: "haben wir" -> "ham wa", "gibt es" ->
 * "gibt's", "hast du" -> "haste", "nicht" -> "nich", in Stuttgart "net"). The list is a short rule list written for the app
 * (not a corpus), so the UI labels it modellgeschätzt and as everyday speech, not as the norm for careful reading.
 *
 * [stressMarks]: word stress for the few suffix patterns where the rule is reliable and learners often stress the wrong
 * syllable (-ieren, -tion, -ität, -ismus, -ist, -ei, -ent/-ant, -logie/-grafie/...). Everything else is left unmarked
 * rather than guessed. Rendered with the stressed syllable in capitals: "stuDIEren", "InformaTION".
 */
object SpokenForms {

    enum class Scope(val labelDe: String) { ALLTAG("Alltag"), SCHWAEBISCH("Stuttgart/Schwäbisch") }

    data class Reduction(val written: String, val spoken: String, val scope: Scope, val noteDe: String)

    private data class Rule(val pattern: Regex, val spoken: String, val scope: Scope, val noteDe: String)

    private fun r(words: String, spoken: String, note: String, scope: Scope = Scope.ALLTAG) =
        Rule(Regex("(?<![\\p{L}])" + words.replace(" ", "\\s+") + "(?![\\p{L}])", RegexOption.IGNORE_CASE), spoken, scope, note)

    // Order matters: longer phrases first so "wie geht es" wins over "geht es".
    private val RULES = listOf(
        r("nicht wahr", "gell", "Rückfrage am Satzende; in Stuttgart typisch „gell?“.", Scope.SCHWAEBISCH),
        r("ich weiß nicht", "weiß nich", "Pronomen fällt oft weg, -t von „nicht“ auch."),
        r("wie geht es", "wie geht's", "„es“ hängt sich an das Verb."),
        r("haben wir", "ham wa", "„haben“ schrumpft zu „ham“, „wir“ zu „wa“."),
        r("hast du", "haste", "„du“ verschmilzt mit dem Verb."),
        r("bist du", "biste", "„du“ verschmilzt mit dem Verb."),
        r("kannst du", "kannste", "„du“ verschmilzt mit dem Verb."),
        r("willst du", "willste", "„du“ verschmilzt mit dem Verb."),
        r("musst du", "musste", "„du“ verschmilzt mit dem Verb."),
        r("weißt du", "weißte", "„du“ verschmilzt mit dem Verb."),
        r("gibt es", "gibt's", "„es“ wird zu „'s“."),
        r("geht es", "geht's", "„es“ wird zu „'s“."),
        r("ist es", "isses", "„ist es“ wird zu einem Wort."),
        r("so eine", "so 'ne", "„so eine“ wird zu „so 'ne“."),
        r("so ein", "so'n", "„so ein“ wird zu „so'n“."),
        r("auf dem", "auf'm", "Artikel verschmilzt mit der Präposition."),
        r("auf den", "auf'n", "Artikel verschmilzt mit der Präposition."),
        r("mit dem", "mit'm", "Artikel verschmilzt mit der Präposition."),
        r("ich habe", "ich hab", "Das -e am Ende fällt weg."),
        r("haben", "ham", "„haben“ klingt im Alltag meist wie „ham“."),
        r("einen", "'nen", "Unbetonter Artikel: nur „'nen“."),
        r("eine", "'ne", "Unbetonter Artikel: nur „'ne“."),
        r("nichts", "nix", "Umgangssprachlich fast immer „nix“."),
        r("nicht", "nich", "Das -t fällt oft weg. In Stuttgart hörst du „net“."),
        r("jetzt", "jetz", "Das -t am Ende fällt oft weg."),
        r("einmal", "mal", "„einmal“ wird zu „mal“."),
        // Only the pronoun: not before a comparative, "zu" or a noun ("etwas besser", "etwas Zeit" stay).
        r("etwas(?!\\s+(?:besser|mehr|weniger|später|früher|länger|kürzer|schneller|langsamer|zu)\\b|\\s+(?-i:\\p{Lu}))", "was", "„etwas“ wird zu „was“."),
        r("herein", "rein", "„her-/hin-“ werden zu „r-“."),
        r("hinein", "rein", "„her-/hin-“ werden zu „r-“."),
        r("heraus", "raus", "„her-/hin-“ werden zu „r-“."),
        r("hinaus", "raus", "„her-/hin-“ werden zu „r-“."),
        r("herunter", "runter", "„her-“ wird zu „r-“."),
        r("herauf", "rauf", "„her-“ wird zu „r-“."),
    )

    /** At most [max] reductions that apply to [sentence], each written form once, in sentence order. */
    fun reductions(sentence: String, max: Int = 4): List<Reduction> {
        val taken = ArrayList<IntRange>()
        val found = ArrayList<Pair<Int, Reduction>>()
        for (rule in RULES) {
            for (m in rule.pattern.findAll(sentence)) {
                if (taken.any { it.first <= m.range.last && m.range.first <= it.last }) continue
                taken += m.range
                found += m.range.first to Reduction(m.value, rule.spoken, rule.scope, rule.noteDe)
            }
        }
        return found.sortedBy { it.first }.map { it.second }.distinctBy { it.written.lowercase() }.take(max)
    }

    /** The sentence as it tends to sound in fast everyday speech; null when no rule applies. */
    fun everydayVersion(sentence: String): String? {
        var out = sentence
        var changed = false
        val taken = ArrayList<IntRange>()
        val edits = ArrayList<Pair<IntRange, String>>()
        for (rule in RULES.filter { it.scope == Scope.ALLTAG }) {
            for (m in rule.pattern.findAll(sentence)) {
                if (taken.any { it.first <= m.range.last && m.range.first <= it.last }) continue
                taken += m.range
                val rep = if (m.value.first().isUpperCase()) rule.spoken.replaceFirstChar { it.uppercase() } else rule.spoken
                edits += m.range to rep
            }
        }
        for ((range, rep) in edits.sortedByDescending { it.first.first }) {
            out = out.replaceRange(range, rep)
            changed = true
        }
        return if (changed) out else null
    }

    // ---- word stress ----

    private val WORD = Regex("[\\p{L}]+")
    private val VOWELS = "aeiouäöüyAEIOUÄÖÜY"

    /** suffix -> offset into the suffix where the stressed syllable's vowel starts, and its length. */
    private data class StressRule(val suffix: String, val vowelAt: Int, val nucleusLen: Int, val nounOnly: Boolean, val minLen: Int)

    private val STRESS = listOf(
        StressRule("ierungen", 0, 2, false, 9), StressRule("ierung", 0, 2, false, 8),
        StressRule("ierten", 0, 2, false, 8), StressRule("ierte", 0, 2, false, 7), StressRule("ieren", 0, 2, false, 7),
        StressRule("ierst", 0, 2, false, 7), StressRule("iert", 0, 2, false, 6),
        StressRule("tionen", 1, 2, true, 7), StressRule("tion", 1, 2, true, 6),
        StressRule("itäten", 2, 1, true, 7), StressRule("ität", 2, 1, true, 6),
        StressRule("ismus", 0, 1, true, 7),
        StressRule("isten", 0, 1, true, 7), StressRule("istin", 0, 1, true, 7), StressRule("ist", 0, 1, true, 6),
        StressRule("ereien", 2, 2, true, 8), StressRule("erei", 2, 2, true, 7),
        StressRule("enten", 0, 1, true, 7), StressRule("ent", 0, 1, true, 6),
        StressRule("anten", 0, 1, true, 7), StressRule("ant", 0, 1, true, 6),
        StressRule("logie", 3, 2, true, 7), StressRule("grafie", 4, 2, true, 8), StressRule("graphie", 5, 2, true, 9),
        StressRule("nomie", 3, 2, true, 7), StressRule("sophie", 4, 2, true, 8), StressRule("pathie", 4, 2, true, 8),
    )

    /** Words that end like a rule but are stressed elsewhere (compounds and native words). */
    private val STRESS_EXCEPTIONS = setOf(
        "abend", "elend", "jugend", "tugend", "gegend", "spielzeit", "verband", "verstand", "zustand", "gegenstand",
        "bekannt", "verwandt", "gesandt", "mittwoch", "frist", "rest", "liste", "christ", "kiste", "meist", "geist",
        "mist", "durst", "verlangt",
    )

    data class StressMark(val word: String, val marked: String)

    /** Words of [sentence] whose stress the rules know, rendered with the stressed syllable in capitals. */
    fun stressMarks(sentence: String, max: Int = 5): List<StressMark> {
        val out = ArrayList<StressMark>()
        for (m in WORD.findAll(sentence)) {
            val w = m.value
            val lower = w.lowercase()
            if (lower in STRESS_EXCEPTIONS) continue
            val rule = STRESS.firstOrNull { lower.endsWith(it.suffix) && w.length >= it.minLen && (!it.nounOnly || w.first().isUpperCase()) } ?: continue
            val sufStart = w.length - rule.suffix.length
            val vowelStart = sufStart + rule.vowelAt
            if (vowelStart >= w.length || w[vowelStart] !in VOWELS) continue
            // Onset: the consonant(s) right before the nucleus belong to the stressed syllable (max. "sch", "ch", "ph", "th").
            var onset = vowelStart
            val before = w.substring(0, vowelStart).lowercase()
            onset -= when {
                before.endsWith("sch") -> 3
                before.endsWith("ch") || before.endsWith("ph") || before.endsWith("th") || before.endsWith("qu") -> 2
                before.isNotEmpty() && before.last() !in VOWELS -> 1
                else -> 0
            }
            var end = vowelStart + rule.nucleusLen
            // Coda: one consonant stays with the stressed syllable when two follow (Tou-RIS-mus) or the word ends.
            val rest = w.substring(end)
            end += when {
                rest.isEmpty() -> 0
                rest.all { it !in VOWELS } -> rest.length
                rest.length >= 2 && rest[0] !in VOWELS && rest[1] !in VOWELS -> 1
                else -> 0
            }
            onset = onset.coerceAtLeast(0)
            val marked = w.substring(0, onset) + w.substring(onset, end).uppercase() + w.substring(end)
            if (out.none { it.word.equals(w, ignoreCase = true) }) out += StressMark(w, marked)
            if (out.size == max) break
        }
        return out
    }
}
