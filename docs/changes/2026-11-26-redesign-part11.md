# 26 Nov 2026 (Instinct): UI redesign part 11, honesty and hierarchy pass

Worker patch (uncompiled/unrendered at integration time) plus per-pillar
estimate gating refinement.

Scope: ui/screens + ui/theme only.

- SpeakHome: 240dp GlowHero artwork replaced by compact DsScreenHeader +
  one primary "Zum Live-Gespräch" action (learning-first hierarchy).
- Explore story card: icon-only art band removed when the source has no
  image; format icon stays in the meta row. Resource count uses singular
  "1 Ressource".
- Coach hub: empty Rückblick state explains next step and adds
  "Mit dem Coach sprechen" ghost action.
- Session header: objective + controller reason collapsed into one
  "Warum dieser Schritt?" disclosure; lesson content starts higher.
- auroraWash gains fillBase flag (transparent header wash option);
  CoachHome/Fortschritt/Profile headers use fillBase = false.
- Fortschritt: header subtitle says values are start assumptions when no
  scored evidence exists at all (worker). Weakness rows then gate
  per pillar on attemptsCount (this integration): zero-attempt pillars
  render "Schätzung X% · Stufe Y" plus the domain's honest
  "Schätzung X % · noch keine bewerteten Belege" summary, so one scored
  pillar cannot make unassessed pillars look proven. Real values kept.
