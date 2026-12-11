plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.example.data"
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
  api(project(":data-resource-api"))
  implementation(libs.androidx.core.ktx)
  api(libs.androidx.datastore.preferences)
  implementation(libs.androidx.room.ktx)
  implementation(libs.okhttp)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.coroutines.android)
  // 2 Dec 2026 (Instinct): the relocated JSON helper test needs JUnit and a real org.json
  // (android.jar stubs throw in unit tests); same pair core-diagnostics already uses.
  testImplementation(libs.junit)
  testImplementation(libs.org.json)
  testImplementation(libs.kotlinx.coroutines.test)
}
