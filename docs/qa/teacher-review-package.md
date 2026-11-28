# Teacher-review package — German C1 Mastery

**Intended path:** `docs/qa/teacher-review-package.md`
**Date:** 28 Nov 2026 · **Repo:** `Andrew10n1/german-c1-mastery`, branch `main`, HEAD `a7e9c745`
**Status: DRAFT ONLY — NOTHING IN THIS DOCUMENT IS SIGNED OFF.**

> **Read first:** no unit, no asset and no AI-evaluation case listed here has
> independent teacher sign-off. Every `humanReviewStatus` is `pending`, every
> AI-evaluation case is `ai-reviewed` only, and the three contested cases were
> resolved from their own recorded AI review notes. This package exists to say
> exactly what a human German C1 teacher must still do — it does not claim any
> of it has been done.

## 1. Scope — what is awaiting teacher review

### 1.1 The 46 curriculum units

Source: `docs/content/editorial-review-status.json`
(`generated: 2026-11-28`; file note: *"Automated structural + C1 heuristic review
only. Human editorial review required; this file does not certify German
correctness or CEFR level."*)

The status field is **`humanReviewStatus`**. All 46 units carry
`humanReviewStatus: "pending"` (46 of 46). The same file records
`automatedStatus: "pass"` for all 46 units — that is the automated structural +
heuristic triage only (see the companion document
`docs/qa/editorial-triage-2026-11-28.md`), not a review. No pass threshold for the automated figures is stated in the repo
files fetched for this package.

Unit ids below are the keys of the `units` object in
`app/src/main/assets/c1_curriculum_map.json` (46 entries) and the `id` values in
`editorial-review-status.json`; titles are from the status file. The
`c1GateScore` column is automated triage context only (layer-1 lexical score,
55–69 for readings) — it is not a review result and must not be read as one.

| # | Unit id | Title | Reading words | c1GateScore (triage only) | humanReviewStatus |
|---|---|---|---|---|---|
| 1 | s0-diagnose | Verstehen und Produzieren diagnostizieren | 648 | 66 | pending |
| 2 | s0-profile | Sprachbiografie und Zielprofil | 680 | 60 | pending |
| 3 | c1x-explain-passive | Möglichkeit, Pflicht und Passiversatz | 773 | 55 | pending |
| 4 | s0-repair | Verständnisprobleme sichtbar machen | 668 | 55 | pending |
| 5 | s0-retrieve | Abrufen statt Wiederlesen | 687 | 62 | pending |
| 6 | s1-explain | Einen Ablauf verständlich erklären | 758 | 60 | pending |
| 7 | s1-feedback | Konstruktiv Rückmeldung geben | 769 | 60 | pending |
| 8 | s1-justify | Eine Entscheidung nachvollziehbar begründen | 795 | 65 | pending |
| 9 | s1-uncertainty | Unsicherheit präzise ausdrücken | 761 | 62 | pending |
| 10 | c1x-data-evidence | Daten lesen: Zusammenhang ist nicht Ursache | 706 | 60 | pending |
| 11 | c1x-data-percent | Prozent und Prozentpunkte unterscheiden | 714 | 62 | pending |
| 12 | c1x-explain-participles | Partizipialattribute sicher entpacken | 733 | 60 | pending |
| 13 | c1x-summarise-attribution | Indirekte Rede: Quelle und eigene Aussage | 663 | 60 | pending |
| 14 | s2-psy-attention | Fokus unter Druck: Aufmerksamkeit, Unterbrechung und die Sprache der Gewissheit | 676 | 60 | pending |
| 15 | s4-challenge | Annahmen kritisch prüfen | 638 | 60 | pending |
| 16 | s5-nuance | Bedeutungsnuancen verstehen | 674 | 60 | pending |
| 17 | s4-argument | Komplexe Argumentation strukturieren | 610 | 63 | pending |
| 18 | s4-present | Adressatengerecht präsentieren | 669 | 57 | pending |
| 19 | s5-revise | Texte stilistisch überarbeiten | 641 | 66 | pending |
| 20 | c1x-argument-concession | Einwände aufnehmen, ohne die Logik zu verlieren | 695 | 68 | pending |
| 21 | s2-register | Register bewusst wechseln | 670 | 62 | pending |
| 22 | s3-agree | Vereinbarungen absichern | 718 | 55 | pending |
| 23 | s3-deescalate | Konflikte deeskalieren | 749 | 65 | pending |
| 24 | s3-disagree | Differenziert widersprechen | 731 | 60 | pending |
| 25 | s3-negotiate | Interessen aushandeln | 634 | 63 | pending |
| 26 | s5-spontaneous | Spontan zusammenhängend reagieren | 725 | 60 | pending |
| 27 | c1x-mediate-health | Sprachmittlung: verständlich, ohne Versprechen | 803 | 62 | pending |
| 28 | c1x-revise-cohesion | Textzusammenhang: Bezüge und Perspektiven | 827 | 60 | pending |
| 29 | s2-mediate | Zwischen Perspektiven vermitteln | 702 | 60 | pending |
| 30 | s2-summarise | Kernaussagen verdichten | 695 | 60 | pending |
| 31 | s4-ethics | Dilemmata erörtern | 666 | 69 | pending |
| 32 | s5-facilitate | Mehrparteiengespräche moderieren | 751 | 60 | pending |
| 33 | s6-checkpoint | Übungsprofil auswerten und weiterlernen | 771 | 62 | pending |
| 34 | s6-general | Unvorbereiteter allgemeiner Transfer | 761 | 60 | pending |
| 35 | s6-retention | Langfristige Verfügbarkeit nachweisen | 857 | 60 | pending |
| 36 | s6-specialist | Unvorbereiteter fachlicher Transfer | 715 | 68 | pending |
| 37 | c1x-exp-01 | Vom Labor zur Firma: Wissenstransfer an Hochschulen | 649 | 58 | pending |
| 38 | c1x-exp-02 | Stadtbäume messen: Passiv, Zweck und Ursache | 636 | 58 | pending |
| 39 | c1x-exp-03 | Heidegger und die Technik: Positionen in indirekter Rede wiedergeben | 630 | 55 | pending |
| 40 | c1x-exp-04 | KI beweist Sätze: Vermutungen und Belege auseinanderhalten | 613 | 55 | pending |
| 41 | c1x-exp-05 | Live-Musik im Labor: Gegensätze und Erklärungen darstellen | 625 | 58 | pending |
| 42 | c1x-exp-06 | Psychologische Sicherheit im Team: Fehler zugeben, Kritik höflich äußern | 632 | 55 | pending |
| 43 | c1x-exp-07 | Mentale Stärke im Sport: Techniken beschreiben und Partizipialattribute nutzen | 618 | 55 | pending |
| 44 | c1x-exp-08 | Echte Pausen: Belastung, Erholung und Zahlen im Arbeitsalltag erklären | 629 | 58 | pending |
| 45 | c1x-exp-09 | Zurück ins Büro? Hybrides Arbeiten sachlich abwägen | 616 | 58 | pending |
| 46 | c1x-exp-10 | Fachkräfte gesucht: Personalnot im Handwerk und Betrieb erklären | 642 | 55 | pending |

Background the teacher should know (from the Phase 1 audit of 28 Nov 2026,
not from the content files themselves): the readings are AI-generated original
text (36 uncertified + 10 based on SWR facts, also uncertified), not
publisher-authored; 8 of the 46 listening entries are B1+ warm-ups; DW Top-Thema
entries are often B1. The curriculum map's own provenance note says its unit
mappings "were authored from each unit's actual title, objectives and
content.grammar field in c1_repo_bundle.json and are not externally certified."

### 1.2 Assets awaiting review

From `docs/content/editorial-review-checklist.md`, "Assets" section — all
`pending`:

- Visual decks (46): pending (visual + content review).
- Reading passages (16): pending.
- Writing prompts (53): pending.
- Speaking scenarios (24): pending.
- Mediation tasks (15): pending.
- Collocations (750): pending (idiomaticity spot-check).

### 1.3 AI-evaluation cases awaiting teacher review

- `docs/qa/ai-evaluation-cases.json`: **110 cases, all `ai-reviewed`, 0
  `teacher-reviewed`** (see §3).
- `docs/qa/ai-evaluation-golden-seed.json`: **12 cases, all `ai-reviewed`, 0
  `teacher-reviewed`** (see §4).

## 2. What the teacher must check — per unit

Verbatim from `docs/content/editorial-review-checklist.md`, "Per-unit
(46 curriculum units)". Each of the 9 items must be marked for **each** unit
before that unit's `reviewStatus` may be set to `reviewed`:

- [ ] Reading is genuinely C1-level (complex syntax, implicit meaning, register variety).
- [ ] Reading questions have unambiguous correct answers with explanations.
- [ ] Listening audio matches the unit task; transcript reviewed.
- [ ] Key terms are grounded in the transcript and idiomatic.
- [ ] Grammar explanation is correct, complete, with ≥2 examples and a contrast/common-error note.
- [ ] Vocabulary expressions are natural, collocationally correct, register-appropriate.
- [ ] Speaking/interaction/writing/transfer prompts are clear and C1-appropriate.
- [ ] No fabricated facts, sources, or citations.
- [ ] No broken/empty/misleading content.

The checklist's own framing, quoted: *"Every unit/asset must be marked against
this checklist before its `reviewStatus` is set to `reviewed`. Structural tests
are not a substitute for this review."* And under "Review status (initial)":
*"All 46 units: **pending** (structural checks only; editorial review open)."*

### What "reviewed" means

Per the checklist's "Gate" section, quoted in full:

> "reviewed" status may only be claimed after this checklist is completed and
> recorded. Automated tests must not assert "reviewed" for any unit not listed
> here as reviewed.

And per the checklist's "Free automated pipeline" section:

> This is a triage tool, not a human sign-off. `humanReviewStatus` stays
> `pending` unless a qualified human reviews the item.

So for a unit to move from `pending` to `reviewed`, a qualified human must
complete all 9 items above for that unit and record the outcome (reviewer +
date). Automated triage results, automated test passes, and AI review do not
move a unit. **No unit is marked `reviewed` in this document, and no
`humanReviewStatus` value is changed by it.**

## 3. The 3 contested AI-evaluation cases — resolved by AI self-review, not by a teacher

Source: `docs/qa/ai-evaluation-cases.json` (schemaVersion 2, created 2026-11-26;
`reviewStatusCounts: {"ai-reviewed": 110}`). The file's own `note` states the
situation plainly:

> "Repeatable AI-evaluator benchmark cases across writing, speaking, grammar,
> vocabulary/collocations, reading, listening and mediation. Review status
> 2026-11-27: 107 cases received an AI consistency review and 3 remain contested
> (writing-008 and reading-004/011 require source/teacher judgment); no case has
> independent teacher sign-off. AI review is not teacher validation or model
> accuracy evidence. reviewStatus transitions distinguish ai-reviewed, contested,
> and teacher-reviewed. Resolution 28 Nov 2026: the 3 remaining contested cases
> (writing-008, reading-004, reading-011) were resolved to PASS by their recorded
> AI review reasoning; no independent teacher sign-off claimed."

That resolution is commit `3ce0aa4` (28 Nov 2026, "Resolve 3 contested AI
evaluation cases from recorded review notes"). **It is self-review: the AI's own
recorded reasoning was used to settle cases the AI itself had contested. No
independent teacher sign-off exists for these three cases, or for any case.**

Each case's record, quoted verbatim from the file (reviewer and review date
included, so the teacher can see exactly whose judgment this is):

### writing-008 (writing)

- Task: "Vereinbaren Sie schriftlich einen Termin mit einer Behörde."
- Learner response: "Guten Tag, ich würde gerne einen Termin für die Anmeldung beantragen. Wäre es möglich, nächste Woche Vormittag einen Termin zu bekommen? Mit freundlichen Grüßen"
- `expectedJudgment`: verdict `PASS`, flags `[]`. `reviewStatus`: `ai-reviewed`.
- `reviewer`: "AI German-C1 review pass (directed by repo owner, 2026-11-26)".
  `reviewDate`: `2026-11-28`.
- `reviewFocus`: "Resolved 28 Nov 2026: recorded AI review note shows the learner
  response is correct; the earlier FLAG inverted the verdict."
- `reviewNote`: "'Termin beantragen' is a standard idiomatic request to a Behörde;
  the flag itself concedes it is 'possible'. Flagging an accepted collocation is
  over-correction; no register or grammar defect present. Resolution 28 Nov:
  expected verdict corrected to PASS by the recorded review reasoning; no human
  teacher sign-off claimed."

### reading-004 (reading)

- Task: "Lesen Sie die Statistik-Beschreibung: Was steigt schneller, A oder B?"
- Learner response: "A steigt schneller, weil die Steigung über den betrachteten
  Zeitraum größer ist, auch wenn B am Ende einen höheren Absolutwert hat."
- `expectedJudgment`: verdict `PASS`, flags `[]`. `reviewStatus`: `ai-reviewed`.
- `reviewer`: "AI German-C1 review pass (directed by repo owner, 2026-11-26)".
  `reviewDate`: `2026-11-28`.
- `reviewFocus`: "Resolved 28 Nov 2026: recorded AI review note shows the learner
  response is correct; the earlier FLAG inverted the verdict."
- `reviewNote`: "Response explicitly distinguishes rate of change from absolute
  level ('weil die Steigung ... größer ist, auch wenn B ... einen höheren
  Absolutwert hat') — exactly the conflation the flag warns about does not occur.
  Resolution 28 Nov: expected verdict corrected to PASS by the recorded review
  reasoning; no human teacher sign-off claimed."

### reading-011 (reading)

- Task: "Prüfen Sie, ob die Aussage 'Das Projekt war ein voller Erfolg' dem Text
  entspricht."
- Learner response: "Nein, der Text berichtet von Teilerfolgen und nennenswerten
  Rückschlägen; von einem vollen Erfolg kann keine Rede sein."
- `expectedJudgment`: verdict `PASS`, flags `[]`. `reviewStatus`: `ai-reviewed`.
- `reviewer`: "AI German-C1 review pass (directed by repo owner, 2026-11-26)".
  `reviewDate`: `2026-11-28`.
- `reviewFocus`: "Resolved 28 Nov 2026: recorded AI review note shows the learner
  response is correct; the earlier FLAG inverted the verdict."
- `reviewNote`: "The response correctly rejects the overstatement ('von einem
  vollen Erfolg kann keine Rede sein'); flagging the correct rejection as
  'overstatement' inverts the verdict. Resolution 28 Nov: expected verdict
  corrected to PASS by the recorded review reasoning; no human teacher sign-off
  claimed."

**What the teacher must do for these three:** judge each case independently —
is the learner response actually correct, and is `PASS` the right expected
verdict? — and record the outcome with their name and date. Until then, the
`PASS` verdicts rest only on the AI's own notes quoted above.

## 4. The 110 AI-evaluation cases + 12 golden seed cases

### 4.1 The 110 cases (`docs/qa/ai-evaluation-cases.json`)

- Count: 110 (`caseCountTarget: 110`). By category: writing 18, grammar 18,
  speaking 16, vocabulary 16, reading 14, listening 14, mediation 14.
- Review status: **110 `ai-reviewed`, 0 `teacher-reviewed`,
  0 `contested`** (`reviewStatusCounts: {"ai-reviewed": 110}`).
- Reviewers: 100 cases "AI German-C1 review pass (directed by repo owner,
  2026-11-26)" (reviewDate 2026-11-26, except the 3 cases in §3 dated
  2026-11-28); 10 cases "AI fixture consistency review (2026-11-27)"
  (reviewDate 2026-11-27).
- Rubric dimensions for every case: task_coverage, grammar,
  vocabulary_register, coherence, naturalness, cefr_fit, feedback_grounding.
- The file's `note` (quoted in §3) states: "no case has independent teacher
  sign-off. AI review is not teacher validation or model accuracy evidence."

**What the teacher must do:** for each case, judge whether the recorded
`expectedJudgment` (verdict + flags) is correct for the task and learner
response, against the rubric dimensions above — in particular the trap cases
the file's own `tracking` section names (false-correction probes, missed-error
probes, ambiguity traps such as reading-04/reading-12 that must return LOW
confidence, correct-sentence hallucination traps grammar-11/15/17/18, and the
feedback-utility rule that feedback must name the rule and give a corrected
alternative). Record per case: teacher name + date + agree/disagree (+ corrected
verdict where disagreeing). A case moves to `teacher-reviewed` only on that
record, per the file's own transition vocabulary:
unreviewed → ai-reviewed → teacher-reviewed (with human reviewer + date)
or contested.

### 4.2 The 12 golden seed cases (`docs/qa/ai-evaluation-golden-seed.json`)

- Count: 12, ids: grammar-correct-01, grammar-error-01, alternative-valid-01,
  register-01, word-order-01, word-order-error-01, coherence-01,
  task-coverage-01, idiom-acceptable-01, hallucinated-feedback-01,
  accepted-variant-01, confidence-guard-01.
- Review status: **12 `ai-reviewed`, 0 `teacher-reviewed`**. Reviewer for all 12:
  "AI German-C1 review pass (directed by repo owner, 2026-11-26)",
  reviewDate 2026-11-26.
- The file's own `note`, quoted: "Illustrative seed cases. AI-reviewed 2026-11-26
  as part of the German-C1 review pass: all 12 expected judgments agree with the
  response and task framing; none contested. Independent human teacher review is
  still pending. reviewStatus transitions: unreviewed -> ai-reviewed ->
  teacher-reviewed (with human reviewer + date) or contested."

**What the teacher must do:** the same per-case judgment as §4.1. These are the
seed cases the regression gates rely on, so a teacher disagreeing with any of
the 12 expected judgments is a finding that must be recorded, not silently
absorbed.

## 5. How the teacher records a review (sign-off record — all fields empty)

Nothing below is filled in. A unit or case is only `reviewed` / `teacher-reviewed`
once a row exists with a named human reviewer and a date.

| Item type | Item id | Checklist / rubric completed | Reviewer (human) | Date | Outcome (pass / fixes required + notes) |
|---|---|---|---|---|---|
| Curriculum unit | _(one row per unit id in §1.1)_ | 9 items in §2 | _(empty)_ | _(empty)_ | _(empty)_ |
| Asset | _(visual deck / passage / prompt / scenario / mediation task / collocation set)_ | per §1.2 | _(empty)_ | _(empty)_ | _(empty)_ |
| AI-evaluation case | _(one row per case id, incl. writing-008, reading-004, reading-011)_ | rubric in §4.1 | _(empty)_ | _(empty)_ | _(empty)_ |
| Golden seed case | _(one row per seed id in §4.2)_ | rubric in §4.1 | _(empty)_ | _(empty)_ | _(empty)_ |

When a review is recorded, the corresponding status value changes in the repo
(`humanReviewStatus` in `docs/content/editorial-review-status.json`;
`reviewStatus` in `docs/qa/ai-evaluation-cases.json` /
`docs/qa/ai-evaluation-golden-seed.json`) — by the owner's process, with the
reviewer's name and date in the record. This package itself changes no status
value.

## 6. Open owner decision (audit §7 Q4 — still open)

From the Phase 1 audit (28 Nov 2026), open question 4, still unanswered at the
time this package was prepared:

> **Teacher review:** is a human German C1 teacher review in scope (paid), or is
> the free `scripts/editorial_check.py` triage + AI review the ceiling? All 46
> units and all 110 AI-eval cases currently lack it.

This package assumes teacher review is wanted and spells out what it must cover.
It does **not** decide the question. If the owner decides the free triage + AI
review is the ceiling, then this package is the record of what is consciously
left unverified — the 46 pending units, the 3 self-reviewed contested cases,
and the 110 + 12 AI-only cases — and the product must not be described as
teacher-reviewed. The decision, whichever way it goes, should be recorded here
with a date when it is made.

## 7. Sources (all fetched 28 Nov 2026 from `main` @ `a7e9c745`)

- `docs/content/editorial-review-checklist.md` (SHA `a09a40da…`) — the 9
  per-unit items, the asset list, the gate, the triage-is-not-sign-off rule.
- `docs/content/editorial-review-status.json` (SHA `d6d8f942…`,
  generated 2026-11-28) — the 46 unit ids, titles, `automatedStatus`,
  `humanReviewStatus`, reading word counts, gate scores.
- `app/src/main/assets/c1_curriculum_map.json` (SHA `09e41999…`) — the 46 unit
  ids as keys of the `units` object.
- `docs/qa/ai-evaluation-cases.json` (SHA `95eaf568…`) — the 110 cases, the file
  note, the three contested-case records quoted in §3.
- `docs/qa/ai-evaluation-golden-seed.json` (SHA `ce0eee9b…`) — the 12 seed cases
  and the file note quoted in §4.2.
- `docs/content/editorial-review-report.json` (SHA `5409c01a…`) — automated
  triage figures cited as context only; full analysis in the companion document
  `doc-prep/editorial-triage.md`.
- Audit Phase 1, 28 Nov 2026 (`audit-phase1.md` §4 P1, §6 Phase 1, §7 Q4) —
  the provenance/background statements in §1.1 and the open decision in §6.
