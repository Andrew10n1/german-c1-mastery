plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.example.diagnostics"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    minSdk = 24
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

dependencies {
  testImplementation(libs.junit)
  testImplementation(libs.org.json)
}
