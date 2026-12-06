# Gate fix + empty-probe label (6 Dec)

CI a8e40eb6 compile failure fixed: (1) orphan @Composable + doc comment above
isMarkedHeading removed (leftover from lane B's ReaderUnavailableScene
removal); (2) renderVisualLessonBeat gained onRateSrsCard param (patch S used
it unscoped), passed at the call site; (3) LocalContext.current hoisted out of
remember in the pilot vocab stage (composable getter in a non-composable
lambda). Empty-probe media missions now show an honest discovery-only caption
(emptyProbesMediaLabel + MediaMissionLabelTest). UNCOMPILED locally; CI is
the compiler.
