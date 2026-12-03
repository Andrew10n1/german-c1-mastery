# Navigation map and routes (2 Dec 2026, Instinct)

Source: `app/src/main/java/com/example/NavigationRoutes.kt` and `MainActivity.kt` on branch `feat/editorial-local` (not merged to `main`; state of 2 Dec 2026, Berlin).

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
| `coach`, `profile` | Coach, Profil | Studio |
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
- Test: `NavigationRouteArgsTest` (unit). Open: `NavigationBackStackTest`.
