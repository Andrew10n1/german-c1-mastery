# Handover, 14 Dec 2026 (Claude Code session, product work after the landing run)

> **Historical handover (19 Dec 2026, Instinct):** The SHAs, queues, physical-device comments and commands below record that session. Do not execute them as current instructions; follow [landing and CI](quality/MAIN-LANDING.md) and current owner scope.

Read `CLAUDE.md` and `AGENTS.md` first; they are binding. This file says what this session landed, what is
in flight, what is not done, and how to continue. Everything here was checked against GitHub on 14 Dec 2026,
about 11:45 UTC. Nothing here was run on a phone: all evidence is CI and the x86_64 API 34 emulator smoke.

## 1. Where main stands

- **16 Dec verified daily-session landing:** `28e789f3f20afc551627d7f8efeba63669dd1e39`. Heute, the path and the player resolve the same active step. A deliberate skip is distinct from completion; an accepted recognition item records one PRAGMATICS checkpoint, not a grammar mastery score. The session and its assessment window restore after process death, and the debrief and next displayed plan agree. [Exact full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49786314164) and [exact standard RC](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49786494410) green, personal APK skipped; artifact `16995594399`, `rc_verdict.txt` PASS (63 checks). Both notes: session Back did not show a confirmation in the walked state, and Wikimedia Commons WebM playback was not verified (publisher returned HTTP 429; the app stayed up). No repeat was attempted. Tagesschau MP4 clock advanced from 0:07 to 0:18. The daily change does not touch the media player or source policy; no live WebM availability, decoder regression proof, terminal-rate-limit fix, or audible/physical-phone playback is claimed. The [strict offline scenario](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49783253830) used the same product runtime (the final commit changed only a historical-coach test expectation) and proved scored practice, deduplicated replay, skip/resume, persisted score and next-plan agreement after cold restart. It did not establish update/install continuity or next-lesson completion. Rollback `rollback-pre-daily-resolved-20261216` was verified at `7e57dca2cc2576d02e2c118754fefdeffdaa7633` before the main fast-forward. The terminal 429 guard remains separate and unmerged.

- **15 Dec verified update:** par-5 landed at `5007717a76d09e03443c7356ed8e93cc315cba59` (product 8/9, audit 6/6). Practice-room and discovery refinements include a clearer listening action. [Exact full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49602905761) and [exact emulator RC](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49602909455) green on attempt 1, RC PASS 63; independent grammar device checks passed. RC notes: generic session Back showed no confirmation; Wikimedia WebM playback was not verified after HTTP 416. Rollback `rollback-pre-par5-20261215` at `ec2dcccfd`. Next par-6, with exact gates. The Nocturne redesign is separate and held.

- **15 Dec verified update:** par-7 landed at `483505b09928b003cebd09392e47b99fa00c8834` (product 7/9, audit 6/6). The on-device transcript work has an explicit foreground notification, progress and cancel. Clip questions stay off by default, with the unconfirmed service path isolated. [Exact full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49592836874) green on attempt 2; [exact emulator RC](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49592840977) green on attempt 1, PASS 64. The independent instrumented grammar journey verified both offline attribution paths. RC note: generic session Back showed no confirmation. Rollback `rollback-pre-par7-20261215` at `44cba3631`. Next land par-5, then par-6; fresh exact gates on the new ancestry. Nocturne is a separate preview and not approved to land.

- Audit cleanup completed (6 of 6). Tool-only `e081446d2` ([full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49357603867), rollback `rollback-pre-audit-tools-20261214`) shared CI setup, removed a redundant compile trigger and untracked generated builds. App-source `b91af3b29505767f68203b539696f87b8c2f5847` ([full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49434434399), [emulator RC](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49434437195), rollback `rollback-pre-audit-app-20261215` at `4bd555cc8`) removed an unused debrief tint argument and dead interest scores, and consolidated phase rounding. RC PASS 64 with both video clocks moving, reader question 2 online and offline and final cold start; generic Back confirmation not shown. Personal skipped. No ordered batch landed here.
- Latest verification-only landing (15 Dec): `4bd555cc8dc187f39bd9d4c50600da34e5cf1754`, rollback `rollback-pre-rc-harness-20261215` at `e081446d2`. [Exact full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49427859055) and [exact emulator RC](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49427862051) green, Personal skipped. RC PASS 64: Tagesschau MP4 and Wikimedia Commons WebM advanced, the bundled Originaltexte exercise reached question 2 online and offline, and final cold start passed. Generic session Back showed no confirmation. No product behavior changed. This supersedes the stale catalogue paths in the older smoke notes; those notes remain as historical run results.
- Earlier verified product landing: `511b9262ab3b1a0aaff6fb0dad71e966a2511178` (UI-5, 14 Dec). Recheck the current ref before acting.
- Rollback branches (never delete): `rollback-pre-<name>` for every landing below, newest first:
  `rollback-pre-ui5-direct-20261214` (`64669a250`), `rollback-pre-ui3-direct-20261214` (`2a83bf965`), `rollback-pre-batch-ui-2` (727e1542e), `rollback-pre-batch-ui-1` (7af61f463), `rollback-pre-podcasts-less-text`
  (93ce5aa79), `rollback-pre-schnell-hoeren` (9fcebd09e), `rollback-pre-podcasts-featured-layout` (5415876dc),
  `rollback-pre-rc-walk-podcasts` (074de7079), `rollback-pre-nacht-salvage` (242da8fa8).

### Landed this session (each: full CI green + RC smoke PASS on the exact commit, fast-forward only)

| Change | What it is |
|---|---|
| Nacht salvage | Ported only the behaviour fixes from the retired `qa/phase2-*` stack (progress rail reads the live queue, `SessionStepTitles.cover`). The stack itself is retired; refs kept as backup. |
| `rc_walk.py` podcast leg | Walks Entdecken > Podcasts > Podcast-Mediathek. Writes a FAIL verdict on SIGTERM so a timeout never leaves no verdict. Leaves an open reader via "Zurück" first. A missing feed card is a NOTE, not a pass. **Known gap:** the 14 Dec smoke notes still sometimes say `Entdecken "Podcasts" tab not found: playback leg NOT walked`; the leg is not reliably walked yet. |
| Podcast list | One featured episode ("Hier anfangen", "Anhören"), compact rows (play circle, 2-line title, duration · year), show descriptions and section intros removed (also drops licence text, owner rule 7). |
| Schnell-Hören | Real talk-podcast clips (84, `app/src/main/assets/native_speed/clips.json`, Whisper large-v3-turbo, labelled "Maschinell transkribiert · modellgeschätzt") as a hear-it, say-it-back loop: auto-plays at native speed, big mic, words marked heard / "nicht erkannt", one-tap retry. `Feature.SCHNELL_HOEREN`, **default on**. Entdecken > Podcasts > Schnell-Hören, and a quiet "Echtes Tempo · 2 Min" button on Heute. |
| Route-file pattern | `SchnellHoerenRoute.kt` shows how to keep new routes out of the 2,100-line `MainActivity.kt` (documented in `docs/HOW-TO-ADD-A-FEATURE.md`). |
| Settings | Repeated retention paragraph removed. |
| Check-in panel, Fortschritt | Bold label per Check-in row; Fortschritt empty coverage state is one line. |

## 2. In flight at handover (verify each with `gh api`; do not trust this table for status)

Gate = full CI (`inputs.full=true`) + RC smoke on the exact tip, rollback branch, fast-forward. When main moves
under a branch, merge main in and re-gate. Known flakes that clear with `rerun-failed-jobs`: Maven 429, config-cache
BUILD FAILED, `LebenstageScreenTest > sceneRunsFromListeningToReplyPhraseKiTurnAndNextScene` (seen twice, passes on
rerun), NDK Premature EOF. A smoke with no `rc_verdict.txt` artifact and "Could not GET ... 429" in the log is infra.

| Branch | Tip at handover | Content | State |
|---|---|---|---|
| `claude/batch-ui-3` | 69e51d76a | Sprechen hub: one line under the title and mic; FSRS card details behind a "Details" tap (test updated) | Landed `973f874f`; [full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49296065313), [verification-only RC PASS](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49296069077); Personal job skipped. Sprechen intro and initial/expanded FSRS visible in emulator; close asserted in the test (the saved close frame repeated the expanded frame). |
| `claude/batch-ui-5` | 58491ae56 | Everything in ui-3 and ui-4 plus: recording-consent cards shortened (same facts); `Feature.KNOWN_WEAKNESSES` seeds Grammatik fällig with the learner's own weak patterns (default on); **no silent Whisper download** and a Profil "Offline-Spracherkennung" group (size "ca. 190 MB", one-tap, Wi-Fi only, needs recording consent); `CLAUDE.md` owner decisions of 14 Dec incl. the lighter gate | Landed `511b9262a`; [exact full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49318588706) and [verification-only RC PASS](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49318592610) (attempt 3, 48 checks, Personal skipped). Emulator confirmed the consent-gated manual download offer, Wi-Fi and size copy, and FSRS recollapse. No download started. RC notes: generic Back confirmation absent, Tagesschau MP4 not walked, Wikimedia WebM not verified (HTTP 416), and obsolete Studio catalogue lookups did not find Hörbuch or Originaltexte. |
| `claude/par-1-tempo-step` | e53131f6a | New plan step `NATIVE_SPEED_ECHO` ("Echtes Tempo") via a pure `TempoStepPlanner`, new beat card `TempoStepBeat.kt` reusing the Schnell-Hören mirror pane; `Feature.ECHTES_TEMPO_STEP` **default off**; 13 planner tests | CI green, smoke running. **Player UI never viewed.** |
| `integration/sonare-par4-human-guides-20261215` | 62b7367be | par-4 landed on main 15 Dec (owner-approved). The two topics teach with 23 authentic statutory sentences (11 adjective endings, 12 capitalization), the CC0 adjective chart and links-only current IDS rules; the 600 excluded rows and the original e548a964b draft never landed. Exact gates: full CI 49452869697 (attempt 2), RC verdict PASS 62 on 49452877418 (attempt 2). Rollback: `rollback-pre-grammar-human-20261215`. Owner rule (15 Dec): quality is the bar; AI-drafted exercises may follow when each is quality-checked before shipping, authentic sources preferred. |
| `claude/par-2-checkin-speaking` | 960b9e6 (moving) | Check-in speaking measure (transcript-coverage trend, labelled as such) and "what changed" display after placement | agent working, CI running |
| `claude/par-3-fresh-content` | 087eb85 (moving) | Trace and test that harvested content reaches the plan; audit doc `docs/instinct/2026-12-14-content-path-and-variety-audit.md` | agent working, CI running |
| `integration/sonare-par5-20261215` | 5007717a7 | Practice rooms, Hören, Üben empty state, Entdecken, podcast show rows | Landed; exact gates and rollback above. |
| `claude/par-6-ui-session-settings` | 7631f16 (moving) | UI wave 4: session player, debrief, flashcards, onboarding, Settings | agent working, CI running |
| `integration/sonare-par7-20261215` | 483505b09 | Transcript foreground work (progress + cancel) and isolated clip questions (`Feature.CLIP_QUESTIONS`, default off) | Landed; exact gates and rollback above. |

### Update, 14 Dec ~12:00 UTC (agents finished; all CI green, smokes running; NOTHING below landed yet)

Agent reports are model output: read each diff before landing. Tips: `par-1-tempo-step` e53131f6a (flag `ECHTES_TEMPO_STEP` off,
player UI never viewed); `par-2-checkin-speaking` 960b9e6de (flag `SPEECH_COVERAGE` off; its CI needed a rerun for
`CheckInCardTest.cardShownAfter28DaysAndStartsCheckIn` SlotTable error, cause not found: watch that test); `par-3-fresh-content`
087eb85f5 (flag `NEED_BASED_CONTENT` off; audit doc inside; listening content cannot be fetched in the background because
transcripts live only in memory and need a Room migration; fetched article bodies expire after 24 h); `par-4-weakness-patterns`
e548a964b; `par-6-ui-session-settings` 7631f168 (only the session end card and Settings copy changed; the session player, debrief,
flashcards and onboarding were NOT restyled; it edits the same FSRS/retention files as `batch-ui-5`, expect a merge conflict:
land `batch-ui-5` first, merge main in, re-gate); `par-7-service-questions` 3ec5cc18b (foreground service via WorkManager
`setForeground`, type dataSync; clip questions behind `CLIP_QUESTIONS`, off).
**OWNER RULE CONFLICT to decide:** the clip questions call the existing Gemini path with the learner's own API key. Owner rule 2
is "free only, no paid APIs". Keep `CLIP_QUESTIONS` off unless Andrew says his key is on a free tier. `par-5-ui-rooms-entdecken`
(6151db8 at last check) was still being written when this was written; check its state with `gh api`.
Merge order if main moves: `batch-ui-3`, `batch-ui-5`, `par-4`, `par-1`, `par-2`, `par-3`, `par-7`, `par-5`, `par-6`.
Agent worktrees live in `.claude/worktrees/` (untracked; do not commit).

`claude/batch-ui-4` is superseded by ui-5 (runs cancelled). The `par-*` branches were built by sub-agents; each agent
was told not to merge and not to dispatch the smoke. Read each branch's diff before landing it, and check that two
branches did not edit the same file (rule of thumb: ui-5 touches Profil/Settings text, par-6 also touches Settings).

## 3. Owner decisions (Andrew, 14 Dec 2026) and their status

1. Nacht stack: do not rebase; fixes ported; keep refs. **Done.**
2. YouTube: stays unmerged until it plays on a real phone; no external-link workaround. **Nothing to do.**
3. Holzkopf: keep `ein Holzkopf` (`UC5fXKHt71tdFS4u5hq997pA`). **Nothing to do.**
4. Whisper ~190 MB: never silent; size shown; explicit button; Wi-Fi by default. **Landed in UI-5.** No cellular override exists yet.
5. Transcription foreground service (on-device, progress notification, cancel). **In `par-7`.**
6. Placement check-in keeps its bounded learner-model update; show what changed, keep uncertainty visible. **In `par-2`.**
7. Podcast questions only from the clip's own transcript, labelled AI-drafted, skipped without a transcript. **In `par-7`, flag off; check whether a free AI path exists before turning it on.**
8. Gate relaxation: text-only, doc-only and tool-only changes may land on green CI alone; any screen, flow or behaviour change still needs the RC smoke on the exact commit. (Recorded in `CLAUDE.md` on `batch-ui-5`.)

## 4. Not done

- UI "all screens, premium, immersive, animated": only the screens above were reworked. Heute, Profil, the Sprechen hub,
  Schnell-Hören and the podcast list are the visual reference. Most other screens still stack cards of text. **Motion
  has not been judged at all**: shot tests freeze animation, so it needs a phone.
- Weakness coverage: adjective endings and capitalisation are in `par-4`; writing word order and translating from
  English have no real-sourced exercises. Do not invent sentences (owner rule 1).
- Speaking is measured only as transcript coverage ("Nur Transkript-Abdeckung, keine Ausspracheevidenz"); there is no
  pronunciation evidence anywhere.
- Fresh-content path to Heute: unproven until `par-3` lands.
- `claude/heute-step-consistency`, doc-only audit branches, `candidate/*` branches: untouched.
- `*/build/` files still tracked in git (~1,039): untrack in their own change.
- `json` NewerVersionAvailable lint warning and bot JPG-only commits (e.g. `ba329b6d2`): left alone on purpose.
- The narrow-phone dock-label fix from the Nacht stack (`511408963`) was not ported: the dock was redesigned.
- Dependency refresh: wait until after the real-phone pass.

## 5. Real-phone pass owed (nothing below is verified)

Audible playback; Schnell-Hören mic flow and recognition quality; Whisper download/resume and the new Profil button;
recording consent flows; Heute "Echtes Tempo" button; the new plan step if `ECHTES_TEMPO_STEP` is switched on; share
target; SAF export; check-in flow; all animation and motion; YouTube (still blocked).

## 6. How to work (what cost time and what helps)

- No Android SDK in cloud sessions: compile and test only through CI. A compile mistake costs one CI round (~15 min).
- Each landing costs full CI (~15 min) + RC smoke (~35 min). Batch changes: stack branches, gate once. Two gates in
  parallel work; many in parallel raise Maven 429 flakes.
- `rc_walk.py` depends on literal strings and tags. Grep it before changing any label, and update it in the same branch.
- Smoke artifact: `gh run download <smoke run id>`, read `emulator-smoke/rc_verdict.txt` (`RESULT: PASS`). Read the
  NOTE lines too: they say what was not walked.
- Judge screens from `docs/preview/*.jpg` (visual-preview workflow, push to a `claude/**` branch touching
  `scripts/visual_preview_run.json`). The renders are tall full-scroll images: judge the top ~800 px.
- Landing recipe: `git push origin <main-sha>:refs/heads/rollback-pre-<name>`, then
  `git push origin <tip-sha>:refs/heads/main` (only if main is an ancestor of the tip). Never force-push main, never
  delete branches or rollback refs.
- Tools the owner pointed at (ruflo, Hallmark, 21st Dev, Unslop, Hairline, Astryx) were looked at and not used:
  mostly web/React; ruflo was only installed in a scratch folder (its `init` would overwrite `CLAUDE.md`).

## 7. Suggested order for the next session

1. Check every branch in section 2 with `gh api`; land what is green in this order: `batch-ui-3`, `batch-ui-5`,
   `par-4`, `par-1`, then `par-2`, `par-3`, `par-7`, `par-5`, `par-6` (merge main in before each, re-gate if main moved).
2. Update `CLAUDE.md` "Current state" with the new main sha and this file's pointer.
3. Real-phone pass (section 5), then flip `ECHTES_TEMPO_STEP` on only after the step has been seen working.
4. Continue the screen waves from the preview renders; keep each wave to one gate.
