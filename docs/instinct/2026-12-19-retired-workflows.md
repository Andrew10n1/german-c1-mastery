# Retired Sonare workflows

19 December 2026 (Instinct). These legacy definitions have no active trigger. Their exact source and past runs remain in Git history at `1460732161a023b289c5444f1e569a85362ed4eb`; this change neither deletes any run/ref nor changes signing. Do not run or restore a legacy definition from history. New diagnostics, capacity or distribution must follow the [current procedure](../quality/MAIN-LANDING.md).

- `.github/workflows/ai-repair.yml`: Legacy workflow-run AI repair could open write-authorized PRs automatically. Normal diagnosis is read-only; fixes use the ordinary gate.
- `.github/workflows/android-release.yml`: Legacy release automation relied on the owner’s self-hosted PC and publication. Distribution is separate, private and authorized only; signing is unchanged.
- `.github/workflows/sengi-debug-apk.yml`: Legacy runner and trigger also uploaded a debug APK and posted build tails outside GitHub. No active sender or artifact is retained.
- `.github/workflows/visual-preview.yml`: Legacy preview rewrote the branch with generated images. Use pinned local render or authorized private evidence instead.
