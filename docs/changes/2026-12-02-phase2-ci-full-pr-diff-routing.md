# Phase 2 CI full-PR changed-path routing (2 Dec 2026)

## Finding

The Android CI selector compared only `HEAD~1..HEAD`. On a multi-commit pull request, a final documentation or workflow-only commit could therefore hide earlier module changes from the selected Gradle tasks. The new `:ui-media` unit tests also needed an explicit module route; the prior UI routing ran app integration tests but did not invoke `:ui-media:testDebugUnitTest`.

## Implementation

- Pull-request runs now fetch and diff from the event-time `pull_request.base.sha` through the checked-out PR merge head, so the selector sees the complete PR change set.
- Push runs use `github.event.before`; the previous-commit comparison remains as a fallback when the event base cannot be fetched (including workflow dispatch).
- `:ui-media` changes now schedule `:ui-media:testDebugUnitTest` as well as the existing app unit and Android-test compilation gates.
- Extended `scripts/test_ci_changed_module_routing.py` to assert both the full-PR diff selection and the media-module test route.

## Validation

- Eight source-level assertions passed for the PR/push base selection, fallback, existing full-gate pattern, media test route, and unchanged app integration routes.
- The Python workflow regression test was updated but not executed locally in this GitHub-API-only environment.
- Android CI on the resulting head is pending; no Gradle execution result is claimed here.

## Scope

This changes only CI task selection. It does not change application code, public APIs, runtime behavior, curriculum/content, schemas, or learning-engine behavior.
