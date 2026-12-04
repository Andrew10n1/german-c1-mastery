# Placement flow: tile layout (4 Dec 2026, Instinct)

- 14:25: Andrew asked for a less text-heavy, modern look. The skill placement flow now shows a progress bar, the passage in a card, a larger question, and big answer tiles (ExamOptionTile from ExamFlow.kt, the same file as on feat/exam-modelltest-goethe). Test tags unchanged. UNCOMPILED until CI.
- 14:34: PlacementSkillFlowShotTest scrolls to a node before tapping (taller tiles pushed buttons offscreen; run 47343908953 failed injecting touch).
