# Ä Parallel Product Audit Protocol

## Objective
Audit the current app against the premium, immersive, visual-first product standard and identify the highest-leverage gaps. This is a read-only audit phase. Do not implement fixes yet.

## Branch and concurrency safety
- Repository: `Andrew10n1/german-c1-mastery`; branch: `main`.
- Owner explicitly prefers direct-main work, no branches/PRs. Direct-main is allowed **only after the audit phase and task ownership are agreed**.
- During audit, do not modify application code, shared requirements, architecture, dependencies, tests, or existing QA files.
- Each auditor may add only their own uniquely named report under `docs/qa/audits/`, using separate filenames:
  - `product-visual-ux-audit.md`
  - `immersive-content-learning-audit.md`
  - `adaptive-engine-and-session-audit.md`
- Do not modify, delete, reset, rebase, force-push, or rewrite history. Do not touch another auditor's report.
- Cite exact files, functions/classes, test names, and evidence. Distinguish observed code, tests, documented claims, and unverified assumptions.
- No implementation suggestions that amount to speculative architecture rewrites. Recommend concrete, scoped fixes.
- If a report path already exists or a concurrent change is detected, stop and report; do not overwrite.

## Audit report format
1. Scope and commit inspected.
2. Executive verdict (strong, mixed, weak) with evidence.
3. Findings ranked by severity and user impact: P0/P1/P2/P3.
4. Each finding: user-visible problem, exact source path/line or symbol, evidence, why it matters, proposed bounded fix, acceptance test/verification.
5. Strengths to preserve.
6. Dependencies/conflicts with other audit scopes.
7. Top 3 highest leverage fixes; explicitly recommend what **not** to build.
8. Verification status: code inspected / test evidence / rendered or device evidence / not verified.

## Ownership for audit only (no code changes)
- Auditor A: Product-wide visual design, UI/UX, navigation cohesion, premium identity, accessibility, screen quality. Scope: main navigation/hubs and common UI/theme/design system. Report in `product-visual-ux-audit.md`. Avoid assessing learning-controller internals.
- Auditor B: Authentic content, internal reader/player, immersive content interactions, visual-based teaching, tap-to-vocab and content/session integration. Scope: Explore, Article Reader, Podcast/audio, video/transcripts, learning activity visuals. Report in `immersive-content-learning-audit.md`. Avoid broad UI design-system review.
- Auditor C (owner/lead): Core learner model/evidence, diagnostics, controller/planner, daily-session composition, activity evaluation, persistence/resume, reliability/integration. Report in `adaptive-engine-and-session-audit.md`. Avoid duplicate broad player and design-system audits.

## After audit
The lead reconciles reports into one prioritized backlog. Implementation happens only after:
- task is selected by priority,
- exact file ownership is assigned,
- overlapping files are identified,
- dependencies are ordered,
- acceptance criteria/tests are agreed,
- a brief ownership map is posted.

## Direct-main implementation guardrails
Agents may work directly on `main` only with **disjoint file ownership** and explicit approval for each task:
- Never have two agents editing the same file simultaneously.
- Before editing, fetch the latest main, confirm the target file has not changed since ownership was granted, and inspect its current contents.
- Do not hold stale full-file snapshots while another agent changes a file. Re-fetch immediately before each write.
- Commit small, atomic, reviewed changes. A direct-main commit must not be treated as integration/verification.
- If a commit/write conflicts or the branch head changes unexpectedly, stop, fetch latest, inspect the delta and reconcile. Never force or overwrite.
- Do not touch shared contracts, Gradle, navigation, persistence/migrations, engine scoring/planning, or design tokens without lead approval.
- Lead owns integration review, cross-scope conflicts, tests/build, and final acceptance.

## Definition of success
Audit first, then fix the highest-impact weaknesses. Do not grow feature count while major learner journeys, quality, reliability, immersion, or visual verification are below the product bar.
