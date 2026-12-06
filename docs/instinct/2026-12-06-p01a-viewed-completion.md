# P0.1a: Viewed vs Practised completion (owner directive 6 Dec)

DiagnosticController.recordPersonalizedBeat now early-returns on
"VISUAL_COMPLETE" (the generic bottom continue): no RepoUnitProgress upsert,
no pillar activityCompletionCount bump, no daily-activity credit. Renderer
completions (real beat-type names) are unchanged. Regression test in
ExampleRobolectricTest: viewed beat writes nothing, real completion still
records. UNCOMPILED locally; CI is the compiler.
