# Grammar sources for Passiv and Praeposition + Dativ (9 Dec 2026)

Research only, no app code changed. Goal: real, freely reachable German sentences that can be gapped by rule (no written text, owner rules 1, 2, 7) for the two patterns that `GrammarPatternCatalog` deliberately lacks. Sandbox: all fetches ran through the agent proxy on 9 Dec 2026.

## What the app consumes today
- Cloze items are JSON arrays in `app/src/main/assets/c1_cloze_*.json`, parsed by `GrammarClozeLoader` (file list is a hard-coded `FILES` list). Item shape (verified in `c1_cloze_tatoeba_002.json` and `c1_cloze_wikipedia_004_nomen_verb.json`): `id, pillar, [topic], type="cloze_mc", prompt, sentence_gap (one ____), answer, options (4, distinct, answer included), source, [source_title], source_url (https), author, licence, licence_url, processing`.
- `GrammarRoundBuilder.byPattern` maps an item to a catalogue pattern via `GrammarPatternCatalog.forClozeItem(topic, answer)`; so new patterns need (a) catalogue entries with `answerWords`/`topicTags`, (b) a `pillar` that exists in `C1Pillar` (no PASSIV or PRAEPOSITION pillar exists; owner/Claude Code must choose an existing one or add one), (c) new file names appended to `FILES`. Those are outside this doc.
- No generator script for the existing batches is on main (scripts/ has none for cloze; the Tatoeba one lives on `origin/feat/grammar-cloze-tatoeba`), so the sketch below is a new script.

## Candidate sources

### 1. Universal Dependencies German-GSD (UD_German-GSD)  - verdict ADD (both patterns)
- URL: https://github.com/UniversalDependencies/UD_German-GSD (fetched raw: https://raw.githubusercontent.com/UniversalDependencies/UD_German-GSD/master/de_gsd-ud-train.conllu, 19.6 MB, HTTP 200).
- Contents: about 13.8k train sentences (plus dev/test) of news, reviews and Wikipedia text, CoNLL-U with lemma, UPOS, Case/Number/Gender, deprel. Passive is encoded as `aux:pass` (not `Voice=Pass`; I counted zero Voice features in GSD and HDT).
- Bulk: yes, plain files on GitHub raw.
- Licence quoted from README: "made available under a CC BY-SA 4.0 ... See attached LICENSE file for the text of CC BY-SA." and "Google gave permission to drop the "NC" restriction from the license." Per-sentence attribution: `sent_id` (e.g. train-s6347) plus treebank name; original Wikipedia/news provenance is not per-sentence.
- Rule: Vorgangspassiv = token with deprel `aux:pass`, lemma `werden`, VerbForm=Fin, head participle starting with ge-/ending -iert. Modal-Passiv = `aux:pass` werden VerbForm=Inf plus a sentence-level `aux` modal. Zustandspassiv = `aux:pass` lemma `sein`. Praeposition + Dativ = `case` child in {mit,nach,bei,seit,von,zu,aus} whose noun has Case=Dat, gap the determiner. Wechselpraeposition = `case` in {in,an,auf,ueber,unter,vor,hinter,neben,zwischen} + head verb from a closed position/motion whitelist, masculine singular determiner dem/den.
- Measured on GSD train (heuristic scan, 13,813 sentences): aux:pass werden finite 1,711 (before length/quality filter), modal 223, sein+participle 207, dat-only prepositions 3,436, Wechsel+Dativ 3,453, Wechsel+Akkusativ 693. After my sample filters (45-140 chars, ends with ".", no quotes/brackets/" - ") and the stricter rules: vorgang 349, modal 100, dat 601, wechsel 36.
- Risks: GSD contains user-review text with typos ("zur den ersten", "ncht"); tokenised text has stray spaces (" - ", before punctuation in HDT); `sein`+participle conflates Zustandspassiv with Perfekt and adjectival use (sample showed "ist ... integriert", "ist ... verbunden"), so Zustandspassiv is NOT safe by rule; Wechsel items remain ambiguous when both cases are grammatical with different meaning (e.g. "auf dem/den sechsten Rang"). Dat article gaps: distractors must be same-gender wrong forms (I used other-case forms of the same paradigm).
- Verdict: ADD. Best single source for both patterns because the answer is gold-annotated.

### 2. Universal Dependencies German-HDT - verdict ADD (Passiv, modal especially)
- URL: https://github.com/UniversalDependencies/UD_German-HDT (fetched https://raw.githubusercontent.com/UniversalDependencies/UD_German-HDT/master/de_hdt-ud-dev.conllu, 24.5 MB, HTTP 200). 173,247 sentences from heise.de news 1996-2001 (README); train files are split into a/b parts.
- Licence quoted: "Heise gave permission to distribute the text for academic use; the annotations are licensed under a Creative Commons share-alike license." and "License: CC BY-SA 4.0". The text permission is "academic use", which is narrower than the annotation licence; for a private personal app this is probably fine under owner rule 7, but flag it.
- Same rules as GSD. HDT dev scan (18,434 sentences): vorgang 877, modal 455, sein+participle 660, dat-only prep 3,565, Wechsel+Dat 3,081, Wechsel+Akk 955 (unfiltered). After filters: modal 241, vorgang 199, dat 678, wechsel 68 (dev file only; train-a/b would multiply this about 8x).
- Risks: heise IT/tech news from 1996-2001 (dated, jargon), headline-style fragments, space before punctuation (" ." in the samples), tokenisation artefacts. Register is journalistic, which fits Passiv well, less so everyday Dativ.
- Verdict: ADD for Passiv (modal Passiv is plentiful, 455 in dev alone); MAYBE for Dativ (content is IT-heavy).

### 3. Tatoeba German sentences - verdict ADD (Dativ), MAYBE (Passiv)
- URL: https://downloads.tatoeba.org/exports/per_language/deu/deu_sentences_detailed.tsv.bz2 (fetched, 17.8 MB, 788,602 German sentences; columns id, lang, text, username, date_added, date_modified); tags: https://downloads.tatoeba.org/exports/tags.tar.bz2 (fetched, 1.7M tag rows).
- Licence: Tatoeba terms (https://tatoeba.org/en/terms_of_use, fetched): section "6.2. Creative Commons licenses applicable to sentences"; the app already stores sentences as CC BY 2.0 FR with the author's username (existing `c1_cloze_tatoeba_002.json`). I did not re-verify the per-sentence licence column.
- Rule: no usable grammar tags for German. I searched tags.csv restricted to German sentence ids: "passive" 2, "passiv" 2, nothing for dative/preposition. So selection is regex-only: Passiv `(wird|wurde|wurden) ... ge\w+(t|en)$` gave 2,243 candidates (length 35-100 chars); `worden` perfect 615; modal+werden ~607; Dativ `(mit|nach|bei|seit|von|zu|aus) (dem|der|einem|einer)` gave 16,878.
- Risks: no POS or case annotation, so regex precision is lower (Passiv regex also matches Perfekt-like and Zustand readings, and "worden" must be excluded from werden/wurde gaps); sentence quality varies (sample contains the nonsense "Still mit dem Aber! Die Aber kosten Überlegung!"); short, A2-B2 level sentences, which suits Dativ drill but is easy for C1. Can be cleaned by intersecting with the UD word list or the existing Tatoeba exclusions. Contributor username must be kept per item.
- Verdict: ADD for Praeposition + Dativ (huge yield, simple morphology); MAYBE for Passiv.

### 4. Leipzig Corpora Collection / Wortschatz (deu_news_2023 etc.) - verdict MAYBE
- URL: https://wortschatz.uni-leipzig.de/en/download/German; fetched https://downloads.wortschatz-leipzig.de/corpora/deu_news_2023_10K.tar.gz (2.3 MB, HTTP 200). Contents: `-sentences.txt` (id, sentence, 10,000 sentences), `-sources.txt` (id, source URL, date per sentence, e.g. zdf.de, rp-online.de, handelsblatt.com), words/co-occurrence tables. Larger sizes (100K, 1M) are listed on the download page (not fetched).
- Licence: NOT verified. The /en/usage page returned an Anubis bot challenge to WebFetch and I could not quote the terms; from memory the collection is CC BY (possibly NC), please confirm before use. Sentences are real, sourced copyrighted news text, shuffled, shown as sentence-level excerpts.
- Rule: no annotation; regex only: 586 of 10,000 sentences matched werden + ge-participle (about 6%), so a 1M corpus gives about 60k candidates.
- Risks: no morphology, so same ambiguity as Tatoeba; copyright of news snippets, but per-sentence source URL gives provenance; news style is C1-appropriate.
- Verdict: MAYBE (good register and provenance, but no gold structure; run the UD-trained or rule filter only if UD yield is not enough).

### 5. German Wikinews / Wikipedia dumps - verdict MAYBE (already used by the app)
- URLs: https://dumps.wikimedia.org/dewikinews/latest/ (fetched listing, HTTP 200; `dewikinews-latest-pages-articles.xml.bz2` Content-Length 19,079,363). The live MediaWiki API returned HTTP 429 through the proxy, so the dump route is the verifiable one; dewikibooks and dewikisource dump listings were also reachable (HTTP 200).
- Licence: Wikinews CC BY 2.5 (older articles public domain) and Wikipedia CC BY-SA 4.0, as already recorded in the existing batches.
- Rule: the same regex as Tatoeba (`wurde|wird|wurden|werden` + participle; preposition + dat article) applied to stripped article text; per-item oldid URL as in the existing generator. Passiv is very frequent in encyclopaedic text.
- Risks: no morphology (regex only); wikitext stripping already solved by the existing pipeline; I did not run it (about 19 MB for Wikinews alone, Wikipedia is several GB, not downloaded).
- Verdict: MAYBE. Cheapest to wire because the pipeline and attribution format already exist, but precision is regex-limited; best used with UD as a quality reference.

### 6. UD German-PUD - verdict MAYBE (small)
- URL: https://github.com/UniversalDependencies/UD_German-PUD (README fetched; 1,000 sentences). Licence quoted: "License: CC BY-SA 3.0", text from Wikipedia and news.
- Same UD rules, yield about 0.5% of GSD. Useful as a clean, high-quality extra, but too small to matter. I did not download the conllu.
- Verdict: MAYBE (top-up only).

### 7. UD German-LIT - verdict NO
- README states "License: CC BY-NC-SA 4.0" (nonfiction/literary). NC licence and small size. Rule 7 drops licence gating for personal use, but the main raw conllu path I tried returned 404, so it is also unverified as a data source.

### 8. OPUS OpenSubtitles (German) - verdict NO
- https://opus.nlpl.eu/ reachable (HTTP 200, lists OpenSubtitles). The corpus page I tried returned 404 and I could not quote terms. Subtitles are copyrighted fan-translated, colloquial and full of OCR/timing artefacts, spoken register (little Passiv), no gold morphology, no per-sentence provenance. NO.

### 9. DWDS corpora - verdict NO
- https://www.dwds.de/ reachable but corpus queries returned HTTP 403 for the /r/ query endpoint, and bulk export of the corpora is licence-restricted. Not verified; NO.

## Ranking
Passiv: 1. UD GSD, 2. UD HDT (3. Tatoeba, 4. Wikinews/Wikipedia, 5. Leipzig).
Praeposition + Dativ: 1. Tatoeba, 2. UD GSD (3. UD HDT, 4. Wikipedia).

## Recommendation
- Passiv: UD German-GSD + UD German-HDT. Gold `aux:pass` makes "which gap" unambiguous for Vorgangspassiv and Passiv mit Modalverb. Do NOT ship Zustandspassiv (sein) from UD or regex; it needs a sourced rule (participle list) that I could not verify. A werden-vs-sein round is therefore not safe yet; recommend gapping only the werden form (distractors from the werden paradigm, not sein).
- Praeposition + Dativ: Tatoeba (volume, short everyday sentences) + UD GSD (gold Case=Dat, longer C1-style sentences). Restrict to the dative-only prepositions listed above; ship Wechselpraepositionen only through the verb-whitelist rule (36 in GSD train, 68 in HDT dev) or leave them out until a second review, because "auf dem/den" ambiguity can make two options grammatical.

## Implementation sketch
`scripts/build_grammar_cloze_ud.py` (new, stdlib only, deterministic seed, offline test next to it in `scripts/test_*.py`, like `fetch_real_readings.py`):
1. Download `de_gsd-ud-train.conllu` and `de_hdt-ud-{dev,test,train-a-1}.conllu` (raw GitHub, pinned commit), and for Tatoeba `deu_sentences_detailed.tsv.bz2`.
2. Parse CoNLL-U (comment lines `# sent_id`, `# text`). Filter by length 45-140, ends with a full stop, no quotes/brackets/" - ", no digit-only ids, one occurrence of the gap word, no double spaces; normalise " ." and " ," only if the original text does.
3. Apply the rules above; emit items in the existing shape: `id` = `ud-gsd-<sent_id>` / `ud-hdt-<sent_id>` / `tat-<id>`, `topic` = `passiv_vorgang` | `passiv_modal` | `praep_dativ` | `wechselpraep`, `pillar` = TBD, `type=cloze_mc`, prompt constant, 4 distinct options (the answer plus same-paradigm wrong forms), `source` = "Universal Dependencies German-GSD" (or HDT / Tatoeba), `source_url` = https://github.com/UniversalDependencies/UD_German-GSD (Tatoeba: the sentence URL), `author` (UD: "UD German-GSD contributors"; Tatoeba: username), `licence` / `licence_url` (CC BY-SA 4.0 / https://creativecommons.org/licenses/by-sa/4.0/), `processing` ("deterministic UD-dependency cloze, aux:pass werden, no text written").
4. Cap about 200 items per topic per file (balanced by answer form so "wurde" does not dominate), shuffle options with a seeded RNG, assert uniqueness and `answer in options`.
5. App side (not done here): catalogue entries for the four topics with `answerWords`, `FILES` append, `ClozeBatchIntegrityTest` run.
Quality gate before shipping: a human spot check of 50 items per topic (the same review used in `track-a2-item-qa.md`).

## Samples (SAMPLE ONLY, nothing is bundled)
Source for all rows: Universal Dependencies German-GSD train (GSD:) or German-HDT dev (HDT:), annotations CC BY-SA 4.0 (HDT text: academic-use permission, see source 2), selected with seed 20261209 by the heuristics described above. `sentence_gap` is the original sentence with exactly the answer token replaced; no text written or paraphrased. Sentence ids are the CoNLL-U `sent_id` values. Quality notes: some rows show source noise (e.g. "zur den ersten", HDT " ." spacing, one Konjunktiv sentence in the modal list: GSD:train-s11774 is not passive-with-modal-in-a-clean-form); the pipeline must filter these.

**Vorgangspassiv: gap = finite form of werden (options wird/wurde/werden/wurden)** (rows: sentence id, gapped sentence, answer)

| id | sentence_gap | answer |
|---|---|---|
| GSD:train-s6347 | Deshalb ____ zwei Boote, deren Kernladung ansonsten kostenaufwändig hätte erneuert werden müssen, direkt außer Dienst gestellt. | wurden |
| GSD:train-s7912 | Hagans ____ 1829 in Erfurt als Sohn des Schmieds und Eisenwarenhändlers Christoph Christian Hagans und dessen Frau Anna Sabina, geb. | wurde |
| GSD:train-s8547 | Wenn sie ständig gereizt ____, kann sich ein Nervenknoten bilden, der Schmerzen und Taubheitsgefühle verursacht. | werden |
| GSD:train-s11056 | Er ____ aber bald von Chilenen und Argentiniern gefangen gesetzt. | wurde |
| GSD:train-s6085 | Er besaß einen muschelförmigen Aufsatz, der von zwei Faunen getragen ____, und die Inschrift: ANNO DOMINI 1570. | wurde |
| GSD:train-s13136 | Zu seinem Nachfolger ____ vom Konvent der Architekt, Kurator und Kunsttheoretiker Nikolaus Hirsch gewählt. | wurde |
| GSD:train-s13034 | B. auf die Geographie geachtet ____ und auch die Frequenzen der benachbarten Digipeater beachtet werden. | werden |
| GSD:train-s12693 | Das manövrierunfähige Schiff ____ vom Seenotkreuzer Eiswette der DGzRS in den Hafen von Hörnum geschleppt. | wurde |
| GSD:train-s7000 | Nach dem Jahr 1880 ____ mit Unterstützung der Herzogtums Teschen die erste deutsche Berghütte gebaut. | wurde |
| GSD:train-s1021 | Leider ____ es hier mit dem Nichtraucherschutz nicht so genau genommen. | wird |

**Passiv mit Modalverb: gap = infinitive werden (options werden/worden/sein/geworden)** (rows: sentence id, gapped sentence, answer)

| id | sentence_gap | answer |
|---|---|---|
| HDT:hdt-s1752 | Jetzt soll die Anzahl der Server von neun auf achtzehn verdoppelt ____ . | werden |
| GSD:train-s14049 | Mitgeliefert werden verschiedene Kleidungsstücke, die durch Sensoren erkannt ____ können. | werden |
| HDT:hdt-s1208 | Gleichzeitig soll die Integration des RealPlayer in die AOL-Software und den Netscape-Browser fortgeführt ____ . | werden |
| HDT:hdt-s1789 | Allerdings müsste die FTC-Regelung erst durch einen Gerichtsbeschluss bestätigt ____ . | werden |
| GSD:train-s11774 | Es müsse gezeigt ____, wie der Zukunftsstaat aussehen und auf welchem Weg man ihn erreichen könne. | werden |
| HDT:hdt-s2480 | Die Zertifikate entsprechen dem X.509v3-Standard und können in Outlook Express und Netscape Messenger importiert ____ . | werden |
| GSD:train-s13095 | Die Betrachtung und Analyse der Färbung kann dadurch mittels Phasenkontrastmikroskopie durchgeführt ____. | werden |
| HDT:hdt-s9801 | Geplant sei eine monatliche Grundgebühr , für die unbegrenzt Gespräche zwischen Mobilcom-Kunden geführt ____ können . | werden |
| HDT:hdt-s110396 | Dem Anschein nach müssen C#-Programme zunächst ähnlich wie Java in einen speziellen Byte-Code übersetzt ____ . | werden |
| GSD:train-s4040 | Phylogenetische Analysen zeigen aber, dass sie Metriorhynchus nicht zugeordnet ____ können. | werden |

**Praeposition + Dativ (mit/nach/bei/seit/von/zu/aus): gap = dative article** (rows: sentence id, gapped sentence, answer)

| id | sentence_gap | answer |
|---|---|---|
| GSD:train-s7131 | 1872 brachte er die Gesetzesvorlage zur Schaffung ____ Canadian Pacific Railway ein. | der |
| GSD:train-s13676 | Sie werden von ____ IUCN als gering gefährdet gelistet. | der |
| GSD:train-s9683 | Mert ist gestorben der Edler und Vester Caspar von Kleingedanck genannt Mommersloch, letzter von ____ alten Römischen Geschlecht. | dem |
| GSD:train-s10615 | Dieser Film gehört zur den ersten kommerziell vorgeführten Filmen ____ Lumière Cinématographe. | der |
| GSD:train-s6621 | Die Flisa bru mit ____ Länge von 181,5 Meter und einer Spannweite von 71 Meter ist derzeit eine der größten Holzbrücken der Welt. | einer |
| GSD:train-s10138 | Zu ihrer rechten steht Hermes, der ihr offenbar die Botschaft von ____ anstehenden göttlichen Rettung ihrer beiden Kinder bringen wird. | der |
| GSD:train-s7011 | Die Serie brachte nicht die gewünschten Einschaltquoten und wurde nach ____ ersten Staffel nicht weiter verlängert. | der |
| GSD:train-s6293 | Alv Knutsson kam in Konflikt mit ____ mächtigen Hartvig Krummedike auf Brunla. | dem |
| GSD:train-s10324 | Das erste Projekt sah eine Spannweite von 119 Metern vor, aber erst das zweite Projekt mit ____ Länge von 61 Metern wurde 1765 realisiert. | einer |
| GSD:train-s3985 | Beecher machte ihn vertraut mit ____ breiten und übergreifenden Sichtweise, die Schucherts Werk später kennzeichnete. | der |

**Wechselpraeposition: gap = dem (Dativ) vs. den (Akkusativ), verb whitelist** (rows: sentence id, gapped sentence, answer)

| id | sentence_gap | answer |
|---|---|---|
| GSD:train-s12076 | Die Bima steht vor ____ Toraschrein und nicht in der Mitte des Raumes wie in den orthodoxen Synagogen üblich. | dem |
| GSD:train-s3797 | Bei den Weltmeisterschaften 1997 kam Nool ebenfalls auf ____ sechsten Rang. | den |
| GSD:train-s3784 | So flossen die Inhalte des Industriekeramikers in der Fachrichtung Mechanik in ____ Industriekeramiker Anlagentechnik. | den |
| GSD:train-s7455 | Ebenso ging ein Hof in Ostercappeln in ____ Besitz des Klosters über. | den |
| GSD:train-s10870 | Neben ____ Hauptsitz in Hamburg befinden sich weitere Standorte in Berlin, Dresden, Düsseldorf und Stuttgart. | dem |
| GSD:train-s4872 | 1979 ging die Leitung an ____ Sohn Stefan Wolff über. | den |
| GSD:train-s1387 | Wenn uns ein Lied ncht gefiel gingen wir in ____ anderen Floor. | den |
| GSD:train-s12161 | Sein Grab befindet sich auf ____ dortigen Äußeren Plauenschen Friedhof. | dem |
| GSD:train-s8351 | Es gingen noch 195 von 198 Fahrern an ____ Start. | den |
| GSD:train-s3196 | Die normannischen Eroberungsversuche des keltischen Wales gehen weitgehend auf ____ Expansionsdrang wagemutiger Barone zurück. | den |

**Tatoeba extra sample (regex only; CC BY 2.0 FR; id, author, sentence)**

| id | author | sentence | answer to gap |
|---|---|---|---|
| 7449797 | Pfirsichbaeumchen | Diese Statue wurde aus einem einzigen Marmorblock geschlagen. | wurde |
| 738486 | Dejo | Meinem Vater wurde das Portemonnaie im Autobus gestohlen. | wurde |
| 939887 | Espi | In der Küche wurden Kartoffeln von den Mädchen gekocht. | wurden |
| 14012071 | carlosalberto | In der türkischen Kultur wird Höflichkeit sehr geschätzt. | wird |
| 977158 | MUIRIEL | Sie ist vor zwei Jahren von der Schule abgegangen. | der |
| 1600014 | Pfirsichbaeumchen | Still mit dem Aber! Die Aber kosten Überlegung! | (reject: nonsense) |
| 758717 | Manfredo | Es hat ihm nicht gefallen, dass er gestern aus dem Bett gefallen ist. | dem |
| 9310260 | Pfirsichbaeumchen | Tom fragte Maria nach dem Geschehenen. | dem |

(Row 977158 is a Perfekt, not a Passiv-related sentence; it only illustrates the Dativ regex. 2137936 "Es wird für eine Sache der Zeit gehalten." was also a regex hit.)

## What was fetched (9 Dec 2026)
- raw.githubusercontent.com: READMEs of UD GSD, HDT, LIT, PUD (all 200/206); full `de_gsd-ud-train.conllu` (19,637,803 bytes) and `de_hdt-ud-dev.conllu` (24,548,547 bytes); LIT/PUD/HDT guessed train filenames returned 404 (name pattern differs; not needed).
- downloads.tatoeba.org: `deu_sentences_detailed.tsv.bz2` (17,778,756 bytes, 788,602 rows), `tags.tar.bz2`; tatoeba.org terms page.
- downloads.wortschatz-leipzig.de: `deu_news_2023_10K.tar.gz` (2,340,260 bytes), download page.
- dumps.wikimedia.org dewikinews/dewikibooks/dewikisource listings (200); dewikinews pages-articles HEAD (19,079,363 bytes).
- opus.nlpl.eu and dwds.de landing pages (200).

## Could not verify
- Leipzig Corpora licence text (Anubis challenge on the usage page).
- OPUS OpenSubtitles German page and terms (404 on the path tried); DWDS corpus export terms (403).
- Live MediaWiki API (HTTP 429 via the proxy); Wikipedia sample not drawn this round, only dump availability.
- Tatoeba per-sentence licence column (CC BY 2.0 FR vs CC0 files) not re-checked; relied on the existing batch convention.
- GitHub contents API (access disabled in session), so UD train file names for HDT beyond `dev` are from the README.
- Precision of the Passiv and Dativ rules beyond a 10-item look; no human review done. Zustandspassiv has no safe rule.
- UD sample ids are real `sent_id`s from the fetched files; Tatoeba ids/authors are from the fetched TSV.
