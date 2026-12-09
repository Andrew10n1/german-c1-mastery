# Umgangssprache: sources for real colloquial German (9 Dec 2026)

Owner rules applied: no sentence written or paraphrased by a model; free only; source credit and licence on every item; honest labels.
Rule 7 (personal use) means licences are not a gate, but they are recorded anyway.
Builder: `scripts/build_colloquial_batches.py` (tests: `scripts/test_build_colloquial_batches.py`).

## What was actually fetched (9 Dec 2026)

| Source | What I did | Result |
|---|---|---|
| German Wiktionary dump `dewiktionary-latest-pages-articles.xml.bz2` (272 MB, dated 1 Dec 2026) | downloaded, parsed all 1.43 M pages | works; see below |
| Wiktionary web API | tried | HTTP 429 from the shared egress; the dump was used instead |
| Tatoeba `deu_sentences_detailed.tsv.bz2` (788,602 German sentences) and `sentences_with_audio.csv` | downloaded, parsed | works |
| de.wikipedia "Modalpartikel" (`action=raw`) | fetched | source of the particle list |
| Common Voice (Hugging Face API), Leipzig Corpora site | HTTP HEAD only (200) | content NOT inspected |
| Wikiquote, Wikivoyage, UD treebanks, OpenSLR, FOLK/IDS, licensed podcast transcripts | NOT fetched | no verdict beyond "unverified" |

## Verdicts

### German Wiktionary: ADD (used)
- Licence: Wikimedia text is CC BY-SA 4.0 (page footer; not re-read from a live page this session, the dump carries no licence header).
- Bulk access: dump, no key. Page-level register labels are per sense: `{{ugs.}}`, `{{K|ugs.|...}}`, `''umgangssprachlich:''`, also salopp, jugendsprachlich, derb, vulgaer, abwertend.
- In the 1 Dec 2026 dump: 5,818 German pages matched a loose label/word-class filter; 4,205 entries kept after sense-level parsing (4,062 colloquial words, 58 particle/colloquial-partikel, 35 colloquial contractions).
- Examples (`{{Beispiele}}`) are mostly written by Wiktionary editors (human, CC BY-SA); the headword is marked in italics, which gives the gap for free. Examples that carry a `<ref>` quote a book or web page with its own rights: NOT taken.
- Synonyme / Sinnverwandte Woerter: used only to keep a listed synonym out of the distractors.
- Risks: whether an unreferenced example was copied from somewhere else cannot be verified; sense labels are editor judgement (e.g. "Lampe", "Feuerwehrauto" carry an ugs. sense); regional (Swiss, Bavarian) forms are included when labelled ugs.; some words are rare (mitigated by a Tatoeba frequency floor of 3 tokens).

### Tatoeba: ADD (used, contractions and two particles only)
- Licence: CC BY 2.0 FR for sentences (the existing Tatoeba batch uses the same string); some sentences are CC0, the export does not say which. Authors are in column 4 of the detailed export.
- Bulk: yes. Audio: 32,937 German sentences have audio, but the audio licence column is empty for 16,344 rows, CC BY-NC 4.0 for 11,262, CC BY 4.0 for 5,334. Audio is NOT wired (unclear / NC per recording).
- Counts of contraction hits in the 788k sentences (token match): gibt's 190, ich's 150, hab's 139, wenn's 78, mach's 61, wird's 46, `'n` 43, tut's 16, gehts 9, haste 5, isses 2 ... Particles: halt 384, eh 92 (both include non-particle uses, see rules).
- Conversational share is low: most Tatoeba German is translation-driven and standard. Yield after rules: 260 items (cap 160 + 100).

### de.wikipedia "Modalpartikel": ADD as word list
- Quote: "Zu der Hauptklasse der Modalpartikeln [...] zählen aber, auch, bloß, denn, doch, eben, eigentlich, etwa, halt, ja, mal, nur, schon, vielleicht und wohl." CC BY-SA 4.0. These 15 words are the particle list (copied, not invented).

### MAYBE (not used, unverified)
- Common Voice German (CC0 text): the site answers, but I did not read sentences. Sentences are mostly Wikipedia/parliament text; very likely little colloquial. Needs a sample check before any use.
- Leipzig Corpora (web/news sentences): site reachable; licence per corpus (CC BY) not read; sentences are shuffled single lines without context. Needs sampling.
- Wikiquote / Wikivoyage dialogue snippets: not fetched.

### NO / not checked
- UD German treebanks: not fetched. From memory they are newspaper, Wikipedia, literature and a few forum/web sets; I did not verify any is conversational, so no claim.
- FOLK / IDS (spoken corpus, registration needed): not fetched; registration is a manual step for the owner. Best real spoken source, in principle.
- OpenSLR spoken corpora, podcast transcripts: not fetched.

## Selection rules (all in the script; nothing hand-picked)
1. Word lists come from sources: colloquial contractions = Wiktionary Kontraktion entries with an ugs./umgangssprachlich/salopp/jugendsprachlich sense; particle list = the 15 Wikipedia words + Wiktionary Modalpartikel/Abtoenungspartikel and ugs. Partikel/Antwortpartikel; colloquial words = Wiktionary Adjektiv/Adverb/Substantiv/Verb with a colloquial sense, single token, headword token count >= 3 in Tatoeba.
2. Wiktionary example: its sense number must be a colloquial sense, no `<ref>`/template/link, balanced quotes/brackets, 4 to 28 words, the italic span equals the headword, exactly one occurrence in the sentence.
3. Tatoeba: exactly one list token per sentence, 4 to 20 words; contractions matched with optional apostrophe; capitalised sentence start counts only with an apostrophe; `halt`/`eh` only lower case and not sentence-initial, not "eh und je".
4. Spoken-only shapes: `durchs/uebers/vors/unters/hinters/fuers...` (prep + das) are dropped as standard written German; homographs `vorn`, `hintern`, `sowas` dropped.
5. Distractors: three other words of the same real list (contractions: same shape group first, same apostrophe style; words: same word class and capitalisation); a listed Wiktionary synonym of the answer (either direction) is excluded.
6. Filters: blocklist of stems (vulgar, slurs, sexual, blasphemy, death/illness, "fett") applied to headword and sentence; senses with derb, vulgaer, abwertend, beleidigend, Schimpfwort etc. dropped.
7. Deterministic: seed 20261209, sorted inputs, dedupe by gapped sentence; caps 200/260/600 (Wiktionary) and 160/100 (Tatoeba); total output 0.86 MB (< 1.5 MB).

## Output (committed)
- `app/src/main/assets/c1_cloze_umgangssprache_010_wiktionary.json`: 633 items (kontraktion 10, partikel 23, wort 600).
- `app/src/main/assets/c1_cloze_umgangssprache_011_tatoeba.json`: 260 items (kontraktion 160, partikel 100).
- `app/src/main/assets/c1_umgangssprache_paare_010.json`: 6 "Umgangssprache vs Standard" pairs. The source supplies the pairing itself (the Wiktionary sense line reads e.g. `{{ugs.}} [[geht]] [[es]]`). NOT wired into any screen (too few to justify a surface).
- `scripts/colloquial_wordlists.json`: the derived word lists (provenance snapshot).
- Fields per item: id, pillar MODALPARTIKELN, topic (`umgangssprache_*`), prompt, sentence_gap, answer, options, source, source_title (Wiktionary), source_url, author, licence, licence_url, register_label, processing.

## Wiring
Three new `GrammarPatternCatalog` entries (`umgangssprache_kontraktion`, `umgangssprache_partikel`, `umgangssprache_wort`, matched by `topic`) so the items appear in the existing "Grammatik fällig" / "Weitere Muster" screens; the two batches are added to `GrammarClozeLoader.FILES`. No new screen.

## Known quality limits (needs editorial review)
- Ambiguity: particle and interjection distractors can fit a sentence too (halt/eben/ja/doch overlap); only listed synonyms are excluded.
- The "Wörter" class tests recognition of colloquial vocabulary; some answers are guessable from word class, and regional words occur.
- Pattern names and hints are drafts.
