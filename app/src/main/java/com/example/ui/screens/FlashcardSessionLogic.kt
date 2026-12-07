package com.example.ui.screens

import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.FlashcardEngine

/**
 * The self-rating buttons shown after "Lösung zeigen" (7 Dec 2026, UX audit B5).
 *
 * Today's scheduler has three outcomes ([CardGrade]: KNEW, ALMOST, MISSED; the shared SRS/FSRS
 * write maps them through [FlashcardEngine.srsQuality] to 4, 2 and 1). No fourth outcome exists,
 * so no "Leicht" button is offered: it would have to schedule exactly like "Gut", which would be
 * a button that promises something the scheduler does not do. Adding a real fourth grade is a
 * scheduling change and a decision for the owner; this enum is the single place to extend then.
 * Scheduling math is untouched: the interval hints are computed with [FlashcardEngine.nextState].
 */
internal enum class SelfGrade(val labelDe: String, val grade: CardGrade, val tag: String) {
    AGAIN("Nochmal", CardGrade.MISSED, "flashcards_again"),
    HARD("Schwer", CardGrade.ALMOST, "flashcards_hard"),
    GOOD("Gut", CardGrade.KNEW, "flashcards_knew")
}

/** Pure rules of the Vokabelkarten session: interval hints, retention, elapsed time, plurals. */
internal object FlashcardSessionLogic {

    /** "heute noch einmal", "morgen", "in 4 Tagen" for a due date [days] days from today. */
    fun intervalLabelDe(days: Long): String = when {
        days <= 0L -> "heute noch einmal"
        days == 1L -> "morgen"
        else -> "in $days Tagen"
    }

    /** What the scheduler would do for [grade] on a card in state [old], as a German hint. */
    fun hintFor(grade: CardGrade, old: CardState?, today: Long): String {
        val next = FlashcardEngine.nextState(old, grade, today)
        return intervalLabelDe(next.dueDay - today)
    }

    /** Spoken name of a grade button: "Gut. Nächste Wiederholung: morgen". */
    fun gradeDescriptionDe(self: SelfGrade, hint: String): String = "${self.labelDe}. Nächste Wiederholung: $hint"

    /**
     * A first attempt counts as remembered when it was not a miss (typed right, one typo, or
     * rated Gut/Schwer), like the "Hard or better" definition of retention in spaced repetition.
     */
    fun isRetained(firstGrade: CardGrade): Boolean = firstGrade != CardGrade.MISSED

    /** Share of cards remembered on the first attempt, 0 when nothing was answered. */
    fun retentionPercent(firstGrades: Collection<CardGrade>): Int =
        if (firstGrades.isEmpty()) 0 else firstGrades.count { isRetained(it) } * 100 / firstGrades.size

    /** "45 Sek.", "4 Min.", "4 Min. 12 Sek." */
    fun formatElapsedDe(ms: Long): String {
        val total = (ms.coerceAtLeast(0L) / 1000).toInt()
        val m = total / 60
        val s = total % 60
        return when {
            m == 0 -> "$s Sek."
            s == 0 -> "$m Min."
            else -> "$m Min. $s Sek."
        }
    }

    /** Label under the card count: "Karte" or "Karten". */
    fun cardsLabelDe(count: Int): String = if (count == 1) "Karte" else "Karten"

    /** Headline of the finished session; plural-correct, and honest when nothing new was started. */
    fun headlineDe(queueWasEmpty: Boolean, newWords: Int): String = when {
        queueWasEmpty -> "Heute ist alles wiederholt"
        newWords == 1 -> "+1 neues Wort"
        newWords > 1 -> "+$newWords neue Wörter"
        else -> "Sitzung geschafft"
    }

    /** Leaving mid-session asks first only when there is progress to lose track of. */
    fun shouldConfirmQuit(answeredCards: Int): Boolean = answeredCards > 0

    /** Spoken summary line for the finished session. */
    fun summaryDescriptionDe(cards: Int, retention: Int, elapsedMs: Long): String =
        "$cards ${cardsLabelDe(cards)}, $retention Prozent behalten, ${formatElapsedDe(elapsedMs)}"
}
