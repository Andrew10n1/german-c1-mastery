# Lane L chunk 2: calm wording for failure messages (3 Dec 2026, Berlin, Instinct)

Rule (owner, relayed 3 Dec 2026): no error wording on screens, no exclamation marks, no blame. Replacement line: "Das hat gerade nicht geklappt. Versuch es gleich nochmal."

- 76 failure strings in app, ui-components, ui-media, audio-app, domain-engine and data-app now use that line or a short guided variant (for example the microphone line keeps "Tippe auf Neustart"; the audio-focus lines say a call or other sound is playing). Titles such as "Vorbereitung fehlgeschlagen" became "Gleich nochmal".
- Raw exception text (`error.message`, `${e...}` suffixes) no longer reaches the learner in these paths.
- `userFacingGerman` also rejects messages containing "fehlgeschlagen" or "konnte nicht", so strings thrown by app code cannot bring the old wording back.
- Left unchanged on purpose: learning-error vocabulary ("Fehler-Journal", "wiederkehrende Fehler", grammar fault notes), diagnostic fields (rawFailure, validityReason), log lines and thrown exceptions.
- Tests: LearningLoopEvaluatePersistDebriefTest asserts the new line; UserFacingMessageTest gained a case for the old wording.

Proof level: see the CI run id in the lane report. Not seen on a device.
