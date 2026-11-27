# Feature Acceptance and Traceability

For every feature or bug fix, create/update a lightweight requirement-to-evidence record in the task report (and in a persistent tracker for larger features). Avoid maintaining duplicate trackers for the same requirement.

| Requirement ID | Requirement / expected behavior | Code path | Behavioral verification | Status |
|---|---|---|---|
| Example | Observable user behavior, from spec | File/function names | Test name, command, evidence | Verified / Implemented but not verified / Blocked / Not implemented |

## Status meanings
- **Verified:** Acceptance behavior was observed/tested on the current source state; evidence is named.
- **Implemented but not verified:** Code appears implemented, but required runtime/test verification did not run.
- **Blocked:** Verification or implementation is blocked by an identified dependency/environment/issue.
- **Not implemented:** Requirement is missing or unfinished.

Do not use a single "Done" status to hide different levels of evidence.

## Authentic Resource Feature Traceability
Track the resource type and source-specific rights/access limitations. For each vertical slice, map resource discovery/retrieval, internal presentation, contextual interaction, vocabulary capture, learner evidence, adaptive selection, daily-session delivery, persistence, tests, and fallback behavior to evidence. Do not mark a resource type complete from a link, stub, or isolated unit test.
