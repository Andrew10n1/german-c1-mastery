# rc-7 fix: vocab gloss swallowed by merged semantics (6 Dec 2026, worker 3 patch U)

- The card Column's clickable merged its descendants' semantics, so the gloss node
  existed but was never displayed (VocabWordCardsTest line 57) and tapping the gloss
  fired TTS. The speak-tap target is now the phrase Text alone. Test untouched.
