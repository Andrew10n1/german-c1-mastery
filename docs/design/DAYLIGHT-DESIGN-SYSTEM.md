# Sonare "Tageslicht" design system (2 Dec 2026, Instinct)

Status: written on 2 Dec 2026 (Berlin) by Instinct from the redesign branch `feat/editorial-local`.
That branch is NOT merged into `main`. Everything below describes the branch. CI-green head at the time of writing: `56dbb839`
(Android CI run 46948994944). Later heads are CI-pending and marked so. Owner's direction: "Transform the UI and UX massively", "I want to open the app and say wow".

## Rules set by the owner
- C1 only. No level labels (no B2 / C2 strings) anywhere in the UI.
- No people in any photo or illustration. Free-licence assets only, recorded in `docs/ASSET-LICENSES.md`.
- No map and no abstract line art as hero art. Real photographs or code-generated art.
- No entry motion on the welcome and cover screens.
- No error wording on main screens (Heute, Entdecken, Studio, Bibliothek, Fortschritt). Show curated content silently; at most a small neutral "Offline" hint when truly nothing is available.
- One global background-photo dim: 22 percent layer inside `DaylightPhoto` (ui-components `DaylightSystem.kt`), not per screen.
- Du-form everywhere. Minimum text size 11sp.

## Look
- Palette (`DaylightColors`): Ivory FFF1DE, Cream F6E9DC, Ink 1A0D16, Night 0A0710; skill lights Lesen FFD36A, Hören 7FE6DC, Sprechen FF7FB4, Schreiben A99BFF, Ember FF9A5C.
- Type: Bodoni Moda italic for display, Instrument Serif for reading, Inter for UI labels. Caps labels use `DaylightLabel`.
- Surfaces: `DsCard` is a night-plum gradient, 24dp radius, ivory hairline. `DsGlowButton` is a cream pill with an ink label. Header chrome in the session player is opaque night with an ivory hairline.
- Photo screens: full-bleed place photographs under a night scrim (Heute, Studio, Fortschritt, Entdecken masthead, Bibliothek hero, session cover).

## Dock (four items, fixed)
Heute, Entdecken, Studio, Bibliothek. Built in `ui-components` `UiPolishPrimitives.kt`: night gradient, brass hairline, glow pill for the selected item, brass dot. Fortschritt, Coach, Profil and Roadmap are sub-routes and light their parent item (see `docs/ui/NAVIGATION-MAP.md`).
Coach and Profil are reachable from the Studio header buttons "COACH" and "PROFIL" (tags `studio_tool_coach`, `studio_tool_profile`).

## Screens
- Heute: cover with "Fokus heute: <Säule>" title, date line "d. MMMM", lesson title headline, start button "Jetzt eintauchen". Day circles and streak ("Tage in Folge.") follow the p6 mockup.
- Studio: four practice rooms plus tool rows; header carries COACH and PROFIL.
- Entdecken: Berlin photo masthead, topic tiles with licensed fallback photos.
- Bibliothek: "LESEN →" link, filter pills Alle / Wörter / Texte, collection and sort chips at least 48dp high.
- Fortschritt: percent labels 13sp at the end of each coverage bar.
- Session cover: photo, no mascot, large serif title, four-part structure line, "Beginnen" button. Tags `session_cover`, `_hero`, `_why`, `_exit`, `_begin`.
- Session steps: night-plum gradient host, ivory ghost pills for Pause / Tipp / Überspringen, shortened waveform (56dp), opaque header with "Tag x' / y'" pill.

## Verification state (honest)
- Compiled and unit-tested on CI: everything up to `56dbb839`.
- Seen on the emulator: Heute, Studio, Fortschritt, Entdecken, Bibliothek, dock, session cover and player (runs 46945685541, 46951150662).
- Pending CI/device: session header restyle (`cf4d5a18`, `683c343f`), Fortschritt 13sp labels, Bibliothek chip heights, du-form copy.
- Not yet restyled: inner step cards in `VisualSessionBeat` still use the older dark glass.
