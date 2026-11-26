# 26 Nov 2026 (Instinct): Fortschritt weakness rows label priors as estimates

Scope: domain projection + unit tests. No UI files touched (UI label spec goes to the UI worker via main).

Problem: a pillar with zero assessed attempts renders as
"Keine offene Fehler · Genauigkeit 52 % · 0 gültige Belege" with a
"52% · Stufe 1" pill. With attempts == 0 the percent is the temporal
mastery prior (PillarDiagnosticSnapshot.accuracyPercent = mastery prior
when attempts == 0, DiagnosticController), not measured accuracy, so the
"Genauigkeit" label overstates evidence.

Change (DiagnosticStateModels.toProficiencyProfile):
- PillarWeaknessEvidence gains `attemptsCount: Int = 0` (additive default,
  compatibility-safe), populated from the snapshot.
- evidenceSummaryDe: with attempts > 0 unchanged
  ("N ungelöste Fehler · Genauigkeit X % · N gültige Belege"); with
  attempts == 0 the accuracy clause becomes
  "Schätzung X % · noch keine bewerteten Belege".

Tests (ProficiencyProfileTest):
- zero-attempt weakness is labeled estimate, not demonstrated accuracy.
- assessed weakness keeps the "Genauigkeit X % · N gültige Belege" label.

No evidence values altered; only labels for the zero-evidence case.
