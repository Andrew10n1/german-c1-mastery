plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.example.domain.engine"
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
  implementation(project(":data-local"))
  implementation(project(":data-resource-api"))
  implementation(project(":ai-api"))
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.okhttp)
}
