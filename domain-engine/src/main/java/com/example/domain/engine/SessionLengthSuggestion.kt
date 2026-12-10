package com.example.domain.engine

/**
 * Fatigue-aware session-length hint (10 Dec 2026, item 10, lane S; drafted independently of the
 * HeuteCover picker, which wires it later). The suggestion never changes the learner's choice:
 * it only returns a shorter option plus an honest reason to show next to it. Signals are explicit
 * fatigue (the learner said so) and completed practice today - never the clock: a late hour does
 * not mean tired.
 */
object SessionLengthSuggestion {

    data class Suggestion(
        /** The option to highlight (always one of the offered choices). */
        val minutes: Int,
        /** Learner-readable German reason; null when there is nothing to suggest. */
        val reasonDe: String?
    )

    /** Practice beyond this share of the daily goal counts as "a lot today". */
    private const val WELL_PRACTISED_FRACTION = 0.75f

    /**
     * @param choices the picker's options in minutes, ascending expected
     * @param minutesToday completed practice minutes today
     * @param goalMinutes the learner's daily goal (0 = no goal set)
     * @param selfReportedTired an explicit fatigue signal (e.g. check-in answer), never inferred
     * @param usualMinutes the option the learner would pick anyway (suggestion only ever shortens it)
     */
    fun suggest(
        choices: List<Int>,
        minutesToday: Int,
        goalMinutes: Int,
        selfReportedTired: Boolean,
        usualMinutes: Int
    ): Suggestion {
        if (choices.isEmpty()) return Suggestion(usualMinutes, null)
        val shortest = choices.min()
        val shorterThanUsual = choices.filter { it < usualMinutes }
        return when {
            selfReportedTired && shorterThanUsual.isNotEmpty() -> Suggestion(
                shortest,
                "Du hast angegeben, müde zu sein. Auch $shortest Minuten zählen - morgen geht es weiter."
            )
            goalMinutes > 0 && minutesToday >= goalMinutes && shorterThanUsual.isNotEmpty() -> Suggestion(
                shortest,
                "Tagesziel schon erreicht. Nur noch $shortest Minuten, oder gleich frei üben?"
            )
            goalMinutes > 0 && minutesToday >= goalMinutes * WELL_PRACTISED_FRACTION && shorterThanUsual.isNotEmpty() -> Suggestion(
                shorterThanUsual.max(),
                "Heute schon viel geübt ($minutesToday von $goalMinutes Minuten)."
            )
            else -> Suggestion(usualMinutes, null)
        }
    }
}
