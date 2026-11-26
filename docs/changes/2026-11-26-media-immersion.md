# 2026-11-26 — Content-Fetch, Reader, Player, Transkripte, Übersetzung, Tap-Vokabel, Immersion

## Content-Fetch (Explore + Daily Session)
- `c1_content_sources.json` v1.5 → v1.6: zwei neue Live-ARTICLE-Feeds,
  tagesschau (https://www.tagesschau.de/xml/rss2/) und Deutschlandfunk
  (https://www.deutschlandfunk.de/nachrichten-100.rss), beide am 26.11.2026
  auf HTTP 200 XML geprüft. `GermanLearningResourceDiscovery` parsed sie wie die
  bestehenden Feeds (allowedHosts-Grenze, Fallback auf Built-in-Defaults).
  Die Feeds fließen in den Explore-Katalog und in den Artikel-Fetch der
  täglichen Session; `C1ContentExpansionIntegrityTest` deckt die neuen
  Einträge ab.

## Article Reader
- `ArticleReader.kt` — persistenter Immersive-Modus: ein Tap blendet sämtliche
  Chrome-Elemente aus, ein Tap auf den Text stellt sie wieder her. Zustand liegt
  in `AppPreferenceStores` und überlebt App-Starts.

## Satz-Übersetzung
- `SentenceTranslation.kt` (neu, domain/vocabulary) — „Satz verstehen":
  Ganzsatz-Übersetzung im Word Sheet über die bestehende AI-Orchestrierung,
  versionierter Prompt, Ergebnis pro Satz gecacht. `SentenceTranslationTest.kt`
  (neu) deckt Parsing und Cache ab.

## Transkripte
- `PodcastTranscriptPlayer.kt` — Auto-Follow: die aktive Cue scrollt in den
  Sichtbereich; Umschalter „Mitfolgen", manueller Scroll pausiert das Mitfolgen.

## Tap-Vokabel
- `WordTapComponents.kt` — Word Sheet erhielt „Wort anhören" (deutsche TTS)
  und die Satz-Übersetzungs-Sektion; verdrahtet in Reader, Explore und
  Session-Beats (`MainViewModel`, `MainActivity`).

## Nicht verifiziert
- Rendering und Player-Verhalten auf einem echten Gerät/emulator (siehe
  PENDING-DEVICE-Liste in docs/qa/device-checklist.md).
