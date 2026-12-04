# Merge: grammar-cloze-tatoeba with main (4 Dec 2026, Instinct)
Merged main (human-proto-lesen-diktat 3c0ec2d9) into feat/grammar-cloze-tatoeba. One conflict in app/src/main/res/raw/credits.md: both licence sections kept. 726 accidentally tracked module build/ output files were removed from the index (git rm --cached); source untouched.

Second merge (vocab now on main, 3cb3fc0a): credits.md conflict resolved with main's text for the vocab section (Tatoeba sentences), replacing the older "selbst verfasst" line, which no longer matches the data.

Third merge: main c35b65c0 (test helper back at 60 s, with stack dump on timeout). CI re-run on the merged result.
