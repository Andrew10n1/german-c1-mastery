# 2026-11-26 — Kollokationen im Review (Upgrade-Punkt 4) + Lehrplan-Abdeckung (Punkte 12–13)

## Kollokationen im Review (Punkt 4)
- `CollocationReviewBuilder.kt` (neu, domain/vocabulary) — dailyReview(): rotierendes
  Tagesfenster über die frequenzsortierte `CollocationRegistry`, damit Wendekombinationen
  in späteren Sessions zurückkehren statt nach der Einführung zu verschwinden;
  transferTask(): eine der heutigen Wendungen wird in einer fremden, hier verfassten
  Situation (Meeting-Smalltalk, Beschwerdeanruf, Uni-Sprechstunde, …) wiederverwendet,
  mit genannter wörtlicher Variante, wenn eine verfasst ist. Nichts wird erfunden:
  Einträge stammen aus Repo-Bundle (COLLOCATION_NETWORK-Karten) und Missions-Schlüssel-Kollokationen.
- `UebenHubScreen.kt` — neue Karte „Kollokationen im Review" auf dem Üben-Hub
  (testTags `uben_collocation_review`, `uben_collocation_transfer`); lädt Registry
  + Frequenz-Ranker aus Assets, zeigt bei fehlenden/fehlerhaften Daten nichts.
- `CollocationReviewBuilderTest.kt` (neu, 7 Tests) — Tagesfenster-Start, Rotation
  ohne Überlappung, vollständige Abdeckung über eine Periode, Randfälle,
  Transfer-Aufgabe mit und ohne wörtlicher Variante.

## Lehrplan-Abdeckung (Punkte 12–13, bereits in diesem Baum)
- `c1_curriculum_map.json` + `CurriculumCoverageAnalyzer.kt` + `CurriculumCoverageTest.kt`:
  46/46 Einheiten auf C1-Fähigkeiten, Grammatik, Sprachfunktionen abgebildet;
  Lücken werden explizit gemeldet. Karte „Lehrplan-Abdeckung" im Fortschritt.

## Restliste (ehrlich)
- Alle übrigen Punkte der 24er-Liste haben Engine- und UI-Verdrahtung
  (Placement #7, Learner Evidence #8, Trend/Progress #11, Fehlermuster #5 über
  DiagnosticController, SkillGapPlanner #13, SavedWordSessionInjection #24,
  Writing #19, Aussprache #20, Exam-Modus, Story #23 …), geprüft per grep über ui/ und MainActivity.
- Was weiter verfeinert werden kann: sichtbarenutzerfreundliche Aufbereitung der
  Learner-Evidence-Daten, mehr verfasste Transfersituationen, On-Device-Verifikation der neuen Karte.
