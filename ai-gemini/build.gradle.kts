plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.example.ai.gemini"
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
  api(project(":ai-api"))
  api(project(":core-model"))
  api(project(":data-local"))
  api(project(":data-resource-api"))
  api(project(":domain-engine"))
  implementation(project(":data-app"))
  implementation(libs.androidx.core.ktx)
  implementation(libs.okhttp)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.coroutines.android)
}
