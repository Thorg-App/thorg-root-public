rootProject.name = "buildSrc"
rootProject.buildFileName = "buildSrc.build.gradle.kts"

val THORG_ROOT = System.getenv("THORG_ROOT") ?: throw RuntimeException("Environment variable THORG_ROOT is not set. [THORG_ROOT](thorg://notes/ozvo577dzm79cwjem1t329r)")

dependencyResolutionManagement {
  // Reuse version catalog from the main build.
  versionCatalogs {
    create("libs") { from(files("${THORG_ROOT}/source/libraries/kotlin-mp/gradle/libs.versions.toml")) }
  }
}

includeBuild("../asgardIncludedBuild")  {
	dependencySubstitution {
		substitute(module("com.asgard:asgardBuildConfig")).using(project(":asgardBuildConfig"))
	}
}
