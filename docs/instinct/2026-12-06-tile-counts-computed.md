# Werkzeuge tile counts computed from the banks (6 Dec 2026, Berlin, Instinct)

OPEN-ITEMS-2026-12-05 listed hard-coded tile labels as open ("77 Fragen",
"40 Aufgaben" must become computed counts or be removed). Verified stale:
the Hoeren practice pool carries 156 items today (total_items field and
summed set items agree), the tile said 77. FortschrittWerkzeugeCard now
loads both banks on IO (HoerenPracticeLoader, SchreibenTaskLoader) and shows
the computed count; while loading, or when a bank fails to load, the tile
shows no count instead of a wrong one. No testTag, no string that tests
assert changed; detail stays optional.
