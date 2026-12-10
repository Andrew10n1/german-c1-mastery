# 2026-12-10: TTS Hören clips bank retired

Owner directive (10 Dec 2026): listening must be real audio, not invented transcripts read by the TTS voice.

- Deleted app/src/main/assets/c1_hoeren_clips_bank.json (44 self-written fictional tasks). It was flagged FAKE/THIN in the 7 Dec listening audit.
- ExamTaskBankLoader.loadHoeren stays as a compatibility shim and serves an empty list (file missing path, logged). ExamTrainingScreen keeps its Hören chip; the tab shows the existing honest empty state until the real-clip bank lands.
- Tests updated: ExamTaskBankIntegrityTest (Hören assertions out), ExamTaskBankShuffleTest (Lesen only), ExamTrainingShotTest (the two Hören-bank shots out; they exercised the retired bank).
- Replacement direction: real multi-speaker colloquial clips from the podcast catalogue (24 ear-checked episodes, 10 Dec) with exercises generated from transcripts, labelled machine-generated.
