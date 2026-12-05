# Content: Hören 04-06, 9 more passages, Modellsatz mocks 04-06 (4 Dec 2026, Instinct)

Branch feat/content-hoeren-04-06, based on 7dd14a99 (Goethe loaders and Hören stack, before the redesign). Not on main.
- Hören mocks 04-06 are wired into GoetheMockLoader (HOEREN_FILES_456), so mocks 01-06 each have Lesen, Hören, Schreiben, Sprechen.
- 9 new Spoken Wikipedia passages appended to c1_hoeren_passages_wikipedia.json (18 total) with their mp3 files under assets/hoeren_passages/pas/. Text CC BY-SA 4.0, audio CC BY-SA 3.0. Audio label: per Spracherkennung geprüft (0.75 to 0.87), nicht von Menschen angehört.
- Items written by Instinct, labelled nicht von Menschen geprüft.
- c1_modellsatz_mock_04..06.json hold the same content combined per Modellsatz. No loader reads them yet; they are data only.
- Tests changed: GoetheMockLoaderTest covers the 04-06 Hören files, HoerenPassageLoaderTest expects 18 passages.
