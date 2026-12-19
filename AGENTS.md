# Sonare repository instructions

19 December 2026 (Instinct). Read this file before changing the repository. If it is unavailable, do not modify the repository.

## Current authorities

- Current explicit owner decisions govern scope; the applicable parts of [MASTER-SPEC](docs/MASTER-SPEC.md) and [visual acceptance](docs/quality/VISUAL_ACCEPTANCE.md) govern product quality. Dated handovers are evidence, not current instructions. Stop the affected action if an unresolved conflict, irreversible change, or missing authority would alter scope; continue independent work.
- [Landing and CI](docs/quality/MAIN-LANDING.md) is the merge procedure. `main` is the only landing branch. Work in isolated local lanes when useful; publish a verification ref only with applicable scope. No routine PRs, force-push, reset, clean, or destructive Git. The exact candidate must be green before an authorized, serialized fast-forward, with the rollback branch verified first.
- [Agent standard](docs/quality/AGENT-STANDARD.md), [testing](docs/quality/TESTING_STRATEGY.md), [definition of done](docs/quality/DEFINITION_OF_DONE.md), and the instructions nearest the files you touch apply. Read the relevant sections, not the archives by default.

## Product and safety

- Sonare is a dark, cinematic German C1 learning app. Current main rooms are Heute, Entdecken, Studio and Bibliothek; Coach, Profil and Fortschritt are contextual. Use the approved local palette, meaningful instructional graphics and motion, stable controls, accessible layouts and reduced motion. Use the owner's visual references without copying. Inspect whole-app coherence when changes affect shared paths or a major milestone.
- Trace the existing evidence → learner model → plan → activity → outcome/persistence → next decision. Keep learning rules in the existing engine/Coach, with no duplicate subsystem or unsupported proficiency claim. Preserve learning data, migrations, backup/export boundaries and explicit consent. Do not weaken tests or enlarge lint baselines to get green.
- Support authentic resources in native reading, listening and playback paths where permitted, with context, credit, usable fallbacks, persisted vocabulary and real learning integration. Prefer authentic human sources. Individually review and label any permitted model-drafted exercise; never claim it is human-authored. Free access is not redistribution permission; no paywall bypass or copyrighted material copied into Git. Watch mode and sentence mining are in the owner’s 20/20 scope; verify the real permitted playback-to-saved-sentence-to-review journey, including unavailable-source behavior. Anki import is out of scope. This does not authorize new sources, distribution or unrelated feature flags.
- Keep credentials, recordings, personal data and actual private stage photos out of Git, evidence, APKs, hosted pages and CI. Never touch signing configuration. Never publish or distribute an APK without separate owner authority. Public source visibility does not authorize distributing the app or its data. Use free approved capacity, no spend or billing changes.

## Work and evidence

1. Check live main, local state, concurrent ownership, existing implementation, and applicable rules. Name the observable outcome and relevant failure or return cases before implementing.
2. Make the smallest complete in-scope change. Keep user-visible controls functional and state honest. Use targeted behaviour tests; separate structure, Kotlin analysis/compile, host, true Android interaction, official CI/RC, and editorial or device-specific evidence. Judge visuals on the real surface; frozen screenshots alone do not prove motion. Never count skipped, cached-mismatched or missing verification as passing.
3. Review the entire diff, integration effects and new risks. Diagnose the earliest error instead of retrying blindly. Preserve others' work. Report one compact handoff: precise tip and files, what changed, commands/run IDs and real results, what's open or unverified, and whether it is only local, staged or landed. A requested audit can be delivered as an audit; it is not product completion.
