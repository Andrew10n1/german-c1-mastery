# Asset licences (Tageslicht redesign, 2 Dec 2026)

## Fonts (SIL Open Font License 1.1, free to bundle)
- Bodoni Moda (Italic, instance wght 600 opsz 14): https://fonts.google.com/specimen/Bodoni+Moda
- Instrument Serif (Regular, Italic): https://fonts.google.com/specimen/Instrument+Serif
- Inter 4.0 (Regular, Medium, SemiBold, Bold, instance opsz 14): https://fonts.google.com/specimen/Inter
  `inter_regular.ttf` (A6, 7 Dec 2026) is Inter_400Regular.ttf from the npm package `@expo-google-fonts/inter` 0.4.2
  (OFL 1.1, identical fc-query fontversion 262210 as the other three cuts as the other three cuts; Copyright 2020 The Inter Project Authors,
  https://github.com/rsms/inter). Verified with `fc-query`: family Inter, style Regular, weight 80, not variable.

## Photographs (Pexels licence: free for commercial use, no attribution required)
Licence text: https://www.pexels.com/license/
No photograph shows a person. Source page pattern: https://www.pexels.com/photo/<id>/
- daylight_hamburg.webp: Pexels photo 31414923 (Speicherstadt, Hamburg)
- daylight_rothenburg.webp: Pexels photo 36634007 (Rothenburg ob der Tauber street)
- daylight_rothenburg_gasse.webp: Pexels photo 35413376 (Rothenburg old town)
- daylight_heidelberg.webp: Pexels photo 16760724 (Alte Brücke, Heidelberg, night)
- daylight_berlin.webp: Pexels photo 36042192 (Brandenburger Tor, dusk)
Photographer names were not recorded when the files were fetched; add them here if the
Pexels pages list them (not required by the licence).

## Wikimedia Commons photographs (3 Dec 2026, lane N)
City pool: Stuttgart and Esslingen lead, Munich/Dortmund/Cologne extend (Andrew's steering,
3 Dec 2026). Stuttgart (photo_heute_stuttgart.jpg, CC BY 4.0) and Munich (photo_speak_munich.jpg,
CC BY-SA 4.0) already shipped. Source page: https://commons.wikimedia.org/wiki/File:<name>.
Full records with pageids and in-app credit strings live in app/src/main/res/raw/credits.md §1b.
- daylight_esslingen.webp: Commons, Roman Eisele, CC BY-SA 4.0 (Altes Rathaus gable, Esslingen)
- daylight_dortmund.webp: Commons, DerMische, CC BY-SA 4.0 (Dortmund city panorama, band crop)
- daylight_koeln.webp: Commons, Raimond Spekking, CC BY-SA 4.0 (Dom + Hohenzollernbrücke aerial)
- img_reader_hero_legal.jpg: Commons, Florian Koppe, CC BY-SA 3.0 (Bundesverwaltungsgericht Leipzig)
- img_reader_hero_politics.jpg: Commons, De-okin, CC BY-SA 3.0 (Reichstag at night)
- img_reader_hero_environment.jpg: Commons, Dietmar Rabich, CC BY-SA 4.0 (HafenCity, Hamburg)
- topic_technologie.jpg: Commons, Ingo Dierking, CC BY-SA 4.0 (circuit board macro)
- topic_gesellschaft.jpg: Commons, Pablodbds, CC0 1.0 (Stadtbibliothek Stuttgart interior)
- topic_sport.jpg: Commons, MrEnglish, CC BY-SA 3.0 (Olympiastadion Berlin interior)
- ctx_hero_studio.jpg: Commons, Will Fisher, CC BY-SA 2.0 (Neumann U87 studio microphone)
- daylight_esslingen_burg.webp: Commons, Flocci Nivis, CC BY 4.0 (Esslingen from Burg, crop)
- daylight_esslingen_neckar.webp: Commons, Holger Adams, CC BY 4.0 (Esslingen panorama, crop)
- daylight_stuttgart_schillerplatz.webp: Commons, Julian Herzog, CC BY 4.0 (Schillerplatz and Stiftskirche, Stuttgart)
No photograph shows a person. CC BY / CC BY-SA photos must render their credit line where they
appear; the §1b table carries the exact credit strings.

## Icons (Apache License 2.0)
UI icons, including the Werkzeuge tool tiles (4 Dec 2026, Instinct), come from Google's
Material Symbols / Material Icons set via androidx compose material-icons-extended.
Licence: https://www.apache.org/licenses/LICENSE-2.0 — attribution not required.

## Generated art
daylight_grain.png is random noise generated in code. Skill-art (waveforms, rings, strata)
is drawn in Compose and has no external asset.

## Lesson and story art (2 Dec 2026)
All unit_*.webp and char_*.webp images are now 512 px crops, graded darker, of the place photographs already listed above
(daylight_hamburg, daylight_rothenburg, daylight_heidelberg, daylight_berlin, daylight_rothenburg_gasse, photo_disc_berlin,
photo_disc_blackforest, photo_listen_speicherstadt, photo_write_hall). They keep the licences and
credits of those photographs. They replace the earlier illustrated and stock images that showed people.

## Vocabulary extension batches (4 Dec 2026, Instinct)
- c1_vocab_ext_001.json: headwords by FrequencyWords (hermitdave, OpenSubtitles-derived, CC BY-SA 4.0) ranks 2000-2600, glosses from Wiktionary German edition via kaikki.org (CC BY-SA 4.0). Example sentences are self-authored. Credit: Wiktionary contributors, FrequencyWords (Hermit Dave). German review pending.
