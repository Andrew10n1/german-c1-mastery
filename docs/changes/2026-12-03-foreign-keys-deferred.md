# Foreign keys on old tables: deferred (3 Dec 2026, Instinct)

Decision from the owner: no foreign keys on existing tables, and no Room migration that adds them, until a migration test exists that has run on a real phone with real old data. Adding a foreign key to a table that already holds rows can fail or drop rows on upgrade, and a failed migration on a learner's phone loses progress. Until then, integrity is kept in code and covered by the unit tests. This needs its own chunk with a device test before it starts.
