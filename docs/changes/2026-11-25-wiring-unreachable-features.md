# Wiring previously unreachable features + interests into daily sessions

What: an audit found ViewModel/engine capabilities with no UI entry point.
This change wires the learner-facing ones and removes two dead refactor
stubs. Nothing behavioural was removed.

## Wired

- **KI-Training screen** (`ui/screens/AiTrainingScreen.kt`, new;
  route `ai_training`, entry card on the Coach hub Rückblick): surfaces
  - AI custom drills — `MainViewModel.generateAdaptiveAiDrills` now hands
    its items to `startArenaSession(AI_CUSTOM_DRILLS, …)` and the screen
    plays them through the existing arena answer flow
    (`selectArenaOption` / `submitArenaAnswer` / `advanceArenaQuestion`).
  - Socratic tutor — `askSocraticCoach` with the `tutorState` stream shown
    (Idle/Loading/Streaming/Error). `tutorState` and `drillGenState` are
    now public `StateFlow`s on the ViewModel.
- **Recording error surface**: `recordingActionError` was produced but read
  by nothing (silent failures). It now renders as a dismissible banner in
  the root scaffold (`MainActivity`); `dismissRecordingActionError` added.
- **LearningInsightEngine**: had a test but no production caller. Its
  weekly report now feeds a "Was dein Lernmuster zeigt" card on
  `FortschrittScreen` (statement, evidence, suggested action; honest
  empty-state when data is insufficient).
- **Interests → daily sessions** (follow-up to the settings question):
  `DailySessionPlanner.interestScoresFor` maps declared topics to the two
  input skills; `StintSequenceOptimizer.buildOptimalStint` fills the
  previously always-empty `PlannerInput.interestScores`;
  `MainViewModel.controlState` combines `_contentInterests`, so changing
  interests in settings recomputes the session state. Interests stay a
  tie-breaker (weight 0.10) behind measured weakness and SRS evidence.

## Removed

- `domain/engine/ActivityController.kt` and `domain/engine/FlowController.kt`
  — 24 Nov refactor stubs whose logic still lives (unchanged) in
  `SessionPlayerScreen`; referenced by nothing.

## Tests

- `DailySessionPlannerTest`: new case — interests map to READING/LISTENING
  at 1.0, empty set stays empty, and interest alone never beats recurring
  weakness evidence. Full suite: 609 tests, 0 failures.
