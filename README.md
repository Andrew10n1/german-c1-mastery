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
- The bundled curriculum includes 36 visual-deck units, 15 mediation scenarios and an expanded bank with 72 new questions and 48 new phrase cards across all six pillars. The [content audit](docs/content-audit.md) documents what is loaded, what was improved, and the remaining gaps.

## Adaptive content and resources

- The controller can discover and rank resources from curated RSS feeds, then use resource topics and summaries when generating original remediation content.
- When a publisher includes full text in its RSS feed, that text may be passed transiently to Gemini as context. Source text is not stored in the app; generated tasks retain source attribution.
- The app does not scrape around paywalls or download full article pages, video, or audio transcripts. Feeds that provide only excerpts remain excerpt-based.
- Generated adaptive quizzes and speaking/writing prompts are versioned with model, prompt, source, and quality status. Approved prior versions can be restored after a bad version is rejected.
- Open **Controller** from the home screen and choose **Steuerung** to refresh external resources or reorder, remove and add available beats in the next session. A refresh lists sources; it does not automatically turn an article into an exercise. Adaptive generation uses selected source context when available and still requires its existing quality checks. AI-generated content is not independently verified.
- Queue edits are held in memory for the next session and are cleared after the session cycle, a diagnostic reset, or process restart. Regenerating the queue changes the selection/order of available material; it does not itself generate new exercises.
- Open **Lernbibliothek** from Home to browse all loaded visual-deck units and open the existing lesson studio directly. The studio requires a real learner response before AI evaluation; its model answer is shown only as feedback and is never submitted as learner evidence.

## Data, audio, and experience

- Room migrations support the identified shipped database version 3 through the current schema version 10. The app persists assessment evidence, adaptive content versions, and daily app-activity history.
- The weekly activity chart shows recorded app-activity days; it does not represent actual study minutes, mastery, or learning effectiveness.
- Speaking features include PCM-based voice activity detection, speech-boundary timing where available, and grounded pronunciation evidence.
- Textbook session beats include visual concept steps, contextual comparisons, formative recall and a sentence puzzle. These activities do not by themselves certify C1 mastery.
- The app includes selectable Porsche, AMG, EQ, and BVB themes. The 42 personalized scenarios have no declared native recordings; synthetic speech is not a substitute for independently reviewed authentic listening practice.

Live Gemini/feed behavior, physical-device microphone and accessibility checks, and longitudinal learning outcomes still require validation outside the unit-test environment. On this ARM64 Linux sandbox, the full Robolectric suite compiles but cannot execute because Robolectric’s native runtime does not support Linux aarch64; run it on an x86_64 CI/device environment.

## Run locally

View the app in AI Studio: https://ai.studio/apps/266e85b4-361e-499a-b485-3f4345ef0e9d

**Prerequisites:** [Android Studio](https://developer.android.com/studio)

1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Launch the app, open **Profile → Gemini API**, create a personal Gemini API key at https://aistudio.google.com/app/apikey, and enter it there. The key is encrypted on the device and is not included in the APK or source tree.
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.

Run `:app:testDebugUnitTest` from Android Studio's Gradle tool window.

AI text, speech, audio evaluation, and Live requests go directly from the app to the Gemini API using the user's own key. Firebase, App Check, and a shared app credential are not used. Users are responsible for their Google AI project quota and billing.
