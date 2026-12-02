---

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.
id: reference-comparison-2026-12-01
type: qa
status: source-verified
---
# Referenzbilder vs. Implementierung — 1 Dez 2026

Vergleich der 8 vom Owner gelieferten Referenzbilder (WhatsApp, 30 Nov 2026;
Screenshots eines ChatGPT-Design-Threads) mit der aktuellen Implementierung.

**Befundtiefe:** Quellcode-inspeziert auf `main` (HEAD zum Zeitpunkt dieses
Dokuments). Ein gerenderter Pixelvergleich ist erst möglich, wenn der
GitHub-gehostete Build wieder läuft (Actions derzeit wegen
Nutzungssperre blockiert); die Robolectric-Screenshot-Suite
(`BEAT_SCREENSHOTS`, inkl. `AuthenticAnchorShotTest`) liefert dann die
Renderbeweise. Diese Einschränkung ist ehrlich gemeint: "deckt sich" heißt
hier "im Layoutcode nachgewiesen", nicht "auf einem Gerät gesehen".

## R6 (expliziteste Vorgabe): HEUTE als persönliche Morgenausgabe

Referenz: Atlantic-„Good Afternoon."-Karte + „The Big Idea"; Everest-Cover
(Vollbildfoto, Serifentitel, Fortschritt, CTA); Vogue-Cover. Ausdrücklich
NICHT: Begrüßung → Streak → Statistik → Lektionsliste.

Implementierung: `HeuteCover.kt` + `CoachHomeScreen.kt`.
- Vollbildfoto (Neues Schloss, Dämmerung, CC BY 4.0, Credit-Zeile im Bild)
- Dateline („DIENSTAG · 1 DEZEMBER"), Tageszeit-Gruß, Eyebrow, große
  Spectral-Serifen-Headline, Standfirst mit evidenzbasiertem Fokus
- Genau eine Messing-CTA („Session beginnen · N Min")
- Minuten-Fortschritt als ruhige Fußzeile, kein Streak, keine Statistik zuerst
- „Warum heute dieser Fokus?" als aufklappbarer Evidenzblock (entspricht
  „The Big Idea" in Funktion: die redaktionelle Begründung der Ausgabe)
- Danach: Routenindex (TodayRoute), Längenwahl, Fortsetzen-Karte

**Befund: deckt sich.** Kein Streak-/Statistik-First-Muster vorhanden.

## R4/R7: National Geographic — ENTDECKEN als Foto-Editorial

Referenz: dunkle, foto-first Kacheln; „Explore Today"-Vollbild-Cover;
datumsgeführte Story-Einträge über Fotografie; Kategorieliste über Tierfoto;
Fotostories mit weißer Serifentypo auf Bild.

Implementierung: `ExploreScreen.kt`, `ExploreMasthead.kt`, `DomainHeroes.kt`.
- Fotografische Hero-Bänder mit Quellen-Credit (`TopicImageWithCredit`,
  `ImageCredit`); typografisch gestaltetes Cover, wenn eine Quelle kein
  eigenes Foto liefert (ehrliche Regel: kein erfundenes Bild)
- Karteikomposition: Foto, Datumszeile, Serifen-Headline, Standfirst
  (Kommentar an ExploreScreen.kt:444 beschreibt genau diese Ordnung)

**Befund: deckt sich in Struktur und Bildpolitik.** Rendervergleich offen
(siehe Befundtiefe).

## R1/R3/R5: Leser — Serifen-Langlese mit Bildführung

Referenz: Serifen-Reader dunkel/hell, Schriftwahl (Lyon/Tisa/Georgia),
Helligkeitsregler, Pull-Quotes, Initialen, Editorial-Fotos.

Implementierung: `ArticleReader.kt`, `AppPreferenceStores.kt` (ReaderPrefs).
- Spectral-Lesefamilie, Initialbuchstabe (Drop Cap, 3,2×), Zwischentitel
- Textskalierung 0,8–1,6 persistiert (`reader_text_scale`)
- Paper-Modus (helles Editorial Paper #EEE9DF) persistiert; Immersivmodus
- Leseposition je Artikel persistiert; Lesezeichen, Notizen
- Bildband mit Credit über dem Artikel, wo die Quelle eines liefert

Abweichungen (bewusst, als solche festgehalten):
- Keine Schriftarten-Auswahl: eine kuratierte Serifenfamilie statt Picker.
- Kein Helligkeitsregler in-app: Systemhelligkeit + Paper-Modus decken den
  Anwendungsfall ab.

**Befund: deckt sich in den getragenen Merkmalen; zwei bewusste Abweichungen.**

## R2: Editorial-Player

Referenz: dunkler Player, Serifentitel, Waveform, großer Play-Button.

Implementierung: `PodcastTranscriptPlayer.kt`.
- Waveform aus Transkript-Timing abgeleitet (`cueWaveformAmplitudes`),
  kein dekoratives Fake-Muster; zusätzlich echter `PlaybackAmplitudeMeter`
- Ehrlichkeitsregel im Code: „No fabricated cover or waveform."

**Befund: deckt sich; die Ehrlichkeitsregel ist stärker als die Referenz.**

## R8: Sprachdialog mit Orb

Referenz: dunkler Voice-Chat, glühender Gradient-Orb, Live-Untertitel,
Mikrofon-Aktion.

Implementierung: `LiveVoiceRoleplayDeck.kt` — pulsierender Live-Orb
(`liveOrb`/reduced-motion-fest), Mikrofon-Fluss mit Berechtigungslogik.

**Befund: deckt sich konzeptionell.**

## R5-Randnotiz: „nicht jeder Nutzer in dieselbe statische Oberfläche"

Getragen durch den adaptiven Controller (Diagnostik-gesteuerte Beats,
Fokuslinie aus echter Evidenz, keine erfundenen Zahlen).

## Zusammenfassung

| Referenz | Oberfläche | Befund |
| --- | --- | --- |
| R6 | Heute | deckt sich (quellverifiziert) |
| R4/R7 | Entdecken | deckt sich (quellverifiziert) |
| R1/R3/R5 | Leser | deckt sich; 2 bewusste Abweichungen |
| R2 | Player | deckt sich |
| R8 | Sprachdialog | deckt sich konzeptionell |

Keine Quell-Lücke gefunden, die einen Fix erfordert. Offener Rest: der
gerenderte Pixelvergleich, sobald Actions wieder läuft; dafür liegen die
Shot-Tests bereit.
