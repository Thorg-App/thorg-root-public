rootProject.name = "asgardIncludedBuild"
rootProject.buildFileName = "asgardIncludedBuild.build.gradle.kts"

val THORG_ROOT = System.getenv("THORG_ROOT") ?: throw RuntimeException("Environment variable THORG_ROOT is not set. [THORG_ROOT](thorg://notes/ozvo577dzm79cwjem1t329r)")
apply(from="$THORG_ROOT/source/libraries/kotlin-mp/gradle-includes/includeSubprojects.gradle.kts")

dependencyResolutionManagement {
  // Reuse version catalog from the main build.
  versionCatalogs {
    create("libs") { from(files("${THORG_ROOT}/source/libraries/kotlin-mp/gradle/libs.versions.toml")) }
  }
}