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

  buildTypes {
    create("benchmark") {
      // The tested :app benchmark build type is R8-minified, so AGP's
      // checkTestedAppObfuscation requires this instrumentation APK to be
      // shrunk as well.
      isDebuggable = true
      isMinifyEnabled = true
      isShrinkResources = false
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
