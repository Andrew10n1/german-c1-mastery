# Theme regression matrix

**Status: PENDING-DEVICE.** This is a test matrix, not a report of visual validation.

Run every screen against every theme on a phone and a smaller-screen device. Capture screenshots and note clipping, contrast, state, and accessibility issues.

| Screen / state | Porsche | AMG | EQ | BVB |
|---|---|---|---|---|
| Learn / Hub, default and loading | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE |
| Session, question and feedback | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE |
| Explore, loading, results and error | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE |
| Speak, idle, listening and error | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE |
| Learning Outcomes, empty and populated | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE |
| Profile, selected controls and delete dialog | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE | PENDING-DEVICE |

For each cell, verify text and icons remain legible, selected states remain distinguishable without color alone, focus/pressed states are visible, and content fits at 200% font scale.

Differentiation check (design-system contract): for each screen, confirm the theme reads beyond color — corner radii, type voice, icon glyph set, backdrop texture and glow intensity match the theme personality in [themes-and-visuals.md](../visuals/themes-and-visuals.md). A theme that only differs in palette is a fail.
