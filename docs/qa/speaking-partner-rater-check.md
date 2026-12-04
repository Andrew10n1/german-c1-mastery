# Speaking partner: status and AI-vs-human rater check (plan only)

Date: 4 Dec 2026. Status: engine and tests only. **Quality is UNTESTED.** No UI, no microphone or TTS wiring yet.

## What exists
`domain-engine/.../speaking/SpeakingPartner.kt`: three scenarios, German prompt builder, JSON parse through AiOutputGuard, offline scripted fallback, delayed-correction summary. Calls go through AIProvider with the user's own Gemini key (free tier). No key or any failure means the offline script. No paid API, no spend.

## Assumed values (not validated)
Reply at most 40 words; at most 2 corrections per turn; 8 learner turns per session; corrections shown after the session, not mid-talk; 20 s model timeout.

## Planned rater check (not run)
1. Collect 30 learner turns (about 10 learners or recordings, mixed B2 and C1), transcribed.
2. Two human raters (German teachers or C1-certified speakers) list errors per turn blind to the AI output, then agree on a reference list.
3. Run the partner on the same turns. Measure per-error precision (flagged errors that are real) and recall (real errors flagged), and whether the suggested "better" form is correct.
4. Proposed pass bar, ASSUMED: precision at least 0.8 and 0 corrections that introduce a new error in at least 95 percent of turns. Below that, show corrections as "Vorschlag" only.
5. Also rate reply quality (on topic, one open question, at most 40 words) on a 1 to 5 scale by both raters; report inter-rater agreement (Cohen's kappa) first.
Known limits: ASR errors on the device recogniser will look like learner errors; test with typed input and with recognised speech separately. Free-tier quota and rate limits are unmeasured.

## Not done
UI screen, SpeechRecognizer and TextToSpeech wiring, persistence of session summaries and feeding error labels into the error-pattern engine, latency measurement.

## Update 4 Dec 2026 (decision A: extend the existing Gemini Live partner, no new screen)
- Two daily-conversation personas added to LiveRoleplayPersona: WOHNUNG_DAILY, HOMEOFFICE_DAILY (du-form, max 2 sentences, no mid-talk correction). SpeakHomeScreen lists personas via `entries`, so they appear without a UI edit (unrendered, unverified UI). ExampleRobolectricTest persona count changed 4 to 6.
- `SpeakingPartner.reviewTranscript(provider, turns, focus)`: delayed corrections over a finished conversation (works on Live `conversationTurns`). No provider or failure returns no corrections, never invented ones. ASR errors are told to be ignored in the prompt (untested).
- NOT built: the post-session summary UI in SpeakHomeScreen and getting an AIProvider there. Proposal: on stopSession, map conversationTurns to Turn, call reviewTranscript, show corrections in a flat list.
- Free tier: ai.google.dev/gemini-api/docs/pricing (fetched 4 Dec 2026) lists the app's LIVE_MODEL gemini-3.8-live as "Free of charge" on the Free Tier for input and output. VERIFIED for pricing. UNVERIFIED: free-tier rate limits per project for Live sessions, and availability in Germany. Caveat from the same page: on the Free Tier, content is used to improve Google products ("Used to improve our products: Yes"), which matters for voice recordings; the app already gates Live on a voice consent setting.
