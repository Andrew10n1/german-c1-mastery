# Navigation map and routes (2 Dec 2026, Instinct)

> **Update (5 Dec 2026 (Berlin), Instinct):** the route table below is out of date. The `werkstatt` route no longer exists in code. Routes missing from this page: `personalisation`, `exam_mock`, `exam_mock_goethe`, `exam_training`, `hoeren_uebung`, `schreiben_aufgaben`, `diktat_bank`, `satzordnung`, `bundestag_sprechen`. All tool routes (`fehler_journal`, `wort_sichtungen`, `diktat`, `diktat_bank`, `register_leiter`, `srs_prognose`, `wochen_brief`, `exam_training`, `exam_mock`, `exam_mock_goethe`, `schreiben_aufgaben`, `hoeren_uebung`, `satzordnung`, `bundestag_sprechen`) light Heute. `lesesaal` lights Bibliothek. `speak`, `listening`, `writing`, `flashcards`, `uben`, `exam` light Studio. See [APP-GUIDE-2026-12-05](../APP-GUIDE-2026-12-05.md).


Source: `app/src/main/java/com/example/NavigationRoutes.kt` and `MainActivity.kt` as of 2 Dec 2026 (Berlin) on branch `feat/editorial-local`.

> **Correction (3 Dec 2026, Berlin, Instinct):** that branch is merged into `main` (`ffca04ec`); this map describes `main`. Routes added since: `flashcards` (Studio, Vokabelkarten), and six tool routes opened from Fortschritt: `fehler_journal`, `wort_sichtungen`, `diktat`, `register_leiter`, `srs_prognose`, `wochen_brief`. The `werkstatt` alias has no composable and no navigate caller; its removal is on `feat/lane-p-flow` (`f26a5163`), not yet on `main`. Wortschatz is planned to lead to `flashcards`. Current state: [CURRENT-STATE-2026-12-03](../CURRENT-STATE-2026-12-03.md).

## Dock
Heute (`hub`), Entdecken (`explore`), Studio (`studio`), Bibliothek (`bibliothek`). Exactly four items.

## Routes
| Route | Screen | Dock parent |
| --- | --- | --- |
| `hub` | Heute | Heute |
| `explore` | Entdecken | Entdecken |
| `studio` | Studio (four rooms) | Studio |
| `bibliothek` | Bibliothek | Bibliothek |
| `lesesaal` | Reading room | Bibliothek |
| `fortschritt`, `roadmap`, `ai_training` | Progress, roadmap, AI drills | Heute |
| `coach`, `profile` | Coach, Profil | Heute |
| `speak`, `listening`, `writing`, `werkstatt`, `uben`, `exam` | Practice surfaces | Studio |
| `placement` | Placement quiz | none |
| `story/{scenarioId}`, `story/source/{resourceId}` | Story player | none |
| `session?startIndex={startIndex}` | Daily session player | none (full screen) |
| `debrief` | Coach debrief | none |
| `paywall` | Paywall | none |
| `legal/{document}` | Legal pages | none |

## Rules (bug audit, 2 Dec 2026)
- Path arguments are percent-encoded through `storyRoute(...)` and `legalRoute(...)` (`Uri.encode`), so ids with "/", "?", "#" or spaces cannot break a route.
- `routeRestoresState(route)` is false for any route with an argument or query, so a stale argument screen is never restored. `openSubScreen` uses it.
- Coach, Profil and Roadmap map to a dock parent so the dock always lights one item. Fortschritt lights Heute by design.
- (3 Dec 2026, Instinct, lane I, audit M4) Coach and Profil light Heute, their single parent: both open from Heute's masthead (30 Nov 2026 traceability note); the earlier Studio mapping lit the wrong dock item on the Heute entry path. The six Fortschritt > Werkzeuge tools (fehler_journal, wort_sichtungen, diktat, register_leiter, srs_prognose, wochen_brief) also light Heute (audit M5) — they previously matched no dock destination.
- Test: `NavigationRouteArgsTest` (unit). Open: `NavigationBackStackTest`.
