---
name: visual-preview
description: Inspect Sonare rendered states and actual Android interaction without pushing preview output.
---

# Visual preview

19 December 2026 (Instinct). [Visual acceptance](../../../docs/quality/VISUAL_ACCEPTANCE.md) is the quality bar; [Landing and CI](../../../docs/quality/MAIN-LANDING.md) is the merge bar.

1. Choose actual screens and material states at relevant sizes. Use a scoped host render for pixels or an authorized free Android guest for interaction, motion and device behavior. Match source and fixture; note assumptions and skips.
2. Review hierarchy, readability, contrast and clipping on the actual output. Capture before, during and after when motion or a stable control matters. Frozen captures do not prove motion, audio or route behavior.
3. Keep previews out of product commits. Do not push a trigger file, pull/rebase a pinned ref, publish private images or upload artifacts by default. If an authorized recipient needs evidence, verify it is safe and use the approved private route.
4. Report visual verified, implemented but not visually verified, visual issues found, or blocked, separately from functional, native and exact gate status.
