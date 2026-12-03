# CI: stable test shards (3 Dec 2026, Instinct)

Change to `.github/workflows/ci.yml` (step "Split app test classes into shards"), merged in integration round r59.

- Before: test classes were sorted and split by position (`NR % 3`). Adding one class moved every later class to a different shard.
- Now: each class goes to shard `cksum(class name) % 3`. Adding a class places only that class. The three shards still cover every class exactly once.
- Effect: shard contents and the per-shard STARTED counts change once at this commit; after that they move only for the classes that were added.
- Not machine-verified beyond CI: proof run 47163113330 (all 3 shards, tests ran) and no-op run 47162187546 were green on the lane branch. The r59 batch run is the proof on main.
- This note is documentation only. No app behaviour changed.
