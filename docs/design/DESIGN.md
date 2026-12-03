# Sonare design (current) - 3 Dec 2026, Instinct

Status: draft on branch fix/sweep-r60, not merged. Source of truth for colour is
`ui-components/src/main/java/com/example/ui/ds/PaletteB.kt`. Palette B is a working palette;
the final colours are decided at the end. Not compiled or run on a device when written.

## Rules relayed by the owner (via Main)
- C1 only. No level labels in the UI.
- Du-form everywhere. Minimum text size 11sp (photo credits included).
- Content images: show the original photo or artwork for content. Drawn art is the fallback only.
- No people, no cards inside cards. One companion character, Fux the fox (MascotTyping), stays: owner keeps it; it appears only in a few defined moments (see mascot proposal), small and calm.
- Calm wording instead of error wording on main screens.
- Tokens only. No new hex literals in screens.
- Machine-reviewed content is labelled "machine-reviewed, no human sign-off".
- Visible UI changes wait for the owner's own go before they reach main.

## Palette B (tokens in PaletteB.kt)
- Surfaces: BgBase 07091C, BgTop 171238, BgMid 0A0D24, CardSurface 14173A, ElevatedSurface 1B1E47, BorderStroke 2E3366.
- Text: TextPrimary F2F3FF, TextSecondary E9EAFF, InkOnLight 14163A.
- Accents: AccentBlue 5B6CFF, AccentViolet 8B5CF6, PrimaryFill 7A5CFF, GlowLavender B48CFF.
- Accent used as text colour: AccentVioletLight 9D8CFF.
- Open (owner decision pending): grammar-role colours, fonts, paper mode, animation scale, secondary text token.

## Structure
- Dock: Heute, Entdecken, Studio, Bibliothek. Fortschritt, Coach, Profil and Roadmap are sub-routes.
- Screen-level detail lives in the code and in `docs/ui/NAVIGATION-MAP.md` and `docs/ui/SESSION-FLOW.md`.
