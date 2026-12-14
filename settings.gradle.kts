pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    // Opt-in on the hosted preview only. Keep normal builds on their existing repositories.
    if (providers.environmentVariable("SONARE_PREVIEW_ZSTD_MIRROR").orNull == "1") {
      exclusiveContent {
        forRepository {
          maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
        }
        filter { includeVersion("com.github.luben", "zstd-jni", "1.5.7-9") }
      }
    }
    mavenCentral()
  }
}

rootProject.name = "German C1 Master"

include(":app", ":macrobenchmark", ":core-model", ":core-diagnostics", ":data-local", ":data-resource-api", ":ai-api", ":ai-gemini", ":domain-engine", ":domain-vocabulary", ":data-app", ":audio-app", ":ui-components", ":ui-media", ":ui-visual-learning")
