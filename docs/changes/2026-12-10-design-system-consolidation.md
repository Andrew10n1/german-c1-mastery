# 2026-12-10: design-system consolidation (item 3 of the 20/10 list)

Canonical card system: `SonareCard` + Sonare tokens (SonareEditorial.kt, SonareTokens.kt).

Aliased to SonareCard (signatures unchanged, so no call-site churn): `DsCard`, `GlassPanel`, `DaylightCard`, `BeatPanel`.
`surfaceColors` on DsCard/GlassPanel is accepted and ignored. `LocalFlatCards` (session screens) still draws no surface.
`ImmersiveMenus.SpecSurface1` now aliases `SonareColor.Surface1` (same value).

Deleted (retired accent-theme machinery): `AccentStyle.kt` (enum, `StyleCrest`), `ThemeAppIcon`, the themed
launcher aliases (IconZinnober/Lagune/Safran) and their mipmaps/drawables, `heroArtFor(AccentStyle)`,
`ContentPrefs.ACCENT_STYLE` / `THEME_ICON_ENABLED`, `MainViewModel.accentStyle/selectAccentStyle/themeIcon*`,
the `accentStyle` parameter on CoachHome/CoachHub/UebenHub/Fortschritt/Profile and its MainActivity plumbing,
the dead `SessionAmbientBackdrop` and its three accent backdrops in VisualSessionBeat.
`ThemedSessionWrapper` is renamed `SessionShell` (it is the live session shell, not accent code); its dead
`EnergyFlowBackdrop` is gone.

Added: `LauncherIconRestore.restoreStandard` (once per start) so an install that had switched to a themed icon
and explicitly disabled IconDefault does not lose its launcher entry now that the other aliases are gone.

Kept: computed-contrast tokens; `ThemeContrastTest` now pins `primaryAccent` (the one accent) to AA.

Not consolidated (different job, not a card): `DsHeroCard`, `EditorialStoryCard`, `DaylightGlass` (photo-backed
haze glass). PaletteB / DaylightColors / Immersive colours that differ from Sonare values were not re-pointed
(would shift pixels: e.g. PaletteB.BgBase 07091C vs SonareColor.Canvas 080B18).
