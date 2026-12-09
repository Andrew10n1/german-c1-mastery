# Slice real-listening (9 Dec 2026)

Branch `claude/real-listening`. Hörbuch grows from 31 clips / 38 min (3 works) to 73 clips / 91 min (14 works).
Audio = real LibriVox readings (public domain); text = the Project Gutenberg book text the reader used; sentence
times = Vosk ASR aligned to the book text by the existing pipeline (`scripts/build_hoerbuch_clips.py`), "nicht von
Menschen angehört". No German text was written by us. Built locally (Vosk small-de 0.15, ffmpeg), not in CI.

## What changed
- `scripts/build_hoerbuch_clips.py`: `--merge` (keep existing works/clips when rebuilding with `--only`), `--cache DIR`
  (cache section MP3 + ASR words), per-work `cleanMarkup` (strip `[12]`, `/gesperrt/`, `#fett#`), `textStartMarker`, and
  provenance keys `licence`/`textEdition`/`pickNote` copied into the asset. Existing 3 works are byte-identical (not rebuilt).
- `scripts/hoerbuch_works.json`: 11 new works. `scripts/hoerbuch_texts/pg*.txt`: pinned Gutenberg texts for them.
- Assets: 42 new clips (about +15 MB of mp3 at mono 22.05 kHz / 40 kbit/s; clips/ 12 MB -> 27 MB). The pipeline only supports
  bundled clips (no streaming path), so the size was capped deliberately: 1-5 clips per section, 1-3 sections per work.
  `docs/qa/perf-baselines.json` has no apk_bytes baseline yet, so the +10% gate cannot fire; the owner should still weigh +15 MB.
- Tests: `scripts/test_hoerbuch_assets.py` (9 tests: provenance, https sources, reader credit, files exist, no orphans,
  timing monotonic and inside clip, coverage >= 0.7, size budget 30 MiB, build report matches clips) and
  `HoerbuchAssetIntegrityTest.kt` (2 tests). `scripts/hoerbuch_run.json` deliberately NOT touched (a push to it starts the CI builder).
- UI: none. The Hörbuch screen and rc_walk read the asset generically.

## Works shipped
| Work | Register | Clips | Min | Reader | LibriVox | Text |
|---|---|---|---|---|---|---|
| Stefan Zweig: Brennendes Geheimnis | Erzählprosa | 12 | 15.2 | Julia Niedermaier | https://librivox.org/brennendes-geheimnis-by-stefan-zweig/ | https://www.gutenberg.org/ebooks/24173 |
| Sigmund Freud: Über Psychoanalyse (fünf Vorlesungen) | Vortrag / Sachprosa | 16 | 20.0 | Christina Lindgruen, Hokuspokus, Karlsson, Knubbel | https://librivox.org/uber-psychoanalyse-by-sigmund-freud/ | https://www.gutenberg.org/ebooks/20613 |
| Immanuel Kant: Zum ewigen Frieden | Philosophie / Abhandlung | 3 | 3.1 | Christian Al-Kadi | https://librivox.org/zum-ewigen-frieden-ein-philosophischer-entwurf-by-immanuel-kant/ | https://www.gutenberg.org/ebooks/46873 |
| Franz Kafka: In der Strafkolonie | Erzählprosa / Parabel | 5 | 6.3 | Markus Wachenheim | https://librivox.org/in-der-strafkolonie-by-franz-kafka/ | https://www.gutenberg.org/ebooks/25791 |
| Franz Kafka: Die Verwandlung | Erzählprosa | 3 | 3.6 | Markus Wachenheim | https://librivox.org/die-verwandlung-von-franz-kafka/ | https://www.gutenberg.org/ebooks/22367 |
| Jakob Wassermann: Mein Weg als Deutscher und Jude | Essay / Autobiografie | 4 | 5.7 | Rebecca Braunert-Plunkett | https://librivox.org/mein-weg-als-deutscher-und-jude-by-jakob-wassermann/ | https://www.gutenberg.org/ebooks/17413 |
| Wilhelm Bölsche: Von Wundern und Tieren | Populärwissenschaft | 3 | 3.3 | Claus Misfeldt | https://librivox.org/von-wundern-und-tieren-by-wilhelm-boelsche/ | https://www.gutenberg.org/ebooks/55559 |
| Theodor Storm: Der Schimmelreiter | Novelle | 4 | 4.8 | Felix | https://librivox.org/der-schimmelreiter-by-theodor-storm/ | https://www.gutenberg.org/ebooks/74008 |
| Annette von Droste-Hülshoff: Die Judenbuche | Novelle | 4 | 5.1 | Rolf Kaiser | https://librivox.org/die-judenbuche-by-annette-von-droste-hulshoff/ | https://www.gutenberg.org/ebooks/45798 |
| Robert Musil: Die Verwirrungen des Zöglings Törleß | Erzählprosa / Psychologie | 4 | 5.3 | Boris | https://librivox.org/die-verwirrungen-des-zoeglings-toerless-by-robert-musil/ | https://www.gutenberg.org/ebooks/34717 |
| Friedrich Nietzsche: Götzen-Dämmerung | Philosophie / Aphorismus | 4 | 5.0 | Rainer | https://librivox.org/gotzendammerung-by-friedrich-nietzsche/ | https://www.gutenberg.org/ebooks/7203 |
| Rainer Maria Rilke: Die Aufzeichnungen des Malte Laurids Brigge | Lyrische Prosa | 4 | 4.4 | Sonja | https://librivox.org/die-aufzeichnungen-des-malte-laurids-brigge-by-rainer-maria-rilke/ | https://www.gutenberg.org/ebooks/2188 |
| Johann Wolfgang von Goethe: Die Leiden des jungen Werther (1. Buch) | Briefroman | 4 | 5.3 | Rainer | https://librivox.org/die-leiden-des-jungen-werthers-by-johann-wolfgang-von-goethe/ | https://www.gutenberg.org/ebooks/2407 |
| Theodor Fontane: Unterm Birnbaum | Kriminalnovelle | 3 | 4.1 | Karlsson | https://librivox.org/unterm-birnbaum-by-theodor-fontane/ | https://www.gutenberg.org/ebooks/26686 |

Licence: LibriVox recordings are dedicated to the public domain (CC0 / Public Domain Mark); texts are public domain via
Project Gutenberg. Source credit is kept; no licence chips (owner rule 7).

## Wegener (0 clips) - root cause, not fixable by a threshold
LibriVox book 6635 reads a later edition (12 chapters, titles such as "Plastizität des Sal und Zähflüssigkeit des Sima")
and its numbering starts at section 0. The only Gutenberg text (PG 45460) is the 1920 second edition with different
chapters, plus a table of contents that the n-gram locator latched onto (88 sentences, 1 good). Using the ASR output as
transcript would be machine text presented as the book. Left out until a text of the matching edition exists.

## Candidates considered and rejected
- Keller, Kleider machen Leute (LV 545); Schopenhauer, Über die Weiber (LV 454): no plain-text Gutenberg ebook (PG ids give 404); HTML-only sources (zeno / projekt-gutenberg.org) need a new text importer.
- Schnitzler (Leutnant Gustl, Traumnovelle, Fräulein Else), Kleist (Kohlhaas, Marquise), Hoffmann (Sandmann), Mann (Untertan): texts only on projekt-gutenberg.org / zeno HTML, same reason; strong C1 candidates for a later HTML importer.
- Meyer, Der Schuß von der Kanzel (LV 5725): built, but only 136/398 sentences aligned (1 clip; reader/edition drift), dropped.
- Wegener: see above. Goethe Werther Book 2, Effi Briest, Stechlin, Faust, Schiller dramas: long or verse/drama; low value per MB.
- Karl May, Raabe, Gerstäcker, Dickens translations: adventure/serial prose, lower C1 value or no clean text.
- Kafka Landarzt (LV 1599): PG 21989 ids not matched; Kafka already covered by two works.

## UNVERIFIED (needs an emulator / real phone)
- Nobody listened to the clips: sentence boundaries are ASR-aligned, coverage 0.78-1.0. Spot checks by ear are needed, especially Nietzsche (many aphorism fragments; 85/174 sentences good), Fontane, Storm, Goethe.
- Hörbuch list with 14 works on device (scroll, order: the 3 old works come first, so rc_walk's first-clip walk is unchanged), APK size, install time.
- Editorial: register labels in the asset ("Essay / Autobiografie", "Populärwissenschaft", "Lyrische Prosa", ...) and the one-line `note` per work in hoerbuch_works.json are my wording (descriptions, not learner content).
