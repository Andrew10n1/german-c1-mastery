package com.example.ui.screens

import com.example.domain.vocabulary.CardGrade
import com.example.domain.vocabulary.CardState
import com.example.domain.vocabulary.FlashcardEngine

/**
 * The self-rating buttons shown after "Lösung zeigen" (7 Dec 2026, UX audit B5).
 *
 * Four outcomes, matching the shared 1..4 scale ([FlashcardEngine.srsQuality]): Nochmal (MISSED, 1),
 * Schwer (ALMOST, 2), Gut (KNEW, 3) and Leicht (EASY, 4). Leicht is real: it skips one Leitner box
 * further than Gut ([FlashcardEngine.nextState]), so its interval hint is longer. The interval hints
 * are computed with the same function, so a button never promises more than the scheduler does.
 */
internal enum class SelfGrade(val labelDe: String, val grade: CardGrade, val tag: String) {
    AGAIN("Nochmal", CardGrade.MISSED, "flashcards_again"),
    HARD("Schwer", CardGrade.ALMOST, "flashcards_hard"),
    GOOD("Gut", CardGrade.KNEW, "flashcards_knew"),
    EASY("Leicht", CardGrade.EASY, "flashcards_easy")
}

/** Pure rules of the Vokabelkarten session: interval hints, retention, elapsed time, plurals. */
internal object FlashcardSessionLogic {

    /** "heute noch einmal", "morgen", "in 4 Tagen" for a due date [days] days from today. */
    fun intervalLabelDe(days: Long): String = when {
        days <= 0L -> "heute noch einmal"
        days == 1L -> "morgen"
        else -> "in $days Tagen"
    }

    fun confirmedDueLabelDe(dueAt: Long, now: Long, timezone: java.util.TimeZone): String {
        val dueDay = com.example.domain.engine.ProgressSeries.epochDay(dueAt, timezone)
        val currentDay = com.example.domain.engine.ProgressSeries.epochDay(now, timezone)
        return intervalLabelDe(dueDay - currentDay)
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

    fun resultHeadlineDe(grade: CardGrade, selfRated: Boolean, repeatInRound: Boolean): String = when (grade) {
        CardGrade.EASY -> "Leicht gemerkt"
        CardGrade.KNEW -> if (selfRated) "Gut gemerkt" else "Richtig"
        CardGrade.ALMOST -> if (selfRated) "Schwer gemerkt" else "Fast, achte auf die Schreibung"
        CardGrade.MISSED -> if (repeatInRound) "Kommt in dieser Runde nochmal" else "Noch nicht gemerkt"
    }

    /** Headline of the finished session; plural-correct, and honest when nothing new was started. */
    fun headlineDe(queueWasEmpty: Boolean, newWords: Int): String = when {
        queueWasEmpty -> "Keine Karten für diese Runde"
        newWords == 1 -> "1 neue Karte bearbeitet"
        newWords > 1 -> "$newWords neue Karten bearbeitet"
        else -> "Sitzung geschafft"
    }

    /** Leaving mid-session asks first only when there is progress to lose track of. */
    fun shouldConfirmQuit(answeredCards: Int): Boolean = answeredCards > 0

    /** Spoken summary line for the finished session. */
    fun summaryDescriptionDe(cards: Int, retention: Int, elapsedMs: Long): String =
        "$cards ${cardsLabelDe(cards)}, $retention Prozent im ersten Versuch ohne Nochmal, ${formatElapsedDe(elapsedMs)}"
}
