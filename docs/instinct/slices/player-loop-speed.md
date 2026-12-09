# Slice player-loop-speed (9 Dec 2026)

## What changed
- Existing before this slice: sentence loop + previous/next in Hörbuch (AudioTransportBar) and podcast (SentenceLooper), speed chips in Hörbuch/Nachsprechen, a persisted speed only in the podcast (PodcastSpeedPrefs). Each player had its own step list; Hörbuch and the session player did not persist.
- New pure `SentenceLoopController` (ui-media): lock, pass count, "N times then carry on" (limits ∞/2/3/5), re-lock on learner seek, previous/next, no-op without timings. Used by Hörbuch and the podcast player (replaces their ad-hoc loop state).
- One speed list and one saved value for every audio player: `PodcastSpeedPrefs.STEPS` (0,75 / 1 / 1,25 / 1,5×), key `pod_playback_speed`. Hörbuch, Nachsprechen and the session player (`ListeningReplayControls`) read it once and write on change. **Hörbuch's 0,9× chip is gone** (replaced by 1,5×) so all players agree; tags `hoerbuch_speed_0_9` -> removed, `hoerbuch_speed_1_5` added.
- Hörbuch bar: repeat-count chips + "Durchgang x von N" while the loop is on (`hoerbuch_loop_count_{inf,2,3,5}`, `hoerbuch_loop_pass`); disabled loop/prev/next with reason when `sentencesAvailable=false` (`hoerbuch_loop_unavailable`).
- Podcast: repeat button `podcast_sentence_repeats` (cycles ∞/2×/3×/5×) while looping; `podcast_sentence_unavailable` note for transcripts without timings (controls stay hidden, existing tests kept).
- Session player: speed chips on shared steps (`listening_replay_speed_*`), honest note `listening_replay_loop_unavailable` (session audio has no sentence timings).

## Tests (Robolectric, scripts/local-test.sh)
SentenceLoopControllerTest 9, SentenceLooperTest 8, AudioTransportBarTest 16 (4 new), AudioTransportLogicTest 18, HoerbuchScreenTest 12, PodcastSentenceControlsTest 4 (2 new): 67/67 green. ListeningReplayControlsTest 2, HoerbuchShadowItemsTest 3, PodcastTranscriptPlayerTest 4: 9/9 green.

## UNVERIFIED (needs emulator / phone)
- Real audio: loop restart gap/accuracy with MediaPlayer at 0,75-1,5x, N-times hand-off into the next sentence, Hörbuch loop with the player's segment cleared.
- Saved speed picked up across players on a device; Hörbuch/Nachsprechen applying the stored speed after load.
- Screenshot baselines: Hörbuch transport chips changed (0,9× -> 1,5×; repeat row), AudioReadingPreviewShotTest baseline needs refresh. rc_walk.py does not reference the changed tags (grepped).

## UI strings for editorial review
"Wiederholen", "Wiederholungen: ∞/2×/3×/5×", "Durchgang 2 von 3", "Satz-Schleife und Satzsprung nicht verfügbar: für diese Aufnahme gibt es keine Satzzeiten.", "Satz-Schleife nicht verfügbar: dieses Transkript hat keine Satzzeiten.", "Satz-Schleife nicht verfügbar: für diese Wiedergabe gibt es keine Satzzeiten."
