# YouTube channels: in-app playback slice (9 Dec 2026, Instinct)

Owner decision (9 Dec 2026, via Main, reversing the earlier fallback plan): channel videos
must open and play INSIDE the app; cards must not lead out to the YouTube app.

## Approach
- The official IFrame embed player (youtube-nocookie + IFrame API, WebView) stays the only
  in-app route. Nothing is downloaded, no stream is extracted, no API key is used.
- New `YouTubeEmbedBlocklist` (domain-engine, SharedPreferences): when the player reports
  error 101/150 (embedding disabled by the video owner) the video id is remembered.
  `YouTubeChannelRepository` filters blocked ids from every channel list, and
  `LiveVideoPool.updateFromYouTube` filters them from the daily-session pool, so a video
  that cannot play in-app never gets a card again. Error 150 can also be YouTube's
  bot/sign-in check on datacenter IPs, so blocked videos are only hidden, and `clear`
  supports tests and a future reset.
- Registry fix: `yt_holzkopf` pointed at a music channel ("Holzkopf"). Replaced with
  "ein Holzkopf" (animated everyday stories, the channel from the owner's r/German
  research), channel id UC5fXKHt71tdFS4u5hq997pA, verified against the official Atom
  feed on 9 Dec 2026 (feed title "ein Holzkopf").

## Honest limits (unchanged from the branch's findings)
- On the CI emulator YouTube bot-checks datacenter IPs ("Sign in to confirm you're not a
  bot"), so in-app playback is not emulator-verifiable; the emulator evidence covers
  feed loading, cards and error handling, not playback.
- Captions: api/timedtext returns empty bodies; transcripts appear only when YouTube
  actually serves a track. "Kein Transkript" remains a normal, honest state.
