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
  api(project(":core-model"))
  api(project(":domain-engine"))
  api(project(":data-local"))
  implementation(project(":ai-api"))
  api(project(":ai-gemini"))
  implementation(project(":data-app"))
  implementation(libs.kotlinx.coroutines.core)
}
