# mega12 lane B: Explore + ArticleReader (rc-7)

Worker 2 patch worker2-explore-v2 (vs 978ded47), applied clean on 4fdc9be1.
ArticleReader failed state: ghost actions replaced by full-width primary
"Original oeffnen" + tertiary retry (owner bug 8 fix); Explore text cut,
filter and empty-state rework. testTags preserved (param rename testTag->tag
on AppButton call sites). Removed strings may break shot-test assertions -
CI/shots is the compiler. UNCOMPILED locally.
