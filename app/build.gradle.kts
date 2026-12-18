import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.time.Duration
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.hilt.android)
}

android {
  lint {
    // 10 Dec 2026 (Instinct): explicit baseline path - the module-default
    // lint-baseline.xml was not honored by AGP 9.1.1 in CI (run 48593144278).
    baseline = file("lint-baseline.xml")
  }
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  sourceSets {
    getByName("androidTest").assets.directories.add("$rootDir/data-local/schemas")
  }

  defaultConfig {
    applicationId = "com.aistudio.germanc1.vxmqpl"
    minSdk = 24
    targetSdk = 36
    versionCode = 8
    versionName = "1.2.6"

    testInstrumentationRunner = "com.example.StaticFramesTestRunner"

    // NDK configuration for whisper.cpp
    ndk {
      // Personal build: arm64 only (every current phone). Pass -PallAbis=true for emulators / 32-bit.
      // Bug-scan note E-P2-6 (29 Nov 2026): emulator builds MUST use -PallAbis=true
      // (and download_whisper.sh with ANDROID_ABI=x86_64); otherwise the APK ships
      // no Whisper .so for x86_64 and local transcription is silently unavailable.
      if (project.hasProperty("allAbis")) {
        abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64"))
      } else {
        abiFilters.add("arm64-v8a")
      }
    }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) {
          f.inputStream().use { stream -> load(stream) }
        }
      }
      fun signingSecret(key: String, env: String): String =
        System.getenv(env) ?: keystoreProps.getProperty(key)
        ?: "MISSING"
      storeFile = file(keystorePath)
      storePassword = signingSecret("storePassword", "STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = signingSecret("keyPassword", "KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      buildConfigField("boolean", "OWNER_UNLOCKED", "false")
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    // Installable, R8-optimised build signed with the debug key (no upload keystore needed).
    create("personal") {
      initWith(getByName("release"))
      signingConfig = signingConfigs.getByName("debugConfig")
      // Debug-signed variants install side-by-side with any upload-signed build
      // already on the device, so testing never has to delete learner data.
      // Bug-scan note E-P2-5 (29 Nov 2026): debug-signed by design — never
      // distribute a personal APK beyond the owner's device; anyone can
      // re-sign/replace it and its updates are not protected by the upload key.
      applicationIdSuffix = ".personal"
      // Owner build (3 Dec 2026, Instinct): every premium feature open, no paywall.
      buildConfigField("boolean", "OWNER_UNLOCKED", "true")
      matchingFallbacks += listOf("release")
    }
    create("benchmark") {
      initWith(getByName("release"))
      signingConfig = signingConfigs.getByName("debugConfig")
      isDebuggable = false
      // Instrumentation runs inside this process. R8 strips AndroidX Test /
      // Kotlin runtime classes that the runner needs, so the measured variant
      // stays unshrunk; release and personal remain R8-minified.
      isMinifyEnabled = false
      isShrinkResources = false
      applicationIdSuffix = ".bench"
      buildConfigField("boolean", "OWNER_UNLOCKED", "false")
      matchingFallbacks += listOf("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
      applicationIdSuffix = ".debug"
      buildConfigField("boolean", "OWNER_UNLOCKED", "true")
    }
  }
  compileOptions {
    // Keep Java time APIs usable on the supported Android 24/25 devices.
    isCoreLibraryDesugaringEnabled = true
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }

  // CMake configuration for whisper.cpp JNI.
  // Pinned build-time provisioning (Instinct, 26 Nov 2026): if the v1.5.4 source is
  // missing, clone it during configuration so local and CI builds include the native
  // library identically. The cloned tree is gitignored; network + git are required on
  // first configure. Set -PskipWhisperClone to configure without the native library.
  // A failed clone (offline, no git, GitHub unreachable) must not fail the whole
  // build: it falls through to the no-Whisper warning below, exactly as
  // -PskipWhisperClone does. Local transcription is then honestly unavailable
  // in that build (see NativeShadowingCard), instead of aborting every task.
  val whisperDir = file("src/main/cpp/whisper.cpp")
  val skipWhisperClone = providers.gradleProperty("skipWhisperClone").isPresent
  var whisperCppAvailable = whisperDir.resolve("CMakeLists.txt").exists()
  if (!whisperCppAvailable && !skipWhisperClone) {
    logger.lifecycle("whisper.cpp not found; cloning v1.5.4 for the JNI build...")
    try {
      providers.exec {
        commandLine(
          "git", "clone", "--branch", "v1.5.4", "--depth", "1",
          "https://github.com/ggerganov/whisper.cpp.git", whisperDir.absolutePath
        )
      }.result.get()
    } catch (e: Exception) {
      logger.warn("whisper.cpp clone failed (${e.message}); continuing without local transcription.")
    }
    whisperCppAvailable = whisperDir.resolve("CMakeLists.txt").exists()
  }
  if (whisperCppAvailable) {
    externalNativeBuild {
      cmake {
        path("src/main/cpp/CMakeLists.txt")
        version = "3.22.1"
      }
    }
  } else {
    logger.warn(
      "Whisper JNI is not included in this build. Run app/src/main/cpp/download_whisper.sh " +
        "with ANDROID_NDK_HOME, CMake, and Ninja configured to enable local transcription."
    )
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

// Release signing credentials are only validated when a task that actually signs with the
// upload key is requested — so test/lint/personal builds work in CI without the secrets.
gradle.taskGraph.whenReady {
  if (allTasks.any { it.name in setOf("assembleRelease", "bundleRelease") }) {
    val keystoreProps = Properties().apply {
      val f = rootProject.file("keystore.properties")
      if (f.exists()) f.inputStream().use { stream -> load(stream) }
    }
    val missing = listOf(
      "STORE_PASSWORD" to "storePassword",
      "KEY_PASSWORD" to "keyPassword",
    ).filter { (env, key) -> System.getenv(env) == null && keystoreProps.getProperty(key) == null }
    if (missing.isNotEmpty()) {
      throw GradleException("Release signing: set ${missing.joinToString(" and ") { it.first }} (env) or their keys in keystore.properties")
    }
  }
}

// A stuck unit test (e.g. a Robolectric idle-loop) must fail THAT test and let the
// rest of the run produce evidence, not freeze the worker until the job times out.
// The in-test watchdog only dumps the stack for diagnosis; this enforces.
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
  // Task-level cap (the whole suite, not one test): 5 min was already marginal for 1,300+
  // Robolectric tests on a 2-fork runner and cut the 1 Dec 2026 run at 1,196 tests.
  // This cap only fires when a test genuinely hangs; the suite itself finishes
  // in minutes. Do NOT raise per-fork maxHeapSize here: 3g forks on the 16 GB
  // runner (plus the 14g daemon) thrashed the 2 Dec 2026 run to 1,199 tests in
  // 40 min; the 512 MB default ran 1,196 tests in 5 min.
  timeout = Duration.ofMinutes(40)
  // 2 Dec 2026 (Instinct): log every test start so the preserved Gradle log names the
  // class that was running when a job hangs or is cancelled (two runs hung with
  // no way to tell which tests were stuck).
  testLogging {
    events(org.gradle.api.tasks.testing.logging.TestLogEvent.STARTED)
  }
  // One test JVM by default, for memory-constrained desktops. CI passes
  // -PmaxTestForks=2 so the Robolectric suite (1,499 tests) is not serialised
  // inside a single fork while three runner cores sit idle.
  maxParallelForks = providers.gradleProperty("maxTestForks").orNull?.toIntOrNull() ?: 1
  // 10 Dec 2026 (Instinct): bound fork reuse. Unbounded reuse (forkEvery=0) leaves
  // compose tests hanging nondeterministically late in a JVM (AppNotIdle with an empty
  // idle-condition list; CI rounds 2/4/6 red at ListeningReplayControlsTest, round 7 at
  // ArticleReaderInteractionTest, fresh-fork run 48546692716 green). forkEvery=30 was
  // green on the full shard-3 list (diag 48571210479, 5m45s), forkEvery=20 as well
  // (48571204998, 4m30s); every class still runs, only JVM lifetime is bounded.
  forkEvery = 5L
  // 3 Dec 2026 (Instinct): HangWatchdogRule (app test sources) prints a full thread dump
  // as lines starting with HANGDUMP and halts the fork when a test runs past its limit.
  // Surface those lines in the Gradle log immediately, so a hang names its own stack
  // instead of ending in silence until the job is cancelled.
  addTestOutputListener(object : org.gradle.api.tasks.testing.TestOutputListener {
    override fun onOutput(testDescriptor: org.gradle.api.tasks.testing.TestDescriptor, outputEvent: org.gradle.api.tasks.testing.TestOutputEvent) {
      if (outputEvent.message.contains("HANGDUMP")) logger.lifecycle(outputEvent.message.trimEnd())
    }
  })
  // 3 Dec 2026 (Instinct): class-independent hang watchdog. Tracks every running test
  // (two forks run concurrently, so "last STARTED line" cannot name the stuck one). If a
  // test runs over 150 s, log its name, run jstack on every Gradle Test Executor JVM
  // (lines prefixed HANGDUMP) and kill the workers so the shard fails with evidence.
  val activeTests = ConcurrentHashMap<String, Long>()
  addTestListener(object : org.gradle.api.tasks.testing.TestListener {
    override fun beforeSuite(suite: org.gradle.api.tasks.testing.TestDescriptor) {}
    override fun afterSuite(suite: org.gradle.api.tasks.testing.TestDescriptor, result: org.gradle.api.tasks.testing.TestResult) {}
    override fun beforeTest(testDescriptor: org.gradle.api.tasks.testing.TestDescriptor) {
      activeTests["${testDescriptor.className}.${testDescriptor.name}"] = System.currentTimeMillis()
    }
    override fun afterTest(testDescriptor: org.gradle.api.tasks.testing.TestDescriptor, result: org.gradle.api.tasks.testing.TestResult) {
      activeTests.remove("${testDescriptor.className}.${testDescriptor.name}")
    }
  })
  val watchdogLog = logger
  doFirst {
    val watcher = Thread {
      try {
        while (true) {
          Thread.sleep(10_000)
          val now = System.currentTimeMillis()
          val stuck = activeTests.filter { now - it.value > 150_000 }
          if (stuck.isNotEmpty()) {
            watchdogLog.lifecycle("HANGDUMP gradle-watchdog stuck tests: ${stuck.keys.joinToString()}")
            val jstack = File(System.getProperty("java.home"), "bin/jstack").absolutePath
            ProcessHandle.current().descendants().toList().forEach { ph ->
              val cmd = ph.info().commandLine().orElse("")
              if (cmd.contains("Gradle Test Executor")) {
                try {
                  val proc = ProcessBuilder(jstack, ph.pid().toString()).redirectErrorStream(true).start()
                  val out = proc.inputStream.bufferedReader().readText()
                  proc.waitFor()
                  watchdogLog.lifecycle("HANGDUMP worker pid=${ph.pid()}")
                  out.lineSequence().forEach { watchdogLog.lifecycle("HANGDUMP $it") }
                } catch (e: Exception) {
                  watchdogLog.lifecycle("HANGDUMP jstack failed for pid=${ph.pid()}: $e")
                }
              }
            }
            ProcessHandle.current().descendants().toList().forEach { ph ->
              if (ph.info().commandLine().orElse("").contains("Gradle Test Executor")) ph.destroyForcibly()
            }
            return@Thread
          }
        }
      } catch (e: InterruptedException) {
      }
    }
    watcher.isDaemon = true
    watcher.name = "gradle-test-hang-watchdog"
    watcher.start()
  }
}

// The commented-out dependencies below are PARKED, not dead: Retrofit + Moshi
// (converter, runtime, KSP codegen) are the MASTER-SPEC §32 stack-migration
// candidate; the migration is an owner decision (traceability: PARTIAL).
// Everything else that was commented out here (Accompanist permissions,
// CameraX, Play Location, logging-interceptor, duplicate OkHttp) was deleted
// in the Phase 4 cleanup — no code or docs referenced it, and the permission
// flows already use the Activity Result API.
// Use the desktop bundle only on the local unit-test runtime. Keep it as a file
// dependency so excluding the Android module from that runtime leaves one API copy.
val zstdHostRuntime by configurations.creating {
  isCanBeConsumed = false
  isCanBeResolved = true
}
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
  exclude(group = "com.github.luben", module = "zstd-jni")
}

dependencies {
  coreLibraryDesugaring(libs.android.desugar.libs)
  implementation(project(":core-model"))
  implementation(project(":core-diagnostics"))
  implementation(project(":data-local"))
  implementation(project(":data-resource-api"))
  implementation(project(":ai-api"))
  implementation(project(":domain-engine"))
  implementation(project(":domain-vocabulary"))
  implementation(project(":data-app"))
  implementation(project(":ai-gemini"))
  implementation(project(":audio-app"))
  implementation(project(":ui-components"))
  implementation(project(":ui-media"))
  implementation(project(":ui-visual-learning"))
  implementation(platform(libs.androidx.compose.bom))
  implementation("androidx.profileinstaller:profileinstaller:1.4.1")
  // androidx.test's runner calls androidx.tracing.Trace when instrumentation
  // starts in the benchmark/personal processes; keep it through R8.
  implementation("androidx.tracing:tracing:1.2.0")
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.okhttp)
  // Native video learning surface: Media3 ExoPlayer with HLS support for
  // permitted publisher streams (no generic WebView player).
  // zstd decoder for Anki default .apkg exports (collection.anki21b); BSD-2-Clause, merge-lane cleared 10 Dec 2026.
  // The Android AAR supplies Bionic JNI libraries under jni/<abi> for the APK.
  implementation("com.github.luben:zstd-jni:1.5.7-9@aar")
  // Robolectric runs on the host JVM, not Android. Only its runtime needs the desktop native bundle.
  zstdHostRuntime("com.github.luben:zstd-jni:1.5.7-9@jar")
  testRuntimeOnly(files(zstdHostRuntime))
  implementation("androidx.media3:media3-exoplayer:1.11.1")
  implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
  implementation("androidx.media3:media3-ui:1.11.1")
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.hilt.android)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.org.json)
  testImplementation("net.sf.kxml:kxml2:2.3.0")
  androidTestImplementation("androidx.room:room-testing:2.7.0")
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  ksp(libs.hilt.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
