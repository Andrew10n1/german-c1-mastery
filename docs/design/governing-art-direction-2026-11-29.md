> Superseded by [DESIGN.md](DESIGN.md) (3 Dec 2026, Instinct). Kept only because `credits.md` cites it; colour and palette text below is outdated.

# Governing art direction — German C1 Mastery (29 Nov 2026)


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **Photos landed.** The two reference photos this document links to were pushed by the user
  at `eaca91c0` (29 Nov 2026, "docs: add governing art direction reference photos") and both
  were verified downloadable on `main` (SHAs `3945c9ef…` / `ff56b80e…`; bytes differ from the
  staged copies — recompressed on export, presumably). The image links in this document now
  resolve; no broken-link note is needed.

**Status: GOVERNING.** This document is the art direction for the German C1 Mastery
redesign, as sent by the user on 29 Nov 2026 at 01:01 CET. It is a requirements
document: it defines the visual direction through actual visual decisions, screen
composition, learning interactions, and concrete transformations of the existing UI.
It is reproduced here faithfully from the user's message — it is the requirement,
not a summary of it.

**Implemented by:** `docs/design/redesign-directive-2026-11-29.md` (the repo-specific
redesign directive the message's closing paragraph offered; written from this
message). Where the directive and this message disagree, this message governs.

**Reference photographs:** the two photographs attached to the user's message are
stored with this document, unaltered, under `docs/design/assets/`:

- [`assets/dweller-editorial-reader.jpg`](assets/dweller-editorial-reader.jpg) —
  the "Dweller" editorial article reader (see §1).
- [`assets/natgeo-adaptive-board.jpg`](assets/natgeo-adaptive-board.jpg) —
  the National Geographic adaptive app board (see §2, Entdecken).

**External references:** the message embeds many reference images from Dribbble,
Behance, magazine and publisher apps. They are kept in this document as links only
— they are inspiration, not templates to copy, and they are **not** downloaded into
the repo (copyright / licensing). Do not treat any of them as an asset to ship.

---

You're right. The previous response was a design philosophy, not a design direction.
It could be applied to almost any learning app. The German C1 Mastery redesign needs
to be defined through actual visual decisions, screen composition, learning
interactions, and concrete transformations of the existing UI.

## 1. The actual visual direction

The app should feel like a combination of:

- An editorial language publication: sophisticated typography, carefully composed
  layouts, beautifully presented German content.
- A modern learning instrument: information visualized to make language patterns
  understandable.
- An immersive media product: audio, video, articles, and photography treated as
  content, not thumbnails inside generic cards.

![Editorial Inspired Web Typography by Andrea Olsson on Dribbble](https://images.openai.com/static-rsc-4/A8Z4daK5W5QXbjNlP0Yh6aDdF5n7y-s_jyXxdE_YhhFBBczRuGfhHyMk0EHABqGpHVTVjYj8S7_EDDsoq0ktiOgCt8GKwU6oY3y4K1zBl2h--8W1Pwn1-6traydpAk8okPJJs3MaMJWQPaDm1BO66jAoCbowmWUnhGnvdeW3MFlVJyZ0APEOXN8IQo4pJLHA?purpose=fullsize)
![RSS Application for your site by Flatstudio on Dribbble](https://images.openai.com/static-rsc-4/ZNWRc3pT5_kzitMlP6lzZpGrMVssI5j8N8u85oRrXTIzN4VPIK3DNgkStAZqMNlIfp0nzBVrB6KWJ5QdJAkds0fv3cpJQipsiKHd9w5QyZjgTUngbEUbmt13oq1m5KpUDcxnZtbAVHaWlkrDFUeGusvQJ0EPwPEfT9e5zuNtnmPmqfX5K5cOqZ18Of0JA9e3?purpose=fullsize)
![Rebranding Focus Lab | Focus Lab®](https://images.openai.com/static-rsc-4/5Y1NcNonWIbZC0ylM6z9hAPopoxgNHbPeOOCTL7ewXwjIuIVc3XscEY-iIx1jNttiqEyzkFpWHa-tSChILbcY-RF08nH63m2uPrWNZRzBhVp-Ec9amcJlGCZy2ztC06HNP_YzwS6oQROUgSURt3G8mPcfoCxYU-wABO1glNz5K6g1jD_E260qNwotc-YStet?purpose=fullsize)

Visual inspiration for the art direction, not templates to copy.

![Dweller editorial article reader — two phone screens on deep ink: full-bleed deep-blue 3D point-cloud imagery of ancient catacombs, large white serif headline "Exploring the Depths: A dive into 3D models of ancient catacombs.", dateline, short deck text, a "READ ARTICLE" pill, and the article body with small serif text and a "Key Discoveries and Methodological Advances" subhead. Minimal chrome; the photography and the headline are the interface.](assets/dweller-editorial-reader.jpg)

*The Dweller editorial article reader — the reference for the editorial side of the
direction: full-bleed imagery, deep ink, a large expressive serif headline, minimal
chrome. (Photograph attached to the governing message; stored in
`assets/dweller-editorial-reader.jpg`.)*

### Design characteristics

| Element | Actual direction |
| ----------- | -------------------------------------------------------------------- |
| Background | Deep ink, not flat black |
| Layout | Asymmetric editorial composition, not equal-sized card grids |
| Typography | Large expressive serif headlines, precise sans-serif UI |
| Content | German language is the visual centerpiece |
| Images | Large cinematic crops, not tiny thumbnails |
| Color | Restrained accent colors, used to convey meaning |
| Information | Visualized through timelines, sentence structures, maps and diagrams |
| Navigation | Quiet, unobtrusive |
| Cards | Used only when content genuinely requires separation |
| Motion | Interaction-driven, demonstrating a transformation or state |
| Density | Variable. Spacious for reading, information-rich for exercises |

## 2. What the screens should actually look like

### HEUTE: a personal learning editorial

Not:

> Good morning → 5 cards → streak → statistics → recommended lessons.

Instead, the screen should feel like an issue prepared specifically for today's learner.

![The Atlantic App—A Mobile Revival – Lickability](https://images.openai.com/static-rsc-4/nErO1VQsxc-ncMVOrYJoEVd-CgZVfNQBFY179I6TGOpkTJVG6QKTEyQ6Ea2cchvDibbTZv9AK9FMhdEt8WMnmg5W2iJLDIexYbu536_FKIRNbte95IlaOHxaBF7-GiveK1NkJbRcVw8v-21BDBr70QtH76rUZ3e4JOkCUDGN7vUZP3NI98DcJAUgm9XVjJkw?purpose=fullsize)
![No-code Mobile Apps for News Publishers | Quintype](https://images.openai.com/static-rsc-4/0IWyD56r-fxxDA5GM8QQar00zeH7zc0tmc8z9-sFH9ZdADEjtqk1AZxyaRpB1Q84bvGSrMS7zeuo6fgoW6usvwZ6MfTTfd8sKFUTxNwBu6l1RU6tKswWmHwSIj9OOePvMSGLiLEBc0n38WMMbHnLbgFHH9e54bqueO6rYEGOfbHKG7ALfFXwD4x1kjlhZ2bV?purpose=fullsize)
![Getting Accepted to Parsons, Pratt, SAIC and SCAD with Scholarships | by Najeong Im | Medium](https://images.openai.com/static-rsc-4/E3qwEKhu_d1Jf57JNUjWq5x5CK7lw3D0dGik2PhJLymDbotJ-sPVtIpS49vNY0RbtzJkZkIkTLQjsDsvRupuB2Pt9QM9SLUpCtdzFC8-5ZjkC6yQOG2UMUxtosxoZUrJQcsO2s1gFExB-Vi-I9UMzuJmC0P8FVUZv5VEPSO7hvL5SjFZsMGwcmw0WTl_BE1t?purpose=fullsize)
![Vogue Polska App — Panowie Pro](https://images.openai.com/static-rsc-4/pd5-0vM0zeayA3-yg-Zzm9K1ZRr-4fmIPNHJ8Dbb1nWkJZKi9cnz8XESgctTlDoi2OrrbldlAoBAPbA-nrPBbT1hU0Ibmc9WW3tT32f2ZkXch2LiDHhIX3yLii4OxQioqwJIxXTGIO4zyKuTOZ7SYSX1ZDXbE6W8depNJcNuP88FeyXb9FfcXLBFkRdiAWSJ?purpose=fullsize)
![The Atlantic iOS App - The Shorty Awards](https://images.openai.com/static-rsc-4/8SC5BcFlRJA0HFz503U_r3NDiKP4VC4-QONFDHQ_fje3wRpVmhRhg8X-TklFKZRp9VhpLp5mjTkSi1WYEsuP_F_uvTPesaDsDXlVgDGCgCqv9jUkl3vKJx3IzviCFlrULO0ur5n2jGwinHYAndurVaKaZZ9Vq_22hF19EoSneS82JkM4dW5PRHxLrf_aVL_V?purpose=fullsize)
![RSS Application for your site by Flatstudio on Dribbble](https://images.openai.com/static-rsc-4/ZNWRc3pT5_kzitMlP6lzZpGrMVssI5j8N8u85oRrXTIzN4VPIK3DNgkStAZqMNlIfp0nzBVrB6KWJ5QdJAkds0fv3cpJQipsiKHd9w5QyZjgTUngbEUbmt13oq1m5KpUDcxnZtbAVHaWlkrDFUeGusvQJ0EPwPEfT9e5zuNtnmPmqfX5K5cOqZ18Of0JA9e3?purpose=fullsize)
![Upnext - A powerful reader, enhanced with AI](https://images.openai.com/static-rsc-4/JTGV3HO34jjqan-YQFJ-MIXwA-1qFR5unhEorac4Ib103VFn_xZBstq73_pK7LNB_JYxZp5fjgJJGxhs3Que0GpBWGTtITBjKqKl5Lzii0HyLLC0u0U5Ys9eWw39pJpoAgoujhfu9uWngtVFBMnU2txgpFsGhb53YDMGJN-q38cFqt2rRTkD4C7JafyZclo0?purpose=fullsize)
![Les Echos | Your Lens on European & Global Economy](https://images.openai.com/static-rsc-4/YoZQ0XUGbC7EvdOG8NdrsC61u2LU-D42HIxU2-7W2UZ9bBq7DZ8VkaNxtfkHx-1Ktmtaa7juBQb9F-6MqU39-vYmiKx2RPfFAkbQMPJG0gmw18L05-pDR1eYw9rTKZDCfYhFpVmDdKJLcBHHAOLjPGpjWOlWEPiImlZ-z9WySPTT9P9C1-OU8X6uAlUMmGzW?purpose=fullsize)
![ByMany :: Behance](https://images.openai.com/static-rsc-4/AwFEz7x6Yw8xw6dzxtsdp1rW_A7NKU_MxxZzq8IwxPtutd-JT-1Aw6zJrSVbtW1zneJ1906kWHktvUOe8dHkxVcrh9Bz4RTdXofNloRNuiDY3_VxU5R-qFnkDxZrnoRdwS2INRhupTEcgz2zzerRbYqlPCUwtmaZk6eVBP8dcflH-4roLo1Xs03aoTabfLjJ?purpose=fullsize)
![Biomachine | Rebuild yourself | Brand identity :: Behance](https://images.openai.com/static-rsc-4/BPLHmyddqLwmOOnAr6LmfPa4IGda4IgdUH_72MV7BYargCzB2sjacqmoQNON5jkwEXQ0divo_XbZ5-Ly2pY6PSZehbDiEpHIJxV666H82O2BqSgqr2bfM7OAY7wPPhvyXJr9FstL8_3MVhaemaDi-s71vSvnHNy7RAtuSLW1xcaFSd33J1Cp9JggiVkNf6d_?purpose=fullsize)
![Cafeyn Group announces the acquisition of Readly’s non-Nordic operations and strengthens its position as the European leader in trusted information and entertainment - Readly](https://images.openai.com/static-rsc-4/89WruiwFJaFz4pJOG6Nz8H_-jlJ-KVIpa9O_pdA9j3dRl92Z511kidLA6ODPFoBFx0JvCeiKcf7T4mUUfXEIRoynlg_bk1BTRw8NyrAJod0jiVkrvfBNVCHDj1-7NYGD0hZRXNGoMCAKfzIxsN5Kh89MrdJVTcaBimzfz5PWGXWjBbQibT4sNPbVDAvR-ytk?purpose=fullsize)
![Christen Ringhausen | Creative Director | Projects](https://images.openai.com/static-rsc-4/rgPt4CM5VnwFAVlDLAJKvvzTz8_aHZgjC-Zki8iXuWL0Pu4pWFGVZeLjhBhBrmrIFphn9gJqdySc4px-cCi9z4OJV_JvkXp_4gaikRwt4s-ysFnwS_3z6nQTiJOg16SAs-il8exhtfDrUVdb8RyvDiFTHjFsqoZSJhjKMJup8Yd8njz13NptCxdj2NXSNPDl?purpose=fullsize)

Composition reference for the Heute screen.

SONNTAG · 29 NOVEMBER

### Dein Deutsch. Eine Stufe höher.

Today's focus: expressing disagreement without sounding confrontational.

### 01 / Sprachgefühl

Nicht alles, was plausibel klingt, ist überzeugend.

A 12-minute session built around argumentation, nuance and listening.

TODAY'S ROUTE

Listening — Recognize subtle disagreement — 04 min
Sprachgebrauch — Choose the more natural expression — 04 min
Speaking — Formulate your own response — 04 min

The composition should be dynamic based on the learner's actual weaknesses. If
listening is the priority, listening should dominate the screen. If the learner has
a review backlog, the screen should reflect that. The UI should not force every
user into the same static dashboard.

### ENTDECKEN: an editorial publication, not a content catalogue

![News App – Longform Articles by Michal Skvarenina for PLATFORM on Dribbble](https://images.openai.com/static-rsc-4/IeJqlnWxqNRqfDVELrXIg2WoRqs1Wk5xf7aRVFbuJIq-uPYDGBP_QNjwUO9jIUIfpALQjGU6zJtdcwcDby1eM30nR5P-WPlCWam3cSCqxNw3sxn9dgC5O-cjjGD2IASFSxrrwOrkw8o1AXWyYgikJQsVKiVPkCKsaUxsjqRzJEgrEkF5C81nZK56vdRTcHuh?purpose=fullsize)
![Revista 5W: Crónicas de larga distancia para entender el mundo](https://images.openai.com/static-rsc-4/HYOZVjcOoc7O4Vn2J9asJRnrAZaJCfpg-bQh6nPimux_rdC10U2yNnyfidrBfOFmDtBTI4BE3tNm6vn1HkofASnGMPi75TCcZGKnAJvME1dX5WT2WBjgTjaDUwUAd0voIJljqdYk6c564sBSVDjvAvyeOq76e9uzgHWWsaLB6tKhEHXPoxy93uRv6zws4dZ2?purpose=fullsize)
![Article Reading App - UI Exploration by Marcelo on Dribbble](https://images.openai.com/static-rsc-4/UtbhZaSL6Bk_4RB3gZUTrG-JhHLMlbTP5pmsqMVVOP11cOn399yVm3qEdxHqA_e3TVrkg70MO7GuLg-OXgqjO2ZGV433sGkJu7-UJuy-gCMgeIA4H6EUhlRzN6UoxuOxWmP8u_VS9K3DQkmmhXhuy65ko5HV_MoRX5mletMmdeSi41tEhWu-J0br0abrAcpW?purpose=fullsize)
![S K R U V V](https://images.openai.com/static-rsc-4/pXkL-Wr_Nju9wsl4_ql-MLjgh7XVhF9XBMB3kluIWz7QGZaJwC9TvzftI7ixBa5NA8ZyGwQnkQwNOYxYTh8CiiR8idfP37Ad4VMdcuV-SKnOpjp-tKZJL3tK-nM_y_tHJk2lvsIKqFWha4T3k02l9hZmSb1_UloBA9DVXjN1lWRK1Vl0flYoU-LkhPEQYiy9?purpose=fullsize)
![Kinfolk | Longread :: Behance](https://images.openai.com/static-rsc-4/Qsvdpm7XOdwTnXu18d-qoBYmDzCS12Uklxl0IV2h0DLIsQCsrR0AZudDVs9yVZ41-QPI_l7S6ISG8Ulvc7aMGx76oPQUzj1vukwlHNxYwyh20_K-45fsdGUsAqZsngne-BhLiqZ3qtXY4V91aXj9Ydlntm-Q35971u2P7S_Ue--mogtP-6Keth0QvVqHidPZ?purpose=fullsize)
![RSS Application for your site by Flatstudio on Dribbble](https://images.openai.com/static-rsc-4/ZNWRc3pT5_kzitMlP6lzZpGrMVssI5j8N8u85oRrXTIzN4VPIK3DNgkStAZqMNlIfp0nzBVrB6KWJ5QdJAkds0fv3cpJQipsiKHd9w5QyZjgTUngbEUbmt13oq1m5KpUDcxnZtbAVHaWlkrDFUeGusvQJ0EPwPEfT9e5zuNtnmPmqfX5K5cOqZ18Of0JA9e3?purpose=fullsize)
![Modern Storytelling for Bustle Digital Group - Code and Theory](https://images.openai.com/static-rsc-4/Os4YCUleK8A1XLd_mtVM2ZpU83lZY83X1X_z9cWR62FwtWxOWWYbkr4lStp-w_tKjd63OjvLbcSPCCvHdc0T-veIBpfxQWEPu-J7HVzrWRTIeC6jss747LPGmx_u6Mjb8zAzf_DgP6Eb4svHyq6a9QwQMMVqTLFhdSdeYwsPTcQnWW1MB2xQgGilgjvTW4jK?purpose=fullsize)
![Readly im Test: Gro�es App-Update f�r die beliebte Kiosk-Flatrate](https://images.openai.com/static-rsc-4/dbKkIds8Xyng5yx3Do0b4yGzrI5yFH9DzB5h4DAPNDiXMdKefsDB-70MAxXqloVIMXAY-6VXu5FrjE8n4mV9xNbl7z30nbviMXxS8BD694zwJ_e3Vxaiw8luZz3DEcuEpgNASkCi1NfLHIt1fGVZWZNC9_C1J2PnhjTtcAcsMAsPZxvB86VbX54HFxYQ4HoG?purpose=fullsize)
![PURPLE Fashion Magazine / Redesign Concept :: Behance](https://images.openai.com/static-rsc-4/cZa1KCFi5JS9EIL6GKCFHjaizcBLbGFXiaV_hKvwoUflsRo_CxCFkun4uBa9eLnc3mIK6HkWWjadrU5OWzQ1OWs-D6GDd55agb4AKhKyrY2N5TAZSC7iMN2QqzCMEOCJnkLTnBym59rtxu0MevTVtmeuXc_ztxarxTSSZoLux52Bq8qg4-bZ-y3EXsiMgJf9?purpose=fullsize)
![Gizmodo](https://images.openai.com/static-rsc-4/RLfoSpsLK2mcJO-zMAbmeqbXa98OMx3GEuRxDCnKQY6s7QOTlwsLKEwNrn3lwLVpNQBTdnpuD4krNdu3BW_hwjTnyOvo5cttETX004PxUqbPMwYXfDvOHDBfhmePlyXrn3Ww3jSwsW-jC0VMhk5QRkHnLngUkuhO_Ecd2P36uUZklNMGVnmx19wxJpWTkvaP?purpose=fullsize)
![Raw Magazine | Digital Photography Magazine](https://images.openai.com/static-rsc-4/DweaRFHl2cwiJSPx9totqWeyWOUkCTt4O5RrHbce_x8eV2qmoZtPnKTz2lDImD9hJY2YwHF-GB-rey7Jlj4LZT0MEviD32Xzb8Jp79L5TSmOMaCwydRO9eBImIyEKHqGvE9R7PH5zgfE5aTkIG2jsKYDdGbGTDOTS-v-QrPazp73fl1JK510MrLQSdb9CXNb?purpose=fullsize)
![CANALS Website :: Behance](https://images.openai.com/static-rsc-4/rBlZRqdXcWsDSV_gXkt7OKq08zJ3yTLkgr5tr32LggshuFrt1doqnTbL7OitpjUwyHfDKudU_90A_V-peMGAgdK9psdMqdh7ihJXNazD9Tef8swT_qJlywJiRs1KctbsDNKF602qozdOak2Z6wbujlO-MxuwjuZMuW2i7m4jZd3JbSq09XrL3qYqO06UE-Vk?purpose=fullsize)

![National Geographic adaptive app board — seven phone screens on a dark gridded background with a torn-paper edge: a category list over a full-bleed portrait (Science, Travel, Adventure, Animals, Environment, History, Culture), an "Explore Today" home over a portrait, a dated story list ("Death of a Dynasty: How the Romanovs Met Their End"), a shark photo of the day ("At Night Gray Reef Sharks Hunt"), an animal taxonomy over a lion photograph, a "Florida Travel Guide" map screen, and a "Category 5 Hurricane" video frame. Full-bleed photography is the interface; text sits quietly over the image.](assets/natgeo-adaptive-board.jpg)

*The National Geographic adaptive app board — the reference for Entdecken and for
how one product adapts its layout to the content: photography as the interface,
minimal text overlays, a different composition per screen and per media type.
(Photograph attached to the governing message; stored in
`assets/natgeo-adaptive-board.jpg`.)*

The user opens Entdecken and sees an editorial world, not a grid of course tiles.

- A featured article with a large photograph.
- A podcast story presented with its actual editorial identity.
- A topic-based content stream.
- Interesting German expressions extracted from the content.
- Content difficulty displayed subtly, not as a giant badge.
- Different visual layouts for articles, video, audio and interactive material.
  Articles should look like articles. Podcasts should look like audio products.
  Videos should look like video experiences. They shouldn't all be forced into
  the same reusable card.

### GRAMMAR: visualize the language itself

This is where the app can become distinctive. Instead of presenting:

> Konjunktiv II
> Definition
> Rules
> Examples
> Exercise

Visualize how the sentence works.

![Syntax Analyzer](https://images.openai.com/static-rsc-4/t4uzeWZrhrPePt7TXsbkNOfNCddDGrZ3vZjBoHGlHkRwyFxt064XRmuP0klsKCcQKvV9w701cvXzdd-8yPwzSIMRR3srqpm5M1ixtplNLOKGO07U48F3-9KvNVEvU-fsFL37IL4lgSM1IK1RGzJadF7IGI7ml5qktSOLaUNt-ryE9PdmLNEuv8zFAweUGN99?purpose=fullsize)

For example:

REALITÄT

### Ich habe keine Zeit.

HYPOTHETISCHE SITUATION

### Wenn ich Zeit hätte, würde ich mitkommen.

- Wenn — condition
- ich Zeit hätte — hypothetical condition
- würde mitkommen — hypothetical consequence

The design should reveal grammatical relationships. Other examples:

- Nebensatz: animate the verb moving to the end.
- Präpositionen: visualize spatial, temporal or causal relationships.
- Passiv: show how focus shifts from the actor to the action.
- Nominalisierung: show the transformation from a verb into a nominal structure.
- Konnektoren: show how two arguments become logically connected.
- Wortbildung: visually build a word from its components.

These visualizations must be interactive and pedagogically useful, not merely
decorative animations.

### ÜBEN: one task, one focus

![Heylama AI Speaking Practice | Exclusive deal](https://images.openai.com/static-rsc-4/O6CDoBscfd5-LJG4aYGgf6s2dv6x4nt1t82EmG88m9CcESKhcxvSR-EOEcikzVUGnJTb8L_AkZjXryhHJSb7yL2OByQayrcN5FrA9-4vdSyZ5fEWaeBSvewCYZgKVUwkDNsrgt8KxCEYDRlIfxHidgyhaqHbx4vstW0KRiavztLofLccAATe98rv9BuDx_Tl?purpose=fullsize)
![PDF to Quiz Generator | Create AI Tests with Explanations | Testopia](https://images.openai.com/static-rsc-4/SPYmWjWKoLJz5wlU7VWcXwcJB3huZ7B_HIemiDJIqwCMR3YjLRg9IETDgutYn7_ZqrGh9njGeAWaGG6F75ILJ53ujKzfmZUb9AOe-h6t9_DHrzptVddD9YA9Co_kY9lEyPZssbq55T5PK64Y7aIHnDXXt9_5zdDb-5BQQkvcR7sxUS5R2uDAIBHg5Uw8Vv-K?purpose=fullsize)
![Machine Learning Course App: Learning + Quiz Flow by Keitoto on Dribbble](https://images.openai.com/static-rsc-4/FMuZ8m-ipPB2r01yM2ouRBc7oBQxVBS3QxPPFrAOT44zZ7CFJ718q8LxGZ2JNDfBUxD371qmIybdjmoLDw_nl1TIPyQYV8kl2wNWDpmD74tR4Wtpn-gkzekwcHAEU9wK2w2F94ZDY8vSdZN_OfBBQTDlN3vogQxgOuU52u8kT9sB7_D3ANx1pXtBfCkfk79L?purpose=fullsize)
![IU International University of Applied Sciences - Syntea](https://images.openai.com/static-rsc-4/kvaAf326Oax4qxOrTL94T2U06CK2yAryT0gdBr_Oujrvhax_F8a33lyYd2_F83DV9RwYCIpNo8CSDoFoj3c1KagdgRSNEd_ycBhIrV1wj6u8yofmuXzn5sA6NuAKNl140WUobxIjewbRsIAUk3WOEjqSnsdWzAVA4q1SUBcIj0g9_rE5kiYTm3ygpSADKWGz?purpose=fullsize)
![Kwiziq French Review: What the Course Looks Like | InfinLume](https://images.openai.com/static-rsc-4/1t6Sxc3u0Am8FAZIJwHQ27ikBqdtK_MrCjazQeegML7SPGXd3EzXs27RVZsXJzZMU13BB_klM40kyuE2flhM4dyrCF8B3I4DY7GB7Shfyw9uxo0b9FjDSxhSQFSsLdfImHqr63b1QDBfz3Cqt4FCAu1wooCFCjw386xqmNpNpfcbT0x-AxkSnmw1kPKzX2Qm?purpose=fullsize)
![Online Courses Mobile App - Test and Results by ardywidyantoro for Design at TLab on Dribbble](https://images.openai.com/static-rsc-4/hnOvVJz_2wfMbOVt25jSz--qS3lQnGwox2fC2zx20qXpH6XfG1oVKfhU89hoIS-KctV8_riHQFsnyib1GOuPNv8SqTrApm73S_Qc25ObINtbXHmMW6UtFMc_dPFmtnoIYdc-ERPMVbN9RURGRPpz6sN0lPmVmbneMD8cdl8UazzVJqe3Y0YCbakYpo_2H9f2?purpose=fullsize)
![Koine Greek - 교육 앱 | MWM](https://images.openai.com/static-rsc-4/Xp8DWFle8r9QQ8Y0eN8nj8Vnsz7ExQV1UhmRALCpZ3QOMmswZOBx4uZ0lri3pbMG-piFef-ZGTIe_K1FztpWZTkOYwITiZeHzbK2FyT5nal9p50hwHNSlgalN7a5SOIVZZ3q00CNtUbilQVj3g2ZDl0oGekaeVx-eDrhbQc_7lRpNVxKH6cGx0Mka-gTKN4r?purpose=fullsize)
![Sound UI/UX animations](https://images.openai.com/static-rsc-4/djAlo29no7zTcfHunnVhNr_7gr-gHVEEIx30mF4MKSES-26FnJo3mePseAOqHmTKzkKjDNSHpFPWFO7NlEQ_xtlZkwThOpI5KuZYdQ18XrSU7U7JvuSu-6llOrwxJp-Noey7JCPYDQNf_gAB0K6T3nc8k3EfDoi9jrpuKF4RrRMWJ9nD36xz7PKEIZ-SFqKm?purpose=fullsize)
![Coruja App by Duarte Pires for Duall Studio on Dribbble](https://images.openai.com/static-rsc-4/z6oul1WwZe4TN6SNXqvKlJ56DXErLNr7VUWFgqisrVFjhsCv0YI9qEPlj2SCpwwVaS0l2daEpL3C_L8ha-lW_Lmp7vSCwpK6CYWTxLNmBDbuM9HxAx9nwUTUjD4bWuREVzlPi4kcw9l474G27gFSlVUKLu3I1qQ5JXNpbfNL3LNZPZ_3jsPLqKvRVH0yI7hP?purpose=fullsize)

Exercise screens should stop looking like forms. The screen should focus on one
problem. The sentence should be large and readable. Answers should be designed as
part of the learning experience, not small buttons inside stacked cards.

When the user answers:

- Correct: reveal why it works, not merely a green check.
- Incorrect: expose the linguistic difference that caused the mistake.
- Difficult: provide a scaffold without immediately revealing the answer.
- Repeated error: change the next exercise to target the misconception.

The explanation should be visually integrated into the sentence, with the relevant
words emphasized.

### LESEN: treat reading as reading

![News App – Longform Articles by Michal Skvarenina for PLATFORM on Dribbble](https://images.openai.com/static-rsc-4/IeJqlnWxqNRqfDVELrXIg2WoRqs1Wk5xf7aRVFbuJIq-uPYDGBP_QNjwUO9jIUIfpALQjGU6zJtdcwcDby1eM30nR5P-WPlCWam3cSCqxNw3sxn9dgC5O-cjjGD2IASFSxrrwOrkw8o1AXWyYgikJQsVKiVPkCKsaUxsjqRzJEgrEkF5C81nZK56vdRTcHuh?purpose=fullsize)
![The Atlantic Magazine for iPhone - Download](https://images.openai.com/static-rsc-4/YrlOwQMwt_nzUjK25WREXOvYZzTGll-CAASfv9kq2H8bY0JUMQAt0mTLgee5ZgYKZdw09BxqFm4aBFxWOYDq-v-2SHXNuWWw2hexvBjYbn8nSm1SXODpT4ixNad4BBiCMXx1YRPkb4P8QWbKZaOQU6lep_6TIVk-nbGB88rLV4BaC3PD-7A1-JEfV2HN0-u_?purpose=fullsize)
![Kinfolk | Longread :: Behance](https://images.openai.com/static-rsc-4/Qsvdpm7XOdwTnXu18d-qoBYmDzCS12Uklxl0IV2h0DLIsQCsrR0AZudDVs9yVZ41-QPI_l7S6ISG8Ulvc7aMGx76oPQUzj1vukwlHNxYwyh20_K-45fsdGUsAqZsngne-BhLiqZ3qtXY4V91aXj9Ydlntm-Q35971u2P7S_Ue--mogtP-6Keth0QvVqHidPZ?purpose=fullsize)
![National Geographic - mobile app :: Behance](https://images.openai.com/static-rsc-4/KyMQMkNL585rxXYbiFLenSNWrJiyiEB2Kx9pBL8-gIVUT643fPvyMpQIZgy8Y38qJh5AD24WqD-9qfoG8j2wvEXFT--LGkZfS4KqKeMz-q2Bo0VQYGDMPMz1owPHNyvHFCtDLVTJbQf33kjFYodHkR9bNwjX25Gedl4588wvBgZT8HzgkdvcLmEpMXmQ7JWI?purpose=fullsize)
![How to use Pocket, Instapaper, Evernote, and Safari's Reading List to save web articles for later reading | Macworld](https://images.openai.com/static-rsc-4/_5IPFA5ajd-Kpe09scJ_nXOvOh881JcUoNpX1xZ37omLzCNp6Jt-3tZTIxGDPv8Kd6K_r8bO_Bxti8lxwH8e4wS4lDeWz0zSeyYrmAiq7M-6k78PWqWKSAHL_xE9n9nLBFtBIvwBCm8XFu0HwYX51ZZUqnFyUYtdNAf-qkfbYj7A-8wi2RWwV-ZTr1kf5KM1?purpose=fullsize)
![Flyleaf for iPhone, iPad and Mac](https://images.openai.com/static-rsc-4/5AMu4gzX1UODnZtUFjUfoSREwAAi5k25rur9_4y_jXyOag7ZiNme4KR3rsv1mGyQLPtBqjnprvkMtua9_CKZHb5kGvfkQsc9kJMXf28fA1ENludKAtE3OUug_HWOnsWLEZ3v8KnnNunVm-spS7IwWcJBg2wNGbjh96WqIxU4yvH2FgfhMlGaFqGQzuKLvaRS?purpose=fullsize)
![Raw Magazine | Digital Photography Magazine](https://images.openai.com/static-rsc-4/DweaRFHl2cwiJSPx9totqWeyWOUkCTt4O5RrHbce_x8eV2qmoZtPnKTz2lDImD9hJY2YwHF-GB-rey7Jlj4LZT0MEviD32Xzb8Jp79L5TSmOMaCwydRO9eBImIyEKHqGvE9R7PH5zgfE5aTkIG2jsKYDdGbGTDOTS-v-QrPazp73fl1JK510MrLQSdb9CXNb?purpose=fullsize)
![New Pop-up Walk, Reading Digitally in 2024 — Roden Newsletter Archive](https://images.openai.com/static-rsc-4/i7jQzde_1jRhP0SQ1nJZYYs0Qsss4FNaN6R5e5g6Ay6zlzRRnpBQUybn4rbJVhC6pKJej9a6A4oYpHT7VOvEL6luUMCOvU2XVABfnfncNOsSk1YmZXR1Ir__yi5rKIpnjn1ebYTwTmdWlzd9-4fjFtRvLDd-wTUWizEzrHzYOSrOHOq-rgoVEavm1Ig8GcnF?purpose=fullsize)
![Article Reading App - UI Exploration by Marcelo on Dribbble](https://images.openai.com/static-rsc-4/UtbhZaSL6Bk_4RB3gZUTrG-JhHLMlbTP5pmsqMVVOP11cOn399yVm3qEdxHqA_e3TVrkg70MO7GuLg-OXgqjO2ZGV433sGkJu7-UJuy-gCMgeIA4H6EUhlRzN6UoxuOxWmP8u_VS9K3DQkmmhXhuy65ko5HV_MoRX5mletMmdeSi41tEhWu-J0br0abrAcpW?purpose=fullsize)

The reading interface needs to borrow from serious digital publishing.

- Comfortable text width.
- Proper serif or carefully selected reading typography.
- Strong line-height and paragraph spacing.
- Inline vocabulary that can be tapped.
- Contextual explanations that don't destroy reading flow.
- Reading progress that is subtle.
- No persistent toolbar competing with the text.
- A contextual drawer for vocabulary, grammar and sentence analysis.

A C1 text should not feel like an article crammed into a mobile app card.

### HÖREN: audio-first interface

![Podcast App | Media Player by Jessy Barret on Dribbble](https://images.openai.com/static-rsc-4/YnVWBeN1XYI_tWQSTRl2IY0hs9nIVaraw9Sszo3yIqkcKpzyaupRLMRMH3SlR6a_fWy_GZxSgFB_XgkqyIG9MO-muIjavljK5b76XB8y-hEgSKxKdAK08o3ihcK39xmevxm1AS-xliVuVgOAP7XeOykHMh3OWkpNkjM6mn8JxVDyrrWEp34vr8hvrYLQE_p9?purpose=fullsize)
![Snipd - The AI-powered Podcast App](https://images.openai.com/static-rsc-4/-bzFQz3e6OkaS4EG7JCnOiKLdnqKGwLQuBreeERWPzGGFxtaY1ABJEXop7i4ZH2pYhb_AWSWLJEOQ83-xiumjR1uYySIrMx0NVKsOPLGCMgz5n2EUyy8mv-dxw6sk-1_XGO4KYicjYVJFDj-EPB07o3lxja3H-I7wtEPHoU7hJW-ZRJ5CdRoIdvevR7KAXwa?purpose=fullsize)
![iKAMBA – Strategic Storytelling & Media Production](https://images.openai.com/static-rsc-4/KndOCDh-5YaSSci2uxXAC5qmRwxK6MEDN6j8-yXRTypYrpegmz-gKflo5efQayD2dJvZlFlfXp71pk9eq8kGQ49MyLq2wjTdCk_bPfeVQhidKyKfECO8ZzpQ1A7Gd4Gkom-IzwLmI_ekDly0rAvn-DchgsUo2xigjlLEe07jSso-x6Wag8URP02t408RCWp6?purpose=fullsize)
![Castro Podcast App](https://images.openai.com/static-rsc-4/DKyOUUB3UaDCl_dIMJRShCgcXKP0vyzdzIGE71OWXM8RafS39saqNCpAbVX2sMSeQH1CR86Hwo2qFELg571zKuRuPZ3HxHr1HXHUghHA6uvIMa21lbePdZMNzJdCMXLqbPbIgTjth_xFPBOc2juiWQS5-CNDpZkmCVh_9LVi6iL2DQYSt6_0BdZBoYf0kDa9?purpose=fullsize)
![Zafu Global LLC | AI-Powered Mobile Apps](https://images.openai.com/static-rsc-4/hGV3AyIBbwQ48JXrlxJv1rbyxxZxCn59wZGSvf6WKPJAhFYQ4ENN0lMtIN7ztWpI3pCxRz7rlXWWphv9KuUmiW4isiqyGPJU94xi48RQce8GXzrrwy7UUcVwJm5THjAWoPVyaBzUh63uOcNZwqxAkJyS34Rf7KWzP6xPaIQ0I9I6AdNkOlk4rkDRoly9G72b?purpose=fullsize)
![Make Studio](https://images.openai.com/static-rsc-4/gtrxTsrX8FgAt4mrKZ7rT446DVN0XZgUBClg4uwZqS2mw5eU9L3ZPP6lTXj-Ro49X-jwxUfiyZsdnQFaWgjUKVZ9-n5MAa4Hb_ZZ0gkO9c6Zzj9X_lORKZiIvK_quGZL-HSjunOSS6OI0zPaS67Z89LKiMMl0w6z8NX4OxOuioaPz6VhgCGeDau9LeQnDxbz?purpose=fullsize)
![Tuned in to the future | DR Lyd](https://images.openai.com/static-rsc-4/wmgMuoRLyW5mmR8mQf9tvGZ7p9rR-dgiCiVlZtEcgEY8-RhTclgTCcGygPgqa9FK4Tnpk_C2jUcTJ-rAmnPXB8XAU5_Nmilfy-bkV2aKmLnDJ4BMqD_BY5D0dWPrQbH8aRRN-IVWLSAsYcrnWSvaz5aA6fTdX8C4Pn7MpZRxdlcpjTGaSzFieotTfac9NtN2?purpose=fullsize)
![Offer | Rivyl](https://images.openai.com/static-rsc-4/7dhv9JJRwDrEdVfeLvPGh-AQil2Ds0LfeGI_oKEKhFsJRy3r8WZu1w0PUNWFtFwTm2vtC_TbU66qCEqK7tr-YcEpRGqJFGw_5dIl9v_2oDJndtSP1usp42r2hJ9SkY1GmeRiudR6eK6s4LJSgrLzk0g6vbcWLpqnQ7wArWO3bYVFJZOAXeK8zSZOCJ9944wU?purpose=fullsize)

The audio content itself becomes the centerpiece.

- Large episode artwork or editorial imagery.
- Title, source and context.
- A prominent waveform or meaningful playback visualization.
- Transcript synchronized to playback.
- Highlight the current sentence, not an entire paragraph.
- Tap a word for meaning and contextual usage.
- Playback controls remain accessible without overpowering the content.

The transcript should behave like a learning instrument, not a static subtitle box
underneath a player.

### SPRECHEN: a conversation, not a chatbot

![voice chat by animesh on Dribbble](https://images.openai.com/static-rsc-4/Vr7vfjTORn7TMbrk1Tq6fNyAfXueiABFrvpdy6ulnHMEiCTl-l8KY6UUgzcJD7bq0cd6RcOZj6gSpusS4QO61_rLr75sKcqcinoz1Y0RgjxyACxQnHXtIwkGi3CZdPpdey8BFreINKoFO65ISrWA4LcHSRnMacIEgef2MupK0jxpXPz2UlryYj5UqKkANuZw?purpose=fullsize)
![Voice Recording UI by Parnian Sabet on Dribbble](https://images.openai.com/static-rsc-4/e0Ru9M_u_3G_5yoCZcM8-wH4hr1CUWZEduKGAbYglIqUGYcPDoDkEHPbWzCCPRjE-a72IxGxpHP8jfjYxLtpZ5a0R34g4vNXU0Ejl8GWKPxPPaIOFr6qOXF9tX1EXmHvC4uOsF3xo8B8UNfQYYXkVLKTu12Pt9IYazfG0Ou7NZWU9F3JFQPOlfkKRGBg8-mp?purpose=fullsize)
![Recording Screen - Dark mode 🙌🏼😊 by Katarina for Nice100Team on Dribbble](https://images.openai.com/static-rsc-4/sdl75up6v5F9Uql55q38Id3lqoZ2czNMoc1EYhKEqbHRtVLcCis2tCGLMOFq_HvSrbS_MuOchei_1q74KRw2Z-2RVRYpsCVrznX-XxStPdnh0OMXn0MMm4hClvCZ9bWKWmCRaajKGiOxDUolcY-3gYJS8xuPZ-HicF7tcNiRwWhqQ9eRbdWFe39O9S6nQg7y?purpose=fullsize)
![Airchat iOS App UI/UX animation](https://images.openai.com/static-rsc-4/_J1uyrsAvJ2HEgCja65GyrttGNrZwOX0ZS8GR17qFfSV9m-GnSWSgdNgT7zAZ5R1q2_Jz7nm68rAivKVW35vbV9u9WJxBVtFhbHKyyJ61FbheqQhS20VMX9eAEd_aHXUP_kf8SFGj2io-wljPB0eKJbk7XHDap0-qt9Lhva-CJ58Cwsp-2Q5vp5A1G6A2Wyj?purpose=fullsize)
![AI Voice Recorder – Instant Captions & Transcripts](https://images.openai.com/static-rsc-4/brFEkiVzsTU1jyb6Kqy9x9JZtpA3J8FYHMZfzpFBhAaFcNmAm9RONSq46ErTY5XrtmfxXVpng0m-T_qsJR_x0i3SV8ghhlWnIZiVoBfMtLtZq2t3WTWMSVtXApGl_TKAnSdkLQ8HFnEm35VR7L39bpqQfs6WFZul9eliVZWmhwcz5WFqfIFsDpu7EeOVkHHq?purpose=fullsize)
![Recording App Design | Grizzly Mobile App Ui KIt by George Samuel on Dribbble](https://images.openai.com/static-rsc-4/KwVQpZhpSTgwAHkb8551WzJOSkBQqvsgXDKDk71raloK1oPzGnW8VJFvZiolqapMUIabP6WSH1HzIDQKyPxM2XsSnZ4L7N2wjC0HxVgCcq5iado1Ix-dGQLFEq1NWfQBPbgwdLUEh7DvKmHfbQuifNoG-KuZ8uQF8uCV91XOFqhZomhBcW8LhgIdGC0-i3rU?purpose=fullsize)
![AI Companion mobile app design by Mufidul✦ for Omotive on Dribbble](https://images.openai.com/static-rsc-4/4e_NQyU-1Hw8JavRbN-w98MtkYLW3WK0COT32naq5xMemzp_5FJTY-5fkj9IHn-MaiUzg8wLbLvEgXhVaTuA-r2K2sxWFRHFqvATmHROoNJZeUIMkIbriTKf2A9sN5LzLtN34M7f0mLEa6zeRYzLLA6Z9wCWLmS-YYQxsSHC-908eg4r7aVh35iJ-3ubJB0u?purpose=fullsize)

The UI should make the learner feel they are actively participating in a
conversation. No unnecessarily large chat bubbles. No wall of AI text. The
interface should prioritize:

- The current conversational situation.
- What the learner needs to respond to.
- Their speech recording.
- Natural conversation progression.
- Feedback after the response, not constant interruption.
- A focused correction view that compares the learner's sentence with a more
  natural formulation.

Feedback should distinguish:

Grammatically correct → Naturalness → Precision → C1 alternative

Those are different concepts and should not be collapsed into one score.

## 3. The design system must support art direction

The problem with design systems is that developers often use them to make every
screen identical. This app needs consistency without uniformity.

![GotFit. Fitness app :: Behance](https://images.openai.com/static-rsc-4/cMUGZ_a9mGy6MyKuY1wiVavrTJBYOnohcwWQ6Dyi4rsmrWtDs8oqExcMXYrvoyZbOILjJ0B4jdqs3e20HMxXCl5e5AJ9B52ZMiFloEUPKtNQDhnO4bgLoeM1tM52ON8Ia2jIjLp_v-Ya0_anbA__gz2ufKrWJYh38XBsQ7OfHjN16Xnq-1P51YegBno3a2om?purpose=fullsize)

### Fixed rules

- Consistent typography scale.
- Consistent spacing system.
- Consistent surface elevation.
- Consistent interaction states.
- Consistent iconography.
- Consistent accessibility behavior.

### Flexible rules

- Hero height.
- Image placement.
- Content density.
- Section composition.
- Number of visual elements.
- Layout direction.
- Media treatment.

An article, grammar lesson, podcast and speaking session should not have identical
layouts merely because they share components. The design system should define how
the app behaves and feels, not force every screen into the same template.

## 4. What must be removed from the current visual approach

- Generic card-based dashboards
- Every section having the same layout
- Large headings followed by multiple identical rounded boxes
- Decorative gradients and glow without a purpose
- Generic AI chat screens
- Statistics that don't inform the learner's next action
- Gamification elements competing with the educational content

## 5. The standard for every redesigned screen

Every screen must pass these five tests:

- Art direction: Could this screen belong to a premium product rather than a
  template-based Android application?
- Learning purpose: Does its visual composition help the learner understand,
  remember or practice something?
- Hierarchy: Can I identify the most important thing without reading everything?
- Originality: Does this screen have a composition appropriate to its content, or
  is it another card stack?
- Execution: Are typography, spacing, images, motion, alignment and states
  polished at real mobile resolution?

A screen that merely uses dark backgrounds, nice typography and rounded containers
does not pass.

The direction should be editorial, immersive, intelligent and learning-first, with
the German language and learning material itself becoming the visual design. That is
the differentiator, not another premium dark dashboard.

---

*Closing note from the governing message, fulfilled: "If you want, I can now turn
this into a repo-specific redesign directive that tells the agents exactly which
existing screens to inspect, what to redesign, what to delete, how to implement it
in Compose, and what screenshots and QA evidence they must produce before calling
the work complete." — Done as `docs/design/redesign-directive-2026-11-29.md`.*
