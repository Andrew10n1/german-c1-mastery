# 2026-12-10 Watch mode and sentence mining (20/10 item 6)

- `WatchModePanel` (ui-media) under the video: translation line (machine, labelled), previous/next sentence, sentence loop with repeat count (reuses `SentenceLoopController`), "Satz speichern".
- Saving cuts the sentence audio (AAC passthrough, `AudioClipCutter`) into a card in `filesDir/sentence_cards` (`SentenceCardStore`). If the source is not AAC the card keeps its time range into the media URL and says so.
- Cards carry origin (captions or ASR) and a provenance line. Same sentence of the same media overwrites itself.
- Transcript pipeline dependency: `TranscriptStore` interface (`com.example.watch`). The player currently feeds it the curated cues it already holds; the merge lane's pipeline plugs in there. Generated exercises from cards must show `SentenceCard.provenanceDe`.
- Not done: cards are not yet in the FSRS review queue (bridge via `SentenceCardStore.all()`), no Compose render evidence (no Android SDK in the authoring environment).
