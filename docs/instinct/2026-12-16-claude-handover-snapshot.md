# CLAUDE.md — Sonare handover (updated 12 Dec 2026)

> **Historical snapshot.** Archived on 19 December 2026 (Instinct). Commands, branches, approvals, counts and gate language below describe the dated handover; they are not current operating instructions. See [landing and verification](../quality/MAIN-LANDING.md).


> 12 Dec 2026: main is at `7f172bef` (premium redesign waves merged 11-12 Dec). Full CI incl. lint and the R8 gate
> green on that sha (run 48963509857), RC smoke green (run 48963511783). Read
> `docs/instinct/2026-12-11-premium-redesign-handoff.md` for the redesign state and
> `docs/instinct/2026-12-12-branch-audit.md` for which branches are still live. The 9 Dec handover is history now.

Handover package for taking Sonare over in Claude Code. Read `AGENTS.md` and
`docs/quality/AGENT-STANDARD.md` first; they are binding. This file is the
current-state snapshot: where main stands, what is open, which decisions only
the owner can make, and how the build/CI/emulator gate actually works today.

## Product
Sonare — a German C1 mastery app for Andrew (private distribution only).
- Android, Kotlin, Jetpack Compose. `applicationId = com.aistudio.germanc1.vxmqpl`,
  minSdk 24, targetSdk 36, versionName 1.2.6. API-24-safe code only
  (`java.time` costs NewApi lint errors; use the existing desugaring patterns).
- Modules (15, see `settings.gradle.kts`): `app`, `audio-app`, `core-model`, `core-diagnostics`,
  `data-local`, `data-resource-api`, `data-app`, `domain-engine`, `domain-vocabulary`, `ai-api`,
  `ai-gemini`, `ui-components`, `ui-media`, `ui-visual-learning`, `macrobenchmark`
  (module-scoped CI tasks in `.github/workflows/ci.yml`).
- Art direction: violet-only (Palette B). Accent themes are retired. Gold `#D2A452`
  is a semantic highlight only, never a theme.
- Tests: Robolectric unit shards + screenshot ("shot") tests. Compose `clickable`
  merges descendants' semantics — query with `useUnmergedTree`. In this Compose
  version `assertDoesNotExist()` is a member, not an import.

## Owner rules (binding, from Andrew)
1. No AI-written learner content presented as human-authored. Model-drafted items
   are allowed only when labelled "modellgeschätzt". Prefer real, sourced material
   with provenance. AI is for assessment/feedback features, not content.
2. Free only. No paid APIs, no spend.
3. Private distribution (since 3 Dec 2026): no Impressum/legal screens, no store
   listing, no public release.
4. Honest labels over polished pretense. Nothing is "done" until emulator-verified
   on the exact commit. No APK before RC smoke is green on the exact tip.
5. Never: force-push to main, do irreversible deletions, touch signing config.
6. Current content direction (7 Dec 2026): exam prep is dropped as a focus
   ("Fuck exam prep. Fix the real listening and speaking content."). Exams are
   hidden in the app (see below). Real listening and real speaking content is the
   top priority; free, legitimately usable sources only (link/embed/stream over
   copying where terms are unclear).
7. Licences (8 Dec 2026, Andrew): the app is personal use only, so licence gating is dropped. Any
   freely reachable German audio/video/article source may be used; licence chips and licence
   buttons are removed from the podcast screens (source credit stays). Free-only (rule 2) and
   no unlabelled AI-written learner content (rule 1) still apply.

## Build / CI / gate (as it actually operates, 12 Dec 2026)
- Workflows: `.github/workflows/ci.yml` ("Android CI", id 425561454; 4 unit shards) — dispatch
  with `inputs.full=true` to also run Android lint, the APK size/dex gate and the macrobenchmark
  R8 gate; `rc-smoke.yml` (id 441941171, ~35 min) — emulator RC walk on a built APK;
  `compile-check.yml` (id 436170213); `visual-preview.yml` (id 444192096, see the
  `visual-preview` skill); plus syntax precheck on push. Skills `ci-dispatch` and
  `sonare-merge-gate` encode the steps.
- Merge gate (every merge to main):
  1. Full CI green on the exact commit to be merged (all 4 shards, lint, size/dex, R8).
  2. Lint: the job is now GREEN. Every module reports 0 errors; the remaining warnings
     are not gated. Read from the lint job log on e81217c7a (13 Dec): app module 8 unbaselined warnings, 0 errors
     (NewerVersionAvailable x3 incl. `json` at libs.versions.toml:31, UseKtx x3, others); the 44 figure
     for 7f172bef was not re-verified.
     Old issues are still filtered by the baselines (`app/lint-baseline.xml`: the 13 Dec log said
     "18 errors and 59 warnings filtered" (older notes said 28/60; unreconciled), path pinned in `app/build.gradle.kts` because AGP 9.1.1 ignored the default;
     `audio-app/lint-baseline.xml`: 6 warnings). Gate = lint job green, no new errors, and do
     not add entries to a baseline file.
  3. RC smoke green on the exact tip (artifact `emulator-smoke/rc_verdict.txt`).
  4. Rollback point on pre-merge main BEFORE merging. Tag pushes return HTTP 403 from cloud
     sessions, so use a branch: `rollback-pre-<name>` (or `rollback/pre-<name>`).
  5. Fast-forward (or a reviewed merge commit from an `integration/*` branch) to main; one
     merge at a time; never force-push main.
- The "Beat card screenshots" workflow is no longer part of the gate (last run 8 Dec).
- Known non-code reds, all clear via rerun-failed-jobs: config-cache 21s
  BUILD FAILED, Maven 429, Robolectric android-all 429, runner cancels,
  TouchTargetAuditTest welcome-wait timeout, NDK Premature EOF, video-clock checks in RC smoke.
- Emulator smoke harness: `tools/emulator/rc_walk.py` (+ siblings in
  `tools/emulator/`). It depends on literal UI strings/tags (dock labels, Studio
  tile labels, "Weiter"). Any UI change must update it in the same slice or smoke goes red
  (a Stop hook warns).
- APK: GitHub artifact zip from the `personal-apk` job; extract fully.
- Cloud sessions have no Android SDK: compile and test through CI; see the screens with the
  `visual-preview` skill.

## Current state (16 Dec 2026)
- **16 Dec verified daily-session landing:** `28e789f3f20afc551627d7f8efeba63669dd1e39`. Heute, the path and the player resolve the same active step. A deliberate skip is distinct from completion; an accepted recognition item records one PRAGMATICS checkpoint, not a grammar mastery score. The session and its assessment window restore after process death, and the debrief and next displayed plan agree. [Exact full CI](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49786314164) and [exact standard RC](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49786494410) green, personal APK skipped; artifact `16995594399`, `rc_verdict.txt` PASS (63 checks). Both notes: session Back did not show a confirmation in the walked state, and Wikimedia Commons WebM playback was not verified (publisher returned HTTP 429; the app stayed up). No repeat was attempted. Tagesschau MP4 clock advanced from 0:07 to 0:18. The daily change does not touch the media player or source policy; no live WebM availability, decoder regression proof, terminal-rate-limit fix, or audible/physical-phone playback is claimed. The [strict offline scenario](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/49783253830) used the same product runtime (the final commit changed only a historical-coach test expectation) and proved scored practice, deduplicated replay, skip/resume, persisted score and next-plan agreement after cold restart. It did not establish update/install continuity or next-lesson completion. Rollback `rollback-pre-daily-resolved-20261216` was verified at `7e57dca2cc2576d02e2c118754fefdeffdaa7633` before the main fast-forward. The terminal 429 guard remains separate and unmerged.
  See `docs/HANDOVER-2026-12-14-session.md` for the landing and limitations.
- Previous verified code landing: `b0629e6acf0efeb03ee916e23d718ca7aaab5f4e` (16 Dec, listening playback resilience: one bounded automatic rebuild with resume for a refused publisher stream (HTTP 4xx/network) and one for a silently frozen one, decisions in the pure, unit-tested PlaybackRecoveryPolicy; healthy playback paths unchanged). Full CI `49729777663` green; RC `49729780214` green first attempt, artifact `16969434875`, rc_verdict.txt RESULT: PASS (64 checks); the recurring Wikimedia WebM 416 NOTE did NOT recur - the clip played (0:07 to 0:19 sampled) - and only the precedent-accepted session-Back NOTE remains. Honest caveat: the server did not refuse this run, so the new retry/watchdog were not exercised live; they are policy-unit-tested only. Rollback `rollback-pre-playback-recovery-20261216` at `68fd29ee48ea4cb524e12a36bafebee77ebfa92e`. First optimization-pass landing.
- Previous verified code landing: `228f92fa35a62e7e75544caa6530cb6f63b7d6e1` (16 Dec, owner-approved Heute redesign and native Article Reader: credited real photography, champagne Lesen accents on scoped surfaces, readerBodyParagraphs filter dropping the template header marker and title-repeat heading, neutral progress track with champagne fill). Full CI `49716284242` green; RC `49716286876` green on attempt 2, artifact `16966871894`, rc_verdict.txt RESULT: PASS (63 checks); NOTEs examined: the two precedent-accepted ones (session Back no confirm dialog; Wikimedia WebM 416 refusal). Attempt 1 stalled the walk's feed_mp4 playback clock at 0:01 with healthy decoders and no error (emulator media-clock flake class; the product delta against the same-day passing run was androidTest-only) and is disclosed, not hidden. Probe marker HEUTE_READER_RESULT: PASS: human-style navigation Explore > Lesesaal > authentic Quarks/WDR anchor opened the native reader (masthead, progress, 56 paragraphs, real body), captures verified champagne rules, no violet, no duplicate header. Emulator-only. Rollback `rollback-pre-heute-reader-20261216` at `b38324da83fb97aa727bda5fb621e487f974c4d1`. The ordered redesign sequence (placement, Studio v5, Heute + Reader) is complete on main.
- Previous verified code landing: `2187e3a62242de047ae36b9c1f643ff03f521807` (16 Dec, Studio v5 audio-first Nacherzahlen: bounded public-domain Kafka/LibriVox source replay, two app-private consented mic takes with per-take playback, optional collapsed on-device recognized text with honest unavailable state, exit cleanup; former retell unchanged). Full CI `49703606608` green; RC `49703609233` green, artifact `16958353173`, rc_verdict.txt RESULT: PASS (63 checks); NOTEs examined: the two precedent-accepted ones (session Back no confirm dialog; Wikimedia WebM 416 refusal). Probe marker STUDIO_RETELL_RESULT: PASS with two-takes capture; broad instrumented suite 17/17 green. Emulator-only; no audibility or ASR-intelligibility claim. Gate-infrastructure learning: each connectedDebugAndroidTest invocation uninstalls the app when it finishes, so instrumented probes now run after the broad suite and walk onboarding themselves; the Studio probe also restores the prior voice-recording consent. Rollback `rollback-pre-studio-20261216` at `ec62284df804124329e0dddb082d52fd5f02a68e`. Next ordered candidate: Heute + native Article Reader.
- Previous verified code landing: `1c5a22fae93d51dc6f3270d7479f31764ff2e224` (16 Dec, placement v4: in-app placement flow on the transcript base). Full CI `49680331714` green on attempt 2; attempt 1 failed in two unrelated emulator Compose tests (font-scale a11y audit wrong-thread measure; CheckInCard semantics), build/test tree identical to already-green staged `fd425c0995d639c2481bed5d162e5ce41d91d103` except this file. RC `49680334781` green, artifact `16949665946`, rc_verdict.txt RESULT: PASS (64 checks). NOTE examined: only the precedent-accepted session-Back no-confirm-dialog one. Emulator-only; optional clip/live-transcript probes remain independent and default off. Rollback `rollback-pre-placement-20261216` at `6404f514f822f5bc704c199fce1c91f6b32ec71a`. Next ordered candidates: Studio v5 audio-first retell, then Heute + native Article Reader.
- Previous verified code landing: `78d65612efa08d3a17a84e0f3c6c2d23860cdb6a` (16 Dec, live podcast transcript practice and native tempo consent hardening). Full CI `49672292660`; RC `49672296058`, artifact `16946276362`, RESULT: PASS (63). NOTEs reviewed: session Back did not show confirmation in the walked state; the offline Studio Lehrwerk tile was not found in the walk. Emulator-only; optional live-publisher transcript probe default remains off and did not run on this gate. Curated clip and live transcript probes each retain independent default-off booleans. Rollback `rollback-pre-transcript-20261216` at `ac041adf7`. Placement v4 is next in the serialized queue.
- Previous verified code landing: `531e9211b95f1608508e36bcefb7d30c883b4694` (15 Dec, item-7 clips + test-infrastructure hardening). Five commits: curated colloquial clips grounded in six publisher audio windows, optional real-device clip-boundary proof, shard-3 speed-chip isolation fix (persisted podcast speed seeded + settled, assertion preserved), static animation frames for instrumented tests via the explicit StaticFramesTestRunner flag (SlotTable teardown-crash fix; platform test-harness APIs rejected as the wrong mechanism), and the guard proof wired into the rc-smoke class list. Full CI `49655977295` green, RC `49655981013` green with rc_verdict.txt RESULT: PASS, 64 checks; NOTEs examined: only the precedent-accepted session-Back one (the Wikimedia WebM check passed cleanly this run; its prior stall was upstream flakiness). Instrumented phase 17/17 green including WeaknessReviewUiRouteTest and InstrumentationStaticFramesDeviceTest. Rollback `rollback-pre-clips-20261215` at `5b876dcfd`. Previous landing: par-6 `7c226c23a73462d3336b8bacc9e445505a38f7cb` (rollback `rollback-pre-par6-20261215`). Next ordered candidates: transcript tempo-consent hardening (rebase onto this main + re-gate), then placement v4 (rebase picks up the speed-chip fix and static-frame guard, then re-gate). Full CI `49626113704` green, RC `49626117376` green with rc_verdict.txt RESULT: PASS, 63 checks (artifact 16923928939); NOTEs examined: same two precedent-accepted ones (session Back no confirm dialog; Wikimedia WebM not verified after HTTP 416). Rollback `rollback-pre-par6-20261215` at `5cfbe5a36`. Previous landing: item-7 rights `cc0893af6f3966c73d5312dfe61f3e04e213b992` (rollback `rollback-pre-rights-20261215` at `629cbfae6`). Next ordered candidates: item-7 clips plus the speed-chip shard-3 isolation fix (`012914bc7b37590ac7f01ab3ab2603b0b52548b8`, test-only), then the transcript tempo-consent hardening (`9d5b94a674fb9cd1720a271f077dfa547c565c91`, test-only; needs rebase onto this main and re-gating).
- Previous verified code landing: `5007717a76d09e03443c7356ed8e93cc315cba59` (15 Dec, par-5). Practice-room and discovery refinements, including a clearer listening action; this is the ordered product batch, not the proposed Nocturne reskin. Full CI `49602905761` and RC `49602909455` green first attempt, artifact PASS 63 with independent offline grammar credits. RC notes: generic session Back showed no confirmation and the Wikimedia WebM was not verified after HTTP 416. Rollback `rollback-pre-par5-20261215` at `ec2dcccfd`. Product 8/9, audit 6/6. Par-6 is the remaining ordered batch.
- Previous verified code landing: `483505b09928b003cebd09392e47b99fa00c8834` (15 Dec, par-7). Explicit on-device transcript foreground work with progress and cancel; clip questions remain default off and the unconfirmed AI path stays isolated. Full CI `49592836874` green (attempt 2), RC `49592840977` PASS 64 (attempt 1) with the independent device test and offline adjective-ending and capitalization credit captures. RC note: generic session Back showed no confirmation. Rollback: `rollback-pre-par7-20261215` at `44cba3631`. Product batches: 7/9. Next ordered: par-5, then par-6. Nocturne preview remains off main pending owner approval.
- Previous verified code landing: `8891c9325bbb2b19207b90c71d71d7a190da9159` (15 Dec, ordered par-1+par-2+par-3 stack on the new grammar ancestry). Echtes Tempo as a daily plan step (flag off), check-in speaking-side coverage row (flagged) and before/after level ranges, due-grammar text ranking and source-zone harvest order, live-cue verification. Exact gates: full CI `49525658512` (attempt 2), RC verdict PASS 63 on `49525664138`. Rollback: `rollback-pre-par1to3-20261215` at `770d4e050`. Product batches: 6/9 (UI-3, UI-5, par-4, par-1, par-2, par-3).
- Previous verified code landing: `62b7367be96df0dcf8328e2261eea71759b98912` (15 Dec, owner-approved par-4 replacement). The two grammar topics (adjective endings, capitalization) now teach with 23 authentic statutory example sentences, the CC0 adjective chart and links-only current IDS spelling rules; the 600 excluded Tatoeba rows stay out. Exact gates: full CI `49452869697` (attempt 2), RC verdict PASS 62 on `49452877418` (attempt 2). Rollback: `rollback-pre-grammar-human-20261215` at `a06d8194f`. Owner rule update (15 Dec): exercise quality is the bar, AI-drafted exercises are allowed when each is quality-checked before shipping; authentic human sources stay preferred.
- Previous verified code landing: `b91af3b29505767f68203b539696f87b8c2f5847` (15 Dec). All six audit cleanups landed; product batches stand at 3/9 (UI-3, UI-5, par-4).
- Latest verified verification-only landing: `4bd555cc8dc187f39bd9d4c50600da34e5cf1754` (15 Dec, emulator harness). Two video clocks advanced, the real Originaltexte exercise advanced online and offline, and final cold start passed. See the handover for exact Actions runs and rollback ref.
- Latest verified product landing: `511b9262ab3b1a0aaff6fb0dad71e966a2511178` (UI-5, recording consent, grammar review seed and explicit Whisper download).
  See `docs/HANDOVER-2026-12-14-session.md` for exact CI/RC and the ordered follow-on work.
- On 12 Dec, main `7f172bef` already included everything up to the 9 Dec batches (batch 9 `work/gate-batch9`, a11y,
  podcast clips, real listening, bug fixes BA-01..12 all landed, squashed or merged), the
  10-11 Dec engine/planner/placement/watch-mode work, and the premium redesign waves
  (cinema kit, Heute, session player, practice rooms, Entdecken readers, insight screens,
  onboarding, settings, Sprechen hub, writing planner, video stage, Fortschritt).
- Exams are hidden behind one reversible flag: `ExamFeature.enabled = false`
  (`app/src/main/java/com/example/ExamFeature.kt`). No exam route is reachable; all
  code/content/routes remain. Flip the flag to restore. See `docs/instinct/2026-12-07-exams-hidden.md`.
- Latest product rollback point: branch `rollback-pre-ui5-direct-20261214` (`64669a250`). Older tags
  (`rollback-pre-*`, `rb/pre-merge*`) and `rollback/pre-merge*` branches stay; never delete them.
- 613 remote branches; about 490 are dead (merged, squashed in, superseded or scratch).
  List and reasons: `docs/instinct/2026-12-12-branch-audit.md` + `...-branches.csv`. Nothing
  has been deleted.

## Owner decisions (14 Dec 2026, Andrew)
- Nacht stack (`qa/phase2-*`): do not rebase; the behaviour fixes were ported and landed; keep the branch refs as backup.
- YouTube: stays unmerged until it plays on a real phone. No external-link workaround.
- Holzkopf: keep `ein Holzkopf` (`UC5fXKHt71tdFS4u5hq997pA`).
- Whisper (~190 MB): never downloads silently. Profil shows the size and downloads on one tap, Wi-Fi only (done).
- Transcription: a foreground service for long, user-started on-device transcription, with a progress notification and cancel (not built yet).
- Placement check-in: keeps the bounded learner-model update; show what changed and keep the uncertainty visible (display not built yet).
- Podcast questions: only from a transcript of the actual clip, labelled AI-drafted, skipped without a usable transcript (not built yet).
- Gate: text-only, doc-only and tool-only changes may land on green CI alone; any screen, flow or behaviour change still needs the RC smoke on the exact commit.

## Open items and owner decisions
- Live unmerged work (details in the branch audit):
  - `claude/heute-step-consistency`: Heute kicker/rail fix, CI + RC smoke running 12 Dec.
  - `qa/phase2-nacht-release-gate`: tip of the stacked `qa/phase2-*` chain (32 commits,
    "Nacht" theme, session window, editorial shelves). Conflicts with the redesign on main;
    owner decision: rebase onto main or retire.
  - `claude/youtube-channels` (+ `test/youtube-on-main`): blocked on embed error 150; needs a
    real-phone test before anything YouTube ships.
  - `feat/track-a3-item-lift-5` @ a41bf0b7: exam item lift 14/46, STOPPED per owner (7 Dec),
    keep it. Exam work stays paused (Goethe Lesen Teil 4 and Sprachbausteine need a real source).
  - Doc-only branches not yet on main: `claude/content-audit-500479`, `claude/engine-audit-42d665`
    (audit doc; its failing test landed), `claude/app-audit`, `claude/bug-audit`,
    `claude/grammar-sources`, `claude/session-real-media`.
  - `candidate/unlock-words` (incl. `candidate/reading-mode`), `candidate/error-taxonomy`:
    10 Dec feature candidates never gated.
- Redesign: all four slices listed in the 11 Dec handoff have landed (session/rooms, Entdecken
  readers, Bibliothek/Coach/Profil/Fortschritt, Studio + motion). No written plan exists beyond them.
- Pending owner decisions carried from 9 Dec: Holzkopf channel id; Whisper prefetch (~190 MB)
  download consent (BA-13) and transcription foreground service (BA-07); whether placement
  check-in may update the learner model; whether podcast clips may get comprehension questions.
- Real-phone pass still owed: audible audio, Whisper download/resume, recording flows, SAF
  export, share target, check-in flow.
- ~1,039 `*/build/` files are tracked in git; untrack them in their own change.
- Lint: app baseline still hides 28 errors / 60 warnings; burning it down is not scheduled.

## How to run things
- Adding a feature: `docs/HOW-TO-ADD-A-FEATURE.md`. New features ship behind `FeatureFlags` (`Feature` enum,
  default off); hidden switches in Profil > tap "Diagnose" heading 7 times.
- Real reading pipeline: `python3 scripts/fetch_real_readings.py` (see
  `docs/instinct/track-a2-pipeline.md`); offline tests
  `python3 scripts/test_fetch_real_readings.py`.
- Unit tests: `./gradlew :app:testDebugUnitTest` (sharded in CI 1-4/4).
- Full CI dispatch (needs a repo PAT): POST
  `repos/Andrew10n1/german-c1-mastery/actions/workflows/425561454/dispatches`
  `{"ref":"<branch>","inputs":{"full":"true"}}`; RC smoke:
  `workflows/441941171/dispatches {"ref":"main"}`.
- Untracked by design: `c1_exam_mocks.json`, `c1_exam_model_answers.json`
  (kept out of git). Do not add.

## Pause note (7 Dec 2026)
All Instinct workstreams are paused at this handover (content, design, FSRS,
bug sweep, lane workers). When you (Claude Code) take over, you are the only
writer to main; resume items from "Open items" one at a time under the gate
above. If Instinct work resumes in parallel later, agree branch ownership
first — the collisions to avoid are shared screens (Studio/Fortschritt grids),
`rc_walk.py` string/tag expectations, and the exam flag.
