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
    val slice: String? = null,
    /** Vulgar ("derb") card: shown only in the Nur-Umgangssprache slice, never in the default session. */
    val derb: Boolean = false,
    /** Practical spoken/work/sport card (see [PracticalVocabulary]); only orders NEW cards. False = old ordering. */
    val practical: Boolean = false
)

/**
 * Review outcomes, best first. EASY ("Leicht", added 8 Dec 2026) is only ever chosen by the learner's
 * self-rating; typed answers grade as KNEW, ALMOST or MISSED.
 */
enum class CardGrade { EASY, KNEW, ALMOST, MISSED }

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

    /** True when the register marks the card as vulgar ("derb"). */
    fun isDerb(register: String): Boolean = register.contains("derb", ignoreCase = true)

    fun buildCard(card: C1VocabCard): Flashcard {
        val cloze = makeCloze(card.expression, card.exampleDe)
        return Flashcard(
            id = card.id,
            slice = if (listOf(card.grammarTag, card.register).any { it.contains("umgangssprach", ignoreCase = true) }) SLICE_COLLOQUIAL else null,
            expression = card.expression.trim(),
            meaningEn = card.meaningEn.trim(),
            exampleDe = card.exampleDe.trim(),
            clozeSentence = cloze?.first,
            clozeAnswer = cloze?.second,
            derb = isDerb(card.register),
            practical = PracticalVocabulary.isPractical(card.register)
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
        // Particles and fillers under 4 letters ("ja", "mal", "eben") occur inside longer words, so
        // a substring blank would cut a word in half. They are meaning-cue cards: no cloze.
        if (phrase.length < 4) return null
        // The phrase must start at a word start ("der Teilnehmer" must not match inside "Jeder Teilnehmer").
        var idx = sentence.indexOf(phrase, ignoreCase = true)
        while (idx > 0 && sentence[idx - 1].isLetter()) idx = sentence.indexOf(phrase, idx + 1, ignoreCase = true)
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
            // Leicht skips one Leitner box ahead of Gut.
            CardGrade.EASY -> {
                val nb = (box + 2).coerceAtMost(intervals.lastIndex)
                CardState(nb, today + intervals[nb])
            }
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
    fun buildSession(deck: List<Flashcard>, states: Map<String, CardState>, today: Long, size: Int = 12, maxNew: Int = 6, rankOf: ((Flashcard) -> Int)? = null,
        sharedDueAt: Map<String, Long> = emptyMap(), now: Long = today * 86_400_000L): List<Flashcard> {
        val due = deck.mapNotNull { card -> dueAt(card.id, states, sharedDueAt)?.takeIf { it <= now }?.let { card to it } }
            .sortedBy { it.second }.map { it.first }
        val picked = due.take(size)
        val room = (size - picked.size).coerceAtLeast(0)
        val fresh = deck.filter { it.id !in states && it.id !in sharedDueAt }
        val newCards = if (fresh.isEmpty()) emptyList() else {
            val start = ((today % fresh.size) + fresh.size).toInt() % fresh.size
            // Frequency recipe: when ranks are known, the most frequent expressions come first.
            // Practical cards (speech, work, sport) go first, frequency order kept inside each group; no practical card = old order.
            val rotated = if (rankOf != null) fresh.sortedWith(compareBy<Flashcard>({ !it.practical }, { rankOf(it) })) else fresh.drop(start) + fresh.take(start)
            // The learner's own saved words are introduced before the built-in deck.
            (rotated.filter { it.mine } + rotated.filter { !it.mine }).take(minOf(maxNew, room))
        }
        return picked + newCards
    }

    private fun dueAt(id: String, states: Map<String, CardState>, sharedDueAt: Map<String, Long>): Long? =
        sharedDueAt[id] ?: states[id]?.let { it.dueDay * 86_400_000L }

    fun dueCount(deck: List<Flashcard>, states: Map<String, CardState>, today: Long,
        sharedDueAt: Map<String, Long> = emptyMap(), now: Long = today * 86_400_000L): Int =
        deck.count { dueAt(it.id, states, sharedDueAt)?.let { due -> due <= now } == true }

    /**
     * Engine SRS bridge (Lane P audit, 3 Dec 2026, Instinct): flashcard grades also feed the
     * shared srs_card_state / mastery path, so Fortschritt, the Heute due badge and the
     * SRS-Prognose see flashcard work. The shared scale is 1..4 (Nochmal, Schwer, Gut, Leicht):
     * Leicht maps to 4, Gut and typed exact recall to 3, one typo to 2, a miss to 1. Before 8 Dec 2026
     * Gut/exact recall wrote 4; a 3 is the more conservative, honest value for it.
     */
    fun srsQuality(grade: CardGrade): Int = when (grade) {
        CardGrade.EASY -> 4
        CardGrade.KNEW -> 3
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
