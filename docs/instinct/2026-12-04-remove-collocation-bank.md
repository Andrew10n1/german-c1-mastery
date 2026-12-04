# Remove collocation bank (2026-12-04, Instinct)

Decision (user via Main): the 750-entry collocation bank leaves the deck completely.

Removed:
- assets/c1_collocations_bank.json and its col_ feed in YearExpansionLoader.extraVocab
- Partnerwahl task: CollocationPartnerChoice (UI), CollocationPartnerTask, collocationPartnerOf, collocationPartnerTaskFor, PartnerForm and the call in VisualMemoryBeat
- Tests: CollocationPartnerBankTest, CollocationPartnerTaskTest, CollocationPartnerChoiceTest, two Partnerwahl wiring tests in VisualSessionBeatTest, the bank block in C1ContentExpansionIntegrityTest

Kept: VisualMemoryBeat renders map, web and word formation from the remaining deck. Test fixtures that were inline copies of bank rows stay (strings, not asset reads).
Status: UNCOMPILED locally. CI is the proof.
