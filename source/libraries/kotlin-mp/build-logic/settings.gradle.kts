val THORG_ROOT =
  System.getenv("THORG_ROOT")
    ?: throw RuntimeException("Environment variable THORG_ROOT is not set. [THORG_ROOT](thorg://notes/ozvo577dzm79cwjem1t329r)")

dependencyResolutionManagement {
    // Reuse version catalog from the main build.
    versionCatalogs {
        create("libs") { from(files("${THORG_ROOT}/source/libraries/kotlin-mp/gradle/libs.versions.toml")) }
    }
}

pluginManagement {
  repositories {
    google {
      mavenContent {
        includeGroupAndSubgroups("androidx")
        includeGroupAndSubgroups("com.android")
        includeGroupAndSubgroups("com.google")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}


rootProject.name = "build-logic"
rootProject.buildFileName = "build-logic.build.gradle.kts"
