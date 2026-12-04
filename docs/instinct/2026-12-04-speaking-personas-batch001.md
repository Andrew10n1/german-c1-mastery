# Speaking scenarios and personas, lane S batch 001 (2026-12-04, Instinct)

Merged 23 speaking scenarios into c1_year_speaking_scenarios.json (10 -> 33) and 30 personas into c1_field_personas.json (14 -> 44). Same schemas, no id collisions. Only the array entries were merged; the lane's top-level provenance/status keys were not copied. The speaking file was re-serialised (indent 2), so its diff is large.
Status: UNCOMPILED locally. CI is the proof. Test: SpeakingPersonaBankMergeTest.

Speaking prompts batch 002: 38 prompts merged into c1_speaking_prompts.json (24 -> 62). category is a free-text String in the loader, not an enum. Test added to SpeakingPersonaBankMergeTest.

Writing prompts batch 001: 20 prompts (w_x_*) merged into c1_year_writing_prompts.json (53 -> 73). modelResponse is a 50-70 word outline, so each is prefixed '[Skizze, keine Mustertext-Vollversion]' until full versions exist. Speaking prompt category codes (upper-case with underscore) normalised to ASCII.
