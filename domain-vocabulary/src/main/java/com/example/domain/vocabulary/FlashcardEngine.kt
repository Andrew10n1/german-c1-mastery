package com.example.domain.vocabulary

import com.example.domain.model.C1VocabCard

/**
 * Lingvist-style vocabulary and expression cards (Lane M, 3 Dec 2026, Instinct).
 * Pure Kotlin: card building (cloze from the real example sentence), answer
 * checking and Leitner scheduling. No invented German: every sentence is the
 * card's own exampleDe.
 */
data class Flashcard(
    val id: String,
    val expression: String,
    val meaningEn: String,
    val exampleDe: String,
    /** Sentence with the target replaced by blanks, or null when the target does not occur in it. */
    val clozeSentence: String?,
    /** The exact text the learner has to type for the cloze (inflected form as in the sentence). */
    val clozeAnswer: String?,
    /** True for words the learner saved from a reader, video or audio (they come first). */
    val mine: Boolean = false,
    /** Optional training slice, e.g. "Umgangssprache". */
    val slice: String? = null
)

enum class CardGrade { KNEW, ALMOST, MISSED }

data class CardState(val box: Int, val dueDay: Long)

object FlashcardEngine {
    /** Review gaps in days per Leitner box. */
    val intervals: List<Int> = listOf(0, 1, 2, 4, 8, 16, 32)

    private val fillers = setOf("etwas", "jdn.", "jdm.", "jmdn.", "jmdm.", "jemanden", "jemandem", "jemand", "sich", "jmd.", "(akk)", "(dat)")

    fun buildDeck(cards: List<C1VocabCard>): List<Flashcard> =
        cards.asSequence()
            .filter { it.expression.isNotBlank() && it.exampleDe.isNotBlank() && !it.expression.contains("…") && !it.expression.contains("...") && !it.id.startsWith("uvoc_") }
            .distinctBy { it.expression.trim().lowercase() }
            .map { buildCard(it) }
            .toList()

    /**
     * Umgangssprache slice from the Register-Leiter: the colloquial rung is the card, the concept
     * (English) is the hint, the authored usage note is the German context shown afterwards.
     */
    fun fromRegisterEntry(id: String, concept: String, colloquial: String, note: String): Flashcard =
        Flashcard("reg_$id", colloquial.trim(), "$concept (umgangssprachlich)", note.trim(), null, null, slice = SLICE_COLLOQUIAL)

    const val SLICE_COLLOQUIAL = "Umgangssprache"

    /** The learner's own words first; a library card with the same expression is dropped. */
    fun mergeDecks(mine: List<Flashcard>, library: List<Flashcard>): List<Flashcard> {
        val seen = mine.map { it.expression.lowercase().trim() }.toSet()
        return mine + library.filter { it.expression.lowercase().trim() !in seen }
    }

    fun buildCard(card: C1VocabCard): Flashcard {
        val cloze = makeCloze(card.expression, card.exampleDe)
        return Flashcard(
            id = card.id,
            slice = if (listOf(card.grammarTag, card.register).any { it.contains("umgangssprach", ignoreCase = true) }) SLICE_COLLOQUIAL else null,
            expression = card.expression.trim(),
            meaningEn = card.meaningEn.trim(),
            exampleDe = card.exampleDe.trim(),
            clozeSentence = cloze?.first,
            clozeAnswer = cloze?.second
        )
    }

    /**
     * A learner-saved word becomes a card: the sentence it was tapped in is the cloze context,
     * the saved translation is the hint. Null when there is no sentence to build on.
     */
    fun fromSavedWord(id: String, word: String, translation: String, contextSentence: String, exampleDe: String): Flashcard? {
        val sentence = contextSentence.trim().ifBlank { exampleDe.trim() }
        if (word.isBlank() || sentence.isBlank()) return null
        val cloze = makeCloze(word, sentence)
        return Flashcard(id, word.trim(), translation.trim(), sentence, cloze?.first, cloze?.second, mine = true)
    }

    /** Returns (sentence with blank, answer) or null. */
    fun makeCloze(expression: String, sentence: String): Pair<String, String>? {
        val words = expression.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val core = words.dropWhile { it.lowercase() in fillers }.filter { it.lowercase() !in fillers }
        if (core.isEmpty()) return null
        val phrase = core.joinToString(" ")
        val idx = sentence.indexOf(phrase, ignoreCase = true)
        if (idx >= 0) {
            val answer = sentence.substring(idx, idx + phrase.length)
            return sentence.replaceRange(idx, idx + phrase.length, blankFor(answer)) to answer
        }
        // Key-word fallback: separable verbs and inflection break the exact phrase,
        // so blank the longest expression word that still shows up in the sentence.
        val candidates = core.map { it.trim('(', ')', ',', '.', ';') }.filter { it.length >= 4 }.sortedByDescending { it.length }
        for (w in candidates) {
            val stem = (if (w.length >= 6) w.dropLast(2) else w).lowercase()
            val m = Regex("[\\p{L}]+").findAll(sentence).firstOrNull { it.value.lowercase().startsWith(stem) }
            if (m != null) return sentence.replaceRange(m.range, blankFor(m.value)) to m.value
        }
        return null
    }

    private fun blankFor(answer: String): String = "_".repeat(answer.length.coerceIn(4, 18))

    private fun fold(s: String): String = s.trim().lowercase()
        .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
        .replace(Regex("[^\\p{L}\\p{N} ]"), "")
        .replace(Regex("\\s+"), " ")

    /** KNEW on exact or umlaut-folded match, ALMOST within one typo (length 6+), else MISSED. */
    fun checkAnswer(typed: String, answer: String): CardGrade {
        val a = fold(typed)
        val b = fold(answer)
        if (a.isEmpty()) return CardGrade.MISSED
        if (a == b) return CardGrade.KNEW
        if (b.length >= 6 && editDistance(a, b) <= 1) return CardGrade.ALMOST
        return CardGrade.MISSED
    }

    private fun editDistance(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return dp[b.length]
    }

    fun nextState(old: CardState?, grade: CardGrade, today: Long): CardState {
        val box = old?.box ?: 0
        return when (grade) {
            CardGrade.KNEW -> {
                val nb = (box + 1).coerceAtMost(intervals.lastIndex)
                CardState(nb, today + intervals[nb])
            }
            CardGrade.ALMOST -> CardState(box, today + 1)
            CardGrade.MISSED -> CardState(0, today)
        }
    }

    /**
     * Session queue: due cards first (most overdue first), then new cards in a
     * day-rotated order so each day starts at a different place of the deck.
     */
    fun buildSession(deck: List<Flashcard>, states: Map<String, CardState>, today: Long, size: Int = 12, maxNew: Int = 6, rankOf: ((Flashcard) -> Int)? = null): List<Flashcard> {
        val due = deck.filter { states[it.id]?.let { s -> s.dueDay <= today } == true }
            .sortedBy { states.getValue(it.id).dueDay }
        val picked = due.take(size)
        val room = (size - picked.size).coerceAtLeast(0)
        val fresh = deck.filter { it.id !in states }
        val newCards = if (fresh.isEmpty()) emptyList() else {
            val start = ((today % fresh.size) + fresh.size).toInt() % fresh.size
            // Frequency recipe: when ranks are known, the most frequent expressions come first.
            val rotated = if (rankOf != null) fresh.sortedBy { rankOf(it) } else fresh.drop(start) + fresh.take(start)
            // The learner's own saved words are introduced before the built-in deck.
            (rotated.filter { it.mine } + rotated.filter { !it.mine }).take(minOf(maxNew, room))
        }
        return picked + newCards
    }

    /** Config parameter: guaranteed minimum share of a session reviewed as production (meaning cue, learner types the German). */
    const val DEFAULT_PRODUCTION_SHARE = 0.4f

    /**
     * Ids of the session cards to review in the production direction (cue in the learner's
     * language, learner produces the German word). Cards without a cloze are production by
     * nature. If they do not reach ceil(share * size), cloze cards are switched to production,
     * rotated by day so the same cards are not always picked. Pure and deterministic.
     */
    fun productionIds(session: List<Flashcard>, today: Long, share: Float = DEFAULT_PRODUCTION_SHARE): Set<String> {
        if (session.isEmpty()) return emptySet()
        val s = if (share.isNaN()) DEFAULT_PRODUCTION_SHARE else share.coerceIn(0f, 1f)
        val natural = session.filter { it.clozeAnswer == null }
        val need = if (s <= 0f) 0 else kotlin.math.ceil((s * session.size).toDouble()).toInt().coerceIn(1, session.size)
        val missing = (need - natural.size).coerceAtLeast(0)
        val cloze = session.filter { it.clozeAnswer != null }
        if (missing == 0 || cloze.isEmpty()) return natural.map { it.id }.toSet()
        val start = ((today % cloze.size) + cloze.size).toInt() % cloze.size
        val rotated = cloze.drop(start) + cloze.take(start)
        return (natural + rotated.take(missing)).map { it.id }.toSet()
    }

    /** Meetings a polysemous word needs before the example rotation has shown every variant at least once. */
    const val TARGET_MEETINGS = 8

    /**
     * Example sentence for the n-th meeting (0-based) of a word. The card's own exampleDe is
     * variant 0; extra self-authored or free-licence variants follow. Rotates through all
     * variants in order, so consecutive meetings never repeat while another variant exists.
     * Blank extras are dropped and an extra equal to the base is not shown twice.
     */
    fun exampleForMeeting(baseExample: String, extras: List<String>, meeting: Int): String {
        val variants = (listOf(baseExample) + extras)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (variants.isEmpty()) return baseExample
        val m = if (meeting < 0) 0 else meeting
        return variants[m % variants.size]
    }

    /** Extra variants still needed so a word can be met [TARGET_MEETINGS] times without repeating. */
    fun missingExampleVariants(baseExample: String, extras: List<String>): Int {
        val have = (listOf(baseExample) + extras).map { it.trim() }.filter { it.isNotEmpty() }.distinct().size
        return (TARGET_MEETINGS - have).coerceAtLeast(0)
    }

    /** Ids of bank collocations start with this prefix (c1_collocations_bank.json). */
    const val COLLOCATION_ID_PREFIX = "col_"

    /** The collocation cards of a deck, in deck order. Does not touch Flashcard.slice (the screen reads slice as "colloquial"). */
    fun collocationDeck(deck: List<Flashcard>): List<Flashcard> =
        deck.filter { it.id.startsWith(COLLOCATION_ID_PREFIX) }

    /** A session of due and new collocation cards only. */
    fun collocationSession(deck: List<Flashcard>, states: Map<String, CardState>, today: Long, size: Int = 12, maxNew: Int = 6): List<Flashcard> =
        buildSession(collocationDeck(deck), states, today, size, maxNew)

    /** (known, total) collocations; known means Leitner box 2 or higher. */
    fun collocationProgress(deck: List<Flashcard>, states: Map<String, CardState>): Pair<Int, Int> {
        val cols = collocationDeck(deck)
        return cols.count { (states[it.id]?.box ?: 0) >= 2 } to cols.size
    }

    fun dueCount(deck: List<Flashcard>, states: Map<String, CardState>, today: Long): Int =
        deck.count { states[it.id]?.let { s -> s.dueDay <= today } == true }

    /**
     * Engine SRS bridge (Lane P audit, 3 Dec 2026, Instinct): flashcard grades also feed the
     * shared srs_card_state / mastery path, so Fortschritt, the Heute due badge and the
     * SRS-Prognose see flashcard work. Typed exact recall maps to 4, one typo to 2, a miss to 1.
     */
    fun srsQuality(grade: CardGrade): Int = when (grade) {
        CardGrade.KNEW -> 4
        CardGrade.ALMOST -> 2
        CardGrade.MISSED -> 1
    }

    /**
     * The C1VocabCard a flashcard grade is recorded against. Library cards keep their original
     * card (and pillar) so the shared SRS state per card id stays one schedule across surfaces.
     * Saved words keep their "saved-word:" id, which the engine attributes to the neutral
     * personal-vocabulary bucket; register-ladder and other authored cards fall back to
     * NOMEN_VERB, the closest vocabulary pillar.
     */
    fun srsCardFor(f: Flashcard, libraryById: Map<String, C1VocabCard>): C1VocabCard =
        libraryById[f.id] ?: C1VocabCard(
            id = f.id,
            pillar = com.example.domain.model.C1Pillar.NOMEN_VERB,
            expression = f.expression,
            grammarTag = if (f.mine) "Eigenes Wort" else "Vokabelkarte",
            register = if (f.slice == SLICE_COLLOQUIAL) "umgangssprachlich" else "",
            meaningEn = f.meaningEn,
            exampleDe = f.exampleDe,
            trapWarning = "",
            visualHint = "",
            diagramType = com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK
        )
}
