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

  testImplementation(libs.junit)
  testImplementation(libs.org.json)
}
