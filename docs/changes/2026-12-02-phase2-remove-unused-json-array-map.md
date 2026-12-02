# Phase 2: remove unused generic JSONArray map extension

Date: 2 December 2026

## Finding

The internal generic `JSONArray.map(transform)` extension in `:data-app` had no production call sites. Repository code search found only its declaration and the unit test written specifically for that helper.

## Change

- Removed the unused internal extension and its dedicated test.
- Removed the now-unused `JSONObject` import from `JsonArrayExtensionsTest`.
- Retained `toStringSet`, `toStringList`, and `toNonBlankStringList`, including their null, blank, duplicate, and ordering tests.
- Retained `CurriculumCoverageAnalyzer`'s similarly named helper: it uses strict `getString` semantics, unlike the data-app helper's lenient `optString` conversion. Combining them would change malformed-input behavior.

## Validation

- Repository-wide code search found no production use of the generic extension; the only call was its removed test.
- Static assertions verify the extension and test-only call are absent while the three remaining helpers and their tests remain.
- No local Kotlin test or Gradle compilation is claimed.

## Correction: production caller found (2 December 2026)

A follow-up audit of the exact cleanup-branch tree found that
`data-app/src/main/java/com/example/data/backup/BackupMerge.kt` still imports
`com.example.data.json.map` and uses it to parse backup rows. The earlier
repository search missed this cross-package production call site, so the
statement above that no production use existed was incorrect.

The helper has been restored with its original implementation:
`JSONArray.get(index)` is still used before applying the transform, preserving
the strict non-null lookup behavior expected by `BackupMerge`. Its focused
unit test has also been restored. No backup parsing or merge behavior was
changed.

Source inspection confirms the helper declaration, its test, and the
`BackupMerge` import/call now agree. No local Kotlin compilation or Gradle
test execution is claimed.
