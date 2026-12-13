plugins {
  id("com.android.test")
}

android {
  namespace = "com.example.macrobenchmark"
  compileSdk = 36

  defaultConfig {
    minSdk = 28
    targetSdk = 36
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  targetProjectPath = ":app"
  // 12 Dec 2026 (speed pass): run the instrumentation in its own process. Without this it ran inside the app's
  // process, so the first cold start (which kills the app) killed the test too: "Process crashed" on the emulator.
  experimentalProperties["android.experimental.self-instrumenting"] = true

  // :app signs its debug/benchmark/personal variants with the repo debug.keystore,
  // not the SDK's default debug key. The instrumentation APK must use the same
  // key or Android refuses to run it against the tested app.
  signingConfigs {
    create("repoDebug") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    getByName("debug") {
      signingConfig = signingConfigs.getByName("repoDebug")
    }
    create("benchmark") {
      // The tested :app benchmark build type is R8-minified, so AGP's
      // checkTestedAppObfuscation requires this instrumentation APK to be
      // shrunk as well.
      signingConfig = signingConfigs.getByName("repoDebug")
      isDebuggable = true
      isMinifyEnabled = false
      isShrinkResources = false
      // The new library modules only publish debug/release variants; fall
      // back to release when resolving them for the benchmark build type.
      matchingFallbacks += listOf("release")
    }
  }
}

dependencies {
  implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0")
  // Runtime-only classes referenced by androidx.test / benchmark that are not
  // declared transitively; without them the minified test APK fails R8.
  implementation("androidx.arch.core:core-runtime:2.2.0")
  implementation("androidx.concurrent:concurrent-futures:1.3.0")
  implementation("androidx.profileinstaller:profileinstaller:1.4.1")
  implementation("androidx.startup:startup-runtime:1.2.0")
  implementation("androidx.tracing:tracing:1.2.0")
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
  implementation("com.google.guava:guava:33.3.1-android")
  implementation("com.google.errorprone:error_prone_annotations:2.36.0")
}
