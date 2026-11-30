# Four-destination shell: Studio and Bibliothek (30 Nov 2026)

Owner request: "complete application overhaul — four destinations (HEUTE,
ENTDECKEN, STUDIO, BIBLIOTHEK), profile/settings/coaching moved to secondary
locations, every major screen redesigned, no generic card stacks."

## What changed

- **Navigation (`MainActivity.kt`).** The floating dock is four destinations:
  Heute (`hub`), Entdecken (`explore`), Studio (`studio`, new route) and
  Bibliothek (`bibliothek`, new route). Coach and Profil left the dock: Coach
  opens from the Heute masthead and keeps Heute lit (`dockRouteFor(ROUTE_COACH)
  = ROUTE_HUB`); Profil opens from the same line and owns the whole screen.
  The previous Üben hub (`ROUTE_UBEN`) is still the curriculum/quiz workshop,
  reachable from Studio's tools rail, so the reminder deep link
  (`DEST_REVIEWS = "uben"`) is unchanged.
- **Studio (`ui/screens/StudioScreen.kt`, new).** Four rooms with four different
  compositions instead of a card list: speaking is a full-bleed photo stage with
  the one primary action ("Szene beginnen"); listening is an elevated band with
  a static waveform; reading is a pull-quote carrying the real first passage
  title and word count from `C1CurriculumRepository`; writing is a ruled sheet.
  Below them a quiet tools rail (Wiederholung with the live due count,
  Prüfung, Lehrwerk).
- **Bibliothek (`ui/screens/BibliothekScreen.kt`, new).** A typographic wall of
  saved words showing the sentence each word was met in and its source, a
  numbered index of bookmarked sources with their format, and the Lesesaal
  entry. Tapping a word opens the existing contextual word sheet; tapping a
  reproducible text opens the native reader in place (ArticleReaderOverlay is
  composed on this route); media opens Entdecken, where its sheet lives. Empty
  and error states are designed and keep a next step.
- **Heute (`ui/screens/CoachHomeScreen.kt`).** A quiet utility line above the
  stage ("Ä", Coach, Profil) so the secondary destinations are reachable
  without a dock tab; the stage keeps the only loud action.

## Tests

- `MainActivityNavigationTest` — rewritten for four destinations; asserts
  labels and tags, that practice sub-screens keep Studio lit, and that Coach/
  Profil are not dock routes.
- `ui/screens/StudioAndBibliothekTest` (new) — four rooms render, the real
  passage title and due count show, speaking/review callbacks fire; saved words
  render with sentence + source and pass them back; empty and error states
  keep their next step; format labels stay German.
- `TouchTargetAuditTest`, `HomeAndDockShotTest`, `ThemeSwitchDeviceTest` —
  updated for the retired dock tabs.

## Evidence

- `npm run lint` / `npm test` (126 passed) / `npm run build` (98 links, 0 broken)
  — see the run record for this task.
- Kotlin compile and Robolectric execution on this 8 GB workspace: not
  completed within the workspace's practical limit at the time of writing; the
  Android CI job (self-hosted runner) is the gate for those.
