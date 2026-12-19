# German C1 Mastery — The Experience Design

> **Historical design reference (19 Dec 2026, Instinct):** Keep the useful visual principles; the current owner-approved references, Sonare route map, accents and [visual acceptance](../quality/VISUAL_ACCEPTANCE.md) take precedence over older surface details.

## Current implementation reality — 30 Nov 2026

This direction remains the visual target, not a declaration of completed redesign. The app shell is now Heute / Entdecken / Studio / Bibliothek. Studio owns skill entry points; Bibliothek owns saved items. The current source changes are incremental: Heute cover framing/spacing, Entdecken masthead composition, Studio photographic sizing/copy, Bibliothek copy, Article Reader label, Session Player stage/waveform sizing, and app-shell dock visibility. These have not received a full Kotlin build or fresh physical-device screenshot review.

The dock must not cover immersive experiences. The shell visibility logic now checks Article Reader overlay state in addition to focused routes (`467ff19`), but source confirmation is not device confirmation. Acceptance remains: build, screenshot every experience, compare with the reference, inspect route/back behavior, touch targets, accessibility and system insets. Until that evidence exists, mark the visual redesign as **in progress / unverified**, not accepted.


**Status: THE GOAL.** This is the governing experience direction for German C1 Mastery (Sonare). Written by Andrew, pasted 29 Nov 2026, adopted as the goal the same day with his instruction: *improve that even further*. The implementation goes considerably further than the mockups below.

**Acceptance:** nothing counts as done until it is seen on a real build next to the reference images. Device screenshots of each experience, compared against this direction.

**Reference images (governing):**
- Dweller editorial article reader — `docs/design/assets/` (also `workspace/user/files/1000399246_0_wktq.jpg`)
- National Geographic adaptive board — `docs/design/assets/` (also `workspace/user/files/1000399244_1_fqx3.jpg`)
- Design-standard screenshot: article reader / audio player / video player — `docs/design/assets/` (also `workspace/user/files/1000398713_0_pnf1.jpg`)
- The concept images linked inside each section below (Dribbble, Behance, and others) are concept directions, not screenshots of a built application.
- Current-state evidence: the user's device screenshots, 29 Nov 2026, 13:24 CET (Heute, Entdecken, Coach / KI-Training, Profil, ZDF video detail) — the gap this direction closes.

---

You want the actual **UI and UX direction**, not another strategy document. I would design German C1 Mastery as a premium, immersive language product with a completely different experience for discovery, learning, reading, listening, speaking, writing, and personal development.

# **German C1 Mastery**

THE EXPERIENCE DESIGN

[Learning A Language Through Stories by dmartuk on Dribbble](https://images.openai.com/static-rsc-4/90uliC8NzpuLgzWi-iKIx8q4bkQ2CoxgWZlZyRWuyjM8KhweCphQRcolGpYUqCz4IX94y-3wJr1RZA2zE0dhsvjRLK1DtMs4Sq1rEivmwp-Xei8sSqB-0_wYb7O3K0cWO5A2RxPYY6AFQQRPp4H5x-DSkVDti8f2PgcPcOa_v_8?purpose=inline)

[Octolearn - Англи хэл сурах хамгийн ухаалаг арга](https://images.openai.com/static-rsc-4/ATv8i1vH8rQMutb-SxeEaik-He8acJMGD-TELG9EEw0r-b3zs13pWPAHjh1mfsOeOyUH8ird7oqmXoG7oSCmpm7i8YrSHLWWFGq85LuBrQ_hn43-XjBxIiHVkoKPpu_KTYmEYUWsRPfewbqgOsHE4qe6udG21Gbx9xUe8tw3Xq4?purpose=inline)

[Glite: The English Learning App for Intermediate & Advanced Learners](https://images.openai.com/static-rsc-4/-Znh4lGL9up2e3iDLFtp0B71mpBjgKcHjT-SgJpC1V-G-6HZajDFOJJa-pNwhKpEOmzkZ_igNRlKFfehHs_BBPGUy6geFcFtgFNTQUUkKOnbRfSTf8wKn3RvnOYus21hS7KTAfCq2B9yTciBZuKJwLP6CewBWfIlfZxe4nraB8g?purpose=inline)

The design language: **quiet luxury meets intelligent language immersion.**

No generic dashboard. No endless rounded cards. No cluttered chip filters. No repetitive layouts.

## **01. TODAY | Your personal learning experience**

[http://anti-slop.design](https://images.openai.com/static-rsc-4/_dpTGJuA3GH3acNxjo08szeBx-LmjgtM_j295phOUJTJ5MK4OaBe6uNJmooysqzo3cu39ihLhbwZSnp6ARbK6I73CvrQsJOodrjUCK6lfUD-pIuibSvRjIo9a_1iB-YYMpfWVpDgoSWojkjMYMQKrB3no-akD-9aYtgMIe-mxcM?purpose=inline)

[Design a premium minimalist mobile app ui ux in figma by Pointfourp | Fiverr](https://images.openai.com/static-rsc-4/1ZBc6zdc2CHkhWkBqm5abNQW8Oc6IdWBgFU-8dgfnW5acuPRnYqXpoD0Kk4ERf0urbfS_t4pk3L26CtyAqXK11qb1UfE1JxQBWuNtEtBop9PZCsjB3Q-a9XVlLDaqh_bKsbLb2yiLILjIYlFayu9e_m8ttQe80JMLZy4WCi97nw?purpose=inline)

[Мобильное приложение и сайт для Михайловского театра: RUWARD AWARD #1](https://images.openai.com/static-rsc-4/YBYkL7WYo54-oIDnZZQ-rzO8uWGR9pifl87G2pxdr_i_xgS9QehdAMCPrEbDwkiLAa-Ul8sN56MecZ6kdr89a6wXlficQejxKBjXSAsXQyGsgLm2ipkKg_WT5i7P_m5CJHKZanNvXWZPGSFdhCoiUhZZlr-6zwt-2q6_JrIxvzU?purpose=inline)

The first screen should feel like a personalized publication that understands the learner.

SONNTAG · 29 NOVEMBER

C1 · YOUR JOURNEY

# **Guten Morgen.**

Heute schärfen wir deine Ausdrucksfähigkeit.

[Rain Coffee Pictures | Download Free Images on Unsplash](https://images.openai.com/static-rsc-4/yu4FxHoQcgxSEj75nJiEiGS47oMQIXRyHR9EXPJUnxgC1X75GdqoQESNHcbn2VjQnESHepyS0TuLnAOQ4nERSSKSwKoO0K2rxCNeeFv-TSGuho3VFl0WlkInxQhHxiNNJTR3H3rAHMapwg4JkV2woO6b4iuBeyUgnT-b1Ocz8jA?purpose=inline)

HEUTE ENTDECKEN

# **Was Menschen sagen. Und was sie meinen.**

Ironie, Andeutungen und die Kunst, zwischen den Zeilen zu lesen.

Hören · Interpretieren · Anwenden

18 Min.

In die Erfahrung eintauchen

Dein nächster Schritt · 4 Min. Wortschatz

The interface prioritizes one meaningful activity. Your daily session is not a list of tasks. It is a learning experience assembled around the user.

## **02. DISCOVER | German culture, media and ideas**

[Condé Nast Apps | Head of Mobile | Vogue GQ Vanity Fair](https://images.openai.com/static-rsc-4/EFMY8HVdLuNhGDYoEEyVtJaSMkibJXnrOFra3oNnXriOsIGaAyscCaBtX_s-EGqYjPPiszAtfmfMmlVl7VXbsJcm_ldLRnbf8vqUujXhjPxjyPLnJoJpQ1SGdmIiWnOXhZIq6YnuE3nGoXUMRzXz02K4eVEXKIWoLQwzFULeXow?purpose=inline)

[Modern Storytelling for Bustle Digital Group - Code and Theory](https://images.openai.com/static-rsc-4/ADBikC1PmPdrWvyenTsSw3gi-3gPuCweZcJZbEdHjjypzIBcnBsy_bel93mZpgBSs-wDkImQVV4rH802T3TQcTjY4SAGBO-mNzxIMJPPuSO2Qy0qRWo8NCXDWk_l6syNpjmjLzhgn46NUqoILx9qSyd3JShqXawpTwK93Fp4qR8?purpose=inline)

[Freunde von Freunden Brand Relaunch – HY.AM STUDIOS](https://images.openai.com/static-rsc-4/udSTZkV_7x-JCMupgbMIG086B2h3c0OtDrrMD1r9Qt688Fl-Zj5GvdOmicblIkT2xUHb7sLJ0rA7VmXGAxV9PM1_ftk2QQPwS530wGeg1B17qNPz837ktCx2HNNXh_6t8zCxy0r826mGWIc-AVWrXEuUq-q-qHnc0a6z1-ZIoJs?purpose=inline)

Entdecken should feel like opening a German digital magazine.

# **Entdecken.**

Die Sprache. Die Kultur. Die Gegenwart.

[Magical Munich Law Library - How To Visit Juristische Bibliothek (2026)!](https://images.openai.com/static-rsc-4/s3kmvqCC_YpmdfOYZSZ6nwQwN81tP0geV01BHXLB-lmp0j85tX0-0ppk4rApltUorAeo0YpYQxLJYjgtF6Stb1ppZ3178nC4sA_kyhF4_13UKjwp2qFeCbtIOAXBfiRXkS6TlK7M6qi346c1FAi6Q_RAT8CYvXLwSNLbj9bzrA8?purpose=inline)

KULTUR · 8 MIN LESEZEIT

# **Die deutsche Debatte über die Zukunft der Arbeit.**

Wie Technologie, Gesellschaft und neue Arbeitsmodelle Deutschland verändern.

## **Dein nächster Lesestoff**

**Gesellschaft**

Warum sich unsere Städte verändern

6 Min. · Artikel

**Hören**

Die Kunst des Widerspruchs

12 Min. · Podcast

Articles, podcasts, videos and collections are curated into an actual discovery experience. Categories become navigation, not a wall of filter pills.

## **03. READING | Immersive reading studio**

[justRead: EPUB & PDF Reader for iPhone and iPad | justRead.app](https://images.openai.com/static-rsc-4/Ic4_o4wfz1he_-CBKnINRwhgIFHlkmmriqoxxF4WyOansjOXSN7wy5hjeClRm61fc0jHa_QKvkw1Fta0YJNJNW2omViI-Gl88g9nWIbimCL5A_arTi2caKtV8VLjbmTwPX5bnd3oXNJmrIgy5TjK9utXdHxEwGae9YAOBLnEIcM?purpose=inline)

[The Best Reading App for eBooks – Kobo | Rakuten Kobo Portugal](https://images.openai.com/static-rsc-4/TQPtd5ZAeJc4qtUBMUxXtpb3OFcSoUDMNIg8iXsRpmAk6Vih-9XT-w-F6jZyOmVv3weI4rM8d0w_3Pt9Is8QqYvJl-ZRzSDJCKV0Ht2f6K2bzc0Sv_BqAWpXxpXdQ_hBzINACP68poxOljRdnIwgJiyRzMHtdmTSOTkMlW0-Hs4?purpose=inline)

[JustRead vs Apple Books vs Kindle vs BookFusion | justRead.app](https://images.openai.com/static-rsc-4/Ccl6iinq9r9AlcnWnf2d8Z5Z2ORmIN5hwIQzTjO00OK7By44c2xiQC2UMLU91pETq6_2W7dJFcC1LYa5WuxoG8b0uQFBYBO9yI0m57F6riOyyjucdymd-0QgD9rnxr_eTzRpqcfJfRYuRuzxdxbGIsTWalRK289Zq9iyjNhtkVA?purpose=inline)

Reading should be one of the best experiences in the application.

ZEITUNG · GESELLSCHAFT

# **Die Zukunft ist nicht das, was sie einmal war.**

Ein Essay über Fortschritt, Erwartungen und den gesellschaftlichen Wandel.

Die Geschwindigkeit technologischer Entwicklungen verändert nicht nur unsere Arbeitswelt, sondern auch die Art und Weise, wie wir unsere Zukunft wahrnehmen.

Während manche Menschen die neuen Möglichkeiten als Chance begreifen, sehen andere darin eine Entwicklung, die kaum noch zu kontrollieren scheint.

LESEFORTSCHRITT

12 / 24 Absätze

### **Interaction**

Select any word or phrase and a contextual intelligence layer appears:

SPRACHENTDECKUNG

# **begreifen**

to comprehend / to grasp

IN DIESEM KONTEXT

Nicht nur verstehen, sondern die Bedeutung gedanklich erfassen.

SPRACHNIVEAU

Präziser als verstehen. Häufig in abstrakten und argumentativen Zusammenhängen.

WORTVERBINDUNGEN

Zusammenhänge begreifen · die Tragweite begreifen · kaum zu begreifen

In meinen Wortschatz übernehmen

This interaction should feel immediate, context-aware and beautifully integrated, not like a dictionary pop-up.

## **04. LISTEN | Audio immersion**

[Mobile Music Player: Dark Theme by Anton Lapko on Dribbble](https://images.openai.com/static-rsc-4/HTA7WaaNJBPwy0RTgWqjDm-19L4rNEDvMKlZnVcpw9ccry_CCxMfYRx1t7BsAGCxW8O9Gd_Dg--UOaqCBnnu0R6WzraXllAs0Umxs_F75Hm15bzL8H9sxhlDPBuRgf2LwKFSqESrG9_u7mfgezWzfz9zIRnaNDl-Qcw_sqhFsFY?purpose=inline)

[Music Player UI | Dark Premium Experience by Dhyey Modi on Dribbble](https://images.openai.com/static-rsc-4/GsZN9Ca78VNcnXNYHGEd9QbGAp9V4AyvXjmLnflocigUrUsRJfTMPojQaWrJySby_CT_vQsuULQQqk70AixYtV6gqY9cCA5v6wHiyRQN6fendwpwjXS9gPzb4p3WU4pxwrrRvEQIvyggchgWk6CBRVRCRGNa7WhUqEkNA5pRNfg?purpose=inline)

[Music player screen :: Behance](https://images.openai.com/static-rsc-4/q_MPKfWnsb7kQV1K8vmQpbPqu0vPY-T3Mklr9Ks5lSYkh60dvizDBfsoHWi4ncSYZgby5QPIQVTKZ6dnryX8G52Ym7qJV5a7pexKdVeZ-fKK2gtT0CVVqCUaQJZwvIhKZO5wACpGAU5uU3jG-y2fJUvUYcCCrXZa68Gy8gsNmzw?purpose=inline)

Listening gets its own full-screen environment.

AUDIO IMMERSION

# **Warum wir unsere Meinung ändern.**

Deutschlandfunk · Gespräch

08:42 / 22:16

**Mit Text lernen**

**Ausdrücke entdecken**

The transcript follows the audio. The current phrase is highlighted in context. Words can be explored without stopping the listening experience. The app tracks what the learner actually understands, not merely whether they pressed play.

## **05. TRAIN | Adaptive practice**

[Heylama for B1 German Test Preparation (Telc, Goethe Zertificat, TestDaF, DSH)](https://images.openai.com/static-rsc-4/fXv_bJWbMf3OpwM2FxZ38oA7hajMZoLpP02yMnyUAjHSPVNiwdeQqSdOrjoVVzXUE3fu5UBxiOBsi3RlYmgr2Jh2qyf-IeTLHGDvQwomUx5h0JAGpSnmjvjPivvSSVfobN7rohC3vYqWQaE1gkniT0HILbdxnTsF2UdtnEhk_pQ?purpose=inline)

[Verbi - Language Learning Reimagined](https://images.openai.com/static-rsc-4/1UPRunXD7qMHoONoq7ZAZtmUgntuppG-xUPUYlWudqhfij_ryeSWlR0mouNJy64v5Mwc9SJn5k1xsRyOL2nnkkoLOqDCqhk1FYDJHP2h4lrsD_Fah8i5tiwtPhmGPAa5pnSr0Cbf_dqq_Rs-GWgKuy_2_0LjcEENWdF5D0FrMgI?purpose=inline)

[Learn German: Read and Listen by Zhivko Gerasimov](https://images.openai.com/static-rsc-4/E4MDOZoTxcD2gcf6oGN3u0WG-0mzu299NXbHe0F4WygdrCXaoX9p5FuBiaVvZ4-FVr3eK8GsZm3JwPiA1B7P63qlSJIAFH7BVUVMoZxcTURgSuZl30GjtZcoFuQ4RDLtmeewhCohuC3WRXc_tckAj0lUe_K6__OcU9cHUTIm9oA?purpose=inline)

Practice should feel like training, not homework.

SPRACHGEFÜHL · 03 VON 08

02:41

# **Welche Form klingt in diesem Kontext natürlich?**

Obwohl er wenig Zeit hatte, \_\_\_ er den Bericht fertig.

A · hat

B · bekam

C · wäre

D · würde

Entscheide dich. Anschließend erklären wir nicht nur die Lösung, sondern warum die anderen Möglichkeiten hier nicht funktionieren.

The design changes according to the exercise:

- Grammar: focus on the linguistic transformation.
- Listening: focus on audio and comprehension.
- Writing: focus on the document.
- Speaking: focus on expression and conversation.
- Vocabulary: focus on retrieval and contextual usage.

One design template must not govern all of them.

## **06. SPEAK | Conversation experience**

[voice chat by animesh on Dribbble](https://images.openai.com/static-rsc-4/o7h1oSf-2s3s3QzSY-1jJUeSQgqx_xLYMz1JVj7_nRwTkMRGM2ka27HcatQxQXXAHwQIPVCEwcMTJe8GhwouAL8t5qmeVjR7tyN3FQoFvMCOZgS6ErbVJdH2OVTsr6BwFtDb55txD8YXhTOM_sBoDp3vpqhWZPHUyctfrRtwa1o?purpose=inline)

[AI Voice animation by Thea Xu on Dribbble](https://images.openai.com/static-rsc-4/3Oqm8SR8Eu2YivPTD9VsqVB6aYrmkUfONLyy0idMOpRbc79oHRvnBMVjviBe2fIvywDK7L1Ht-WtwZzGlLztHZEf87ql3_280mQOp27FWSQDj7UA_8WqODMnDEt9YIPOWCedBaFLJejXTIgQPPVNh0cMcNHxnMlorqSBLllvMCM?purpose=inline)

[AuDesign Voice](https://images.openai.com/static-rsc-4/q_MPKfWnsb7kQV1K8vmQpbPqu0vPY-T3Mklr9Ks5lSYkh60dvizDBfsoHWi4ncSYZgby5QPIQVTKZ6dnryX8G52Ym7qJV5a7pexKdVeZ-fKK2gtT0CVVqCUaQJZwvIhKZO5wACpGAU5uU3jG-y2fJUvUYcCCrXZa68Gy8gsNmzw?purpose=inline)

No form with a text field and an Antwort button.

A speaking environment should feel like a conversation.

SPRECHTRAINING

# **Was denkst du darüber?**

Sollten Städte den Autoverkehr stärker einschränken?

Tippen, um zu sprechen

Formuliere deine Meinung, begründe sie und reagiere auf Gegenargumente.

After speaking, the learner sees feedback that is genuinely useful:

- The strongest sentence they produced.
- An unnatural expression.
- A more idiomatic alternative.
- The reasoning behind the correction.
- A targeted follow-up challenge.

Not simply a score of 76%.

## **07. WRITE | Writing studio**

[Focus Mode iPad - iA](https://images.openai.com/static-rsc-4/k1s4fUx4NWWgn4tDjhRcX58CZxwx1ksdgR84uCAFo7TSG7-E7gH1180BDynt6hzTdyAFLGnpVs-qGBcUTkFCHxrdKQ7FlqHrfVyEQtriGeslgpGbwiF83IJcwXzzwyQJqefXGYiz0SRkyC2KuKx-TAupsShi3gyhA6kHJ7rvi_k?purpose=inline)

Writing should be a focused environment.

The UI disappears. The text becomes the interface.

Features appear contextually:

- Argument structure
- Sentence refinement
- Formality
- Cohesion
- Grammar
- Vocabulary precision

Instead of displaying a giant AI correction box, feedback should be integrated into the text itself. The learner chooses whether to accept, reject or understand the proposed improvement.

The AI must teach the learner to revise, not replace their writing.

## **08. COACH | Your intelligence center**

[AI Productivity App UI by Juice Lab on Dribbble](https://images.openai.com/static-rsc-4/JnP-3USMY3PMAPOfRrSFcavqnFiZZxNp324U0DKlzOQu-gq78Luwu_o9BMfjQj0VBWhOSSNvpIlTRiCWjRahJixpZf7kcbCn1iRtza2tCkpXJ3e6xw8Bce6C_kbCBFsuaieazexQM8RMjKDhaJixl6RR3d1oxUZynjcxLv6nYvI?purpose=inline)

[TechNest Mobile App by Dmitro M. ✦ on Dribbble](https://images.openai.com/static-rsc-4/RzewMtQF4qUt3TYDuoPdU6Pp4D2WvrJZlk1CKTSN_K61jlQrQhzkh0Blez8KW4HPZpfpXncgA192Vp-JdHpvzY6XKmCpQmC9o-FjFbZEfNtyhLoMLZOogTMuKu7zpK0BNXU-fv0RogbkdUXfPUzV1xGaq3rAIxdJpXhxHLODFTc?purpose=inline)

[Try 3Q - Track Your Momentum. Protect Your Energy.](https://images.openai.com/static-rsc-4/AO6I6zK2uBV7cbf3ql5F8-Vf_a6YKeDW6qKV7sTdYy2opFqKxZmmwfBLx5IlU6sMwYqY7HVoLegjILvu6bE_zGyoPs7w3ZyKRSlgl7QqHTHhUgBSzwNPNN8Zi_CdYJ9bMNqPhmFlTVsuieeQuG4IZHtePG9swq5E50B5kxf_gwI?purpose=inline)

This is where the product's intelligence becomes visible.

DEIN SPRACHPROFIL

# **Du entwickelst dich.**

Deine letzten Übungen zeigen ein klares Muster.

## **Deine Stärken**

Leseverständnis

Stark

Grammatik

Fortgeschritten

Spontanes Sprechen

In Entwicklung

DEINE NÄCHSTE ENTWICKLUNG

## **Komplexe Gedanken spontan formulieren.**

Du kannst anspruchsvolle Texte verstehen. Beim freien Sprechen verwendest du jedoch noch weniger komplexe Satzstrukturen.

Progress is evidence-based. The app must not invent proficiency percentages from a handful of exercises.

## **09. PROFILE | Your learning life**

[AI-Powered Personal Tutor App by Sagor Shopon 🔥 for Design Veli on Dribbble](https://images.openai.com/static-rsc-4/1V2FZaA-spN97ulIkTrHqHX63fF2XdmhtkstrdfqGB5aIlyCUuaH4C3f1E1z6J_Hwj0OvbSsbdO1WhyYkETga0uLyjmZwmwIXZGPQpGfKS08Wq9XMhhvhU5U140m0qGgvDHZCKQNZsNJL3yokOrFZZZ3ybCtRnxg5562ffZgwuc?purpose=inline)

Your profile should be a personal archive rather than a settings dump.

- Your journey
- Your saved words
- Your collection
- Your notes
- Your history
- Your achievements, when meaningful
- Your goals
- Your settings

The layout is calm, organized and progressively revealed.

## **10. Navigation**

The shell is a four-destination system (revised 30 Nov 2026 — the owner
retired the five-tab dock; Coach and Profil became contextual entries):

Heute

Entdecken

Studio

Bibliothek

The navigation itself remains quiet. When the user enters a reading, listening, speaking or writing experience, it disappears. The activity owns the screen. Coach opens from the Heute masthead and keeps Heute lit underneath; Profil opens from the same line and takes the whole screen.

# **The actual premium design system**

**Obsidian**

\#111214 · Main immersive canvas

**Editorial Paper**

\#EEE9DF · Reading environments

**Graphite**

\#252528 · Secondary surfaces

**Antique Gold**

\#D2A452 · Meaningful emphasis

Typography:

- **Display:** sophisticated editorial serif, reserved for stories, insights and moments of significance.
- **Interface:** modern sans-serif, precise, highly readable.
- **Learning content:** carefully optimized for extended reading.
- **Data:** restrained monospaced or tabular figures where appropriate.

Avoid putting a serif headline on every single card. Typography needs hierarchy and restraint.

This is the UI/UX direction I would pursue: **immersive, editorial, content-led, intelligent, and activity-specific**, with the daily experience, reading, listening, speaking, writing, practice and coaching each designed as their own world.

The visual examples above are concept directions, not screenshots of a built application. The implementation should go considerably further than these mockups.

---

## Implementation instruction (29 Nov 2026)

Build this direction, and improve it further than the mockups. It is the goal: the app must look and function like this document — every section (01–10) and the design system — verified by device screenshots against it, not by reading code. Nothing counts as done until it is seen on a real build next to the reference images.

Concrete calls already made from this direction (29 Nov 2026):
- The invented "Schätzung 45 %" goes. Coach shows only what the learner's work actually proves.
- Speaking loses the text field and the Antwort button — it becomes a real conversation.
- Writing feedback moves into the text itself instead of a giant correction box.
- The word tap becomes the contextual SPRACHENTDECKUNG layer — meaning in context, level, collocations, save to vocabulary.
- The nav goes quiet and disappears inside reading, listening, speaking and writing. Üben becomes Trainieren (retired 30 Nov 2026: Üben is now Studio, four skill rooms; the curriculum workshop sits behind its tools rail).
- Colours are exact: Obsidian #111214, Editorial Paper #EEE9DF, Graphite #252528, Antique Gold #D2A452.

---

## Decisions recorded 2 Dec 2026 (Instinct, audit G15, G17, G3)
- Profil dock (G15): REVERSED on 2 Dec 2026, 10:56 Berlin (Instinct, on Andrew's decision: the dock stays). The earlier G15 entry that hid the primary dock on the Profil route is withdrawn; `shouldHidePrimaryNavigation` no longer lists `ROUTE_PROFILE`, so the dock stays visible on Profil.
- Fux milestones (G17): the milestone surface is the finished-session header in the debrief (`CoachDebriefScreen`, "SESSION ABGESCHLOSSEN"), where Fux celebrates quietly with no confetti, trophy or score. No separate milestone screen exists or is planned.
- Reduced motion (G3): the reduced-motion feature was removed on purpose on 2 Dec 2026. Fux's typing loop and bob always run. Comments that claimed otherwise were corrected.


- Profil library (2 Dec 2026, Instinct, Andrew 11:04): the rows "Verlauf" and "Meine Notizen" are removed. Fortschritt already opens from "Fortschritt ansehen" at the top of Profil and from Coach; the app has no notes feature or storage. MASTER-SPEC §47.10 still lists both rows (spec gap).
- Studio and Üben merged (2 Dec 2026, Instinct, Andrew 11:07 and 11:08): Studio (dock tab) is the one place for the four skill rooms (Sprechen, Hören, Lesen, Schreiben) and the Prüfung entry. The Üben hub no longer repeats them: it is the Lehrwerk behind Studio's tools rail and holds the collocation drill, Grammatik and the module checks. Removed from Üben: the Spontan-sprechen photo card, the Hören, Lesen, Schreiben and Dialoge rows and the Prüfungssimulation action. Üben still opens as the review landing (reminder deep link, Wiederholung rows). Üben screenshot baselines change.
