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
    mavenCentral()
  }
}

rootProject.name = "LinguaFloat AI"

include(
  ":app",
  ":core-common",
  ":core-ui",
  ":core-database",
  ":core-network",
  ":feature-floating",
  ":feature-translation",
  ":feature-speech",
  ":feature-pronunciation",
  ":feature-pdf",
  ":feature-vocabulary",
  ":feature-learning-dashboard",
)
