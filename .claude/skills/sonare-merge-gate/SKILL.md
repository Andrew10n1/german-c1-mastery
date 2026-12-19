---
name: sonare-merge-gate
description: Apply the exact Sonare gate before an authorized direct fast-forward to main.
---

# Sonare merge gate

19 December 2026 (Instinct). The [landing and CI procedure](../../../docs/quality/MAIN-LANDING.md) is authoritative. Use [CI dispatch](../ci-dispatch/SKILL.md) for exact runs.

One exact candidate, one full Android CI run, and exact official RC when applicable. Docs/text/tool-only changes still need green CI. Read the RC verdict and NOTES, require every needed job, and report actual evidence. Keep the current main's verified rollback branch first; only then fast-forward the exact tested tip, one at a time, never force. If main diverges, merge it into the candidate and re-gate. Record the final remote SHA. No retry or temporary ref cleanup beyond applicable authority.
