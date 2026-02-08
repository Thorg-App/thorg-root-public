plugins {
  id("buildlogic.kotlin-multiplatform-with-node-js")
}

// all default build configurations for kotlin-mp subprojects are inhereted from the subprojects block
// of the root build.gradle.kts file (see /usr/local/workplace/thorg-root/source/libraries/kotlin-mp/build.gradle.kts)
// Make additions here to *append* to the default build configuration.

kotlin {
  sourceSets {
    val commonMain by getting {
      dependencies {
        api(project(":asgardCoreShared"))

        api(libs.kotlinx.io)
      }
    }

    val jsMain by getting {
      dependencies {
        // kotlinx-io handles Node.js transparently via SystemFileSystem
      }
    }
  }
}
