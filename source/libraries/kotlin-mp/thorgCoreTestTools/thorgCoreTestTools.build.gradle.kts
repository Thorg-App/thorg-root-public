// all default build configurations for kotlin-mp subprojects are inhereted from the subprojects block
// of the root build.gradle.kts file (see $THORG_ROOT/source/libraries/kotlin-mp/build.gradle.kts)
// Make additions here to *append* to the default build configuration.

group = "com.thorg"
version = "1.0.0"

plugins {
  id("buildlogic.kotlin-multiplatform")
}

kotlin {
  sourceSets {
    val commonMain by getting {
      dependencies {
        implementation(kotlin("test"))

        implementation(project(":thorgCore"))
        api(project(":asgardTestTools"))
        implementation(project(":asgardGitDrivenTest"))
        implementation(libs.jackson.module.kotlin)
        implementation(project(":asgardMock"))

        implementation(libs.kotest.assertions.core)
        implementation(libs.kotest.framework.engine)
      }
    }
    val jvmMain by getting {
      dependencies {
        implementation(libs.kotest.runner.junit5)
      }
    }
    val jvmTest by getting {
      dependencies{
      }
    }
  }
}
