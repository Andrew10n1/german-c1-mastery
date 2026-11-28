# Credits — German C1 Mastery

> **Status (28 Nov 2026, base HEAD `d5b6f78b`): this file was created because
> `LICENSE` points here (`app/src/main/res/raw/CREDITS.md`) and the file did
> not exist. Every provenance claim below is taken from repo evidence only.
> Anything marked **UNVERIFIED** has no per-item source record in the repo:
> no Pixabay page URL, no photo ID and no licence text is recorded for any
> bundled photograph anywhere in the repo, so none is stated here. Do not
> treat the in-app credit strings as verified licences — they are code
> strings, not checked against the source site.

## 1. The eight domain-hero photographs — UNVERIFIED

The eight photographs in `app/src/main/res/drawable-nodpi/img_reader_hero_*.jpg`,
declared as the single shared set in
`app/src/main/java/com/example/ui/components/DomainHeroes.kt`
(blob SHA `c3d78ef85456c64943bce135d12772ed1477bcac`). The credit line shown
in-app is quoted verbatim from that file. The Pixabay username in each line
is a string in code only: the repo records no Pixabay photo page URL, no
photo ID, no upload date and no licence for any of the eight, so the
photographer attribution and the licence are both **UNVERIFIED**.

| Domain key | File | Blob SHA | In-app credit (verbatim) | Status |
|---|---|---|---|---|
| `ACADEMIC_RESEARCH` | `img_reader_hero_academic.jpg` | `7f25b41d47f2ce948f0518857b0cf0b50ff1b4b6` | `Foto: Falkenpost · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `LEGAL_ADMINISTRATIVE` | `img_reader_hero_legal.jpg` | `e96a7b79eb78473aa02b1c6e0e0b4d16c29b1cda` | `Foto: Tama66 · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `BUSINESS_CORPORATE` | `img_reader_hero_business.jpg` | `e65bcf0d72470ac95e74ac2996b8dddfda4a77bf` | `Foto: mwitt1337 · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `POLITICS_SOCIETY` | `img_reader_hero_politics.jpg` | `b0bf88b542da8978c72b94e5d4aa466dcd528eba` | `Foto: Kookay · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `CULTURE_ARTS` | `img_reader_hero_culture.jpg` | `1d1fbf05c9a77760866949da97ac2c51149b82df` | `Foto: onkelglocke · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `SCIENCE_TECHNOLOGY` | `img_reader_hero_science.jpg` | `f1b95e6ae569f5d697c2c6f3121e3f449ace39df` | `Foto: luvqs · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `PSYCHOLOGY_SOCIETY` | `img_reader_hero_psychology.jpg` | `577de9fa0864f6754024af3caf76fd9ad5ee08db` | `Foto: JESHOOTS-com · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |
| `ENVIRONMENT_URBAN` | `img_reader_hero_environment.jpg` | `ec0e0f35f9485c0afd16aea3829b83b81ea024ba` | `Foto: Pexels · Pixabay` | UNVERIFIED — username string only; no source URL or licence in repo |

Note on the last row: the credit string records the photographer name as
`Pexels`, with `Pixabay` as the source platform. That is what the code says;
the repo does not resolve whether the photo came from Pexels or Pixabay, so
this row is UNVERIFIED on both counts.

## 2. Other bundled photographs described as Pixabay-sourced — UNVERIFIED, no photographer recorded

`app/src/main/res/drawable-nodpi/topic_*.jpg`, used by the interest cards
(`app/src/main/java/com/example/ui/components/DsTopicInterestCard.kt`,
blob SHA `8d8a180466ee197dc6a9272a78389f95dd8061d5`):

| File | Blob SHA | What the repo records |
|---|---|---|
| `topic_technologie.jpg` | `ca59a19562f8d041646224768ea66b7f4439d9db` | `docs/changes/2026-11-25-goal-knob-interest-image-cards.md` (blob SHA `c10f9625ecf2914109b29305f69bdfacbc443dfb`) calls these “real photos from the existing Pixabay source set”. No photographer name, no source URL, no licence is recorded for any of the three. |
| `topic_gesellschaft.jpg` | `2c211e27f67b9f41ef0a608e3cbd683b04be14e2` | Same as above. |
| `topic_sport.jpg` | `bf6a5b4107ab5a591271fa824599b491c90be092` | Same as above. |

Gap recorded here, not fixed: `DsTopicInterestCard.kt` renders these three
photos with **no credit line at all** (no `ImageCredit` in that component),
unlike the eight heroes in §1, which always render with their credit.

## 3. Other bundled photographs with no credit recorded anywhere in the repo — UNVERIFIED

`app/src/main/res/drawable/*.jpg`. `HeroArt.kt`
(blob SHA `4a74a6b88bb347a2e1246fc6b2c883b201463b1c`) describes them as “real
bundled photography, never generated decoration”, but records no
photographer, no source site and no licence for any of them. `SceneStage.kt`
(blob SHA `b58784c0de40405aed11856f7fd001a1a25055be`) states it explicitly:
“The `img_*` plates carry no credit anywhere in the repo, so they render
without one”. All eight are therefore **UNVERIFIED** and render in-app
without a credit line.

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
  (blob SHA `c4ba159e82477e1752406b609836dfee7de29e36`): a drawn brand
  graphic, not a photograph. Recorded in `TodayJourney.kt`
  (blob SHA `8ac3464fb64a542c58ff25544616566637b7fd9b`): “The file is a
  drawn graphic (dark ground, lime arc, 1600x640), not a photograph, so
  no photo credit applies”. No photo credit applies.
- `app/src/main/res/drawable-nodpi/chapter_stage0–6.webp` and
  `unit_*.webp` (46 unit covers + `c1x-*` expansion covers): AI-generated
  illustrations, credited in-app as `Illustration: KI-generiert`.
  Recorded in `SceneStage.kt` (“The `chapter_stage*` plates are
  AI-generated illustrations”) and in `RoadmapPathScreen.kt`
  (blob SHA `2596633a867747b85ab408ba172a2a6f780417df`):
  “Lektions- und Kapitelbilder sind KI-generierte Illustrationen.”
- `app/src/main/res/drawable-nodpi/char_*.webp` (6 character portraits):
  provenance is **not recorded anywhere in the repo** found by search.
  No credit is stated here; do not assume they are photographs or
  illustrations.
- Remote publisher photographs (Explore articles, video posters) are not
  bundled files: each carries its own per-item credit from the provider
  (`imageCreditDe`) and is out of scope for this file.

## 5. Fonts — licence NOT recorded in the repo

`app/src/main/res/font/` ships six font files. The repo records no licence
file or licence statement for any of them, so no licence is claimed here
— the licence of each font is **UNVERIFIED** until the owner adds the
licence text that came with the file.

| File | Blob SHA |
|---|---|
| `jetbrains_mono.ttf` | `782d62044b89a4c85489948200b30b8edc00e3e1` |
| `plus_jakarta_sans.ttf` | `1f61e250dc577b8f9785bd440d41054a4c7b75a3` |
| `space_grotesk.ttf` | `c057ee6d30a1b11d30f3dbdf52c871bb14ad4949` |
| `spectral_medium.ttf` | `3f68b8c56dbe0e7efac6b5468783a4424ce47f3c` |
| `spectral_regular.ttf` | `3dc172aac303a7a6233a4c2b526be4ed6c1d6964` |
| `spectral_semibold.ttf` | `2b075cf23b72670b9d270e15a4698d945ba4a18f` |

## 6. Software

- whisper.cpp (`app/src/main/cpp/whisper.cpp`) — MIT License, see its
  LICENSE file. (Already stated in the repo `LICENSE`; repeated here
  only as a pointer.)

## 7. Legal texts that cite this file — wording gaps recorded

- `docs/legal-pages/privacy.html` §5 (blob SHA
  `fa05d92a70bc6398a2be773423509291c11e3fa8`) says the app's photo sources
  (Pixabay) are “frei lizenziert” and points the reader at “CREDITS” in
  the app. That blanket claim is **UNVERIFIED**: no per-photo licence
  record backs it (see §1–§3).
- `app/src/main/java/com/example/legal/LegalDocumentScreen.kt`
  (blob SHA `00e169a9af072e3acbabd47fb806765ed3bd519d`) says the same
  sources are “CC0/Open Source”. The two legal texts therefore word the
  licence claim differently (“frei lizenziert” vs “CC0/Open Source”),
  and neither wording is backed by a per-photo record in the repo.
- At HEAD `d5b6f78b` no code in the repo reads this file: a repo-wide
  search for `openRawResource` returns zero hits, so nothing loads
  `R.raw.credits` in-app. The Explore “QUELLEN & LIZENZEN” card
  (`ExploreScreen.kt`) lists content providers and opens them at the
  provider; it does not list photo credits. Creating this file fills
  the path `LICENSE` points to; surfacing it in-app is still open work.

## 8. What would verify the UNVERIFIED rows

For each photograph in §1–§3, the owner (or whoever sourced the file)
adds, per file: the source photo page URL, the photo ID, the
photographer name as shown on the source page, and the licence name as
stated on that page — then this file is updated to cite those values
instead of the UNVERIFIED marker. Until then, no source URL or licence
may be added from memory or guesswork. For §5, add the licence text
that was distributed with each font file.

## Sources consulted (base HEAD `d5b6f78b`, 28 Nov 2026)

- `LICENSE` (blob SHA `8365afc4a14b2bd94dcae805f9ce8b442072a67c`) — cites
  this path for “Fonts and image sources … (Pixabay photos)”.
- `app/src/main/java/com/example/ui/components/DomainHeroes.kt`
  (`c3d78ef85456c64943bce135d12772ed1477bcac`) — the eight heroes and
  their in-app credit strings.
- `app/src/main/java/com/example/ui/theme/HeroArt.kt`
  (`4a74a6b88bb347a2e1246fc6b2c883b201463b1c`) — §3 photos as “real
  bundled photography”.
- `app/src/main/java/com/example/ui/ds/SceneStage.kt`
  (`b58784c0de40405aed11856f7fd001a1a25055be`) — chapter plates as
  AI-generated; `img_*` plates carry no credit anywhere in the repo.
- `app/src/main/java/com/example/ui/screens/RoadmapPathScreen.kt`
  (`2596633a867747b85ab408ba172a2a6f780417df`) — lesson/chapter images as
  AI-generated illustrations.
- `app/src/main/java/com/example/ui/screens/TodayJourney.kt`
  (`8ac3464fb64a542c58ff25544616566637b7fd9b`) — `hero_editorial_focus`
  as a drawn graphic, not a photograph.
- `app/src/main/java/com/example/ui/components/DsTopicInterestCard.kt`
  (`8d8a180466ee197dc6a9272a78389f95dd8061d5`) — §2 photos rendered
  without a credit line.
- `docs/changes/2026-11-25-goal-knob-interest-image-cards.md`
  (`c10f9625ecf2914109b29305f69bdfacbc443dfb`) — §2 photos as “real
  photos from the existing Pixabay source set”.
- `docs/legal-pages/privacy.html`
  (`fa05d92a70bc6398a2be773423509291c11e3fa8`) and
  `app/src/main/java/com/example/legal/LegalDocumentScreen.kt`
  (`00e169a9af072e3acbabd47fb806765ed3bd519d`) — the legal licence claims.
- Directory listings at HEAD: `app/src/main/res/drawable-nodpi/`
  (72 files), `app/src/main/res/drawable/` (19 files),
  `app/src/main/res/font/` (6 files), `app/src/main/res/raw/` (9 files,
  no `CREDITS.md` — confirmed missing before this file was written).
- Repo-wide code searches at HEAD for `Pixabay`, `Foto:`,
  `photographer`, `credit`, `CREDITS`, `openRawResource` and `OFL`:
  no per-photo source URL, photo ID or licence text was found for any
  bundled photograph or font.
