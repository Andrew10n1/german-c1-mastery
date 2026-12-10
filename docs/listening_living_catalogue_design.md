# Lebender Hören-Katalog: Umgangssprache aus echten Podcasts

Design vom 10. Dezember 2026. Vorgaben von Andrew (10. Dez.):

- Umgangssprache kommt in die Hörinhalte, aus echten Podcast-Material zuerst (RSS, kostenlos); KI-Texte füllen nur Lücken.
- Deutschlandfunk hat viel Umgangssprache-Material: DLF-Feeds (Nova, Kultur) priorisieren.
- Die App ist eine private APK für Andrew und Freunde: Lizenzen blockieren den privaten Build nicht, aber jede Quelle notiert ihre Lizenz im Katalog, damit eine spätere öffentliche Version weiß, was zu ersetzen ist.
- Endzustand ist ein LEBENDER Katalog: (1) die App zieht frische Folgen per RSS, (2) neue Inhalte fließen automatisch in den Tagesplan, (3) Übungen (Lückentext, Verständnisfragen, Vokabeln) werden on the go über den Gemini-Key des Nutzers erzeugt.

Dieses Dokument definiert die Inhaltsseite: Feed-Registry-Format, Episoden-Metadaten, Übungsgenerierung. Die Engine-Verdrahtung ist Build-Lane-Arbeit (Liste in Abschnitt 8).

## 1. Wichtige Regeländerung: KI-Transkripte und Übungen

Bisherige Regel (Commit 4e80c6e54, 4. Dez.): KI-Transkripte dürfen keine Übungen speisen, weil ASR-Fehler in Übungen landen würden.

Andrews neue Vorgabe (10. Dez.) ersetzt diese Regel für den lebenden Katalog: Übungen werden on the go per Gemini aus einem Transkript erzeugt. Damit das ehrlich bleibt, gelten drei Bedingungen:

1. Jede so erzeugte Übung trägt das Label „von Gemini erzeugt, nicht von Menschen geprüft".
2. Das zugrunde liegende Transkript trägt weiterhin das Label „KI-generiertes Transkript, kann Fehler enthalten".
3. Die gebündelten, kuratierten Übungsbanken (Hören Teil 1 bis 6 etc.) bleiben unangetastet: dort gilt die alte Regel weiter.

## 2. Quellenwahl: Register-Fit vor Lizenzfilter

Auswahlkriterium ist einzig: echt umgangssprachliches, mehrstimmiges Deutsch auf C1-Niveau. Der Lizenzstatus wird notiert (Feld `licenseCheck`), filtert aber nicht mehr.

Priorität DLF-Familie (Andrews Vorgabe). Verifiziert am 10. Dez. 2026 über die Live-Feeds (Titel, Datum, Dauer, Audio-URL pro Folge abgelesen; Audio-URLs per HEAD-Request geprüft, alle HTTP 200):

| Feed | Register | Warum |
| --- | --- | --- |
| Eine Stunde Liebe (DLF Nova) | umgangssprachlich | sehr locker, persönlich, Füllwörter |
| What the Wirtschaft?! (DLF Nova) | umgangssprachlich | Plauderton, Brücke Alltag/Fachwort |
| Geschichten aus der Geschichte | umgangssprachlich | zwei Freunde erzählen, Humor, spontan |
| Eine Stunde Film (DLF Nova) | umgangssprachlich | mehrere Sprecher, Unterbrechungen; eingestellt, Archiv im Feed |
| Breitband (DLF Kultur) | gemischt | lockeres Duo mit Netzvokabular |
| Deep Talk (DLF Nova) | gemischt | emotionale Interviews, natürliche Rede; eingestellt |
| Eine Stunde History (DLF Nova) | gemischt | halbformales Kontrastprogramm |
| Not Safe For Work (Metaebene) | umgangssprachlich | sehr umgangssprachlich, aber NC-Lizenz und vulgäre Passagen: `active: false`, erst nach Prüfung aktivieren |

Offen: „Eine Stunde was mit Medien" (Feed antwortet 403 auf Skript-Zugriff) und „Netzbasteln" (TLS-Fehler im Feed-Check). Die Build-Lane soll beide im Browser prüfen, bevor sie in die Registry aufgenommen werden.

## 3. Feed-Registry-Format

Datei: `app/src/main/assets/podcasts/feed_registry.json` (liegt in diesem Patch). Felder pro Feed:

- `id` (string, eindeutig), `title`, `publisher`
- `feedUrl` (https, RSS), `websiteUrl` (https)
- `register`: `umgangssprachlich` | `gemischt` | `standardsprachlich`
- `format`: Sprecher-Konstellation, z. B. `zwei_freunde`, `moderatorin_mit_gast`, `mehrere_redakteure`
- `levelDe`: Zielniveau, aktuell immer `C1`
- `topicsDe`: Themen-Tags für die Tagesplan-Auswahl
- `licenseName`, `licenseUrl` (oder null), `licenseCheck`: `needs_license_check` | `verified`
- `active`: nur aktive Feeds werden abgefragt
- `priority`: 1 = Kern (umgangssprachlich), 2 = Ergänzung, 3 = Reserve/Kontrast
- `notesDe`: redaktioneller Hinweis

## 4. Episoden-Metadaten, die die Engine braucht

Aus dem RSS-Item mappen:

- `guid` (Dedupe-Schlüssel; bei DLF die Item-URL, sonst guid-Element)
- `title` (`<title>`), `description` (`<itunes:summary>` oder `<description>`, HTML gestrippt)
- `pubDate` → ISO-Datum
- `durationSec` (`<itunes:duration>`, H:MM:SS oder Sekunden)
- `audioUrl`, `audioBytes`, `mimeType` (`<enclosure url length type>`)
- `pageUrl` (`<link>`)
- vom Feed: `showId`, `register`, `format`, `topicsDe`, Lizenz-Triple

Die Engine speichert pro Folge: diese Felder + `firstSeenAt`, `addedToTagesplanAt`, `exerciseState` (`none|transcribing|generated|failed`).

## 5. Fluss in den Tagesplan

1. Täglich (oder beim Öffnen des Hör-Bereichs) alle `active`-Feeds abfragen; neue guids erkennen. DLF Nova wiederholt Folgen im Feed (die Wiederholung trägt kein `<link>` und einen neuen pubDate): Dubletten an der Audio-URL erkennen und das ältere Vorkommen mit echter Episodenseite bevorzugen (10. Dez. 2026, dreimal in der Praxis beobachtet).
2. Neue Folgen erscheinen als Karte „Neu aus deinen Podcasts" im Hör-Bereich; pro Tag wandert maximal eine neue Folge in den Tagesplan (Priorität: `priority` 1, dann Register-Abwechslung zum Vortag).
3. Karte zeigt: Titel, Sendung, Dauer, Datengröße (WLAN-Hinweis wie im bestehenden Katalog), Register-Chip („umgangssprachlich"), Lizenz-Chip, Warnhinweis falls gesetzt.
4. Übungen entstehen erst auf Antippen („Übungen zu dieser Folge"): ASR-Transkript (Whisper on device, bestehende Pipeline) → Gemini-Generierung. Ohne Gemini-Key nur Hören + optionales KI-Transkript, wie bisher.

## 6. Übungsgenerierung per Gemini-Key

Eingabe: Transkript (ASR) oder, falls der Anbieter ein Manuskript veröffentlicht, dieses. Drei Übungstypen, je ein Prompt-Template. Alle Ausgaben sind striktes JSON; die Engine validiert vor Anzeige (Feldliste, keine Leerstrings, Antwort im Text belegt).

Inhaltsanforderungen an alle drei Typen:

- C1-Niveau; Fokus Umgangssprache: Füllwörter, Partikeln (halt, eben, mal), Verkürzungen, idiomatische Wendungen, Dialektfärbung benennen.
- Keine Gedankenstriche („—") in irgendeinem erzeugten Text. Stattdessen Komma, Punkt oder Doppelpunkt.
- Aufgabenstellungen in du-Form (App-UI-Konvention), keine Sie-Form.
- Label auf jeder Übungskarte: „von Gemini erzeugt, nicht von Menschen geprüft". Beim Transkript zusätzlich: „KI-Transkript, kann Fehler enthalten".
- Musterlösungen immer mitliefern; bei offenen Fragen einen Lösungshinweis statt einer einzigen „richtigen" Antwort.

### 6.1 Lückentext (Cloze)

Prompt-Skizze:

> Du bist Lehrkraft für Deutsch C1. Aus dem folgenden Transkript-Ausschnitt erstellst du 6 Lückensätze. Jeder Satz ist ein wörtliches Zitat aus dem Transkript mit genau einer Lücke, markiert als ____. Die Lücke ist eine umgangssprachliche Wendung, ein Füllwort oder eine Partikel. Gib striktes JSON zurück: {"items": [{"sentence": "...", "answer": "...", "hintDe": "...", "alternatives": ["..."]}]}. Keine Gedankenstriche. Keine Einleitung, kein Kommentar.

Schema: `items[]` mit `sentence` (enthält `____`), `answer`, `hintDe` (warum das Wort hier steht, ein Satz), `alternatives` (weitere akzeptable Antworten, oft leer).

### 6.2 Verständnisfragen

> Erstelle 5 Verständnisfragen zum Transkript-Ausschnitt: 3 zum Inhalt (Multiple Choice mit 4 Optionen, genau eine richtig), 2 zum Register (z. B. „Wie würde man das förmlich sagen?"). Strikt JSON: {"questions": [{"type": "mc"|"register", "questionDe": "...", "options": ["..."] (nur mc), "answer": "...", "explanationDe": "..."}]}. Keine Gedankenstriche.

### 6.3 Vokabelliste

> Liste 8 umgangssprachliche Ausdrücke aus dem Ausschnitt. Pro Ausdruck: der wörtliche Kontext (Zitat), eine C1-gerechte Erklärung, ein förmliches Äquivalent, ein neuer Beispielsatz. Strikt JSON: {"vocab": [{"expression": "...", "contextQuote": "...", "explanationDe": "...", "formalEquivalentDe": "...", "exampleDe": "..."}]}. Keine Gedankenstriche.

Validierung durch die Engine: JSON parsebar; jede `answer` und jedes `expression` kommt wörtlich im Transkript vor (ASR-Toleranz: Normalisierung von Großschreibung/Satzzeichen); MC-Optionen eindeutig; Längen-Grenzen. Ungültige Ausgabe: einmal neu anfordern, danach `exerciseState = failed` mit ehrlicher Fehlermeldung.

## 7. Katalog-Integration (dieser Patch)

- Neuer Verifikationswert `rss_stream` in `PodcastCatalogue.kt`: Lizenz notiert, nicht geprüft; Stream direkt aus dem RSS-Feed des Anbieters; nur für die private Version freigegeben. Loader lehnt rss-Einträge ohne Lizenzname, Attribution, Notiz und Niveau-Hinweis ab.
- 6 neue Sendungen, 24 kuratierte Folgen in `podcast_catalogue.json` (Saatgut). Jede Folge ist doppelt geprüft: Audio-URL per HEAD (HTTP 200, 10. Dez. 2026) und Inhalt stichprobenartig per Spracherkennung (90 Sekunden, Vosk small-de: deutsche Sprache, umgangssprachliche Partikeln, Thema und natürliches Tempo passen zur Ankündigung). Nicht von Menschen angehört. Der bestehende Kuratierungsweg (verified über Wikimedia/archive.org) bleibt unverändert.
- UI: Lizenz-Chip zeigt den notierten Lizenznamen, wenn vorhanden; die Quellen-Karte zeigt die Prüfnotiz auch bei rss-Einträgen.
- `feed_registry.json` (Abschnitt 3) liegt als Inhalt bei; ihr Loader ist Build-Lane-Arbeit.

## 8. Arbeitsliste Build-Lane

1. `FeedRegistryLoader` (Muster `PodcastCatalogueLoader`: skip-bad-entry, Log.w mit runCatching-Guard für plain JUnit).
2. RSS-Fetcher + Episoden-Cache (Room oder DataStore), guid-Dedupe, täglicher Refresh.
3. Tagesplan-Verdrahtung nach Abschnitt 5.
4. Gemini-Anbindung: Key-Eingabe/Storage, Prompt-Runner mit den Templates aus Abschnitt 6, Ausgabe-Validierung, Fehlerzustände.
5. ASR-Anbindung an neue Folgen (bestehende Whisper-Pipeline wiederverwenden).
6. Browser-Check der zwei offenen Feeds (Abschnitt 2), dann Registry-Ergänzung.
7. Tests: Registry-Loader-Rules, RSS-Mapping (Fixture-Feeds), Prompt-Ausgabe-Validierung mit Beispiel-JSONs.
8. Einstellungen: Gemini-Key-Verwaltung und ein ehrlicher Hinweis auf API-Kosten vor der ersten Generierung.

## 9. Geld und Verbrauch

- Gemini API: nutzt den Key des Nutzers, Kosten pro Generierung fallen bei ihm an. Die App muss das vor der ersten Nutzung klar sagen (Build-Lane-Punkt 8). Keine anderen Kosten: Feeds sind kostenlos, ASR läuft auf dem Gerät.
- Streaming-Volumen: Folgen sind 25 bis 80 MB (Katalog zeigt die Größe, WLAN-Hinweis existiert bereits).
