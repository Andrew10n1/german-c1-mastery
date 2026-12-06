# Track F: one honest outcome wrapper for Gemini-backed surfaces (6 Dec 2026, code.ml.ai; applied by Instinct)

`AiCallState` (Loading/Success/Error) + `AiFailure` now funnel every
Gemini-backed coaching surface (spontaneous speaking, naturalness coach,
situation speaking) through `GeminiC1Service.runCall`: Success only for real
model output, Error with honest German text (timeout / output rejected /
unavailable / input rejected) and the raw message kept in technicalDetail for
the diagnostics journal. Cancellation is rethrown so a superseded request
never renders as an error. UiState Error classes keep a `message` compat
getter so existing renderers compile unchanged. AINetworkConditionTest (14
tests) covers blank/malformed/rate-limited/timeout transports and the honest
error states per surface. vocab.patch: VocabWordCardsTest gloss assertions use
the unmerged tree (robust to the card's clickable semantics merge).
