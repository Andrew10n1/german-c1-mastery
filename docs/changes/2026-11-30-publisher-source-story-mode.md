# Publisher-source Story Mode — 30 Nov 2026

- A separate Story entry opens from a successfully loaded Article Reader resource.
- The opening scene uses one contiguous excerpt copied from the cached publisher article body and refuses to create a replacement story when usable text is unavailable.
- The publisher title and URL are retained; word lookups from the story are saved with the same source title and URL.
- Follow-on dialogue, branch options and counterpart reactions are marked as Sonare simulation, not as article quotations or reported facts.
- The source story route reuses the immersive Story Player and shared audio progression host.
- The original authored roleplay route remains available as authored practice, separate from authentic reporting.
- The Article Reader exposes the Story entry only after the actual publisher body is loaded. Closing returns to the reader/session beneath.

Tests added: verbatim excerpt, explicit simulation labeling, URL mismatch rejection, and no synthetic replacement for short text.

Verification: source and tests authored, but Kotlin compile, unit tests and device rendering have **not** been run. Live feed availability, publisher licensing and route restoration remain unverified.
