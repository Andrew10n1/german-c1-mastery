# Sonare testing strategy

19 December 2026 (Instinct). See [evidence levels](AGENT-STANDARD.md) and the [exact landing procedure](MAIN-LANDING.md). [The November/December 5 snapshot](../instinct/2026-12-05-testing-strategy-snapshot.md) retains the old counts, previous environments and failure cases as history.

## Test outcomes

- Unit: deterministic domain rules, boundaries, scoring, planning and state transitions. Integration: the real connected state, callbacks, storage and return path. UI: real controls and an asserted outcome. Content: separate structural validation from editorial review of German, provenance and pedagogy.
- Cover fresh first use and a deliberate optional skip, actual daily listen → mic → supported or clearly limited result → restart → next, meaningful correction/progression, real practice vs navigation-only credit, return/recreation, and honest unavailable/empty/retry states. Apply the relevant paths, not an invented state on every surface.
- Assert ownership, result, persistence or progression at the correct boundary. Never bypass real behavior with fixtures, suppress or remove a failure to get green, or count a skipped test as executed. Use exact current source, valid caches and original outputs.

## Controlled tests and real interaction

- Deterministic suites can freeze clocks, mock the network and compare specific states. Use instant scrolls under a frozen clock where animated scroll cannot settle. Keep assumptions/skips visible. For motion, separately run with transitions enabled and inspect before, during and after with the real controls in use. Check reduced motion and relevant large text, focus, accessibility and short viewports.
- Actual cloud Android guest interaction can satisfy device acceptance. Use the appropriate hardware only where the claim specifically needs it, not as a universal extra gate. A host MediaPlayer/ASR fake, a screenshot, a download, or a narrow launch canary does not establish native microphone/decoder behavior or full RC.
- Discover the current runner, task names, shard count and checks from the actual workflow. Don't rely on the owner's PC or on historical quota/errors. Treat environment/guest loss as an evidence gap; isolate the true first cause, limit retries and never change requirements to hide the gap.
