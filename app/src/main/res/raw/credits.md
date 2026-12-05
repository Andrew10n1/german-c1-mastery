# Credits — German C1 Mastery

> **Status (29 Nov 2026, base HEAD `38fa0dc3`): photo-licence verification
> (lane 5 continuation). 3 of the 19 bundled photographs are now
> **VERIFIED** (§1: academic, culture, science — each with its Pixabay
> page URL, photo ID, photographer and licence, evidenced below by
> visual identity against attributed copies plus independent
> attributions). `LICENSED_SCENE_PHOTOS` in `ScenePhotoHero.kt` is filled
> with those three, keyed by the reading-passage ids that use them
> (`rp_academic_01`, `rp_culture_05`, `rp_science_06`); the other 16
> stay out of the map and stay UNVERIFIED here. §3 is **CORRECTED**: 7 of
> its 8 files are illustrations, not photographs. Method limits, stated
> plainly: `pixabay.com` is blocked for direct fetch in this workspace
> and the Wayback Machine returned 403 for the academic page, so no
> Pixabay page was opened directly and no upload date was read from
> Pixabay itself — the culture upload date is therefore unestablished
> and its licence era unpinned (all three eras permit the in-app use).
> `credits.md` itself was read live at `38fa0dc3` (blob `5958e823`,
> unchanged since `4d251078`); the photo binaries below were downloaded
> from main earlier in this session and their blob SHAs are those
> recorded at `4d251078` — the intervening commit `38fa0dc3` touched
> only the voice controller, the device-pass checklist and traceability
> (3 files, per its commit message), not `res/`.
>
> **Status (29 Nov 2026, push HEAD `4d251078`): revised from the 28 Nov 2026
> version (base HEAD `d5b6f78b`). What changed in this revision:
> - **§5 Fonts — VERIFIED.** All six bundled fonts are SIL Open Font
>   License 1.1 (evidence: the licence URL and copyright notice embedded
>   in each file's own name table, matched against the upstream OFL text).
>   The `spectral_semibold.ttf` blob SHA in the old table was stale and is
>   corrected here.
> - **§7 corrected.** The old claim “no code reads this file” is
>   SUPERSEDED: `LegalDocumentScreen` now loads and renders this file
>   (Profil → “Bildnachweise”). A new wording gap is recorded: the legal
>   screen attributes “CC0” to whisper.cpp, which is MIT-licensed.
> - **§4 corrected.** `hero_editorial_focus.png` is now an orphan (no code
>   references it at this HEAD); the “`c1x-*` expansion covers” do not
>   exist at this HEAD.
> - **§9 added.** The second hero set: the seven bundled `chapter_stage`
>   AI illustrations, defined in `DomainHeroes.kt`.
> - **§1 context added.** Pixabay's three licence eras, so the
>   UNVERIFIED verdicts can be read correctly.
> - Every blob SHA below was re-verified live at `4d251078` (see Sources). The logo commit `829d0afc` changed `res/` (new launcher-icon XMLs, foreground layer-lists, Sonare rename strings) but none of the photo/font binaries cited below; all photo/font blob SHAs below were re-verified unchanged at `4d251078`. Three files moved since the lane's first verification at `fe65fe90` and are corrected here: `TodayJourney.kt`, `RoadmapPathScreen.kt`, `privacy.html`. `DomainHeroes.kt` and `DomainHeroRotationTest.kt` change with this push (D7 merge + second set); their SHAs below are the post-push blobs.
> Every provenance claim below is taken from repo evidence only, except
> the three VERIFIED rows in §1 (29 Nov 2026), whose source URL, photo
> ID, photographer and licence are evidenced from the web as stated
> there (visual identity against attributed copies + independent
> attributions; the method and its limits are recorded in §1 and in the
> Sources). Anything marked **UNVERIFIED** has no per-item source record
> in the repo: no Pixabay page URL, no photo ID, no upload date and no
> licence text is recorded for any bundled photograph anywhere in the
> repo, so none is stated here. Do not treat the in-app credit strings
> as verified licences — they are code strings, not checked against the
> source site.

## 1. The eight domain-hero photographs — 3 VERIFIED, 5 UNVERIFIED (29 Nov 2026)

The eight photographs in `app/src/main/res/drawable-nodpi/img_reader_hero_*.jpg`,
declared as the single shared set in
`app/src/main/java/com/example/ui/components/DomainHeroes.kt`
(blob SHA `0557dc6a3f0d2bd0dac26dcab40e132306b970a4`, this push — D7 merge + second set; was `34e90b3b3d885002dc25f32a1b6337bb842be49b` at `fe65fe90`, `c3d78ef85456c64943bce135d12772ed1477bcac` at `d5b6f78b`).
The credit line shown in-app is quoted verbatim from that file. For the
five rows still marked UNVERIFIED, the Pixabay username in each line is a
string in code only: the repo records no Pixabay photo page URL, no photo
ID, no upload date and no licence for any of the five, so the photographer
attribution and the licence are both **UNVERIFIED**. The three VERIFIED
rows were checked on 29 Nov 2026 against the web (evidence below each
row's status); their blob SHAs are unchanged since `4d251078`.

| Domain key | File | Blob SHA | In-app credit (verbatim) | Status |
|---|---|---|---|---|
| `ACADEMIC_RESEARCH` | `img_reader_hero_academic.jpg` | `7f25b41d47f2ce948f0518857b0cf0b50ff1b4b6` | `Foto: Falkenpost · Pixabay` | **VERIFIED 29 Nov 2026** — Pixabay photo 1629308, Falkenpost, CC0 (evidence below) |
| `LEGAL_ADMINISTRATIVE` | `img_reader_hero_legal.jpg` | `e96a7b79eb78473aa02b1c6e0e0b4d16c29b1cda` | `Foto: Tama66 · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `BUSINESS_CORPORATE` | `img_reader_hero_business.jpg` | `e65bcf0d72470ac95e74ac2996b8dddfda4a77bf` | `Foto: mwitt1337 · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `POLITICS_SOCIETY` | `img_reader_hero_politics.jpg` | `b0bf88b542da8978c72b94e5d4aa466dcd528eba` | `Foto: Kookay · Pixabay` | UNVERIFIED — image identity + photographer corroborated 29 Nov 2026 (see note below), but no Pixabay page URL, photo ID or licence established |
| `CULTURE_ARTS` | `img_reader_hero_culture.jpg` | `1d1fbf05c9a77760866949da97ac2c51149b82df` | `Foto: onkelglocke · Pixabay` | **VERIFIED 29 Nov 2026** — Pixabay photo 4609877, onkelglocke (Andreas Glöckner), Pixabay free licence, era unpinned (evidence below) |
| `SCIENCE_TECHNOLOGY` | `img_reader_hero_science.jpg` | `f1b95e6ae569f5d697c2c6f3121e3f449ace39df` | `Foto: luvqs · Pixabay` | **VERIFIED 29 Nov 2026** — Pixabay photo 2141259, luvqs, CC0 (evidence below) |
| `PSYCHOLOGY_SOCIETY` | `img_reader_hero_psychology.jpg` | `577de9fa0864f6754024af3caf76fd9ad5ee08db` | `Foto: JESHOOTS-com · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `ENVIRONMENT_URBAN` | `img_reader_hero_environment.jpg` | `ec0e0f35f9485c0afd16aea3829b83b81ea024ba` | `Foto: Pexels · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |

**Verification evidence, 29 Nov 2026 (base HEAD `38fa0dc3`).** Method for
all three: the bundled file was downloaded from main and compared by
eye against an independently attributed copy of the same photograph
(identical composition, framing and details — not merely the same
subject), and the photographer + licence were confirmed in at least two
independent third-party attributions. No EXIF/XMP survives in any of the
19 bundled files (metadata stripped), so the match rests on the image
itself, not on embedded data. Limits: `pixabay.com` is blocked for
direct fetch in this workspace and the Wayback Machine returned 403 for
the academic page, so no Pixabay page was opened directly and no upload
date was read from Pixabay itself.

- **Academic — VERIFIED.** Source page:
  `https://pixabay.com/photos/george-peabody-library-1629308/`
  (cited as “Image source: Pixabay | Falkenpost” by
  thecourieronline.co.uk). Photographer: Falkenpost — the same image is
  credited “Falkenpost via Pixabay” / “Photo: Falkenpost/Pixabay” by
  KAYAK, books.org, ilovelibraries.org and Arrival Guides, and a copy
  carrying the filename
  `falkenpost-george-peabody-library-1629308_1280` (danybon.com; the
  same filename at uni-paderborn.de) is the same photograph as the
  bundled file (George Peabody Library atrium, five tiers of cast-iron
  balconies). Licence: **CC0** — by deduction, stated with its premises
  rather than as a page-stated fact: Pixabay photo IDs are sequential
  by upload, and photo 2141259 (science, below) was already in use on
  29 Mar 2017 (patientworthy.com) and is CC0 per two independent
  sources; 1629308 < 2141259, so 1629308 was published before 29 Mar
  2017 — before the 9 Jan 2019 CC0 cut-off, so the CC0 era applies. The
  upload date itself is not established.
- **Culture — VERIFIED.** Source page:
  `https://pixabay.com/photos/cinema-curtain-theater-film-4609877/`.
  Photographer: onkelglocke (Andreas Glöckner — “Curtain Raise Image
  by Andreas Glöckner from Pixabay”, enterprisetimes.co.uk). A copy at
  tourisme64.com, filename `theatre-credit-onkelglocke-pixabay-4.jpg`,
  is the same photograph as the bundled file (gold stage curtain, red
  seat rows, identical folds). Licence: **Pixabay free licence** —
  midnightsignals.net photo credits list
  “movie-theater-curtain-theatre-movie-4609877.jpg by onkelglocke,
  Pixabay Content License”, and storyboardthat lists “4609877 …
  onkelglocke — License: Free for Most Commercial Use / No Attribution
  Required / See https://pixabay.com/service/license/”. The upload date
  is not established, so the era is **not pinned** (the two attributions
  use different era wordings); all three Pixabay eras permit this
  in-app use, so the use is covered either way.
- **Science — VERIFIED.** Source page:
  `https://pixabay.com/photos/scientist-drugstore-microscope-2141259/`
  (older pages cite the `/en/` variant of the same URL). Photographer:
  luvqs. Licence: **CC0 1.0**, stated by two independent sources: the
  Relief Medical Hospital WordPress theme README (2018):
  “Slider image, Copyright luvqs, License: CC0 1.0 Universal (CC0
  1.0), Source:
  https://pixabay.com/en/scientist-drugstore-microscope-2141259/”; and
  buildyourgolfcart.com (published 21 Feb 2018): “Scientist by luvqs.
  To the extent possible under law, the person who associated CC0 with
  Scientist has waived all copyright and related or neighboring rights
  to Scientist. Image obtained from
  https://pixabay.com/en/scientist-drugstore-microscope-2141259/.”
  Visual identity: the buildyourgolfcart copy (filename
  `scientist-2141259_960_720-300x200.jpg`) and an independent crop
  (wroclaw.pl, `lekarz-naukowiec-pixabay.jpg`) are the same photograph
  as the bundled file (young man, white coat + hairnet, blue/white
  microscope, same pose). Corroborated by “Scientist at the microscope:
  Photo by luvqs on Pixabay” (ieu-monitoring.com, twice) and
  discoverwildscience.com (“Image by luvqs via Pixabay”).

**Politics — corroborated, NOT verified.** A copy at educheck.de,
filename `hanover_kookay_pixabay.jpg`, is the same photograph as the
bundled file (Neues Rathaus Hannover at dusk, scaffolding on both wings,
Maschsee reflection, same tree branch top-left) — that filename
attributes Kookay/Pixabay, matching the in-app credit, and Kookay is a
real Pixabay user with Hannover photographs. But no Pixabay photo page
URL, photo ID or licence statement for this image was found (web search
returned no page; `pixabay.com` blocked for direct fetch), so the
licence is not established and the row stays UNVERIFIED and out of
`LICENSED_SCENE_PHOTOS`.

**Where the three verified photos render.** `LICENSED_SCENE_PHOTOS` in
`ScenePhotoHero.kt` holds one entry per reading passage whose domain
matches a verified hero, reusing the existing hero drawable with the
same credit: `rp_academic_01` (ACADEMIC_RESEARCH — “Thermomanagement
bei 800-Volt-Architekturen: Herausforderungen und Lösungsansätze”),
`rp_culture_05` (CULTURE_ARTS — “Große Geste, leere Mitte: 'Die
Perser' am Stadttheater”), `rp_science_06` (SCIENCE_TECHNOLOGY —
“'Die Maschine versteht nicht, sie interpoliert' — Gespräch mit einer
Sprachmodellforscherin”) — all three in
`app/src/main/assets/c1_reading_passages.json`, the only three
year-expansion passages in a verified domain (16 passages, 16 distinct
domains, checked 29 Nov 2026). Unit passages (`unit_reading_*`) all
carry domain `GENERAL_C1` (`UnitReadingPassage.kt`), which has no
domain hero, so none maps to a verified photo. The two
`ReadingLibraryScreen` call sites check the licensed map first (see
`ScenePhotoHero.kt` KDoc for why that check is needed).

Note on the last row: the credit string records the photographer name as
`Pexels`, with `Pixabay` as the source platform. That is what the code says;
the repo does not resolve whether the photo came from Pexels or Pixabay, so
this row is UNVERIFIED on both counts.

Pixabay licence eras (checked 29 Nov 2026 — this is platform context, not
a per-photo verdict): content published before 9 January 2019 is CC0;
content published 9 January 2019 – 17 April 2023 is under the Pixabay
License; content published from 17 April 2023 is under the Pixabay
Content License (free commercial and non-commercial use, attribution not
required, no standalone resale/distribution, no use as a trademark, no
model/property releases warranted). Which era covers each photo above
depends on its publish date — and no publish date is recorded for any of
them — so no photo here can be assigned to an era, and the per-photo
licence stays **UNVERIFIED**. In particular, do not read the legal
screens' blanket “CC0” (see §7) as established for any of these eight.

Pillar mapping note (29 Nov 2026): the `RHETORIK` pillar mapping in `DomainHeroes.kt` (at :164 in the merged file; :93 in the base file) no longer points to
`SCIENCE_TECHNOLOGY` (the laboratory photo the
user saw over rhetoric content on device). It now maps to
`CULTURE_ARTS` — a best-fit choice within the existing eight, made
without visually inspecting the photos; the true fix is a rhetoric
photograph in the owner-sourced photo set (see §9). The mapping change
is recorded in the code comment at that line, not as a licence claim.

### 1a. Overhaul photographs from Wikimedia Commons (30 Nov 2026, Instinct)

| File | Source | Photographer | Licence | In-app credit |
|---|---|---|---|---|
| `photo_heute_stuttgart.jpg` (crop of the 3840 px rendition) | https://commons.wikimedia.org/wiki/File:Neues_Schloss_Schlossplatz_Stuttgart_2015_02.jpg | Julian Herzog | CC BY 4.0 (Commons licence field read 30 Nov 2026) | `Foto: Julian Herzog · CC BY 4.0` on the Heute cover |
| `photo_speak_munich.jpg` | https://commons.wikimedia.org/wiki/File:Maximilianstra%C3%9Fe_(M%C3%BCnchen),_2006_(01).jpg | Bahnfrend (bearbeitet: Ausschnitt 1684x880 aus dem Original 3008x2000, keine Personen) | CC BY-SA 4.0 (Commons licence field read 30 Nov 2026) | `Foto: Bahnfrend · CC BY-SA 4.0` |
| `photo_listen_speicherstadt.jpg` | https://commons.wikimedia.org/wiki/File:Hamburg%E2%80%99s_Speicherstadt_at_night.jpg | Frank Schulenburg | CC BY-SA 4.0 (Commons licence field read 30 Nov 2026) | `Foto: Frank Schulenburg · CC BY-SA 4.0` |
| `photo_write_hall.jpg` | https://commons.wikimedia.org/wiki/File:Schw%C3%A4bisch_Hall_-_Gelbinger_Vorstadt_-_Gelbinger_Gasse_16_-_Fassade_steil.jpg | Roman Eisele | CC BY-SA 4.0 (Commons licence field read 30 Nov 2026) | `Foto: Roman Eisele · CC BY-SA 4.0` |
| `photo_disc_blackforest.jpg` | https://commons.wikimedia.org/wiki/File:Black_Forest_landscape_national_Parc.jpg | Smilla Heckel | CC BY-SA 4.0 (Commons licence field read 30 Nov 2026) | `Foto: Smilla Heckel · CC BY-SA 4.0` |
| `photo_disc_quedlinburg.jpg` | https://commons.wikimedia.org/wiki/File:19720423191NR_Quedlinburg_Altstadth%C3%A4user.jpg | Jörg Blobelt | CC BY-SA 4.0 (Commons licence field read 30 Nov 2026) | `Foto: Jörg Blobelt · CC BY-SA 4.0` |
| `photo_disc_berlin.jpg` | https://commons.wikimedia.org/wiki/File:Berlin-Kreuzberg,_de_K%C3%B6thener_Br%C3%BCcke_IMG_5846_2024-09-08_11.16.jpg | Michielverbeek | CC BY 4.0 (Commons licence field read 30 Nov 2026) | `Foto: Michielverbeek · CC BY 4.0` |

### 1b. City-pool and hero photographs from Wikimedia Commons (3 Dec 2026, lane N)

Andrew's steering (3 Dec 2026, relayed via main agent): Stuttgart and Esslingen
lead the city pool, Munich/Dortmund/Cologne extend it; every new photo is
Pexels or Wikimedia Commons with its licence recorded here. Stuttgart
(`photo_heute_stuttgart.jpg`) and Munich (`photo_speak_munich.jpg`) already
ship (§1a). Ten new picks, each visually checked against its 800px preview
(no photograph shows a person), licence field read live from the Commons API
on 3 Dec 2026. Source page: `https://commons.wikimedia.org/wiki/File:<name>`,
pageid given for each.

| File | Replaces / role | Source (Commons file) | pageid | Photographer | Licence | In-app credit |
|---|---|---|---|---|---|---|
| `daylight_esslingen.webp` (ui-components, 1600w rendition) | New city-pool entry `DaylightPlaces.esslingen` | Esslingen a.N. - Altstadt - Altes Rathaus - nördlicher Giebel mit Abendsonne.jpg | 94617501 | Roman Eisele | CC BY-SA 4.0 | `Foto: Roman Eisele · CC BY-SA 4.0` |
| `daylight_dortmund.webp` (ui-components, band crop of the 3840px rendition) | New city-pool entry `DaylightPlaces.dortmund` | Dortmund City Panorama.jpg | 78135075 | DerMische | CC BY-SA 4.0 | `Foto: DerMische · CC BY-SA 4.0` |
| `daylight_koeln.webp` (ui-components, 1600w rendition) | New city-pool entry `DaylightPlaces.koeln` | Kölner Dom, Hohenzollernbrücke, Rhein in Köln - Luftaufnahme-0255.jpg | 97769841 | Raimond Spekking | CC BY-SA 4.0 | `Foto: Raimond Spekking · CC BY-SA 4.0` |
| `img_reader_hero_legal.jpg` (ui-components, 1280w rendition) | Replaces the UNVERIFIED §1 legal hero binary, same resource name | Bundesverwaltungsgericht 3, Leipzig.jpg | 25767598 | Florian Koppe | CC BY-SA 3.0 | `Foto: Florian Koppe · CC BY-SA 3.0` |
| `img_reader_hero_politics.jpg` (ui-components, 1280w rendition) | Replaces the UNVERIFIED §1 politics hero binary, same resource name | Reichstagsgebäude.berlin.nacht.JPG | 5807647 | De-okin | CC BY-SA 3.0 | `Foto: De-okin · CC BY-SA 3.0` |
| `img_reader_hero_environment.jpg` (ui-components, 1280w rendition) | Replaces the UNVERIFIED §1 environment hero binary, same resource name | Hamburg, HafenCity, Elbphilharmonie -- 2016 -- 3062.jpg | 49626606 | Dietmar Rabich | CC BY-SA 4.0 | `Foto: Dietmar Rabich · CC BY-SA 4.0` |
| `topic_technologie.jpg` (ui-components, 960w rendition) | Replaces the UNVERIFIED §2 topic binary, same resource name | Macro circuit board.JPG | 44973060 | Ingo Dierking | CC BY-SA 4.0 | `Foto: Ingo Dierking · CC BY-SA 4.0` |
| `topic_gesellschaft.jpg` (ui-components, 960w rendition) | Replaces the UNVERIFIED §2 topic binary, same resource name | Innen Stadtbibliothek Stuttgart 02.jpg | 179368640 | Pablodbds | CC0 1.0 | no credit required (CC0) |
| `topic_sport.jpg` (ui-components, 960w rendition) | Replaces the UNVERIFIED §2 topic binary, same resource name | Olympiastadion Innenraum.jpg | 15393531 | MrEnglish | CC BY-SA 3.0 | `Foto: MrEnglish · CC BY-SA 3.0` |
| `ctx_hero_studio.jpg` (core-model, 1376x768 crop) | Replaces the ctx_hero_studio binary, same resource name | Neumann U87 Condenser Microphone - Studio A, In Your Ear Studios.jpg | 38089492 | Will Fisher | CC BY-SA 2.0 | `Foto: Will Fisher · CC BY-SA 2.0` |

Added later on 3 Dec 2026 (same table format, licence field read live 3 Dec 2026, no person in any frame). Wilhelmsbau Stuttgart was considered and dropped: the only usable frame shows a street with people.

| File | Role | Source (Commons file) | pageid | Photographer | Licence | In-app credit |
|---|---|---|---|---|---|---|
| `daylight_esslingen_burg.webp` (ui-components, 1600w crop) | `DaylightPlaces.esslingenBurg`, crop of the left 60% (no roof beam) | 20220820 Burg Esslingen 06.jpg | 122739760 | Flocci Nivis | CC BY 4.0 | `Foto: Flocci Nivis · CC BY 4.0` |
| `daylight_esslingen_neckar.webp` (ui-components, 1600w crop) | `DaylightPlaces.esslingenNeckar`, crop of the left 78% | Panorama der Stadt Esslingen von den der Burg.jpg | 57852090 | Holger Adams | CC BY 4.0 | `Foto: Holger Adams · CC BY 4.0` |
| `daylight_stuttgart_schillerplatz.webp` (ui-components, 1600w crop) | `DaylightPlaces.stuttgartSchillerplatz`, crop | Schillerplatz und Stiftskirche Stuttgart 2013 Panorama.jpg | 27847540 | Julian Herzog | CC BY 4.0 | `Foto: Julian Herzog · CC BY 4.0` |

Optional pick skipped: `rp_psychology_07` (PSYCHOLOGY_SOCIETY) — no clean
people-free photograph fit the attention-economy piece; the honest no-photo
fallback stays. `img_reader_hero_psychology.jpg` and
`img_reader_hero_business.jpg` keep their old UNVERIFIED binaries.

Wiring note (3 Dec 2026): the resource names did not change, so code
references stay valid. What lane I still wires: `LICENSED_SCENE_PHOTOS`
entries for `rp_legal_02`, `rp_policy_04`, `rp_environment_08` with the
credit strings above, credit lines on the topic interest cards (the §2 gap:
`DsTopicInterestCard.kt` renders no credit, and the new Technologie/Sport
photos are CC BY-SA, so the credit is a licence requirement, not polish),
and a credit line wherever `ctx_hero_studio` renders. The CC BY-SA 2.0/3.0
licences also require a licence link; the §1a entries set the precedent of
naming the licence in the credit line, and this file carries the source URLs.

Wired (3 Dec 2026, lane I): `LICENSED_SCENE_PHOTOS` has rp_legal_02, rp_policy_04 and
rp_environment_08 with the credit strings above; `DsTopicInterestCard` shows a credit line per
topic (Technologie, Sport and Umwelt carry CC BY-SA); the Sprechen scenario cards show the
`ctx_hero_studio` credit.

## 2. Other bundled photographs described as Pixabay-sourced — UNVERIFIED, no photographer recorded

`app/src/main/res/drawable-nodpi/topic_*.jpg`, used by the interest cards
(`app/src/main/java/com/example/ui/components/DsTopicInterestCard.kt`,
blob SHA `96e87279aca85765c7aa388f7268a00c9146be37`, re-verified at `4d251078`; was `8d8a180466ee197dc6a9272a78389f95dd8061d5` at `d5b6f78b`):

| File | Blob SHA | What the repo records |
|---|---|---|
| `topic_technologie.jpg` | `ca59a19562f8d041646224768ea66b7f4439d9db` | `docs/changes/2026-11-25-goal-knob-interest-image-cards.md` (blob SHA `c10f9625ecf2914109b29305f69bdfacbc443dfb`, re-verified unchanged at `4d251078`) calls these “real photos from the existing Pixabay source set”. No photographer name, no source URL, no licence is recorded for any of the three. |
| `topic_gesellschaft.jpg` | `2c211e27f67b9f41ef0a608e3cbd683b04be14e2` | Same as above. |
| `topic_sport.jpg` | `bf6a5b4107ab5a591271fa824599b491c90be092` | Same as above. |

Gap recorded here, not fixed: `DsTopicInterestCard.kt` renders these three
photos with **no credit line at all** (re-checked at `4d251078` — blob unchanged since `fe65fe90`: no
`ImageCredit`, `credit` or `Foto` reference in that component), unlike
the eight heroes in §1, which always render with their credit. The §1
Pixabay-eras note applies here too: no publish date, no per-photo licence.

**Viewed 29 Nov 2026 (base HEAD `38fa0dc3`), no match found.** All three
were downloaded from main and inspected: `topic_technologie.jpg` is a
green circuit-board macro; `topic_gesellschaft.jpg` is a motion-blurred
crowd crossing a zebra crossing; `topic_sport.jpg` is a female runner on
an athletics track in a red/white-seated stadium. All three are generic
stock-style images with no distinguishing mark, and no photographer is
recorded for any of them, so no source page could be matched by web
search. They stay UNVERIFIED and out of `LICENSED_SCENE_PHOTOS`.

## 3. Other bundled `drawable/*.jpg` images — CORRECTED 29 Nov 2026: 7 are illustrations, not photographs; 1 photorealistic, provenance undetermined

`app/src/main/res/drawable/*.jpg`.

**CORRECTED 29 Nov 2026 (base HEAD `38fa0dc3`): the old heading called
these eight “photographs with no credit recorded”. Visual inspection of
all eight downloaded files shows that seven are illustrations, not
photographs — so no photo licence applies to them, and the
“real bundled photography” claim in `HeroArt.kt`
(blob SHA `4a74a6b88bb347a2e1246fc6b2c883b201463b1c`) is SUPERSEDED for
these seven:** `img_coaching_pitch.jpg` (stylised vector stadium in
Dortmund yellow/black), `img_powertrain_cockpit.jpg` (rendered sports
car on a dyno with holographic HUDs), `img_vibe_eq_cyan.jpg` (neon
wireframe car), `img_visual_funino_pitch.jpg` (flat isometric
children's-football training pitch), `img_visual_kasse_alltag.jpg`
(flat bakery-checkout scene), `img_visual_powertrain_lab.jpg`
(isometric engine test bench), `img_visual_swabia_roundtable.jpg`
(flat conversation scene, “DEUTSCHLAND” map on the wall). Whether each
was AI-generated or hand-drawn is **not** established from the files —
no provenance record exists for any of them, and no EXIF/XMP survives
in any of the 19 bundled files — so they are recorded as illustrations
of unrecorded provenance, not as photographs and not as verified
AI-generated plates (unlike the `chapter_stage` plates in §4/§9, whose
AI provenance is recorded in code). They still render in-app without a
credit line, and they stay out of `LICENSED_SCENE_PHOTOS`, which holds
licensed photographs only.

The eighth file, `ctx_hero_studio.jpg`, is photorealistic: a podcast
studio with a “BERLIN PODCAST” neon sign, “BERLIN DISPATCH” mic flags
and the Fernsehturm through the window. A real photograph and a
photorealistic render cannot be told apart from the pixels, and with
metadata stripped there is no way to tell here — so it stays
**UNVERIFIED** as a photograph (no photographer, no source site, no
licence recorded anywhere in the repo), and stays out of
`LICENSED_SCENE_PHOTOS`.

`SceneStage.kt`
(blob SHA `2165e0068e3f5364307fa081031d2fd38de2be61`, re-verified at `4d251078`; was `b58784c0de40405aed11856f7fd001a1a25055be` at `d5b6f78b`)
still states it explicitly: “The `img_*` plates carry no credit anywhere
in the repo, so they render without one”. All eight file blob SHAs below were re-verified unchanged at `4d251078`.

| File | Blob SHA | Used as |
|---|---|---|
| `ctx_hero_studio.jpg` | `638c900b09bf57c6defd0fa43b1aa72dccadb68d` | Default accent hero art (`HeroArt.kt`); category fallback; placeholder library artwork |
| `img_coaching_pitch.jpg` | `73a5636f7c69fec9894bc276b4fec85472e2b78d` | Safran accent hero art; `TOWN_HALL` scene stage |
| `img_powertrain_cockpit.jpg` | `5e074a8978a43f924da9664b28ce98bd8d33642e` | Zinnober accent hero art; `PARTICLE_TONE_DIAL` scene stage |
| `img_vibe_eq_cyan.jpg` | `32502d453fb3e935a7fa3cd83ca0809e17ad7326` | Lagune accent hero art; `WAVEFORM_RADAR` scene stage |
| `img_visual_funino_pitch.jpg` | `2fe24e6344aa7124a6ad56ce7816559de89b5a4d` | Sport category art; `FUNINO_PITCH_SPLIT` scene stage |
| `img_visual_kasse_alltag.jpg` | `ebe72facde297fec00dfc4cbb14dbd0630a00be7` | Alltag/Gesellschaft category art; `RECEIPT_REGISTER_MORPH` scene stage |
| `img_visual_powertrain_lab.jpg` | `71dc26a7c55ba20861d0cd5f5acd5b426a96dd64` | Auto/Technik category art; `POWERTRAIN_SIGNAL_FLOW` scene stage |
| `img_visual_swabia_roundtable.jpg` | `9ed3df760c04023030cbc617cdedc76563784d3e` | Geschichte/Kultur category art; `MULTI_SPEAKER_TABLE` / `ONBOARDING_LOUNGE` scene stages |

## 4. Bundled images that are not photographs

- `app/src/main/res/drawable-nodpi/hero_editorial_focus.png`
  (blob SHA `c4ba159e82477e1752406b609836dfee7de29e36`, re-verified unchanged at `4d251078`): a drawn brand graphic, not a photograph.
  **CORRECTED 29 Nov 2026:** the old text said it was recorded in
  `TodayJourney.kt` — at `4d251078` no code anywhere in the repo references this file (repo-wide search, 29 Nov 2026). It is an
  **orphan**: still bundled, rendered nowhere. `TodayJourney.kt`
  (blob SHA `a0a646ada7a8c6f241603d7fb3e75ae2db1526a2`, re-verified at `4d251078`; was `7bc3be777a804209a1aa7d9ba3af59fe56a4fab7` at `fe65fe90`) states the Heute cover deliberately carries no photograph
  at all — the cover is typographic. No photo credit applies to the
  file itself; whether to keep shipping an unreferenced 14,554-byte
  asset is a cleanup decision, not a licence question. **Deletion staged 29 Nov 2026 (lane 7) — owed via desktop push; the file is still bundled at this HEAD.**
- `app/src/main/res/drawable-nodpi/chapter_stage0–6.webp` (7 files) and
  `unit_*.webp` (46 unit covers): AI-generated illustrations, credited
  in-app as `Illustration: KI-generiert`. Recorded in `SceneStage.kt`
  (blob SHA `2165e0068e3f5364307fa081031d2fd38de2be61` — “The
  `chapter_stage*` plates are AI-generated illustrations”) and in
  `RoadmapPathScreen.kt`
  (blob SHA `b9070db0c472ba33bbb156b4d5360b9d2839417b`, re-verified at `4d251078`; was `632e9be9c86be5d89858ca2c411b410f4bfe5b48` at `fe65fe90`, `2596633a867747b85ab408ba172a2a6f780417df` at `d5b6f78b`): “Lektions- und Kapitelbilder sind KI-generierte
  Illustrationen.” **CORRECTED 29 Nov 2026:** the old text claimed
  “46 unit covers + `c1x-*` expansion covers” — no `c1x-*` file exists
  at `fe65fe90` (`drawable-nodpi/` lists 72 files: 8 heroes, 3 topic,
  6 character, 7 chapter-stage, 46 unit, `hero_editorial_focus.png`,
  `ic_launcher_mark_letter.png`). The seven `chapter_stage` plates now
  form the second hero set — see §9.
- `app/src/main/res/drawable-nodpi/char_*.webp` (6 character portraits):
  provenance is **not recorded anywhere in the repo** found by search
  (re-checked 29 Nov 2026: the only code reference found is usage in
  `StorySceneView.kt`, which records no provenance). No credit is
  stated here; do not assume they are photographs or illustrations.
- `app/src/main/res/drawable-nodpi/ic_launcher_mark_letter.png`: a brand
  mark (retired launcher icon letter — replaced by the vector section mark in `829d0afc`, file still on disk), not a photograph; no photo credit applies.
- Remote publisher photographs (Explore articles, video posters) are not
  bundled files: each carries its own per-item credit from the provider
  (`imageCreditDe`) and is out of scope for this file.

## 5. Fonts — VERIFIED: SIL Open Font License 1.1

`app/src/main/res/font/` ships six font files, all six referenced by
`app/src/main/java/com/example/ui/theme/Type.kt`
(blob SHA `af9c5f2bffb82623d203cb6caa30ffaa2efbcdf8`, verified at `4d251078`): `SpaceGroteskFamily`, `PlusJakartaSansFamily`,
`JetBrainsMonoFamily`, `SpectralReadingFamily` (regular/medium/semibold).

**Verdict: every file below is licensed under the SIL Open Font License,
Version 1.1 (OFL 1.1).** Evidence, per file, read from the bundled file
itself on 29 Nov 2026 (the TrueType `name` table): nameID 0 (copyright
notice) names the project authors and their upstream repository, and
nameID 14 (licence URL) points at the OFL homepage
(`https://scripts.sil.org/OFL`, or `https://openfontlicense.org` for
Spectral). Each copyright string below matches the header of that
family's upstream `OFL.txt` verbatim (google/fonts `main`,
`ofl/<family>/OFL.txt`, fetched 29 Nov 2026), and each upstream `OFL.txt`
states “This Font Software is licensed under the SIL Open Font License,
Version 1.1.”

| File | Blob SHA | Copyright (nameID 0, verbatim from the file) | Licence URL (nameID 14) | Licence |
|---|---|---|---|---|
| `jetbrains_mono.ttf` | `782d62044b89a4c85489948200b30b8edc00e3e1` | `Copyright 2020 The JetBrains Mono Project Authors (https://github.com/JetBrains/JetBrainsMono)` | `https://scripts.sil.org/OFL` | SIL OFL 1.1 — VERIFIED |
| `plus_jakarta_sans.ttf` | `1f61e250dc577b8f9785bd440d41054a4c7b75a3` | `Copyright 2020 The Plus Jakarta Sans Project Authors (https://github.com/tokotype/PlusJakartaSans)` | `https://scripts.sil.org/OFL` | SIL OFL 1.1 — VERIFIED |
| `space_grotesk.ttf` | `c057ee6d30a1b11d30f3dbdf52c871bb14ad4949` | `Copyright 2020 The Space Grotesk Project Authors (https://github.com/floriankarsten/space-grotesk)` | `https://scripts.sil.org/OFL` | SIL OFL 1.1 — VERIFIED |
| `spectral_medium.ttf` | `3f68b8c56dbe0e7efac6b5468783a4424ce47f3c` | `Copyright 2017 The Spectral Project Authors (https://github.com/productiontype/Spectral)` | `https://openfontlicense.org` | SIL OFL 1.1 — VERIFIED |
| `spectral_regular.ttf` | `3dc172aac303a7a6233a4c2b526be4ed6c1d6964` | `Copyright 2017 The Spectral Project Authors (https://github.com/productiontype/Spectral)` | `https://openfontlicense.org` | SIL OFL 1.1 — VERIFIED |
| `spectral_semibold.ttf` | `2563a12ceeabe96bd2edae1867bd2cd9f5545413` | `Copyright 2017 The Spectral Project Authors (https://github.com/productiontype/Spectral)` | `https://openfontlicense.org` | SIL OFL 1.1 — VERIFIED |

**CORRECTED 29 Nov 2026:** the old table listed `spectral_semibold.ttf`
as blob `2b075cf23b72670b9d270e15a4698d945ba4a18f` — stale. The live blob at `4d251078` is `2563a12ceeabe96bd2edae1867bd2cd9f5545413` (171,516 bytes). The other five blob SHAs were re-verified unchanged.

Honest limits on this verification: a byte-identical match against an
upstream build was NOT established (the bundled files are static
single-weight cuts; upstream distributes variable fonts), so the verdict
rests on the embedded copyright + licence-URL records in the bundled
files and the matching upstream licence text — not on a hash match.
No licence text file is bundled in the repo: the OFL's own condition 2
is satisfied as written, because the copyright notice and the licence
are carried in the files' machine-readable name-table fields (“in the
appropriate machine-readable metadata fields within text or binary
files”), but bundling the full OFL 1.1 text (e.g. under
`app/src/main/res/raw/`) would still be the belt-and-braces step — it is
open, not done in this revision.

Non-licence observation (29 Nov 2026): `space_grotesk.ttf`'s nameID 1
reads “Space Grotesk Light” — the bundled file is the Light cut, while
`Type.kt` uses it at Normal/Medium/SemiBold/Bold weights. That is a
visual-weight question for the type owner, not a licence problem.

## 6. Software

- whisper.cpp (`app/src/main/cpp/whisper.cpp`) — MIT License, see its
  LICENSE file. (Already stated in the repo `LICENSE`; repeated here
  only as a pointer.)
- Material Symbols / Material Icons (Google, Apache License 2.0) —
  used for the Werkzeuge icon tiles and other UI icons via the
  androidx compose material-icons-extended library. No attribution in
  the UI required by the licence; recorded here for completeness.
  (4 Dec 2026, Instinct.)

## 7. Legal texts that cite this file — wording gaps recorded

- `docs/legal-pages/privacy.html` §5 (blob SHA `5e82a8e097e1f31400cf9336cfc2cbe65923c671`, re-verified at `4d251078`; was `fa05d92a70bc6398a2be773423509291c11e3fa8` at `fe65fe90`) says the app's photo sources (Pixabay) are “frei
  lizenziert” and points the reader at “CREDITS” in the app. That
  blanket claim is **UNVERIFIED**: no per-photo licence record backs it
  (see §1–§3, including the Pixabay-eras note in §1).
  **Update 29 Nov 2026 (base HEAD `38fa0dc3`):** 3 of the 19 bundled
  photographs are now verified (§1: academic CC0, culture Pixabay free
  licence, science CC0) — but the blanket claim is still unbacked as a
  blanket: 16 of 19 remain unverified, and §3's seven illustrations are
  not photographs at all. The legal texts could now name the three
  verified photos specifically; that wording edit belongs to the legal
  texts' owning lane, not this one.
- `app/src/main/java/com/example/legal/LegalDocumentScreen.kt`
  (blob SHA `0e22274409d4f8df4f70f20c51a5a796f11f2864`, re-verified at `4d251078`; was `00e169a9af072e3acbabd47fb806765ed3bd519d` at `d5b6f78b`) says the same sources are “CC0/Open Source”. The two legal
  texts therefore word the licence claim differently (“frei lizenziert”
  vs “CC0/Open Source”), and neither wording is backed by a per-photo
  record in the repo.
- **NEW GAP (29 Nov 2026):** the legal screen's sentence reads “Die von
  der App genutzten Fotoquellen (Pixabay) und Sprachmodelle (whisper.cpp,
  CC0/Open Source) sind frei lizenziert” — the parenthetical attaches
  “CC0/Open Source” to whisper.cpp, but whisper.cpp is MIT-licensed
  (see §6 and the repo `LICENSE`). The “CC0” is wrong for whisper.cpp,
  and for the Pixabay photos it is only correct for pre-9-January-2019
  uploads (see §1) — per-photo dates are unknown, so it is unverified
  there too. Both legal texts also still point the reader at “CREDITS”
  (uppercase) while the file is lowercase `credits.md` and the in-app
  entry is Profil → “Bildnachweise” — a wording mismatch, cosmetic.
- **SUPERSEDED 29 Nov 2026 — the old “no code reads this file” claim:**
  at HEAD `d5b6f78b` no code in the repo read this file. That is no
  longer true. `LegalDocumentScreen.kt` now loads it
  (`loadCreditsMarkdown`, `resources.openRawResource(R.raw.credits)`)
  and renders it line by line as the “Bildnachweise” document, reached
  from Profil via the existing legal route; `CreditsReaderTest.kt`
  (7 tests) covers the load. The Explore “QUELLEN & LIZENZEN” card
  (`ExploreScreen.kt`) still lists content providers and opens them at
  the provider; it does not list photo credits — this file, surfaced
  under “Bildnachweise”, is now the in-app photo-credit surface.

## 8. What would verify the UNVERIFIED rows

For each photograph in §1–§3, the owner (or whoever sourced the file)
adds, per file: the source photo page URL, the photo ID, the
photographer name as shown on the source page, the publish date, and
the licence name as stated on that page — then this file is updated to
cite those values instead of the UNVERIFIED marker. The publish date
matters: for Pixabay it decides which of the three licence eras (§1)
applies. Until then, no source URL or licence may be added from memory
or guesswork. §5 (fonts) no longer needs this: the licences were
verified from the files themselves on 29 Nov 2026.

**Done 29 Nov 2026 (base HEAD `38fa0dc3`):** 3 of the 19 are verified
(§1: academic, culture, science) by the method recorded there — visual
identity of the bundled file against an independently attributed copy
of the same photograph, plus at least two independent attributions of
photographer + licence. Still owed: the 5 remaining heroes (§1: legal,
business, politics — corroborated but not verified — psychology,
environment), the 3 topic photos (§2), and the provenance of the 7
illustrations + the photorealistic `ctx_hero_studio.jpg` (§3). Note the
method limit found in this lane: `pixabay.com` itself is blocked for
direct fetch in this workspace, so a Pixabay page URL + photo ID +
licence can only be established when independent pages cite them — the
owner (or a machine with Pixabay access) can close the remaining five
heroes faster by opening the Pixabay pages directly.

## 9. The second hero set — the seven `chapter_stage` illustrations

**What it is.** The second hero set is `SECONDARY_HEROES` in
`app/src/main/java/com/example/ui/components/DomainHeroes.kt`: the seven
bundled `chapter_stage0–6.webp` illustrations, in declared order, each
with the credit `Illustration: KI-generiert`. Deterministic rotation by
context key is provided by `secondaryHero(contextKey)` (same
`String.hashCode()` scheme as `variedHero`). It is deliberately a
separate pool from the eight photos: photo credits and illustration
credits must never mix, and `DOMAIN_HERO_LIST` stays exactly the eight
photos (pinned by `DomainHeroRotationTest`).

**Where it comes from / licence.** The plates are AI-generated
illustrations produced for this app (see §4: `SceneStage.kt`,
`RoadmapPathScreen.kt`). No third-party photograph, no photographer to
credit, no stock licence to clear. They already render in-app — as
`SceneStage` key art and as the Roadmap stage header — always with the
credit `Illustration: KI-generiert`, and that same credit travels with
each hero in the new pool. The 46 `unit_*` covers are not in the pool:
each belongs to one unit, so they are not generic covers.

**What it is not.** No new photograph was sourced, downloaded or
licensed in this lane, and no new image file is staged: the governing
direction (redesign directive, inventory G6) is that owner-licensed
photos are needed and lanes do not source, download or commit photos.
The two governing art-direction reference screenshots in
`docs/design/assets/` (`dweller-editorial-reader.jpg`,
`natgeo-adaptive-board.jpg`) are NOT usable as heroes and are NOT in
this pool: they are screenshots of third-party products (Dweller, National
Geographic) kept as design references, and the governing doc states
external references “are inspiration, not templates to copy … Do not
treat any of them as an asset to ship.” A second set of eight licensed
photographs — including a true rhetoric photograph to replace the
best-fit `RHETORIK → CULTURE_ARTS` mapping (§1) — still needs the owner
to source and license the photos and record per file the source URL,
photo ID, photographer, publish date and licence (§8). Until that
happens, this seven-illustration set is the complete verifiable second
set.

**Wiring status.** No call site is wired to `secondaryHero` yet — that is
deliberate: choosing where an illustration cover replaces a photo cover
(Entdecken covers / session art) is a UI decision for the owning lane.
The pool, the rotation and the credit are ready to use through the
existing `DomainHeroBand` / `DsPhotoThumb` / `ImageCredit` components,
which render any `DomainHero` with its credit.

## Sources consulted (base HEAD `4d251078`, 29 Nov 2026; first verified at `fe65fe90`, re-verified at `4d251078`)

- `LICENSE` (blob SHA `8d5bdd0d9400dfde6ce22775044c0b9df182bb37`) — cites
  this path for “Fonts and image sources … (Pixabay photos)”.
- `app/src/main/java/com/example/ui/components/DomainHeroes.kt`
  (`0557dc6a3f0d2bd0dac26dcab40e132306b970a4`) — the eight heroes and their in-app credit strings; `pillarHero` `RHETORIK` mapping at :164 (merged file: D7 branches preserved, second set added).
- `app/src/main/java/com/example/ui/theme/HeroArt.kt`
  (`4a74a6b88bb347a2e1246fc6b2c883b201463b1c`) — §3 photos as “real
  bundled photography”.
- `app/src/main/java/com/example/ui/ds/SceneStage.kt`
  (`2165e0068e3f5364307fa081031d2fd38de2be61`) — chapter plates as
  AI-generated; `img_*` plates carry no credit anywhere in the repo;
  `sceneKeyArtCredit` renders `Illustration: KI-generiert`.
- `app/src/main/java/com/example/ui/screens/RoadmapPathScreen.kt`
  (`b9070db0c472ba33bbb156b4d5360b9d2839417b`) — lesson/chapter images as
  AI-generated illustrations; `Illustration: KI-generiert` credit.
- `app/src/main/java/com/example/ui/screens/TodayJourney.kt`
  (`a0a646ada7a8c6f241603d7fb3e75ae2db1526a2`) — Heute cover is
  typographic, deliberately no photograph; the device screenshot showed
  a laboratory stock photo over a reading lesson.
- `app/src/main/java/com/example/ui/components/DsTopicInterestCard.kt`
  (`96e87279aca85765c7aa388f7268a00c9146be37`) — §2 photos rendered
  without a credit line.
- `app/src/main/java/com/example/ui/theme/Type.kt`
  (`af9c5f2bffb82623d203cb6caa30ffaa2efbcdf8`) — all six font files
  referenced.
- `app/src/main/java/com/example/legal/LegalDocumentScreen.kt`
  (`0e22274409d4f8df4f70f20c51a5a796f11f2864`) — loads and renders this
  file (`loadCreditsMarkdown`, `R.raw.credits`); Profil “Bildnachweise”;
  the “CC0/Open Source” wording at :57.
- `app/src/test/java/com/example/ui/components/DomainHeroRotationTest.kt`
  (`ba5a5986345a864025e7b5a3b85670400cae6487`) — pins `DOMAIN_HERO_LIST` at 8; +3 tests (second set, `RHETORIK` mapping).
- `docs/changes/2026-11-25-goal-knob-interest-image-cards.md`
  (`c10f9625ecf2914109b29305f69bdfacbc443dfb`) — §2 photos as “real
  photos from the existing Pixabay source set”.
- `docs/legal-pages/privacy.html`
  (`5e82a8e097e1f31400cf9336cfc2cbe65923c671`) and
  `app/src/main/java/com/example/legal/LegalDocumentScreen.kt`
  (`0e22274409d4f8df4f70f20c51a5a796f11f2864`) — the legal licence claims.
- `docs/design/governing-art-direction-2026-11-29.md`
  (`993b4b91772ccea691dd01a4a6f624a4f473f581`) — the two reference
  screenshots are design references, not assets to ship.
- Directory listings at HEAD `fe65fe90`: `app/src/main/res/drawable-nodpi/`
  (72 files: 8 heroes, 3 topic, 6 character, 7 chapter-stage, 46 unit,
  `hero_editorial_focus.png`, `ic_launcher_mark_letter.png`),
  `app/src/main/res/drawable/` (19 files),
  `app/src/main/res/font/` (6 files), `app/src/main/res/raw/` (10 files;
  no uppercase `CREDITS.md` — it no longer exists at this HEAD).
- Font binaries read live at HEAD (29 Nov 2026): the six `res/font/`
  files were downloaded and their TrueType `name` tables parsed
  (nameID 0 copyright, nameID 14 licence URL); sizes match the repo
  listing exactly. Upstream licence texts fetched 29 Nov 2026 from
  google/fonts `main` (`ofl/spectral/OFL.txt`,
  `ofl/plusjakartasans/OFL.txt`, `ofl/spacegrotesk/OFL.txt`,
  `ofl/jetbrainsmono/OFL.txt`): each states “licensed under the SIL
  Open Font License, Version 1.1”, with copyright headers matching the
  embedded nameID 0 strings verbatim.
- Pixabay licence eras checked 29 Nov 2026 (Pixabay Content License /
  terms summaries and independent reviews): CC0 before 9 Jan 2019,
  Pixabay License 9 Jan 2019 – 17 Apr 2023, Pixabay Content License
  from 17 Apr 2023.
- Photo-licence verification, 29 Nov 2026 (base HEAD `38fa0dc3`): all 19
  bundled files downloaded from main and viewed; no EXIF/XMP in any of
  them. Verification sources for the three VERIFIED heroes (all URLs
  verbatim as cited by the attributing pages):
  `https://pixabay.com/photos/george-peabody-library-1629308/`,
  `https://pixabay.com/photos/cinema-curtain-theater-film-4609877/`,
  `https://pixabay.com/photos/scientist-drugstore-microscope-2141259/`
  (older pages cite the `/en/` variant);
  `https://www.thecourieronline.co.uk/term-two-terrors-how-to-combat-the-blues-as-winter-closes/`
  (academic page URL + Falkenpost);
  `https://www.kayak.com.au/news/most-gorgeous-libraries/`,
  `https://books.org/blog/beautifullibraries/`,
  `https://ilovelibraries.org/article/video-chat-library-these-webcam-backdrops/`
  (Falkenpost via Pixabay);
  `https://midnightsignals.net/photo-credits`,
  `https://www.storyboardthat.com/storyboards/dzepeda12/breaburn`,
  `https://www.enterprisetimes.co.uk/2022/03/18/keyedin-to-relaunch-updated-and-upgraded-manufacturing-erp/movie-theater-4609877_1280/`
  (culture: onkelglocke / Andreas Glöckner, Pixabay free licence);
  `https://cdn.statically.io/wp/t/relief-medical-hospital/0.3.1/README.txt`,
  `https://buildyourgolfcart.com/blog/ever-sold-golf-carts-scientists/`
  (science: luvqs, CC0 1.0);
  `https://ieu-monitoring.com/editorial/insight-eu-environment-monitoring-23-november-2022/394692?utm_source=ieu-portal`
  (luvqs credit, corroboration);
  `https://www.educheck.de/fitnesstrainer-ausbildung-hannover`
  (politics copy, filename `hanover_kookay_pixabay.jpg` — corroboration
  only, NOT verification). Visual-identity copies fetched 29 Nov 2026:
  tourisme64.com `theatre-credit-onkelglocke-pixabay-4.jpg` (culture),
  buildyourgolfcart.com `scientist-2141259_960_720-300x200.jpg` and
  wroclaw.pl `lekarz-naukowiec-pixabay.jpg` (science), danybon.com
  `falkenpost-george-peabody-library-1629308_1280-1140x570.jpg`
  (academic). Method limits recorded in §1: `pixabay.com` blocked for
  direct fetch in this workspace; web.archive.org returned 403 for the
  academic Pixabay page; no Pixabay page was opened directly. Passage
  ids/domains read live from `app/src/main/assets/c1_reading_passages.json`
  (16 passages, 16 distinct domains), `c1_reading_passages_expansion.json`
  (4), `c1_reading_passages_long.json` (4), and
  `app/src/main/java/com/example/domain/model/UnitReadingPassage.kt`
  (all unit passages `GENERAL_C1`).
- Repo-wide code searches at HEAD for `Pixabay`, `Foto:`,
  `photographer`, `credit`, `CREDITS`, `openRawResource`, `OFL`,
  `hero_editorial_focus`, `chapter_stage`, `char_learner`: no per-photo
  source URL, photo ID, publish date or licence text was found for any
  bundled photograph; no provenance record was found for `char_*`.

## 8. Vocabulary lists (4 Dec 2026, Instinct)

- Erweiterte Vokabelkarten (`c1_vocab_ext_*.json`): die Wortauswahl nutzt
  die Häufigkeitsliste FrequencyWords von Hermit Dave (hermitdave/FrequencyWords,
  aus OpenSubtitles abgeleitet), Lizenz CC BY-SA 4.0.
- Bedeutungen (englische Glossen): Wiktionary, deutsche Ausgabe, über
  kaikki.org (Wiktionary-Mitwirkende), Lizenz CC BY-SA 4.0.
- Beispielsätze: Tatoeba (tatoeba.org), von den Tatoeba-Mitwirkenden;
  Autor und Quell-URL stehen je Karte in den Feldern exampleAuthor und
  exampleUrl, Lizenz CC BY 2.0 FR (einzelne Sätze CC0 1.0). Einzelne
  Beispiele stammen aus dem deutschen Wiktionary (CC BY-SA 4.0). Die
  Satzauswahl erfolgte automatisch und ist nicht muttersprachlich
  geprüft; bei Batch 009 sind auch die Glossen automatisch übernommen
  und ungeprüft.

## 9. Übungsaufgaben aus echten Texten (4 Dec 2026, Instinct)

- Lesen (Satzergänzung, Zuordnung): Absätze aus der deutschen Wikipedia,
  Lizenz CC BY-SA 4.0. Autorinnen und Autoren stehen in der
  Versionsgeschichte des jeweiligen Artikels; die Aufgabe nennt Artikel,
  Version und Link bei jeder Aufgabe. Die Texte wurden automatisch zu
  Aufgaben umgebaut (gekürzt, Sätze entfernt).
- Diktat: Sätze von Tatoeba-Mitwirkenden (CC BY 2.0 FR) mit den
  Aufnahmen derselben Mitwirkenden (CC BY 4.0). Autor, Satz-Link und
  Lizenz stehen bei jedem Satz nach dem Prüfen.
