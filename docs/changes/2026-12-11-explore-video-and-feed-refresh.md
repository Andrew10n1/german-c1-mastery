# Entdecken video sources and refresh, 11 December 2026

Andrew's first phone run showed an empty Videos section and slow content refresh. The production catalogue now keeps the verified Easy German, ARTE Deutsch and Terra X History channel cards from its built-in source definitions even when the larger asset loads. These cards open the existing in-app channel surface; individual playback still depends on publisher availability and permissions. The ZDFheute general news feed is article-first instead of labelling every item a video.

Explore serves its initial catalogue immediately, respects the six-hour RSS cache, and publishes successful feed results as they arrive. A twelve-second deadline ends interactive loading while retaining results already delivered. The feed refresh does not replace learner bookmarks and completion flags. Article extraction policy, player, masthead and learning scheduler are unchanged.

Regression checks cover the asset's channel routing, ZDF item classification and delivery before the refresh deadline. The Android smoke checks the Videos tab during loading and verifies the tap reaches the channel callback. This is not proof of live player playback on a physical phone.
