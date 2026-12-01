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
  implementation(project(":ai-api"))
  implementation(project(":core-model"))
  implementation(project(":data-local"))
  implementation(project(":data-resource-api"))
  implementation(project(":domain-engine"))
  implementation(project(":data-app"))
  implementation(libs.androidx.core.ktx)
  implementation(libs.okhttp)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.coroutines.android)
}
