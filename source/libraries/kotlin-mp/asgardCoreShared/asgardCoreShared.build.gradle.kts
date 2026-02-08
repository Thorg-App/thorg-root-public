plugins {
  // [buildlogic.kotlin-multiplatform-with-shared-js.gradle.kts](thorg://notes/hoyrxdlmeb82dutg9umrry0)
  id("buildlogic.kotlin-multiplatform-with-shared-js")
}

// all default build configurations for kotlin-mp subprojects are inhereted from the subprojects block
// of the root build.gradle.kts file (see $THORG_ROOT/source/libraries/kotlin-mp/build.gradle.kts)
// Make additions here to *append* to the default build configuration.


kotlin {
  sourceSets {
    val commonMain by getting {
      dependencies {
        implementation(libs.kotlinx.io)
      }
    }
  }
}
