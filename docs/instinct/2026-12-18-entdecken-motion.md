# Sonare Entdecken depth, 18 Dec 2026 (Instinct)

The existing editorial cover now uses a scroll-linked background plane and a separate issue-number plane. Artwork moves more slowly than the list and gains bounded overscan and perspective; the issue number moves at a different rate. Heading, search, room hit targets, semantics and navigation stay on the same layout. This is graphics-layer perspective, not an imported 3D model. No new media, sensors, network requests, idle animation, or settings.

Local evidence: deterministic depth and static-frame tests; focused Kotlin/Compose compilation of the touched cover; a source-bound visual study driven by exact Kotlin frame values and the shipped cover image. An Android viewport/scroll and target-activation pass is still required. Do not interpret the visual study as native app pixels or move this change onto a frozen verification ref.

Room selection keeps the same cover while changing focus, zoom, angle, selected room and chapter label. This follows the persistent-hero and fixed-controls references Andrew shared without copying their content. The native witness checks matched control bounds, callbacks, selected semantics, chapter text and changed pixels; it is not run yet.
