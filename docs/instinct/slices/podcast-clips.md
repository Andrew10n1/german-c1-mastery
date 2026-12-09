# Slice podcast-clips (9 Dec 2026)

## What changed
- `app/.../audio/PodcastClipCutter.kt`: pure cutter. Cached Whisper cues -> 45-120 s clips (target 75 s). Boundaries from cue gaps and
  sentence-final punctuation (turn = pause >= 1.2 s; Whisper has no speaker labels, so this is a heuristic). Gaps >= 6 s (silence/music) are never inside a clip.
  Cues < 1.5 s or < 3 words merge into the next; cues > 120 s are split at sentence ends (time proportional to characters, an estimate; text stays verbatim).
- Scoring (0..100, deterministic): speech rate, average sentence length, share of words rarer than rank 5000 in de_frequency_ranks.json, minus a repeated-text
  (Whisper loop) penalty; clips under 25 are dropped. Labelled "automatisches Maß ... keine Niveauangabe", not CEFR.
- `app/.../ui/screens/PodcastClipsSection.kt`: "Hörclips aus dieser Folge" card in the podcast detail (only for ASR_POSSIBLE episodes), below the player.
  Play-from via `HybridC1AudioController.playPodcastFrom`, stops at clip end; "Transkript zeigen" appears only after a clip was started and shows the
  transcript's own notice (`PodcastLocalAsrRepository.NOTICE_DE`, KI-generiert lokal). Nothing persisted; clips are recomputed from the transcript cache.
- `PodcastsScreen.kt`: one line to place the section. rc_walk.py untouched.
- No questions: machine transcripts deliberately never feed question generation (`feedsExercises()` is false for AI_GENERATED), so the
  "modellgeschätzt" flow does not exist for Whisper text; I did not bypass that rule.

## Tests (local-test.sh)
- PodcastClipCutterTest 10/10, PodcastClipsSectionTest 3/3, plus regression PodcastsScreenTest 13/13, PodcastTranscriptSlotTest 2/2.

## UNVERIFIED
- Real playback/seek on emulator or phone (clip stop-at-end relies on controller.positionMs updates; a second controller exists next to the player card, so starting a clip while the main player plays may overlap).
- Real Whisper cue shapes (typical segment length) and score thresholds on real episodes.
- Not run: lint, shot tests, RC smoke.

## Strings for review
"Hörclips aus dieser Folge", "Transkript zuerst erstellen. Hörclips entstehen aus dem Transkript, das dein Gerät selbst erzeugt hat.",
"Aus diesem Transkript lassen sich keine passenden Clips schneiden (zu kurz oder zu viele Pausen).", "Erst hören, dann lesen. Die Eignung ist ein automatisches Maß aus Tempo, Satzlänge und seltenen Wörtern, keine Niveauangabe.",
"Clip hören" / "Clip nochmal hören" / "Transkript zeigen", "Eignung hoch/mittel/niedrig".
