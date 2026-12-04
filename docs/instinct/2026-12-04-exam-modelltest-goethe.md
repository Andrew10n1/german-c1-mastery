
## 13:30 Goethe-Struktur Modelltest (Instinct)
- Branch feat/exam-modelltest-goethe (from feat/exam-modelltest a5fb0e7a). Second Modelltest format "Modelltest nach Goethe-Aufbau" in Prüfungstraining (tile exam_open_modelltest_goethe), route exam_mock_goethe. The old 4-part Modelltest and loader stay untouched.
- Lane G files: c1_goethe_lesen_mock_01/02/03.json (Lesen 3 Aufgaben: Lückentext 10, Zuordnung 6, MC-Lückentext 5), c1_goethe_schreiben_sprechen_mock_01.json (Schreiben 2, Sprechen 2). Texts: Wikipedia, CC BY-SA 4.0, credit line shown per Aufgabe. Questions written by Instinct, labelled not checked by humans. Hören: no file yet, stated on the hub.
- GoetheMockLoader (data-app, compiled locally), GoetheModelltestScreen (app, UNCOMPILED until CI). Lesen and Schreiben 2 scored (exact spelling); Schreiben 1 and Sprechen show the task only. Nothing saved.
- Tests: GoetheMockLoaderTest, GoetheMockShotTest (render proof).
