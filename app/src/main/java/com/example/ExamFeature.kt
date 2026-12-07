package com.example

/**
 * Single reversible switch for every exam / mock-test entry point (7 Dec 2026, Instinct;
 * owner order 06:42: "Remove it (the exams) from the app for now"). When false the Studio
 * "Prüfung" tile and the Fortschritt "Prüfungstraining" tool are not shown, so no route
 * under ROUTE_EXAM* can be reached from the UI. Code, routes and content stay in the
 * build; flip [enabled] to true (or set it in a test) to bring the entry points back.
 */
object ExamFeature {
    @Volatile
    var enabled: Boolean = false
}
