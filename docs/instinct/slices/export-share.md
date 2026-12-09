# Slice export-share (9 Dec 2026)

## What changed
- **Anki export.** `domain-engine/.../AnkiExport.kt` (pure): header `#separator:tab`, `#html:false`, `#tags column:6`; columns Vorderseite, Rückseite, Beispiel, Quelle, Fällig (FSRS next review, `yyyy-MM-dd` UTC), Tags. Fields with tab/newline/quote are double-quoted, inner quotes doubled. UTF-8, no BOM.
  `app/.../ui/screens/WortschatzExport.kt` maps saved words to cards and writes through `ActivityResultContracts.CreateDocument` (SAF, no new permission). Button "Für Anki exportieren" sits under the saved-word list in Profil > Meine Bibliothek > Wortschatz (`SavedWordsCard`, one added line in `ProfileScreen.kt`). Result line: "N Karten exportiert".
- **Source credit per card.** Quelle column = source title, source link, and "modellgeschätzt" for model-made entries (the existing `provenance` field); tag `modellgeschaetzt` as well.
- **Share target.** Manifest: new exported `activity-alias` `.ShareToMeineQuellen` (ACTION_SEND, text/plain) targeting `MainActivity`; launcher aliases, `singleTop`, `exported=false` untouched. `ShareIntent.kt` parses the intent (also an `EXTRA_SHARED_TEXT` forward extra); a single link plus up to 200 chars of title is reduced to the link. `MainActivity` holds the pending text (onCreate, only when not recreated; onNewIntent), opens Meine Quellen, `MeineQuellenScreen(initialInput=...)` pre-fills the field with a message. Nothing is added until the learner taps "Hinzufügen" (existing add flow, incl. URL fetch).

## Tests
ShareIntentTest 8, AnkiExportTest 8, WortschatzExportTest 3, MeineQuellenScreenTest 9 (incl. 1 new): 28 run, 0 failures. Compile of MainActivity/ProfileScreen is proven by these Robolectric runs; no full app lint run.

## UNVERIFIED
- Not run on an emulator: SAF picker, real share sheet from a browser, an actual Anki import (headers follow Anki 2.1.54+ docs; older Anki ignores `#` lines only partly).
- No licence is stored per saved word, so the credit is title + link (+ "modellgeschätzt"), not a licence string. CC BY-SA attribution beyond title/link is therefore not guaranteed.
- Export covers saved words (`saved_word_senses`) only, not other card types.
- Share intent is only handled after the welcome screen on first run; the text stays pending until then.

## Strings for review
"Für Anki exportieren", "Eine Textdatei mit Wort, Übersetzung, Beispiel, Quelle und Fälligkeit. In Anki: Datei > Importieren.", "N Karten exportiert", "Der Export hat nicht geklappt.", "Zu Meine Quellen" (share sheet label), "Aus einer anderen App geteilt. Prüfe den Eintrag und tippe auf Hinzufügen." None are in rc_walk.py expectations.
