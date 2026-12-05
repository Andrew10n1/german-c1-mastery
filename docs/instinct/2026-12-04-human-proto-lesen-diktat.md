# Human-sourced prototype set: Lesen and Diktat (4 Dec 2026, Instinct)

> **Update (5 Dec 2026 (Berlin), Instinct):** correction: `diktat_bank` now has a visible entry, the tile "Diktat mit Aufnahmen" in Fortschritt > Werkzeuge. Current counts on `main`: Lesen Satzergänzung 43 tasks, Zuordnung 120, Diktat 20. Earlier counts in this note are the prototype state.

- Lane S files: Lesen Satzergänzung (20) and Zuordnung (20) from de.wikipedia (CC BY-SA 4.0), Diktat (20) from Tatoeba sentences with the contributors' recordings (text CC BY 2.0 FR, audio CC BY 4.0). Assets: c1_lesen_satzergaenzung_wikipedia_proto.json, c1_lesen_zuordnung_wikipedia_proto.json, c1_hoeren_diktat_tatoeba_proto.json, assets/dictation_audio/ (20 mp3, about 350 KB, committed).
- ExamTaskBankLoader.loadLesen now reads the main bank plus LESEN_EXTRA_FILES (first id wins). ExamTask got attributionDe; licence and sourceUrl fall back to the item's source object (textLicense, sourceUrl). ExamTaskPlayer shows "Quelle: ..." under each task that has one. ExamTaskBankIntegrityTest now expects main + extra file counts.
- DiktatBankLoader (data-app), DiktatBankScreen (app, route diktat_bank, dock parent Heute): plays the recording with MediaPlayer, scores with the existing DictationScorer via DiktatScreen (new optional attributionDe and onNext), shows the credit line after checking. No visible entry yet: opening it needs a tile, held until the owner says where.
- credits.md section 9 credits Wikipedia and Tatoeba (sentence and recording). Nothing else in credits or Impressum touched.
- Template strings in the files (instructionDe, explanationDe) are fixed lane wording around the real text. Files are labelled script-screened only; a human listen-through of the audio is still advisable.
- Tests: LesenHumanProtoTest, DiktatBankLoaderTest, ExamTaskBankIntegrityTest (count). App code UNCOMPILED until CI.
- Werkzeuge tile "Diktat mit Aufnahmen" (tag fortschritt_tool_Diktat-Aufnahmen) opens diktat_bank. Modelltest tile already sits on Prüfungstraining (exam_open_modelltest, feat/exam-modelltest). UNCOMPILED until CI.

- Lane S scaled Lesen files swapped in (13:15, Instinct): Satzergänzung 40, Zuordnung 114, replacing the 20+20 prototypes. Branch only. UNCOMPILED until CI.

- 13:25 (Instinct): rebuilt Lesen files swapped in (43 Satzergänzung, 120 Zuordnung). Spoken Wikipedia trial: SpokenClipLoader (data-app), 54 mp3 in assets/spoken_clips/, SatzordnungScreen (route satzordnung, Werkzeuge tile "Satzordnung"), SpokenClipLoaderTest. Audio checked by script only, not by ear. UNCOMPILED until CI.

- 13:27 (Instinct): Bundestag speaking prototype (20 items, official Plenarprotokolle, section 5 UrhG). BundestagPromptLoader (data-app), BundestagSprechenScreen (route bundestag_sprechen), entry row "Bundestagsreden" (speak_bundestag_btn) in SpeakHomeScreen via optional onOpenBundestag. Credit line per item: speaker, party, protocol, date, licence, URL; political note shown. Not recorded or scored. UNCOMPILED until CI.
- 14:06: Andrew asked for a modern, less text heavy look. Satzordnung, Bundestag and Diktat: sources, notes and credits moved behind a collapsed info row (ExamFlow.kt, shared with the Goethe branch), shorter titles. UNCOMPILED until CI.
