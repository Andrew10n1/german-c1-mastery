<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# German C1 Mastery

An Android learning app for advanced German practice, with an evidence-driven controller that selects targeted remediation and revisits it with fresh assessments and delayed-transfer tasks.

## Learning and assessment

- The controller uses scored evidence across grammar, vocabulary, reading, listening, speaking, writing, pragmatics, and transfer to plan skill-specific practice.
- Activity completion is tracked separately from demonstrated mastery. Unscored work does not count as assessment evidence.
- Reading remediation uses a new passage and scored comprehension questions. Speaking and writing remediation uses production prompts rather than only multiple-choice probes.
- Assessment observations retain scores, dimensions, confidence, evaluator versions, and source context where available. Progress displays are personal estimates, not certified CEFR results.
- Optional human-rated speaking benchmark records support personal comparison; external ratings and longitudinal learning effectiveness have not been established.

## Adaptive content and resources

- The controller can discover and rank resources from curated RSS feeds, then use resource topics and summaries when generating original remediation content.
- When a publisher includes full text in its RSS feed, that text may be passed transiently to Gemini as context. Source text is not stored in the app; generated tasks retain source attribution.
- The app does not scrape around paywalls or download full article pages, video, or audio transcripts. Feeds that provide only excerpts remain excerpt-based.
- Generated adaptive quizzes and speaking/writing prompts are versioned with model, prompt, source, and quality status. Approved prior versions can be restored after a bad version is rejected.

## Data, audio, and experience

- Room migrations support the identified shipped database version 3 through the current schema version 10. The app persists assessment evidence, adaptive content versions, and daily app-activity history.
- The weekly activity chart shows recorded app-activity days; it does not represent actual study minutes, mastery, or learning effectiveness.
- Speaking features include PCM-based voice activity detection, speech-boundary timing where available, and grounded pronunciation evidence.
- The app includes visual curriculum lessons and selectable Porsche, AMG, EQ, and BVB themes.

Live Gemini/feed behavior, physical-device microphone and accessibility checks, and longitudinal learning outcomes still require validation outside the unit-test environment.

## Run locally

View the app in AI Studio: https://ai.studio/apps/266e85b4-361e-499a-b485-3f4345ef0e9d

**Prerequisites:** [Android Studio](https://developer.android.com/studio)

1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.

Run `:app:testDebugUnitTest` from Android Studio's Gradle tool window.
