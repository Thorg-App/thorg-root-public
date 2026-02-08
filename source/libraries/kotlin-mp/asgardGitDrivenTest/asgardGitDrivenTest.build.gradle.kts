group = "com.asgard"
version = "1.0.0"

plugins {
  id("buildlogic.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":asgardGit"))
                implementation(project(":asgardCore"))
                implementation(project(":asgardTestTools"))
            }
        }
        val jvmMain by getting {
            dependencies {
                implementation(libs.jgit)

                implementation(libs.mwiede.jsch)
            }
        }
    }
}
