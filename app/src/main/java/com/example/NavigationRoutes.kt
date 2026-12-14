package com.example

import com.example.ui.icons.AppIcon
import com.example.ui.icons.VibeIconSet
import com.example.ui.icons.glyphs.EqGlyphs
import com.example.ui.theme.DockDestinationSpec

const val ROUTE_HUB = "hub"

/** Deep link from the learning reminder (item 11): open the due reviews directly. */
const val EXTRA_OPEN_DESTINATION = "open_destination"
const val DEST_REVIEWS = "uben"
object NavRoutes {
    const val ACTION_OPEN_REVIEWS = "com.example.OPEN_REVIEWS"
}
const val ROUTE_PROFILE = "profile"
const val ROUTE_EXPLORE = "explore"
const val ROUTE_LESESAAL = "lesesaal"
const val ROUTE_LESEN_UEBUNG = "lesen_uebung"
// Four-destination shell (30 Nov 2026 redesign): the personal library is a
// top-level destination, and the old Üben hub (curriculum modules + embedded
// quiz) moved to a workshop sub-screen under Studio.
const val ROUTE_BIBLIOTHEK = "bibliothek"
/** Four-room practice surface; ROUTE_UBEN below stays the curriculum workshop. */
const val ROUTE_STUDIO = "studio"
// GAP-2 option C (29 Nov 2026, owner decision): dedicated Hören + Schreiben
// routes — the hub tiles promise "Szenen und Podcasts" / "Entwurf und
// Korrektur" and now open their own route instead of the generic session.
const val ROUTE_LISTENING = "listening"
const val ROUTE_WRITING = "writing"
/** Lane M (3 Dec 2026, Instinct): Lingvist-style vocabulary cards, opened from Studio. */
const val ROUTE_FLASHCARDS = "flashcards"
// §47.1: definitive destinations Üben and Coach; old screens remain as sub-screens.
const val ROUTE_UBEN = "uben"
const val ROUTE_COACH = "coach"
const val ROUTE_SPEAK = "speak"          // sub-screen: spontaneous speaking practice
const val ROUTE_EXAM = "exam"
const val ROUTE_FORTSCHRITT = "fortschritt" // sub-screen: progress detail
const val ROUTE_AI_TRAINING = "ai_training" // sub-screen: AI drills + Socratic coach
const val ROUTE_PERSONALISATION = "personalisation" // sub-screen: Dein Deutsch (field dial, mix, reveal)
const val ROUTE_PLACEMENT = "placement"   // sub-screen: pre-course placement quiz
const val ROUTE_CHECKIN = "checkin"   // sub-screen: 4-week Check-in (short re-placement)
const val ROUTE_ROADMAP = "roadmap"
const val ROUTE_STORY = "story/{scenarioId}"
const val ROUTE_SOURCE_STORY = "story/source/{resourceId}"
const val ROUTE_SESSION = "session?startIndex={startIndex}"
const val ROUTE_DEBRIEF = "debrief"
const val ROUTE_LEGAL = "legal/{document}"

// Lane H feature screens (2 Dec 2026, Instinct). Reachable from Fortschritt > Werkzeuge.
const val ROUTE_FEHLER_JOURNAL = "fehler_journal"
const val ROUTE_AUSSPRACHE = "aussprache"
// Schwachstellen (8 Dec 2026): weak-spot review queue from the Fehler-Journal; opened from Fortschritt > Werkzeuge.
const val ROUTE_SCHWACHSTELLEN = "schwachstellen"
const val ROUTE_WORT_SICHTUNGEN = "wort_sichtungen"
const val ROUTE_DIKTAT = "diktat"
const val ROUTE_REGISTER_LEITER = "register_leiter"
const val ROUTE_SRS_PROGNOSE = "srs_prognose"
const val ROUTE_WOCHEN_BRIEF = "wochen_brief"
// Grammatik fällig (8 Dec 2026): pattern-level spaced repetition, one tile in Fortschritt > Werkzeuge.
const val ROUTE_GRAMMATIK_FAELLIG = "grammatik_faellig"
// Fehlermuster + Grammatik-Bibliothek (12 Dec 2026, owner wave 4): mistake patterns over weeks, short grammar topics.
const val ROUTE_FEHLERMUSTER = "fehlermuster"
const val ROUTE_GRAMMATIK_BIBLIOTHEK = "grammatik_bibliothek"
/** Library with an optional topic to open first: grammatik_bibliothek?topic=verbstellung. */
const val ROUTE_GRAMMATIK_BIBLIOTHEK_TOPIC = "grammatik_bibliothek?topic={topic}"
internal fun grammatikBibliothekRoute(topicId: String?): String =
    if (topicId.isNullOrBlank()) ROUTE_GRAMMATIK_BIBLIOTHEK else "grammatik_bibliothek?topic=${java.net.URLEncoder.encode(topicId, "UTF-8")}"
const val ROUTE_REVIEW_QUEUE = "inhalte_pruefen"
const val ROUTE_LEECHES = "problemwoerter"
// Prüfungstraining (4 Dec 2026, Instinct): Lesen and Hören exam-format tasks, from Fortschritt > Werkzeuge.
const val ROUTE_EXAM_TRAINING = "exam_training"
// Modelltest (4 Dec 2026, Instinct): fixed Goethe-C1-format mock exams, opened from Prüfungstraining.
const val ROUTE_EXAM_MOCK = "exam_mock"
const val ROUTE_EXAM_MOCK_GOETHE = "exam_mock_goethe"
const val ROUTE_SCHREIBEN_AUFGABEN = "schreiben_aufgaben"
const val ROUTE_HOEREN_UEBUNG = "hoeren_uebung"
// Hörbuch (7 Dec 2026): real LibriVox voices with the real Project Gutenberg text; opened from Studio.
const val ROUTE_HOERBUCH = "hoerbuch"
// Schnell-Hören (13 Dec 2026): fast stretches of real talk podcasts, machine-transcribed; behind Feature.SCHNELL_HOEREN.
const val ROUTE_SCHNELL_HOEREN = "schnell_hoeren"
const val ROUTE_LESETEXTE = "lesetexte"
// Meine Quellen (8 Dec 2026): the learner's own pasted text or link, read with the Originaltexte tools; opened from Studio.
const val ROUTE_MEINE_QUELLEN = "meine_quellen"
// Podcasts (8 Dec 2026): curated, licence-verified German podcasts (stream/link); opened from Studio.
const val ROUTE_PODCASTS = "podcasts"
const val ROUTE_VIDEO_CATALOGUE = "video_catalogue"
// Nachsprechen (7 Dec 2026): real-voice shadowing round, its own Studio tile (was only inside Hörbuch).
const val ROUTE_NACHSPRECHEN = "nachsprechen"
// 12 Dec 2026: Alltagsdeutsch, the everyday spoken German core (scenario packs, native-phrase drill, fast informal listening).
const val ROUTE_ALLTAGSDEUTSCH = "alltagsdeutsch"
// 13 Dec 2026: Lebenstage, story-style practice days from the learner's week (Sprechen hub, Alltagsdeutsch).
const val ROUTE_LEBENSTAGE = "lebenstage"
// Diktat bank (4 Dec 2026, Instinct): human Tatoeba sentences with recordings; no visible entry yet.
const val ROUTE_DIKTAT_BANK = "diktat_bank"
const val ROUTE_SATZORDNUNG = "satzordnung"
const val ROUTE_BUNDESTAG_SPRECHEN = "bundestag_sprechen"

internal fun topDestinationsFor(iconSet: VibeIconSet) = listOf(
    DockDestinationSpec(
        route = ROUTE_HUB,
        label = "Heute",
        selectedIcon = iconSet.icons[AppIcon.LEARN]?.takeUnless { it == EqGlyphs.learn } ?: EqGlyphs.dockTodaySelected,
        unselectedIcon = iconSet.icons[AppIcon.LEARN]?.takeUnless { it == EqGlyphs.learn } ?: EqGlyphs.dockToday,
        testTag = "nav_session"
    ),
    DockDestinationSpec(
        route = ROUTE_EXPLORE,
        label = "Entdecken",
        selectedIcon = iconSet.icons[AppIcon.EXPLORE]?.takeUnless { it == EqGlyphs.explore } ?: EqGlyphs.dockExploreSelected,
        unselectedIcon = iconSet.icons[AppIcon.EXPLORE]?.takeUnless { it == EqGlyphs.explore } ?: EqGlyphs.dockExplore,
        testTag = "nav_explore"
    ),
    DockDestinationSpec(
        route = ROUTE_STUDIO,
        // Four-destination shell (30 Nov 2026): the practice hub is now
        // "Studio" — four skill stages, not a catalogue of exercises.
        // ROUTE_UBEN / "uben" stays the curriculum workshop behind it.
        label = "Studio",
        selectedIcon = iconSet.icons[AppIcon.SPEAK]?.takeUnless { it == EqGlyphs.speak } ?: EqGlyphs.dockStudioSelected,
        unselectedIcon = iconSet.icons[AppIcon.SPEAK]?.takeUnless { it == EqGlyphs.speak } ?: EqGlyphs.dockStudio,
        testTag = "nav_studio"
    ),
    DockDestinationSpec(
        route = ROUTE_BIBLIOTHEK,
        label = "Bibliothek",
        selectedIcon = iconSet.icons[AppIcon.READING]?.takeUnless { it == EqGlyphs.reading } ?: EqGlyphs.dockLibrarySelected,
        unselectedIcon = iconSet.icons[AppIcon.READING]?.takeUnless { it == EqGlyphs.reading } ?: EqGlyphs.dockLibrary,
        testTag = "nav_library"
    )
)

/** Sub-screens opened from a tab keep that tab selected (Roadmap belongs to Coach). */
internal fun shouldReturnToDockRoot(currentRoute: String?, selectedRoute: String): Boolean =
    currentRoute != null && currentRoute != selectedRoute && dockRouteFor(currentRoute) == selectedRoute

internal fun dockRouteFor(route: String?): String? = when (route) {
    // Coach, progress and roadmap are branches of Heute (30 Nov 2026): the
    // coach answers "what should I do next", so Heute stays lit under it.
    ROUTE_ROADMAP, ROUTE_FORTSCHRITT, ROUTE_AI_TRAINING -> ROUTE_HUB
    // 7 Dec 2026 (UX audit P1-5): Coach and Profil are opened from the Studio header buttons
    // (the Heute cover ignores its profile/coach callbacks), so Studio stays lit under them.
    // This supersedes the 3 Dec 2026 M4 mapping that lit Heute. Known limit: Coach is also
    // reachable from Heute's coach card; the dock then shows Studio (mapping is by route only).
    ROUTE_COACH, ROUTE_PROFILE -> ROUTE_STUDIO
    // Audit M5 (3 Dec 2026, Instinct, lane I): the Fortschritt > Werkzeuge tools lit no
    // dock item; their parent Fortschritt belongs to Heute.
    ROUTE_FEHLER_JOURNAL, ROUTE_SCHWACHSTELLEN, ROUTE_WORT_SICHTUNGEN, ROUTE_DIKTAT, ROUTE_REGISTER_LEITER,
    ROUTE_SRS_PROGNOSE, ROUTE_WOCHEN_BRIEF, ROUTE_GRAMMATIK_FAELLIG, ROUTE_FEHLERMUSTER, ROUTE_GRAMMATIK_BIBLIOTHEK_TOPIC, ROUTE_REVIEW_QUEUE, ROUTE_LEECHES, ROUTE_EXAM_TRAINING, ROUTE_EXAM_MOCK, ROUTE_EXAM_MOCK_GOETHE, ROUTE_HOEREN_UEBUNG,
    ROUTE_DIKTAT_BANK, ROUTE_SATZORDNUNG, ROUTE_BUNDESTAG_SPRECHEN -> ROUTE_HUB
    ROUTE_LESESAAL, ROUTE_HOERBUCH, ROUTE_LESETEXTE, ROUTE_MEINE_QUELLEN, ROUTE_PODCASTS, ROUTE_VIDEO_CATALOGUE, ROUTE_SCHNELL_HOEREN -> ROUTE_EXPLORE
    // Studio contains exercises and practice tools, not browsing catalogues.
    ROUTE_SPEAK, ROUTE_LISTENING, ROUTE_WRITING, ROUTE_FLASHCARDS, ROUTE_UBEN, ROUTE_EXAM, ROUTE_AUSSPRACHE,
    ROUTE_LESEN_UEBUNG, ROUTE_NACHSPRECHEN, ROUTE_SCHREIBEN_AUFGABEN, ROUTE_ALLTAGSDEUTSCH, ROUTE_LEBENSTAGE -> ROUTE_STUDIO
    else -> route
}

internal val TopLevelRouteSet = setOf(
    ROUTE_HUB,
    ROUTE_EXPLORE,
    ROUTE_STUDIO,
    ROUTE_BIBLIOTHEK,
    ROUTE_UBEN,
    ROUTE_COACH,
    ROUTE_PROFILE,
    ROUTE_ROADMAP,
    ROUTE_SESSION
)

/** Path arguments are always percent-encoded so ids with "/", "?", spaces or "#" cannot break the route. */
internal fun storyRoute(scenarioId: String): String = "story/" + android.net.Uri.encode(scenarioId)
internal fun legalRoute(document: String): String = "legal/" + android.net.Uri.encode(document)

/** Routes with arguments must not restore saved state: the restored entry would carry stale arguments. */
internal fun routeRestoresState(route: String): Boolean = !route.contains('/') && !route.contains('?')
