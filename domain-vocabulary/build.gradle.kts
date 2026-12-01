plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.example.domain.vocabulary"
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
  implementation(project(":core-model"))
  implementation(project(":domain-engine"))
  implementation(project(":data-local"))
  implementation(project(":ai-api"))
  implementation(project(":ai-gemini"))
  implementation(project(":data-app"))
  implementation(libs.kotlinx.coroutines.core)
}
