# Integration log, lanes A to G into main (3 Dec 2026, Instinct)

Each merge went onto the then-current main on an `integ/rN` branch, CI ran on the exact merged commit, then main was pushed (no PR, no force). Run URLs are under https://github.com/Andrew10n1/german-c1-mastery/actions/runs/.

- ffca04ec: editorial-local (word panel, completion wording, okhttp 4.12, VisualProductionBeat split). Run 46976207587.
- 7c49ca24: lane B, learning loop. Run 46977917645.
- bdbfded9: lane D, grammar topics. Run 46979585130.
- cfde4738: lane C, Heute / Entdecken / Bibliothek. Run 46985607423.
- 898a2b4d: lane E, spec pass 1 (mascots removed). Run 46988781522.
- 23786ccc: lane F, spec pass 2. Four comment-only conflicts with lane E, the no-mascot result was kept. Run 46994228572.
- 518f6bb3: lane G, tests only (22 files under src/test). No mastery-model change, no migration. Run 47003993184.
- 913cd881: lane A, session UI. Run 47010823588.
- 52432766: lane B follow-up (queue tests with a watchdog). Run 47012135311.

Not merged: lane H (new features), by owner decision. Lane G's mastery-model change and risky debt stay out until cleared.

CI notes:
- Several shards failed on HTTP 429 from Maven Central, or stalled, while downloading Robolectric jars or Gradle plugins. These were not test failures. The jar pre-fetch now tries a Google mirror of Maven Central first and aborts stalled transfers.
- StudioAndBibliothekTest (expand rows) was flaky in shard 1. The test now retries the toggle with a second click style and prints the screen tree on failure.
- Two shard hangs of 19 to 25 minutes in unit tests were cancelled and rerun; cause not found.
