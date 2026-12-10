plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.compose)
}

android {
  lint {
    // 10 Dec 2026 (Instinct): explicit baseline path - the module-default
    // lint-baseline.xml was not honored by AGP 9.1.1 in CI (run 48593144278).
    baseline = file("lint-baseline.xml")
  }
  namespace = "com.example.audio"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    minSdk = 24
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
  }
}

dependencies {
  api(project(":ai-api"))
  api(project(":core-model"))
  api(project(":domain-engine"))
  api(project(":data-app"))
  api(project(":ai-gemini"))
  api(project(":domain-vocabulary"))
  implementation(libs.androidx.core.ktx)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.coroutines.android)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.compose.ui)
  implementation("androidx.compose.runtime:runtime")
  implementation("androidx.compose.foundation:foundation")
}
