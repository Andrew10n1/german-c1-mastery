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
      // This is the instrumentation APK, not the app under measurement. Keep
      // the test harness debuggable and unshrunk; :app's matching benchmark
      // build type remains R8-minified and is the APK the benchmark launches.
      isDebuggable = true
      isMinifyEnabled = false
      isShrinkResources = false
    }
  }
}

dependencies {
  implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0")
}
