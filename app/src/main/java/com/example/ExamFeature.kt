package com.example

/**
 * Single reversible switch for every exam / mock-test entry point (7 Dec 2026, Instinct;
 * owner order 06:42: "Remove it (the exams) from the app for now"). When false the Studio
 * "Prüfung" tile and the Fortschritt "Prüfungstraining" tool are not shown, so no route
 * under ROUTE_EXAM* can be reached from the UI. Code, routes and content stay in the
 * build.
 *
 * Since 12 Dec 2026 this is a thin alias for [FeatureFlags] / [Feature.EXAMS] (default off), so
 * the exams can also be switched on on the device in the hidden "Versteckte Funktionen" section.
 * Setting [enabled] (tests) changes the switch in memory only.
 */
object ExamFeature {
    var enabled: Boolean
        get() = FeatureFlags.isEnabled(Feature.EXAMS)
        set(value) = FeatureFlags.override(Feature.EXAMS, value)
}
