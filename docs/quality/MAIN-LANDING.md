# Sonare landing and verification

19 December 2026 (Instinct). This is the operative Sonare procedure, replacing the merge directions in older handovers. It preserves Andrew's 14 December exact-tip gate and 19 December acceptance of actual cloud-emulator interaction. Product flags or distribution still follow their separate scope and approval.

## Pin one candidate

- `main` is the only landing branch; no routine PRs. Use separate local worktrees or detached candidates for parallel work, and an authorized, narrowly scoped candidate ref only when an official workflow needs a remote checkout. Keep the candidate and its head SHA fixed during the gate. Prefer manual dispatch over per-edit builds; the regular push check on `main` is a regression signal, not pre-merge proof.
- Read `origin/main` live, diff from that SHA, check ownership, and record the candidate SHA, tree and classification. If current `main` is an ancestor, no rebase is needed. If not, merge current main into the candidate and re-gate the exact resulting SHA. A different tip invalidates the prior gate.

## Gate the exact tip

1. Run official Android CI (`ci.yml`, `425561454`) with `full=true` on the candidate. Check the run ID, exact `headSha`, input and conclusion; all required jobs (scripts, all unit shards, lint, size/dex and R8) must pass. No new lint errors or baseline entries. A focused compile or host result can screen a change, not replace this gate.
2. For any screen, flow or behaviour change, run official RC (`rc-smoke.yml`, `441941171`) on the same SHA. Check the run conclusion and download `emulator-smoke/rc_verdict.txt`: require `RESULT: PASS` and read every NOTE. A launch-only canary, partial probe or missing verdict is not RC. True text-only, doc-only and tool-only changes need green CI but not RC. A test, workflow or tool edit that changes the product or weakens proof cannot use the label as a shortcut.
3. Use real interaction in a suitable approved cloud Android guest for affected product journeys, with normal and applicable enlarged/reduced-motion states, failure and return. Do not turn static images, labels, mocked playback, or a screenshot workflow into usability, decoder, mic or performance proof. Hardware-only claims need specific evidence, not a blanket handset gate. Update emulator selectors only when the changed route/state/label is actually part of the walk.
4. Keep the first causal failure and classify it using exact evidence. For confirmed transient infrastructure, at most one bounded retry before reassessing the evidence and approved route. Unknown cause, missing/rejected setup, or a red result is not green. Use bounded run-ID checks and cancel only superseded jobs no one still relies on.

## Land safely

- Read `origin/main` again just before landing. Verify a pre-merge rollback branch `rollback-pre-<name>` points at that exact `main` SHA before advancing `main`. A single authorized coordinator serializes landings. Confirm main is an ancestor of the reviewed green candidate and push that exact tip directly to `refs/heads/main`, without force. If main changes, stop and reconcile/re-gate when needed; verify the final remote SHA. A landing requires current scope, not a stale handover or a result on another SHA.
- Keep rollback refs, protected refs and user work. A disposable QA ref may be removed only when separately authorized and compared against its expected SHA; do not bulk-delete branches. Recovery is a new reviewed and gated revert from current main, never resetting or force-pushing it.

## Capacity, evidence, and distribution

- Use approved free standard cloud or scoped local tools. Verify actual runner availability, isolation and cost first; old PC, private-repo quota, SDK and heap notes are not universal restrictions. No paid runner, provider or billing change by inference. Group independent changes and use fast checks only when useful.
- Do not upload APKs, credentials, recordings, personal photos or raw private data. New diagnostics default to fixed redacted markers and no upload. Leave `diagnostic_artifacts=false` for the full CI gate. Any exception needs specific authorization, a confirmed private repository and reviewed contents. The required official RC verdict is evidence, not an APK or release. Inspect evidence before sharing. Do not enable personal APK output or touch signing, repository visibility or distribution as part of a gate.
- One note suffices: what changed, exact SHA/tree, workflow/run IDs and inputs, required jobs, RC verdict/NOTEs if applicable, what was independently inspected, remaining unknowns, rollback ref and the confirmed remote outcome. Keep dated reports as history.
