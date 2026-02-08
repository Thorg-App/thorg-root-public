rootProject.name = "ThorgKotlinMP"
rootProject.buildFileName = "thorgKotlinMP.build.gradle.kts"

val THORG_ROOT = System.getenv("THORG_ROOT") ?: throw RuntimeException("Environment variable THORG_ROOT is not set. [THORG_ROOT](thorg://notes/ozvo577dzm79cwjem1t329r)")

// file() normalizes path separators cross-platform (forward slashes work on both Unix and Windows)
apply(from = file("$THORG_ROOT/source/libraries/kotlin-mp/gradle-includes/includeSubprojects.gradle.kts"))

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
	includeBuild("build-logic")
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

plugins {
	id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

dependencyResolutionManagement {
	repositories {
		google {
			mavenContent {
				includeGroupAndSubgroups("androidx")
				includeGroupAndSubgroups("com.android")
				includeGroupAndSubgroups("com.google")
			}
		}
		mavenCentral()
	}
}

includeBuild("asgardIncludedBuild") {
	dependencySubstitution {
		substitute(module("com.asgard:asgardBuildConfig")).using(project(":asgardBuildConfig"))
	}
}

// Below packages are used only for React Native app UI. As of July 2024, we are using Kotlin Compose UI instead of
// React Native, and so do not include these unused packages in the build.
// include("thorgJSBridge")
// [thorgBuildTime](thorg://notes/9fpcy6qhtskvftm03bkme3w)
// include("thorgBuildTime")

include("thorgCoreTestTools")
// Below kotlin-jvm packages can be included in a cleaner way.
// TODO: integrate these into $THORG_ROOT/source/libraries/kotlin-mp/gradle-includes/includeSubprojects.gradle.kts
include(
  "kotlin-jvm:asgardCoreJVM",
  "kotlin-jvm:thorgDevCli",
  "kotlin-jvm:thorgServer"
)