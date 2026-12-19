# Agent standard

19 December 2026 (Instinct). [Root instructions](../../AGENTS.md) define current scope and protections. [Landing and CI](MAIN-LANDING.md) defines the exact verification and merge procedure. Dated reports and previous tool setups are evidence, not separate authorities.

## Evidence, in order of cost

Use the cheapest check that can catch the mistake and name what actually ran. Passing one rung does not prove the next.

| Check | What it establishes | What it does not establish |
|---|---|---|
| `npm run lint`, `npm test`, `npm run build` | Workflow YAML syntax, Python checks, relative documentation links | Kotlin lint, compilation or APK |
| `python3 scripts/repo_consistency_check.py` | Named cross-file contracts | Actual workflow or app runtime |
| KSP or focused Kotlin analysis | The phases actually executed completed | Whole-app Kotlin backend, tests, or APK |
| Gradle Kotlin compile for a verified variant | Compilation of that variant | Tests, install or runtime behavior |
| Unit, Room or Robolectric/Compose | Asserted logic, persistence, semantics or rendered states for the fixture | Real Android device/guest, mic, decoder, TalkBack or official RC |
| Actual Android interaction on the exact app | Exercised real routes, states and controls in that environment | Unexercised hardware, networks or pedagogical quality |
| Official Android CI and RC | Exact commit passed the named gate, within its declared scope and NOTES | Whole-product or final release acceptance by inference |

Discover the available commands and environment; do not assume today's runner has an earlier SDK/heap limitation. Use owned free cloud capacity for official or Android proof and appropriate local checks when available. Validate cache keys and exact source/input provenance; stale results and skips are not fresh tests.

## Shared invariants

- Follow entry → state/action → logic → feedback → persistence/next step. Exercise a meaningful outcome, not just a button invocation. Keep applicable empty, loading, failure, disabled, and return states honest. A learner-facing feature needs both functional and realistic visual/interaction evidence. Keep structural content checks and editorial review separate.
- Protect the live engine and Coach. Trace evidence → learner model → planner → activity → outcome → persistence → next decision. Prefer the existing boundary; replace a bounded, evidenced defect when needed, rather than adding duplicate policy or treating an isolated test as proof of learning impact.
- Preserve user data, settings, credit and consent, and never rewrite shipped migrations. Add the migration or upgrade path a data contract actually requires, and test it. Test backup and restore symmetry if affected. Follow the existing source and learner-data privacy rules.
- Keep real, credited content in the appropriate native interaction where safe. A legitimate fallback or unavailable state beats a broken provider, invented content or copyrighted uploads. Model output needs clear labels and educational review.

## Specialist checks

- **Compose:** use the current design system and shared state boundaries. Keep touch targets at least 48 dp, with readable text, contrast, focus, semantics and reduced motion. Put I/O in the right lifecycle/effect or repository, not unguarded composition. Inspect actual pixels and real interactions at the relevant sizes. Apply [visual acceptance](VISUAL_ACCEPTANCE.md), not an old palette snapshot.
- **AI:** use the approved user-provided-key or on-device boundary, never an in-source credential. Cap requests, timeouts and retries; retry only a safe transient. Use validated structured output when parsed. No new provider fallback, spend, or data egress by inference. Report redacted status, not raw learner prompts, tool calls or recordings. Use deterministic goldens by default; separately authorize material live tests and distinguish their evidence from teacher review.
- **Workflows:** pin the intended source and prerequisites, use least privilege, and propagate failures in any required test, safety check, or verdict. Optional diagnostics can be best effort only if the loss cannot create a PASS. Validate the relevant script and workflow; local parsing is not a live run.
- **Docs:** record a correction or new dated note rather than changing what a historical run actually showed. One note or commit description is enough for a small slice; index significant handoffs. State ownership where work is shared, not as a routine role ritual.

## Handoff

One concise record: purpose, candidate/head, material files and exceptions, actual commands, test/run IDs and results, what is not verified, and the next action or remaining blocker. Don't commit concurrent or unrelated work. A requested audit can complete an audit request, never a product implementation request.
