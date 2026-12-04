package com.example.ui.screens

/**
 * Low-time honesty (4 Dec 2026, Instinct; owner-approved, SHSVL low-time
 * evidence): at 10 min/day or less the app says honestly that this MAINTAINS
 * German, while 20 min/day moves toward C1, with a one-tap switch to 20.
 * Calm du-form, no pressure, no error wording. Pure helpers, unit-tested.
 */
object LowTimeGuidance {
    /** Daily goal at or below which the honest "maintains" wording appears. */
    const val LOW_TIME_MAX_MINUTES = 10

    /** The one-tap target that moves toward C1. */
    const val C1_GOAL_MINUTES = 20

    /** Honest copy for low daily goals, null when the goal is above the low-time band. */
    fun honestyTextDe(goalMinutes: Int): String? =
        if (goalMinutes <= LOW_TIME_MAX_MINUTES) {
            "Mit $goalMinutes Minuten am Tag hältst du dein Deutsch frisch. " +
                "Richtung C1 kommst du mit etwa $C1_GOAL_MINUTES Minuten am Tag voran."
        } else {
            null
        }

    /** Label for the one-tap switch to the C1-track goal. */
    const val SWITCH_LABEL_DE = "Auf 20 Minuten umstellen"
}
