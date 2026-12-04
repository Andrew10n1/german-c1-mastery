---
id: 2026-12-04-icon-credits
type: note
---
# Material Icons credit line (4 Dec 2026, Instinct)

Werkzeuge icon tiles and other UI icons use Google's Material Symbols / Material Icons
via androidx compose material-icons-extended (Apache License 2.0). Credit lines added to
docs/ASSET-LICENSES.md (new Icons section) and app/src/main/res/raw/credits.md (§6 Software).
Licence requires no in-UI attribution; recorded for completeness.

## Studio tool rows to icon tiles (4 Dec 2026, Instinct, UNCOMPILED at app level)
StudioScreen "Dein Lernwerkzeug": five glass rows replaced by ToolTileGrid (2 columns), one Material icon each, bold label plus one short detail line (ToolTile.detail, new optional field). Tags unchanged (studio_start_flashcards, studio_tool_review, ...). The Wiederholung detail keeps "N Karten fällig · M gesammelt" so StudioAndBibliothekTest:118 still finds its text. Decision by Andrew via Main 12:22.
