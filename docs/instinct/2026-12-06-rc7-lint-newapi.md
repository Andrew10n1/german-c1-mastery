# rc-7 lint fix: 11 new NewApi errors (6 Dec 2026)

- mega12's BibliothekScreen date helpers used java.time (API 26+, minSdk is 24, no
  desugaring): 11 new lint errors, 52 vs the 41-error baseline. Rewritten API-24-safe:
  SimpleDateFormat for epoch millis, textual ISO date parsing for published labels.
  Behavior unchanged ("6.12.2026" / "28.11.2026" formats preserved); verified against
  the lint-results XML from CI run 47637266295.
