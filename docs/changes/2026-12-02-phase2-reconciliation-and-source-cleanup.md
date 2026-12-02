# Phase 2 cleanup reconciled with current main (2 Dec 2026)

## Branch reconciliation
- Main before reconciliation: \`764e6d6315a556f97f0f096742d5ce1bc3fc5dd1\`
- Previous cleanup head: \`2e08c4b8c7d775c61392950a1eb630f218ecdfce\`
- Merge base: \`50dc4971aca3c5e0a7640fa5a9b02fbb7a7b2c02\`
- Main had advanced 22 commits while the cleanup branch carried 12 commits.
- The merge tree is based on the latest main and carries the cleanup branch as the second parent. Cleanup edits were ported into current files rather than copying the stale branch versions.

## Implemented
- Removed Explore's unreachable second filter row guarded by \`if (false && ...)\`, its topic/source option calculations, the unused \`savedResourceUrls\` local, and the unused semantics-role import.
- Extracted the existing title/summary/source relevance score into \`exploreInterestScore\`; tokenization, bidirectional prefix matching, per-topic count, and descending sort are preserved.
- Consolidated Explore and ArticleReader reading-time calculations into \`estimateReadingTimeMinutes\`, retaining whitespace-token counting, 200 words/minute, ceiling, and the one-minute minimum.
- Added regression coverage for score matching and reading-time boundaries.
- Added dated notes and indexed them without replacing concurrent main documentation changes.

## Validation and limitations
- Source assertions against the fetched main and cleanup branch files were used to confirm the exact transformation points and preserve current main's tests.
- Lightweight JavaScript simulations of the scoring and reading-time test cases are used as source-level sanity checks only.
- Kotlin unit tests, Android compile, lint, device tests, and visual inspection were not run. No local Android checkout/toolchain is available in this environment.

## Scope
No learner-facing curriculum/content, visual redesign, database schemas/migrations, public contracts, or learning-engine scoring/behavior was changed. The broad Phase 2 audit remains incomplete; PR #15 stays draft.
