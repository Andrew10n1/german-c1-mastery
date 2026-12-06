# rc_walk.py: robust Studio tile scan (6 Dec 2026, main's call)

Two consecutive rc-smoke runs on feat/mega10 (47606991126, 47608961781) PASSed but never
walked the exam: the scan missed the "Prüfung" Studio tile. Verified not an app regression
(tile code identical to rc-4 at StudioScreen.kt:198; mega9 found it only on the 5th of 5
dumps). The scan sat at the scroll margin.

Fix (tooling only, no app code):
- open_tile: up to 3 rounds from the top (to_dock_studio between rounds), 10 longer swipes
  each (540,2050 -> 540,450 over 400ms), plus a final dump after the last swipe.
- to_dock_studio: 6 scroll-to-top swipes (was 4).
- TILE_NEEDLES: the Prüfung tile also matches its subtitle "C1-Modelltest". Compose test
  tags (studio_tool_exam) are not exposed in uiautomator dumps (verified: no resource-id),
  so matching stays text-based.
